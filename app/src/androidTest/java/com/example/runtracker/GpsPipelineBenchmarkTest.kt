package com.example.runtracker

import android.Manifest
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.runtracker.domain.tracking.GeoMath
import com.example.runtracker.domain.usecase.FinalizeActivityUseCase
import com.example.runtracker.tracking.BeaconController
import com.example.runtracker.tracking.LocationClient
import com.example.runtracker.tracking.LocationEvent
import com.example.runtracker.tracking.LocationTrackingService
import com.example.runtracker.tracking.TrackingSession
import com.example.runtracker.tracking.TrackingStateStore
import com.example.runtracker.tracking.TrackingStatus
import com.example.runtracker.ui.common.fitToPoints
import com.example.runtracker.ui.theme.RunTrackerTheme
import com.example.runtracker.ui.tracking.TrackingScreen
import com.example.runtracker.ui.tracking.TrackingViewModel
import com.example.runtracker.ui.tracking.TrackingMap
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Polyline
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.UninstallModules
import java.util.Locale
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
        require(it in 10L..GPS_INTERVAL_MS)
    }
    private val variant = (arguments.getString("gpsVariant") ?: "projected").also {
        require(it == "legacy" || it == "projected")
    }
    private val mapMode = (arguments.getString("gpsMap") ?: "inc").also {
        require(it == "inc" || it == "full")
    }
    private val traceSource = (arguments.getString("gpsTrace") ?: "synthetic").also {
        require(it == "synthetic" || it == "recorded")
    }
    private val activityIdArg = arguments.getString("gpsActivityId")?.takeIf { it.isNotBlank() }
    private val mapTiles = (arguments.getString("gpsMapTiles") ?: "offline").also {
        require(it == "offline" || it == "online")
    }
    private val demoUi = (arguments.getString("gpsDemoUi") ?: "false").toBooleanStrict()
    private val demoHoldMs = (arguments.getString("gpsDemoHoldMs")?.toLong() ?: 0L).also {
        require(it in 0L..30_000L)
    }
    private val demoHud = mutableStateOf(DemoHudState())
    private val demoElapsedSeconds = mutableStateOf<Long?>(null)
    @Volatile private var attachedMap: MapView? = null
    private val runId = (arguments.getString("gpsRun") ?: "manual").also {
        require(it.matches(Regex("[a-zA-Z0-9_-]{1,40}")))
    }
    private lateinit var measurements: List<Measurement>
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
        attachedMap = null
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

    @Test fun fullRunDemo() = measure(observeTrace = true, routeSize = pointCount, startFromZero = true)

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

    private fun measure(observeTrace: Boolean, routeSize: Int = pointCount, startFromZero: Boolean = false): Unit = runBlocking {
        val traceSamples = loadTraceSamples(routeSize, startFromZero)
        val effectivePrefixSize = if (startFromZero) 0 else traceSamples.size - pointCount
        val liveCount = traceSamples.size - effectivePrefixSize
        require(effectivePrefixSize >= 0 && liveCount > WARMUP_POINTS)
        measurements = List(liveCount) { Measurement() }
        val drawReady = CompletableDeferred<Unit>()
        val scenario = if (effectivePrefixSize > 0 || startFromZero) ActivityScenario.launch(ComponentActivity::class.java) else null
        try {
            measureSession(observeTrace, traceSamples, effectivePrefixSize, drawReady, scenario)
        } finally {
            scenario?.close()
        }
    }

    private suspend fun measureSession(
        observeTrace: Boolean,
        traceSamples: List<TraceSample>,
        prefixSize: Int,
        drawReady: CompletableDeferred<Unit>,
        scenario: ActivityScenario<ComponentActivity>?,
    ) {
        val liveCount = measurements.size
        withTimeout(120_000 + liveCount * playbackIntervalMs + demoHoldMs) {
            val viewModel = withContext(Dispatchers.Main) {
                if (observeTrace) newTrackingViewModel() else null
            }
            val observer = viewModel?.let { model ->
                launch(Dispatchers.Main) {
                    var lastObserved = 0
                    model.liveTrace.collect { trace ->
                        val observedAt = now()
                        val seen = (trace.size - prefixSize).coerceIn(0, liveCount)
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

                if (scenario != null) {
                    val model = requireNotNull(viewModel)
                    if (prefixSize > 0) {
                        dao.insertRoutePoints(traceSamples.take(prefixSize).map { sample ->
                            RoutePointEntity(
                                activityId = id,
                                latitude = sample.latitude,
                                longitude = sample.longitude,
                                altitude = sample.altitude,
                                speedMps = null,
                                accuracyMeters = sample.accuracyMeters,
                                timestamp = sample.timestamp,
                            )
                        })
                        model.liveTrace.first { it.size == prefixSize }
                    }
                    scenario.onActivity { attachMap(it, model, prefixSize, traceSamples, drawReady) }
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
                    val pt = traceSamples[prefixSize + index]
                    val fix = Location("benchmark").apply {
                        latitude = pt.latitude
                        longitude = pt.longitude
                        altitude = pt.altitude
                        accuracy = pt.accuracyMeters
                        time = pt.timestamp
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
                session.state.first { it.pointCount == liveCount }
                synchronized(queueLock) { assertEquals(0, pending) }
                if (viewModel != null) viewModel.liveTrace.first { it.size == prefixSize + liveCount }
                if (scenario != null) {
                    while (measurements.last().drawAtNs == 0L) delay(10)
                }
                assertEquals(observeTrace, power.isInteractive)
                resources += sampleResources(start, startCpu)
                if (scenario != null) withContext(Dispatchers.Main) { reportFrames = false }
                if (demoUi && demoHoldMs > 0L) {
                    withContext(Dispatchers.Main) {
                        demoHud.value = demoHud.value.copy(completed = true)
                        attachedMap?.let { mapView ->
                            mapView.controller.stopAnimation(false)
                            mapView.fitToPoints(
                                traceSamples.map { GeoPoint(it.latitude, it.longitude) },
                                paddingPx = 96,
                            )
                        }
                    }
                    delay(demoHoldMs)
                }
                val stopAt = now()
                LocationTrackingService.stop(context)
                session.justFinishedActivityId.first { it == id }
                val stopNs = now() - stopAt
                session.state.first { it.status == TrackingStatus.IDLE }
                val stored = dao.getRoutePoints(id)
                assertEquals(traceSamples.map { it.timestamp }, stored.map { it.timestamp })
                assertTrue("Expected 1..$liveCount batched inserts, got ${inserts.get()}", inserts.get() in 1..liveCount)
                assertEquals(inserts.get(), lastPointReads.get())
                val mode = if (observeTrace) "screen_on" else "screen_off"
                report(mode, stopNs, observeTrace, prefixSize, scenario != null, resources)
            } finally {
                observer?.cancelAndJoin()
            }
        }
    }

    private fun attachMap(
        activity: ComponentActivity,
        model: TrackingViewModel,
        prefixSize: Int,
        traceSamples: List<TraceSample>,
        drawReady: CompletableDeferred<Unit>,
    ) {
        var map: MapView? = null
        var lastDrawn = prefixSize
        var lastHudUpdateNs = 0L
        val liveCount = measurements.size
        val targetTotalPoints = prefixSize + liveCount
        val overviewPoints = if (demoUi) {
            traceSamples.map { GeoPoint(it.latitude, it.longitude) }
        } else {
            emptyList()
        }
        if (demoUi) {
            demoHud.value = DemoHudState(drawnPoints = prefixSize, totalPoints = targetTotalPoints)
            demoElapsedSeconds.value = traceSamples.getOrNull(prefixSize)?.recordedElapsedSeconds ?: 0L
        }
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
                it.setUseDataConnection(mapTiles == "online")
                map = it
                attachedMap = it
                if (prefixSize == 0) drawReady.complete(Unit)
            } ?: return@addOnDrawListener
            val polyline = view.overlays.filterIsInstance<Polyline>().singleOrNull()
                ?: return@addOnDrawListener
            val drawnPointCount = polyline.actualPoints.size
            if (drawnPointCount == prefixSize) drawReady.complete(Unit)
            if (drawnPointCount > lastDrawn) {
                val drawnAt = now()
                for (index in lastDrawn until drawnPointCount) {
                    measurements[index - prefixSize].drawAtNs = drawnAt
                }
                lastDrawn = drawnPointCount
                if (demoUi && (drawnPointCount == targetTotalPoints || (drawnAt - lastHudUpdateNs) >= 150_000_000L)) {
                    lastHudUpdateNs = drawnAt
                    val latest = measurements[(drawnPointCount - 1) - prefixSize]
                    val storeMs = latest.storedAtNs.takeIf { it > 0 }?.let { (it - latest.receivedAtNs) / 1_000_000.0 }
                    val drawMs = (drawnAt - latest.receivedAtNs) / 1_000_000.0
                    val drawnSamples = measurements.filter { it.drawAtNs > 0 }.let { list ->
                        if (list.size > WARMUP_POINTS) list.drop(WARMUP_POINTS) else list
                    }.map { (it.drawAtNs - it.receivedAtNs) / 1_000_000.0 }.sorted()
                    val medianDraw = drawnSamples.takeIf { it.isNotEmpty() }?.let { it[it.size / 2] }
                    val frameP50 = frameDurations.takeIf { it.isNotEmpty() }?.sorted()?.let {
                        it[it.size / 2] / 1_000_000.0
                    }
                    demoHud.value = DemoHudState(
                        drawnPoints = drawnPointCount,
                        totalPoints = targetTotalPoints,
                        lastStoreMs = storeMs,
                        lastDrawMs = drawMs,
                        medianDrawMs = medianDraw,
                        frameP50Ms = frameP50,
                        missedFrames = missedDeadlines,
                        totalFrames = frameDurations.size,
                        dbWrites = inserts.get(),
                    )
                    demoElapsedSeconds.value =
                        traceSamples[(drawnPointCount - 1).coerceIn(0, traceSamples.lastIndex)].recordedElapsedSeconds
                }
            }
        }
        activity.setContent {
            if (demoUi) {
                RunTrackerTheme {
                    Box(Modifier.fillMaxSize()) {
                        TrackingScreen(
                            modifier = Modifier.fillMaxSize(),
                            viewModel = model,
                            initialShowLiveMap = true,
                            incrementalTrace = mapMode == "inc",
                            overviewBounds = overviewPoints,
                            elapsedSecondsOverride = demoElapsedSeconds.value,
                        )
                        DemoTelemetryHud(
                            isIncremental = mapMode == "inc",
                            hud = demoHud.value,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            } else {
                val trace by model.liveTrace.collectAsState()
                val state by model.tracking.collectAsState()
                val position = state.lastLatitude?.let { lat ->
                    state.lastLongitude?.let { lon -> GeoPoint(lat, lon) }
                } ?: trace.lastOrNull()
                TrackingMap(
                    emptyList(),
                    trace,
                    position,
                    true,
                    false,
                    Modifier.fillMaxSize(),
                    incrementalTrace = mapMode == "inc",
                )
            }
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
        hasMap: Boolean,
        resources: List<ResourceSample>,
    ) {
        val liveCount = measurements.size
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
        if (hasMap) {
            metrics += metric("receive_to_draw_traversal", samples.map { it.drawAtNs - it.receivedAtNs })
        }
        if (frameDurations.isNotEmpty()) metrics += metric("window_frame", frameDurations)
        val last = resources.last()
        val label = "$variant-$mapMode"
        Log.i("GpsBenchmark", "run=$runId variant=$label map=$mapMode trace=$traceSource tiles=$mapTiles interval_ms=$playbackIntervalMs " +
            "accepted=$liveCount rejected=$rejected filtered=0 saved=$liveCount peak_pending=$peakPending " +
            "elapsed_ms=${last.elapsedMs} cpu_ms=${last.cpuMs} " +
            "pss_start_kib=${resources.first().pssKiB} pss_end_kib=${last.pssKiB} pss_peak_sampled_kib=${resources.maxOf { it.pssKiB }} " +
            "frames=${frameDurations.size} missed_deadlines=$missedDeadlines dropped_frame_reports=$droppedFrameReports " +
            "mode=$mode route_points=${prefixSize + liveCount} points=$liveCount measured=${samples.size} " +
            "inserts=${inserts.get()} last_point_reads=${lastPointReads.get()} " +
            "trace_emissions=${traceEmissions.get()} trace_rows=${traceRows.get()} " +
            "stop_ms=${stopNs / 1_000_000.0} ${metrics.joinToString(" ")}")
        if (!demoUi && liveCount <= 200) {
            Log.i("GpsBenchmarkSamples", "run,variant,interval_ms,mode,route_points,index,warmup,queue_wait_ns,receive_to_append_ns,append_ns,insert_ns,receive_to_store_ns,receive_to_trace_ns,receive_to_draw_traversal_ns")
            for ((index, sample) in measurements.withIndex()) {
                fun elapsed(end: Long) = if (end == 0L) "" else (end - sample.receivedAtNs).toString()
                Log.i("GpsBenchmarkSamples", listOf(
                    runId, label, playbackIntervalMs, mode, prefixSize + liveCount, index, index < WARMUP_POINTS,
                    elapsed(sample.dequeuedAtNs), elapsed(sample.appendStartedAtNs), sample.appendNs, sample.insertNs,
                    elapsed(sample.storedAtNs), elapsed(sample.observedAtNs), elapsed(sample.drawAtNs),
                ).joinToString(","))
            }
        }
    }

    private fun loadTraceSamples(requestedSize: Int, startFromZero: Boolean = false): List<TraceSample> {
        val base = System.currentTimeMillis()
        if (traceSource == "synthetic") {
            val prefixSize = if (startFromZero) 0 else requestedSize - pointCount
            return List(requestedSize) { index ->
                TraceSample(
                    latitude = latitude(index),
                    longitude = 106.0,
                    altitude = 0.0,
                    accuracyMeters = 5f,
                    timestamp = base + (index - prefixSize) * GPS_INTERVAL_MS,
                    recordedElapsedSeconds = (index * GPS_INTERVAL_MS) / 1_000L,
                )
            }
        }

        val appDbFile = context.getDatabasePath("runtracker.db")
        require(appDbFile.exists()) { "Recorded database not found at ${appDbFile.path}" }

        data class RawSample(
            val latitude: Double,
            val longitude: Double,
            val altitude: Double,
            val accuracyMeters: Float?,
            val timestamp: Long,
        )

        val raw = SQLiteDatabase.openDatabase(appDbFile.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            val targetId = activityIdArg ?: db.rawQuery(
                "SELECT activityId FROM route_points GROUP BY activityId ORDER BY COUNT(*) DESC LIMIT 1",
                null,
            ).use { cursor ->
                require(cursor.moveToFirst()) { "No recorded route points found in runtracker.db" }
                cursor.getString(0)
            }
            db.rawQuery(
                "SELECT latitude, longitude, altitude, accuracyMeters, timestamp FROM route_points WHERE activityId = ? ORDER BY timestamp ASC LIMIT ?",
                arrayOf(targetId, requestedSize.toString()),
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        add(
                            RawSample(
                                latitude = cursor.getDouble(0),
                                longitude = cursor.getDouble(1),
                                altitude = cursor.getDouble(2),
                                accuracyMeters = if (cursor.isNull(3)) null else cursor.getFloat(3),
                                timestamp = cursor.getLong(4),
                            ),
                        )
                    }
                }
            }
        }
        val minRequired = if (startFromZero) WARMUP_POINTS + 1 else pointCount
        require(raw.size >= minRequired) {
            "Recorded activity has only ${raw.size} points; need at least $minRequired"
        }

        val offsets = LongArray(raw.size)
        for (i in 1 until raw.size) {
            val rawDt = (raw[i].timestamp - raw[i - 1].timestamp).coerceAtLeast(GPS_INTERVAL_MS)
            val displacement = GeoMath.distanceMeters(
                raw[i - 1].latitude,
                raw[i - 1].longitude,
                raw[i].latitude,
                raw[i].longitude,
            )
            val minDt = ceil((displacement / 6.0) * 1000.0).toLong().coerceAtLeast(GPS_INTERVAL_MS)
            offsets[i] = offsets[i - 1] + maxOf(rawDt, minDt)
        }
        val prefixSize = if (startFromZero) 0 else raw.size - pointCount
        val anchorOffset = offsets[prefixSize]
        val firstRawTimestamp = raw.first().timestamp
        return raw.mapIndexed { index, sample ->
            TraceSample(
                latitude = sample.latitude,
                longitude = sample.longitude,
                altitude = sample.altitude,
                accuracyMeters = (sample.accuracyMeters ?: 5f).coerceIn(1f, 20f),
                timestamp = base + (offsets[index] - anchorOffset),
                recordedElapsedSeconds = ((sample.timestamp - firstRawTimestamp) / 1_000L).coerceAtLeast(0L),
            )
        }
    }

    private data class TraceSample(
        val latitude: Double,
        val longitude: Double,
        val altitude: Double,
        val accuracyMeters: Float,
        val timestamp: Long,
        val recordedElapsedSeconds: Long,
    )

    private data class DemoHudState(
        val drawnPoints: Int = 0,
        val totalPoints: Int = 0,
        val lastStoreMs: Double? = null,
        val lastDrawMs: Double? = null,
        val medianDrawMs: Double? = null,
        val frameP50Ms: Double? = null,
        val missedFrames: Int = 0,
        val totalFrames: Int = 0,
        val dbWrites: Int = 0,
        val completed: Boolean = false,
    )

    @Composable
    private fun DemoTelemetryHud(
        isIncremental: Boolean,
        hud: DemoHudState,
        modifier: Modifier = Modifier,
    ) {
        fun fmt(value: Double?): String = value?.let { String.format(Locale.US, "%.1f ms", it) } ?: "--"
        val badgeColor = if (isIncremental) Color(0xFF2E7D32) else Color(0xFFC62828)
        val baseLabel = if (isIncremental) {
            "SAU TỐI ƯU • INCREMENTAL POLYLINE"
        } else {
            "TRƯỚC TỐI ƯU • FULL REBUILD"
        }
        val badgeLabel = if (hud.completed) "✓ HOÀN TẤT • $baseLabel" else baseLabel
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xE614181F),
            shadowElevation = 6.dp,
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor,
                ) {
                    Text(
                        text = badgeLabel,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = "Tuyến: ${hud.drawnPoints}/${hud.totalPoints} điểm  •  Ghi DB: ${hud.dbWrites} lượt  •  Lưu: ${fmt(hud.lastStoreMs)}",
                    color = Color.White,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Text(
                    text = "GPS→Vẽ: ${fmt(hud.lastDrawMs)} (p50: ${fmt(hud.medianDrawMs)})  •  Frame: ${fmt(hud.frameP50Ms)} (lỡ ${hud.missedFrames})",
                    color = Color(0xFFB8D4FF),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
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
