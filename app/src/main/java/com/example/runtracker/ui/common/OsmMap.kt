package com.example.runtracker.ui.common

import com.example.runtracker.ui.icons.AthleticIcons
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.DashPathEffect
import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.runtracker.core.hasLocationPermission
import com.example.runtracker.domain.model.GeoPoint
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.ITileSource
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import kotlin.coroutines.resume
import org.osmdroid.util.GeoPoint as OsmPoint

/**
 * Một đường vẽ trên bản đồ. `widthDp` là bề rộng nét theo dp (nhân với mật độ khi vẽ).
 * [showDirection] = true: rải mũi tên chỉ chiều đi dọc đường.
 * [dashed] = true: vẽ nét đứt thay vì nét liền — dùng cho đoạn ước tính theo nét vẽ tay vì
 * chưa có dữ liệu đường thật (xem `PlannedRoute.gapPolylines`), để không bị hiểu nhầm là bám
 * sai hay app bị lỗi.
 */
data class MapLine(
    val points: List<GeoPoint>,
    val color: Color,
    val widthDp: Float = 4f,
    val showDirection: Boolean = false,
    val dashed: Boolean = false,
)

/**
 * Màu đường dẫn phụ/mờ trên bản đồ (nét vẽ tay đối chiếu, route chưa chọn...) — CỐ Ý không
 * lấy `colorScheme.outline`: token đó dành cho viền UI, ở theme tối gần như đen nên đè lên
 * ảnh bản đồ (thường sáng) trông như một nét đen chứ không phải đường mờ để đối chiếu.
 */
val MapGuideLineColor = Color(0xFF9AA0A6).copy(alpha = 0.55f)

/** Một điểm mốc trên bản đồ. [MarkerStyle.BADGE] dùng [color] + [label] làm chấm tròn có chữ. */
data class MapMarker(
    val point: GeoPoint,
    val title: String? = null,
    val style: MarkerStyle = MarkerStyle.PIN,
    val color: Color = Color.Unspecified,
    val label: String? = null,
    /** Khác null: marker bắt tap riêng (chọn để sửa/xoá) — nuốt tap, KHÔNG rơi xuống [onTap] của map. */
    val onClick: (() -> Unit)? = null,
)

private fun GeoPoint.toOsm() = OsmPoint(latitude, longitude)

/** Kiểu hiển thị bản đồ: đường phố (OSM) hoặc ảnh vệ tinh (Esri). */
enum class MapStyle { STREET, SATELLITE }

/**
 * Nguồn tile đường phố mặc định. KHÔNG dùng `tile.openstreetmap.org` — nhiều ISP ở VN
 * (FPT...) đầu độc DNS domain `openstreetmap.org` về 127.0.0.1 nên tile không tải được
 * (bản đồ chỉ hiện lưới ô). `tile.openstreetmap.de` là mirror MAPNIK, không bị chặn.
 */
val DefaultTileSource: ITileSource = XYTileSource(
    "OpenStreetMap.de",
    0, 19, 256, ".png",
    arrayOf("https://tile.openstreetmap.de/"),
    "© OpenStreetMap contributors",
)

/**
 * Ảnh vệ tinh Esri World Imagery — miễn phí, không cần key, không bị chặn DNS ở VN.
 * URL theo thứ tự z/y/x (khác chuẩn z/x/y của [XYTileSource]) nên phải override.
 */
private val SatelliteTileSource: ITileSource = object : OnlineTileSourceBase(
    "Esri.WorldImagery",
    0, 19, 256, "",
    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"),
    "Nguồn: Esri, Maxar, Earthstar Geographics",
) {
    override fun getTileURLString(pMapTileIndex: Long): String =
        baseUrl +
            MapTileIndex.getZoom(pMapTileIndex) + "/" +
            MapTileIndex.getY(pMapTileIndex) + "/" +
            MapTileIndex.getX(pMapTileIndex)
}

fun tileSourceFor(style: MapStyle): ITileSource =
    if (style == MapStyle.SATELLITE) SatelliteTileSource else DefaultTileSource

/**
 * `MapView` osmdroid gắn với vòng đời Compose: onResume/onPause theo lifecycle,
 * onDetach khi rời khỏi composition.
 */
@Composable
fun rememberOsmMapView(): MapView {
    val context = LocalContext.current
    val mapView = remember {
        MapView(context).apply {
            setTileSource(DefaultTileSource)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            setUseDataConnection(true)
            isTilesScaledToDpi = true
        }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }
    return mapView
}

internal fun buildMapPolyline(line: MapLine, density: Float): Polyline =
    Polyline().apply {
        setPoints(line.points.map { it.toOsm() })
        applyMapLineStyle(line.color, line.widthDp, density, line.dashed, line.showDirection)
    }

internal fun Polyline.applyMapLineStyle(
    color: Color,
    widthDp: Float,
    density: Float,
    dashed: Boolean = false,
    showDirection: Boolean = false,
) {
    outlinePaint.color = color.toArgb()
    outlinePaint.strokeWidth = widthDp * density
    outlinePaint.strokeCap = Paint.Cap.ROUND
    outlinePaint.strokeJoin = Paint.Join.ROUND
    outlinePaint.isAntiAlias = true
    outlinePaint.pathEffect = if (dashed) {
        DashPathEffect(floatArrayOf(18f * density, 14f * density), 0f)
    } else {
        null
    }
    if (showDirection) {
        setMilestoneManagers(directionMilestones(color, density))
    }
}

internal fun MapView.buildMapMarker(m: MapMarker, density: Float): Marker =
    Marker(this).apply {
        position = m.point.toOsm()
        when (m.style) {
            MarkerStyle.BADGE -> {
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = badgeDrawable(context, m.color, m.label, density)
            }
            MarkerStyle.RUNNER -> {
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = runnerDrawable(context, m.color, density)
            }
            MarkerStyle.PIN -> setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        }
        title = m.title
        setInfoWindow(null)
        if (m.onClick != null) {
            setOnMarkerClickListener { _, _ -> m.onClick.invoke(); true }
        }
    }

/** Vẽ lại toàn bộ overlay (copyright + tap + đường + mốc + overlay phụ). Gọi trong `AndroidView.update`. */
fun MapView.renderPath(
    lines: List<MapLine>,
    markers: List<MapMarker>,
    onTap: ((GeoPoint) -> Unit)?,
    density: Float,
    extraOverlays: List<Overlay> = emptyList(),
) {
    overlays.clear()
    overlays.add(CopyrightOverlay(context))

    if (onTap != null) {
        overlays.add(
            MapEventsOverlay(object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: OsmPoint): Boolean {
                    onTap(GeoPoint(p.latitude, p.longitude))
                    return true
                }

                override fun longPressHelper(p: OsmPoint): Boolean = false
            }),
        )
    }

    lines.filter { it.points.size >= 2 }.forEach { line ->
        overlays.add(buildMapPolyline(line, density))
    }

    markers.forEach { m ->
        overlays.add(buildMapMarker(m, density))
    }

    overlays.addAll(extraOverlays)
    invalidate()
}

/** Đưa camera bao trọn danh sách điểm (fit bounds). 1 điểm -> zoom vào điểm đó. */
fun MapView.fitToPoints(points: List<GeoPoint>, paddingPx: Int) {
    when {
        points.size >= 2 -> {
            val box = BoundingBox.fromGeoPoints(points.map { it.toOsm() })
            val apply = Runnable { runCatching { zoomToBoundingBox(box, false, paddingPx) } }
            if (width > 0 && height > 0) post(apply)
            else addOnFirstLayoutListener { _, _, _, _, _ -> apply.run() }
        }
        points.size == 1 -> {
            controller.setZoom(16.0)
            controller.setCenter(points.first().toOsm())
        }
    }
}

private const val METERS_PER_DEGREE_LAT = 111_320.0

/**
 * Camera bám theo một "vệt" điểm đang lớn dần (dùng cho phát lại buổi tập): bao trọn toàn bộ
 * [points] kiểu fit-bounds animate mượt — nhưng ép khung tối thiểu [minSpanMeters] mỗi chiều
 * bằng cách nới rộng bounding box quanh tâm trước khi fit, KHÔNG dựa vào việc dò lại zoom sau
 * animate (không đáng tin cậy vì animate chạy bất đồng bộ). Nhờ vậy đoạn đầu (ít điểm, khu vực
 * nhỏ) không bị zoom sát tới mức chỉ thấy vài toà nhà — luôn còn bối cảnh xung quanh — và camera
 * tự "zoom ra" dần khi vệt dài hơn khung tối thiểu, tạo cảm giác vừa bám người vừa bao quát bản đồ.
 */
fun MapView.followTrail(
    points: List<GeoPoint>,
    paddingPx: Int,
    minSpanMeters: Double = 220.0,
    animated: Boolean = false,
) {
    if (points.isEmpty()) return
    val apply = Runnable {
        runCatching {
            val lats = points.map { it.latitude }
            val lngs = points.map { it.longitude }
            var minLat = lats.min()
            var maxLat = lats.max()
            var minLng = lngs.min()
            var maxLng = lngs.max()
            val centerLat = (minLat + maxLat) / 2.0
            val centerLng = (minLng + maxLng) / 2.0
            val latSpanMeters = (maxLat - minLat) * METERS_PER_DEGREE_LAT
            val cosLat = kotlin.math.cos(Math.toRadians(centerLat)).coerceAtLeast(0.2)
            val lngSpanMeters = (maxLng - minLng) * METERS_PER_DEGREE_LAT * cosLat
            if (latSpanMeters < minSpanMeters) {
                val half = (minSpanMeters / METERS_PER_DEGREE_LAT) / 2.0
                minLat = centerLat - half
                maxLat = centerLat + half
            }
            if (lngSpanMeters < minSpanMeters) {
                val half = (minSpanMeters / (METERS_PER_DEGREE_LAT * cosLat)) / 2.0
                minLng = centerLng - half
                maxLng = centerLng + half
            }

            // Nới nhẹ cạnh phía Nam (minLat) xuống 8% latSpan để cân bằng vị trí hiển thị người chạy,
            // giữ icon người chạy và tuyến đường ở tầm mắt vừa phải, không bị đẩy lên quá cao.
            val currentLatSpan = maxLat - minLat
            val southOffset = currentLatSpan * 0.08
            minLat -= southOffset

            val box = BoundingBox(maxLat, maxLng, minLat, minLng)
            zoomToBoundingBox(box, animated, paddingPx)
        }
    }
    if (width > 0 && height > 0) apply.run() else addOnFirstLayoutListener { _, _, _, _, _ -> apply.run() }
}

/** Vị trí GPS gần nhất qua FusedLocation (null nếu chưa có quyền / chưa có fix). */
@SuppressLint("MissingPermission")
suspend fun lastKnownLocation(context: Context): GeoPoint? {
    if (!context.hasLocationPermission()) return null
    val client = LocationServices.getFusedLocationProviderClient(context)
    return suspendCancellableCoroutine { cont ->
        client.lastLocation
            .addOnSuccessListener { loc -> cont.resume(loc?.let { GeoPoint(it.latitude, it.longitude) }) }
            .addOnFailureListener { cont.resume(null) }
    }
}

/** Không có fix mới trong ngần này => coi là mất tín hiệu (banner IDLE chuyển "đang chờ"). */
private const val LOCATION_FIX_TIMEOUT_MS = 8_000L

/**
 * Có đang nhận được fix GPS/vị trí thật hay không, cập nhật liên tục qua FusedLocation (không
 * phải one-shot như [lastKnownLocation]). Dùng cho banner trạng thái lúc IDLE — đáng tin cậy hơn
 * `MyLocationNewOverlay.myLocation` của osmdroid, vốn chỉ đăng ký các provider ĐANG bật tại thời
 * điểm bắt đầu nên không nhận lại tín hiệu nếu người dùng bật GPS SAU khi đã mở màn này.
 *
 * CHỦ Ý bỏ qua `LocationCallback.onLocationAvailability`: bit này khá nhạy và có thể nhảy
 * true/false liên tục ngay cả khi fix vẫn tới đều — dùng nó trực tiếp làm banner "nháy" liên tục
 * dù GPS đang kết nối tốt. Thay vào đó tự tính mất tín hiệu bằng timeout tính từ fix THẬT gần
 * nhất ([LOCATION_FIX_TIMEOUT_MS]) — cùng tinh thần với `GPS_STALE_THRESHOLD_SECONDS` phía
 * service lúc đang ghi, chỉ khác là tính trực tiếp trong Flow thay vì qua ticker riêng.
 */
@SuppressLint("MissingPermission")
fun observeLocationFix(context: Context): kotlinx.coroutines.flow.Flow<GeoPoint?> =
    kotlinx.coroutines.flow.callbackFlow {
        if (!context.hasLocationPermission()) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val client = LocationServices.getFusedLocationProviderClient(context)
        val request = com.google.android.gms.location.LocationRequest
            .Builder(com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY, 2_000L)
            .setMinUpdateIntervalMillis(1_000L)
            .setWaitForAccurateLocation(false)
            .build()

        var lostSignalJob: Job? = null
        fun scheduleLostSignal() {
            lostSignalJob?.cancel()
            lostSignalJob = launch {
                delay(LOCATION_FIX_TIMEOUT_MS)
                trySend(null)
            }
        }

        val callback = object : com.google.android.gms.location.LocationCallback() {
            override fun onLocationResult(result: com.google.android.gms.location.LocationResult) {
                result.lastLocation?.let { location ->
                    trySend(GeoPoint(location.latitude, location.longitude))
                    scheduleLostSignal()
                }
            }
        }
        client.requestLocationUpdates(request, callback, android.os.Looper.getMainLooper())
            .addOnFailureListener { trySend(null) }
        awaitClose {
            lostSignalJob?.cancel()
            client.removeLocationUpdates(callback)
        }
    }

/**
 * Cụm nút nổi góc phải bản đồ: đổi kiểu (đường phố / vệ tinh) và về vị trí của tôi.
 * [onRecenter] null -> ẩn nút định vị.
 */
@Composable
fun MapControls(
    style: MapStyle,
    onToggleStyle: () -> Unit,
    onRecenter: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MapControlButton(onClick = onToggleStyle) {
            Icon(if (style == MapStyle.STREET) AthleticIcons.Satellite else AthleticIcons.Map,
                contentDescription = if (style == MapStyle.STREET) "Đổi sang vệ tinh" else "Đổi sang đường phố",
                tint = MaterialTheme.colorScheme.primary)
        }
        if (onRecenter != null) {
            MapControlButton(onClick = onRecenter) {
                Icon(
                    AthleticIcons.Gps,
                    contentDescription = "Về vị trí của tôi",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

/**
 * Nút tròn nổi trên bản đồ kiểu GoRun "Map Guide": nền tối trong suốt + viền mảnh, thay vì
 * thẻ đặc kiểu Material — đọc được trên mọi nền ảnh bản đồ mà không che khuất quá nhiều.
 */
@Composable
private fun MapControlButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        shadowElevation = 2.dp,
        modifier = Modifier.size(46.dp),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
    }
}

/**
 * Bản đồ OpenStreetMap dùng chung. Mặc định fit bounds theo mọi điểm của [lines].
 * Truyền [initialCenter] để đặt camera ban đầu thay vì fit (dùng khi màn cho phép chấm điểm).
 * [showMyLocation] = true: hiện chấm vị trí + nút "về vị trí của tôi" (cần quyền vị trí).
 * [controlsPadding]: chừa lề cho cụm nút khi bản đồ bị panel khác che một phần.
 * [drawMode] = true: khoá pan/zoom, cho vẽ tay một đường; thả tay -> [onSketch] nhận
 * danh sách điểm địa lý của nét vẽ (dùng cho dựng route "vẽ vòng").
 */
@Composable
fun OsmMap(
    modifier: Modifier = Modifier,
    lines: List<MapLine> = emptyList(),
    markers: List<MapMarker> = emptyList(),
    onTap: ((GeoPoint) -> Unit)? = null,
    fitToLines: Boolean = true,
    initialCenter: GeoPoint? = null,
    initialZoom: Double = 15.0,
    showMyLocation: Boolean = false,
    showControls: Boolean = true,
    controlsPadding: PaddingValues = PaddingValues(12.dp),
    drawMode: Boolean = false,
    onSketch: ((List<GeoPoint>) -> Unit)? = null,
    /**
     * Khác null: camera bám theo TOÀN BỘ vệt điểm này (fit-bounds có khung tối thiểu, xem
     * [followTrail]), đè lên hành vi fit-bounds mặc định — dùng cho "phát lại" buổi tập (camera
     * bám theo người chạy, vệt dài dần theo tiến độ, thay vì đứng yên bao trọn route). Đổi giá
     * trị liên tục (mỗi tick phát lại) sẽ animate camera theo từng bước.
     */
    followTrail: List<GeoPoint>? = null,
    /** Gọi 1 lần khi `MapView` sẵn sàng — dùng khi caller cần thao tác trực tiếp (VD tải tile
     * offline qua `CacheManager`, xem `RouteDetailScreen`). Không dùng cho render thông thường. */
    onMapViewReady: ((MapView) -> Unit)? = null,
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()
    val mapView = rememberOsmMapView()
    LaunchedEffect(mapView) { onMapViewReady?.invoke(mapView) }
    val latestOnTap by rememberUpdatedState(onTap)
    val tapHandler: ((GeoPoint) -> Unit)? =
        if (onTap != null) { p -> latestOnTap?.invoke(p) } else null

    var style by rememberSaveable { mutableStateOf(MapStyle.STREET) }
    LaunchedEffect(mapView, style) { mapView.setTileSource(tileSourceFor(style)) }

    // Không remember: đọc lại mỗi lần recompose để bắt được lúc người dùng vừa cấp quyền.
    val hasLocationPermission = context.hasLocationPermission()
    val myLocationOverlay = remember(mapView, showMyLocation, hasLocationPermission) {
        if (showMyLocation && hasLocationPermission) {
            MyLocationNewOverlay(GpsMyLocationProvider(context), mapView).apply { disableFollowLocation() }
        } else {
            null
        }
    }
    DisposableEffect(myLocationOverlay) {
        myLocationOverlay?.enableMyLocation()
        onDispose { myLocationOverlay?.disableMyLocation() }
    }

    LaunchedEffect(mapView, initialCenter, initialZoom) {
        initialCenter?.let {
            mapView.controller.setZoom(initialZoom)
            mapView.controller.setCenter(OsmPoint(it.latitude, it.longitude))
        }
    }

    // Chỉ fit theo toàn bộ đường khi KHÔNG ở chế độ bám vệt chạy (followTrail == null).
    // Nếu không, fitToPoints (phóng to toàn route) và followTrail (phóng to theo người chạy)
    // sẽ chạy đè lên nhau ở mỗi tick 120ms làm màn hình bị giật liên hồi.
    val fitPoints = if (fitToLines && followTrail == null) lines.flatMap { it.points } else emptyList()
    LaunchedEffect(mapView, fitPoints) {
        if (fitToLines && followTrail == null && fitPoints.isNotEmpty()) {
            mapView.fitToPoints(fitPoints, (24 * density).toInt())
        }
    }

    LaunchedEffect(mapView, followTrail) {
        followTrail?.let { mapView.followTrail(it, (32 * density).toInt(), animated = false) }
    }

    val recenter: (() -> Unit)? = when {
        showMyLocation && hasLocationPermission -> {
            {
                val fix = myLocationOverlay?.myLocation
                if (fix != null) {
                    mapView.controller.animateTo(fix)
                    mapView.controller.setZoom(16.0)
                } else {
                    scope.launch {
                        lastKnownLocation(context)?.let {
                            mapView.controller.animateTo(OsmPoint(it.latitude, it.longitude))
                            mapView.controller.setZoom(16.0)
                        }
                    }
                }
            }
        }
        fitToLines && fitPoints.size >= 2 -> {
            { mapView.fitToPoints(fitPoints, (24 * density).toInt()) }
        }
        else -> null
    }

    val latestOnSketch by rememberUpdatedState(onSketch)
    var sketchPx by remember { mutableStateOf<List<Offset>>(emptyList()) }
    val sketchColor = MaterialTheme.colorScheme.primary

    // clipToBounds() bắt buộc: nếu không, MapView (View gốc Android bọc qua AndroidView) có thể
    // vẽ tràn ra ngoài khung Compose đã cấp (thấy rõ nhất khi có nội dung khác ngay sát mép dưới
    // bản đồ, ví dụ RoutePlaybackMap — chữ/thẻ bên dưới bị tile bản đồ đè lên dù bounds layout
    // đã đúng).
    Box(modifier.clipToBounds()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { mapView },
            update = {
                it.renderPath(
                    lines, markers, tapHandler, density,
                    extraOverlays = listOfNotNull(myLocationOverlay),
                )
            },
        )

        if (drawMode) {
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(drawMode) {
                        detectDragGestures(
                            onDragStart = { sketchPx = listOf(it) },
                            onDrag = { change, _ ->
                                change.consume()
                                sketchPx = sketchPx + change.position
                            },
                            onDragEnd = {
                                val proj = mapView.projection
                                val geo = sketchPx.map {
                                    val p = proj.fromPixels(it.x.toInt(), it.y.toInt())
                                    GeoPoint(p.latitude, p.longitude)
                                }
                                sketchPx = emptyList()
                                if (geo.size >= 3) latestOnSketch?.invoke(geo)
                            },
                            onDragCancel = { sketchPx = emptyList() },
                        )
                    },
            ) {
                if (sketchPx.size >= 2) {
                    val path = Path().apply {
                        moveTo(sketchPx.first().x, sketchPx.first().y)
                        sketchPx.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(
                        path,
                        color = sketchColor,
                        style = Stroke(width = 5f * density, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }
        }

        if (showControls) {
            MapControls(
                style = style,
                onToggleStyle = { style = if (style == MapStyle.STREET) MapStyle.SATELLITE else MapStyle.STREET },
                onRecenter = recenter,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(controlsPadding),
            )
        }
    }
}

/**
 * Bản đồ tĩnh vẽ một đường (route/segment/trail). Camera fit toàn bộ điểm.
 * Mặc định có mũi tên chỉ chiều đi + mốc xuất phát / về đích.
 */
@Composable
fun PathMap(
    points: List<GeoPoint>,
    modifier: Modifier = Modifier,
    markEndpoints: Boolean = true,
    showMyLocation: Boolean = false,
    showDirection: Boolean = true,
    onMapViewReady: ((MapView) -> Unit)? = null,
) {
    val primary = MaterialTheme.colorScheme.primary
    val lines = remember(points, primary, showDirection) {
        if (points.size >= 2) {
            listOf(MapLine(points, primary, widthDp = 4.5f, showDirection = showDirection))
        } else {
            emptyList()
        }
    }
    val markers = remember(points, markEndpoints) {
        if (markEndpoints) startFinishMarkers(points) else emptyList()
    }
    OsmMap(
        modifier = modifier,
        lines = lines,
        markers = markers,
        fitToLines = true,
        showMyLocation = showMyLocation,
        onMapViewReady = onMapViewReady,
    )
}
