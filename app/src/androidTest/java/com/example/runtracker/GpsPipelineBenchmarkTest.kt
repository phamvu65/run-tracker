package com.example.runtracker

import android.Manifest
import android.content.Context
import android.content.Intent
import android.location.Location
import android.os.Build
import android.os.Debug
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.view.FrameMetrics
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.test.core.app.ActivityScenario
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.runtracker.data.local.RunTrackerDatabase
import com.example.runtracker.data.local.dao.ActivityDao
import com.example.runtracker.data.local.entity.RoutePointEntity
import com.example.runtracker.data.repository.ActivityRepositoryImpl
import com.example.runtracker.di.ActivityRepositoryModule
import com.example.runtracker.di.DatabaseProviderModule
import com.example.runtracker.di.ElevationRepositoryModule
import com.example.runtracker.di.LocationBindModule
import com.example.runtracker.domain.model.GeoPoint
import com.example.runtracker.domain.model.RoutePoint
import com.example.runtracker.domain.repository.ActivityRepository
import com.example.runtracker.domain.repository.ElevationRepository
import com.example.runtracker.domain.repository.RouteRepository
import com.example.runtracker.domain.usecase.FinalizeActivityUseCase
import com.example.runtracker.tracking.BeaconController
import com.example.runtracker.tracking.LocationClient
import com.example.runtracker.tracking.LocationEvent
import com.example.runtracker.tracking.LocationTrackingService
import com.example.runtracker.tracking.TrackingSession
import com.example.runtracker.tracking.TrackingStateStore
import com.example.runtracker.tracking.TrackingStatus
import com.example.runtracker.ui.tracking.TrackingViewModel
import com.example.runtracker.ui.tracking.TrackingMap
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Polyline
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.UninstallModules
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import kotlin.math.ceil
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@HiltAndroidTest
@UninstallModules(
    LocationBindModule::class,
    ActivityRepositoryModule::class,
    DatabaseProviderModule::class,
    ElevationRepositoryModule::class,
)
@RunWith(AndroidJUnit4::class)
class GpsPipelineBenchmarkTest {
    @get:Rule val hilt = HiltAndroidRule(this)

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val databaseName = "gps-benchmark-${UUID.randomUUID()}.db"
    @BindValue @JvmField val database: RunTrackerDatabase =
        Room.databaseBuilder(context, RunTrackerDatabase::class.java, databaseName).build()
    private val arguments = InstrumentationRegistry.getArguments()
    private val pointCount = (arguments.getString("gpsPoints")?.toInt() ?: 24).also {
        require(it in 8..2_400)
    }
    private val playbackIntervalMs = (arguments.getString("gpsIntervalMs")?.toLong() ?: GPS_INTERVAL_MS).also {
        require(it == 1_000L || it == GPS_INTERVAL_MS)
    }
    private val variant = (arguments.getString("gpsVariant") ?: "projected").also {
        require(it == "legacy" || it == "projected")
    }
    private val runId = (arguments.getString("gpsRun") ?: "manual").also {
        require(it.matches(Regex("[a-zA-Z0-9_-]{1,40}")))
    }
    private val measurements = List(pointCount) { Measurement() }
    private val queueLock = Any()
    private var pending = 0
    private var peakPending = 0
    private var rejected = 0
    private val frameDurations = mutableListOf<Long>()
    private var missedDeadlines = 0
    private var droppedFrameReports = 0
    private var reportFrames = false
    private val byTimestamp = ConcurrentHashMap<Long, Measurement>()
    private val inserts = AtomicInteger()
    private val lastPointReads = AtomicInteger()
    private val traceEmissions = AtomicInteger()
    private val traceRows = AtomicInteger()
    private val sourceStarted = CompletableDeferred<ProducerScope<LocationEvent>>()
    private val dao = database.activityDao()
    private val delegate = ActivityRepositoryImpl(object : ActivityDao by dao {
        override suspend fun getLastRoutePoint(activityId: String): RoutePointEntity? {
            lastPointReads.incrementAndGet()
            return dao.getLastRoutePoint(activityId)
        }

        override suspend fun insertRoutePoints(points: List<RoutePointEntity>) {
            inserts.incrementAndGet()
            val start = now()
            dao.insertRoutePoints(points)
            val end = now()
            for (point in points) {
                byTimestamp.getValue(point.timestamp).apply {
                    insertNs = end - start
                    storedAtNs = end
                }
            }
        }
    }, Dispatchers.IO)

    @BindValue @JvmField val repository: ActivityRepository = object : ActivityRepository by delegate {
        override fun observeRouteTrace(activityId: String) =
            (if (variant == "legacy") {
                delegate.observeRoutePoints(activityId).map { points ->
                    points.map { GeoPoint(it.latitude, it.longitude) }
                }
            } else {
                delegate.observeRouteTrace(activityId)
            }).onEach {
                traceEmissions.incrementAndGet()
                traceRows.addAndGet(it.size)
            }

        override suspend fun appendRoutePoints(activityId: String, points: List<RoutePoint>): List<RoutePoint> {
            val start = now()
            for (point in points) byTimestamp.getValue(point.timestamp.toEpochMilli()).appendStartedAtNs = start
            return delegate.appendRoutePoints(activityId, points).also {
                val elapsed = now() - start
                for (point in points) byTimestamp.getValue(point.timestamp.toEpochMilli()).appendNs = elapsed
            }
        }
    }
    @BindValue @JvmField val locationClient: LocationClient = object : LocationClient {
        override fun locationUpdates(intervalMillis: Long, stopInput: Job) = callbackFlow {
            check(intervalMillis == GPS_INTERVAL_MS)
            val handle = stopInput.invokeOnCompletion { close() }
            sourceStarted.complete(this)
            awaitClose { handle.dispose() }
        }.onEach { event ->
            if (event is LocationEvent.Fix) synchronized(queueLock) {
                byTimestamp.getValue(event.location.time).dequeuedAtNs = now()
                pending--
            }
        }
    }
    @BindValue @JvmField val elevationRepository: ElevationRepository = object : ElevationRepository {
        override suspend fun elevationsFor(points: List<GeoPoint>) = Result.success(points.map { 0.0 })
    }

    @Inject lateinit var session: TrackingSession
    @Inject lateinit var routeRepository: RouteRepository
    @Inject lateinit var stateStore: TrackingStateStore
    @Inject lateinit var finalizeActivity: FinalizeActivityUseCase
    @Inject lateinit var beaconController: BeaconController
    private val viewModels = ViewModelStore()

    @Before fun setUp() {
        hilt.inject()
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.ACCESS_COARSE_LOCATION)
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.ACCESS_FINE_LOCATION)
        keyEvent("WAKEUP")
    }

    @After fun cleanUp() {
        keyEvent("WAKEUP")
        context.stopService(Intent(context, LocationTrackingService::class.java))
        instrumentation.runOnMainSync { viewModels.clear() }
        database.close()
        context.deleteDatabase(databaseName)
    }

    @Test fun screenOnWithLiveTrace() = measure(observeTrace = true)

    @Test fun screenOffWithoutLiveTrace() = measure(observeTrace = false)

    @Test fun mapWith600Points() = measure(observeTrace = true, routeSize = 600)

    @Test fun mapWith1200Points() = measure(observeTrace = true, routeSize = 1200)

    @Test fun mapWith2400Points() = measure(observeTrace = true, routeSize = 2400)

    @Test fun compareRouteReadWithoutMap(): Unit = runBlocking {
        withTimeout(120_000) {
            LocationTrackingService.start(context)
            sourceStarted.await()
            val id = requireNotNull(session.state.value.activityId)
            for (size in listOf(600, 1_200, 2_400)) {
                val prefix = if (size == 600) 0 else size / 2
                dao.insertRoutePoints((prefix until size).map { index ->
                    RoutePointEntity(
                        activityId = id,
                        latitude = latitude(index),
                        longitude = 106.0,
                        altitude = 0.0,
                        speedMps = null,
                        accuracyMeters = 5f,
                        timestamp = index * GPS_INTERVAL_MS,
                    )
                })
                val expected = List(size) { GeoPoint(latitude(it), 106.0) }
                val legacy = mutableListOf<Long>()
                val projected = mutableListOf<Long>()
                repeat(36) { iteration ->
                    for (isLegacy in listOf(iteration % 2 == 0, iteration % 2 != 0)) {
                        val start = now()
                        val trace = if (isLegacy) {
                            delegate.observeRoutePoints(id).first().map { GeoPoint(it.latitude, it.longitude) }
                        } else {
                            delegate.observeRouteTrace(id).first()
                        }
                        val elapsed = now() - start
                        assertEquals(expected, trace)
                        if (iteration >= 6) (if (isLegacy) legacy else projected).add(elapsed)
                    }
                }
                fun medianMs(samples: List<Long>) = samples.sorted()[14] / 1_000_000.0
                Log.i("GpsRouteRead", "route_points=$size n=30 legacy_p50_ms=${medianMs(legacy)} " +
                    "projected_p50_ms=${medianMs(projected)}")
            }
            LocationTrackingService.discard(context)
            session.state.first { it.status == TrackingStatus.IDLE }
        }
    }

    private fun measure(observeTrace: Boolean, routeSize: Int = pointCount): Unit = runBlocking {
        val prefixSize = routeSize - pointCount
        require(prefixSize >= 0)
        val drawReady = CompletableDeferred<Unit>()
        val scenario = if (prefixSize > 0) ActivityScenario.launch(ComponentActivity::class.java) else null
        try {
            measureSession(observeTrace, prefixSize, drawReady, scenario)
        } finally {
            scenario?.close()
        }
    }

    private suspend fun measureSession(
        observeTrace: Boolean,
        prefixSize: Int,
        drawReady: CompletableDeferred<Unit>,
        scenario: ActivityScenario<ComponentActivity>?,
    ) {
        withTimeout(120_000 + pointCount * playbackIntervalMs) {
            val viewModel = withContext(Dispatchers.Main) {
                if (observeTrace) newTrackingViewModel() else null
            }
            val observer = viewModel?.let { model ->
                launch(Dispatchers.Main) {
                    var lastObserved = 0
                    model.liveTrace.collect { trace ->
                        val observedAt = now()
                        val seen = (trace.size - prefixSize).coerceIn(0, pointCount)
                        for (index in lastObserved until seen) measurements[index].observedAtNs = observedAt
                        lastObserved = maxOf(lastObserved, seen)
                    }
                }
            }
            try {
                LocationTrackingService.start(context)
                val producer = sourceStarted.await()
                val id = requireNotNull(session.state.value.activityId)
                if (!observeTrace) keyEvent("SLEEP")
                val power = context.getSystemService(PowerManager::class.java)
                withTimeout(10_000) {
                    while (power.isInteractive != observeTrace) delay(50)
                }

                val base = System.currentTimeMillis()
                if (scenario != null) {
                    dao.insertRoutePoints(List(prefixSize) { index ->
                        RoutePointEntity(
                            activityId = id,
                            latitude = latitude(index),
                            longitude = 106.0,
                            altitude = 0.0,
                            speedMps = null,
                            accuracyMeters = 5f,
                            timestamp = base - (prefixSize - index) * GPS_INTERVAL_MS,
                        )
                    })
                    val model = requireNotNull(viewModel)
                    model.liveTrace.first { it.size == prefixSize }
                    scenario.onActivity { attachMap(it, model, prefixSize, drawReady) }
                    drawReady.await()
                }
                val resources = mutableListOf<ResourceSample>()
                val start = SystemClock.elapsedRealtime()
                val startCpu = Process.getElapsedCpuTime()
                if (scenario != null) withContext(Dispatchers.Main) { reportFrames = true }
                resources += sampleResources(start, startCpu)
                for ((index, sample) in measurements.withIndex()) {
                    val age = SystemClock.elapsedRealtime() - start
                    delay((index * playbackIntervalMs - age).coerceAtLeast(0))
                    val fix = Location("benchmark").apply {
                        latitude = latitude(prefixSize + index)
                        longitude = 106.0
                        accuracy = 5f
                        time = base + index * GPS_INTERVAL_MS
                        elapsedRealtimeNanos = now()
                    }
                    byTimestamp[fix.time] = sample
                    synchronized(queueLock) {
                        sample.receivedAtNs = now()
                        if (producer.trySend(LocationEvent.Fix(fix)).isSuccess) {
                            pending++
                            peakPending = maxOf(peakPending, pending)
                        } else {
                            rejected++
                        }
                    }
                    if (index > 0 && index % RESOURCE_SAMPLE_POINTS == 0) {
                        resources += sampleResources(start, startCpu)
                    }
                }

                // Measure Stop after the normal workload settles. The integration test covers queued writes.
                assertEquals("Rejected input in a paced run", 0, rejected)
                session.state.first { it.pointCount == pointCount }
                synchronized(queueLock) { assertEquals(0, pending) }
                if (viewModel != null) viewModel.liveTrace.first { it.size == prefixSize + pointCount }
                if (scenario != null) {
                    while (measurements.last().drawAtNs == 0L) delay(10)
                }
                assertEquals(observeTrace, power.isInteractive)
                resources += sampleResources(start, startCpu)
                if (scenario != null) withContext(Dispatchers.Main) { reportFrames = false }
                val stopAt = now()
                LocationTrackingService.stop(context)
                session.justFinishedActivityId.first { it == id }
                val stopNs = now() - stopAt
                session.state.first { it.status == TrackingStatus.IDLE }
                val stored = dao.getRoutePoints(id)
                assertEquals(List(prefixSize + pointCount) { base + (it - prefixSize) * GPS_INTERVAL_MS }, stored.map { it.timestamp })
                assertEquals(pointCount, inserts.get())
                assertEquals(pointCount, lastPointReads.get())
                val mode = if (observeTrace) "screen_on" else "screen_off"
                report(mode, stopNs, observeTrace, prefixSize, resources)
            } finally {
                observer?.cancelAndJoin()
            }
        }
    }

    private fun attachMap(
        activity: ComponentActivity,
        model: TrackingViewModel,
        prefixSize: Int,
        drawReady: CompletableDeferred<Unit>,
    ) {
        var map: MapView? = null
        var lastDrawn = prefixSize
        val root = activity.window.decorView
        val frameListener = Window.OnFrameMetricsAvailableListener { _, metrics, dropped ->
            if (reportFrames) {
                val duration = metrics.getMetric(FrameMetrics.TOTAL_DURATION)
                if (duration > 0) frameDurations += duration
                if (Build.VERSION.SDK_INT >= 31) {
                    val deadline = metrics.getMetric(FrameMetrics.DEADLINE)
                    if (deadline > 0 && duration >= deadline) missedDeadlines++
                }
                droppedFrameReports += dropped
            }
        }
        activity.window.addOnFrameMetricsAvailableListener(frameListener, Handler(Looper.getMainLooper()))
        activity.lifecycle.addObserver(object : androidx.lifecycle.DefaultLifecycleObserver {
            override fun onDestroy(owner: androidx.lifecycle.LifecycleOwner) {
                activity.window.removeOnFrameMetricsAvailableListener(frameListener)
            }
        })
        root.viewTreeObserver.addOnDrawListener {
            val view = map ?: findMap(root)?.also {
                it.setUseDataConnection(false)
                map = it
            } ?: return@addOnDrawListener
            val polyline = view.overlays.filterIsInstance<Polyline>().singleOrNull()
                ?: return@addOnDrawListener
            val pointCount = polyline.actualPoints.size
            if (pointCount == prefixSize) drawReady.complete(Unit)
            if (pointCount > lastDrawn) {
                val drawnAt = now()
                for (index in lastDrawn until pointCount) {
                    measurements[index - prefixSize].drawAtNs = drawnAt
                }
                lastDrawn = pointCount
            }
        }
        activity.setContent {
            val trace by model.liveTrace.collectAsState()
            val state by model.tracking.collectAsState()
            val position = state.lastLatitude?.let { lat ->
                state.lastLongitude?.let { lon -> GeoPoint(lat, lon) }
            } ?: trace.lastOrNull()
            TrackingMap(emptyList(), trace, position, true, false, Modifier.fillMaxSize())
        }
    }

    private fun findMap(view: View): MapView? {
        if (view is MapView) return view
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                findMap(view.getChildAt(index))?.let { return it }
            }
        }
        return null
    }

    private fun newTrackingViewModel(): TrackingViewModel {
        val factory = object : ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                modelClass.cast(TrackingViewModel(
                    session, repository, routeRepository, stateStore, finalizeActivity, beaconController,
                ))!!
        }
        return ViewModelProvider(viewModels, factory)[TrackingViewModel::class.java]
    }

    private fun report(
        mode: String,
        stopNs: Long,
        observeTrace: Boolean,
        prefixSize: Int,
        resources: List<ResourceSample>,
    ) {
        val samples = measurements.drop(WARMUP_POINTS)
        fun metric(name: String, values: List<Long>): String {
            assertTrue(values.all { it > 0 })
            val sorted = values.sorted()
            fun percentile(p: Double) = sorted[ceil(p * sorted.size).toInt() - 1] / 1_000_000.0
            return "${name}_p50_ms=${percentile(0.50)} ${name}_p95_ms=${percentile(0.95)}"
        }
        val metrics = mutableListOf(
            metric("insert", samples.map { it.insertNs }),
            metric("append", samples.map { it.appendNs }),
            metric("queue_wait", samples.map { it.dequeuedAtNs - it.receivedAtNs }),
            metric("receive_to_append", samples.map { it.appendStartedAtNs - it.receivedAtNs }),
            metric("receive_to_store", samples.map { it.storedAtNs - it.receivedAtNs }),
        )
        if (observeTrace) metrics += metric("receive_to_trace", samples.map { it.observedAtNs - it.receivedAtNs })
        if (prefixSize > 0) {
            metrics += metric("receive_to_draw_traversal", samples.map { it.drawAtNs - it.receivedAtNs })
        }
        if (frameDurations.isNotEmpty()) metrics += metric("window_frame", frameDurations)
        val last = resources.last()
        Log.i("GpsBenchmark", "run=$runId variant=$variant interval_ms=$playbackIntervalMs " +
            "accepted=$pointCount rejected=$rejected filtered=0 saved=$pointCount peak_pending=$peakPending " +
            "elapsed_ms=${last.elapsedMs} cpu_ms=${last.cpuMs} " +
            "pss_start_kib=${resources.first().pssKiB} pss_end_kib=${last.pssKiB} pss_peak_sampled_kib=${resources.maxOf { it.pssKiB }} " +
            "frames=${frameDurations.size} missed_deadlines=$missedDeadlines dropped_frame_reports=$droppedFrameReports " +
            "mode=$mode route_points=${prefixSize + pointCount} points=$pointCount measured=${samples.size} " +
            "inserts=${inserts.get()} last_point_reads=${lastPointReads.get()} " +
            "trace_emissions=${traceEmissions.get()} trace_rows=${traceRows.get()} " +
            "stop_ms=${stopNs / 1_000_000.0} ${metrics.joinToString(" ")}")
        Log.i("GpsBenchmarkSamples", "run,variant,interval_ms,mode,route_points,index,warmup,queue_wait_ns,receive_to_append_ns,append_ns,insert_ns,receive_to_store_ns,receive_to_trace_ns,receive_to_draw_traversal_ns")
        for ((index, sample) in measurements.withIndex()) {
            fun elapsed(end: Long) = if (end == 0L) "" else (end - sample.receivedAtNs).toString()
            Log.i("GpsBenchmarkSamples", listOf(
                runId, variant, playbackIntervalMs, mode, prefixSize + pointCount, index, index < WARMUP_POINTS,
                elapsed(sample.dequeuedAtNs), elapsed(sample.appendStartedAtNs), sample.appendNs, sample.insertNs,
                elapsed(sample.storedAtNs), elapsed(sample.observedAtNs), elapsed(sample.drawAtNs),
            ).joinToString(","))
        }
    }

    private fun sampleResources(startMs: Long, startCpuMs: Long) =
        ResourceSample(
            SystemClock.elapsedRealtime() - startMs,
            Process.getElapsedCpuTime() - startCpuMs,
            Debug.getPss(),
        ).also { sample ->
            Log.i("GpsBenchmarkResources", "$runId,${sample.elapsedMs},${sample.cpuMs},${sample.pssKiB}")
        }

    private data class ResourceSample(val elapsedMs: Long, val cpuMs: Long, val pssKiB: Long)

    private fun keyEvent(key: String) {
        ParcelFileDescriptor.AutoCloseInputStream(
            instrumentation.uiAutomation.executeShellCommand("input keyevent KEYCODE_$key"),
        ).use { it.readBytes() }
    }

    private class Measurement {
        @Volatile var receivedAtNs = 0L
        @Volatile var dequeuedAtNs = 0L
        @Volatile var storedAtNs = 0L
        @Volatile var insertNs = 0L
        @Volatile var appendStartedAtNs = 0L
        @Volatile var appendNs = 0L
        @Volatile var observedAtNs = 0L
        @Volatile var drawAtNs = 0L
    }

    private companion object {
        const val GPS_INTERVAL_MS = 3_000L
        const val WARMUP_POINTS = 4
        const val RESOURCE_SAMPLE_POINTS = 60
        fun latitude(index: Int) = 10.0 + index * 0.00008
        fun now() = SystemClock.elapsedRealtimeNanos()
    }
}
