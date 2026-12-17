package com.example.runtracker.ui.tracking

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.runtracker.domain.model.GeoPoint
import com.example.runtracker.domain.tracking.IncrementalTracePlanner
import com.example.runtracker.domain.tracking.TracePatch
import com.example.runtracker.ui.common.MapControls
import com.example.runtracker.ui.common.MapGuideLineColor
import com.example.runtracker.ui.common.MapLine
import com.example.runtracker.ui.common.MapMarker
import com.example.runtracker.ui.common.MapStyle
import com.example.runtracker.ui.common.applyMapLineStyle
import com.example.runtracker.ui.common.buildMapMarker
import com.example.runtracker.ui.common.buildMapPolyline
import com.example.runtracker.ui.common.fitToPoints
import com.example.runtracker.ui.common.lastKnownLocation
import com.example.runtracker.ui.common.observeLocationFix
import com.example.runtracker.ui.common.rememberOsmMapView
import com.example.runtracker.ui.common.renderPath
import com.example.runtracker.ui.common.startFinishMarkers
import com.example.runtracker.ui.common.tileSourceFor
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.util.GeoPoint as OsmPoint

/**
 * Bản đồ toàn màn hình cho màn Ghi. Lúc chờ (IDLE): hiện chấm vị trí của tôi + route đã chọn.
 * Lúc đang ghi: thêm trace đã đi (cập nhật tăng dần qua [TrackingOverlayController]) và camera bám
 * theo vị trí hiện tại. [controlsPadding] chừa lề cho cụm nút để không bị bảng điều khiển dưới che.
 */
@Composable
fun TrackingMap(
    plannedRoute: List<GeoPoint>,
    trace: List<GeoPoint>,
    current: GeoPoint?,
    follow: Boolean,
    hasPermission: Boolean,
    modifier: Modifier = Modifier,
    controlsAlignment: Alignment = Alignment.BottomEnd,
    controlsPadding: PaddingValues = PaddingValues(12.dp),
    /** Báo (mỗi khi đổi) đã bắt được vị trí GPS thật hay chưa — dùng cho banner trạng thái lúc IDLE. */
    onFixAvailable: (Boolean) -> Unit = {},
    /** false = dựng lại toàn bộ overlay mỗi lần cập nhật, chỉ dùng làm baseline cho benchmark. */
    incrementalTrace: Boolean = true,
    /** Khác rỗng: giữ khung hình bao quát toàn bộ danh sách điểm thay vì bám theo từng điểm GPS. */
    overviewBounds: List<GeoPoint> = emptyList(),
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val mapView = rememberOsmMapView()
    val overlayController = remember(mapView) { TrackingOverlayController(mapView) }

    val outline = MapGuideLineColor
    val primary = MaterialTheme.colorScheme.primary

    var style by rememberSaveable { mutableStateOf(MapStyle.STREET) }
    LaunchedEffect(mapView, style) { mapView.setTileSource(tileSourceFor(style)) }

    // Vị trí gần nhất để đặt camera khi chưa có fix nào.
    var lastKnown by remember { mutableStateOf<GeoPoint?>(null) }
    LaunchedEffect(hasPermission) {
        if (hasPermission && lastKnown == null) {
            lastKnownLocation(context)?.let { lastKnown = it }
        }
    }

    // Use the same live fix for the GPS banner, marker and camera.
    var liveLocation by remember { mutableStateOf<GeoPoint?>(null) }
    val reportFix by rememberUpdatedState(onFixAvailable)
    LaunchedEffect(hasPermission, current != null) {
        if (current != null) {
            reportFix(true)
            return@LaunchedEffect
        }
        reportFix(false)
        if (!hasPermission) {
            liveLocation = null
            return@LaunchedEffect
        }
        observeLocationFix(context).collect { fix ->
            if (fix != null) liveLocation = fix
            reportFix(fix != null)
        }
    }
    val displayedLocation = current ?: liveLocation

    var cameraInitialized by remember { mutableStateOf(false) }
    var liveCameraInitialized by remember { mutableStateOf(false) }
    LaunchedEffect(current, liveLocation, lastKnown, plannedRoute, overviewBounds, follow) {
        when {
            overviewBounds.size >= 2 -> {
                if (!cameraInitialized) {
                    mapView.fitToPoints(overviewBounds, (72 * density).toInt())
                    cameraInitialized = true
                }
            }
            follow && current != null -> {
                if (!cameraInitialized) {
                    mapView.controller.setZoom(16.0)
                    cameraInitialized = true
                }
                mapView.controller.animateTo(OsmPoint(current.latitude, current.longitude))
            }
            !liveCameraInitialized && displayedLocation != null && plannedRoute.isEmpty() -> {
                mapView.controller.setZoom(16.0)
                mapView.controller.setCenter(OsmPoint(displayedLocation.latitude, displayedLocation.longitude))
                cameraInitialized = true
                liveCameraInitialized = true
            }
            !cameraInitialized && plannedRoute.size >= 2 -> {
                mapView.fitToPoints(plannedRoute, (32 * density).toInt())
                cameraInitialized = true
            }
            !cameraInitialized -> {
                (displayedLocation ?: lastKnown)?.let {
                    mapView.controller.setZoom(16.0)
                    mapView.controller.setCenter(OsmPoint(it.latitude, it.longitude))
                    cameraInitialized = true
                }
            }
        }
    }

    val recenter: (() -> Unit)? = if (hasPermission) {
        {
            val fix = (displayedLocation ?: lastKnown)?.let { OsmPoint(it.latitude, it.longitude) }
            fix?.let {
                mapView.controller.animateTo(it)
                mapView.controller.setZoom(16.0)
            }
        }
    } else {
        null
    }

    Box(modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { mapView },
            update = {
                if (incrementalTrace) {
                    overlayController.render(
                        plannedRoute = plannedRoute,
                        trace = trace,
                        displayedLocation = displayedLocation,
                        plannedColor = outline,
                        traceColor = primary,
                        density = density,
                    )
                } else {
                    val lines = buildList {
                        if (plannedRoute.size >= 2) {
                            add(MapLine(plannedRoute, outline, widthDp = 3.5f, showDirection = true))
                        }
                        if (trace.size >= 2) add(MapLine(trace, primary, widthDp = 4.5f))
                    }
                    val markers = buildList {
                        addAll(startFinishMarkers(plannedRoute))
                        displayedLocation?.let { loc -> add(MapMarker(loc, "Vị trí hiện tại")) }
                    }
                    it.renderPath(
                        lines = lines,
                        markers = markers,
                        onTap = null,
                        density = density,
                    )
                }
            },
        )
        MapControls(
            style = style,
            onToggleStyle = { style = if (style == MapStyle.STREET) MapStyle.SATELLITE else MapStyle.STREET },
            onRecenter = recenter,
            modifier = Modifier
                .align(controlsAlignment)
                .padding(controlsPadding),
        )
    }
}

/**
 * Giữ bền vững các overlay trên [MapView] của màn Ghi để tránh `overlays.clear()` và dựng lại
 * toàn bộ danh sách điểm mỗi lần có fix GPS mới. Khi tuyến trực tiếp chỉ nối thêm điểm vào cuối,
 * chỉ gọi [Polyline.addPoint] cho phần điểm mới thay vì [Polyline.setPoints] toàn tuyến.
 */
private class TrackingOverlayController(private val mapView: MapView) {
    private val copyrightOverlay = CopyrightOverlay(mapView.context)
    private var attached = false

    private var renderedPlanned: List<GeoPoint> = emptyList()
    private var renderedPlannedColor: Color = Color.Unspecified
    private var renderedDensity: Float = -1f
    private var plannedPolyline: Polyline? = null
    private var plannedMarkers: List<Marker> = emptyList()

    private var renderedTrace: List<GeoPoint> = emptyList()
    private var renderedTraceColor: Color = Color.Unspecified
    private var tracePolyline: Polyline? = null

    private var renderedLocation: GeoPoint? = null
    private var currentMarker: Marker? = null

    fun render(
        plannedRoute: List<GeoPoint>,
        trace: List<GeoPoint>,
        displayedLocation: GeoPoint?,
        plannedColor: Color,
        traceColor: Color,
        density: Float,
    ) {
        var overlaysChanged = !attached
        var contentChanged = !attached

        // 1. Tuyến dẫn đường cố định (chỉ dựng lại khi route / màu / density đổi).
        if (plannedRoute != renderedPlanned || plannedColor != renderedPlannedColor || density != renderedDensity) {
            if (plannedRoute.size >= 2) {
                plannedPolyline = buildMapPolyline(
                    MapLine(plannedRoute, plannedColor, widthDp = 3.5f, showDirection = true),
                    density,
                )
                plannedMarkers = startFinishMarkers(plannedRoute).map { mapView.buildMapMarker(it, density) }
            } else {
                plannedPolyline = null
                plannedMarkers = emptyList()
            }
            renderedPlanned = plannedRoute
            renderedPlannedColor = plannedColor
            overlaysChanged = true
            contentChanged = true
        }

        // 2. Tuyến chạy trực tiếp (cập nhật tăng dần qua IncrementalTracePlanner).
        val traceStyleChanged = traceColor != renderedTraceColor || density != renderedDensity
        when (val patch = IncrementalTracePlanner.plan(renderedTrace, trace)) {
            TracePatch.NoChange -> {
                if (traceStyleChanged && tracePolyline != null) {
                    tracePolyline?.applyMapLineStyle(traceColor, widthDp = 4.5f, density = density)
                    contentChanged = true
                }
            }
            TracePatch.Clear -> {
                if (tracePolyline != null) {
                    tracePolyline = null
                    overlaysChanged = true
                    contentChanged = true
                }
            }
            is TracePatch.Append -> {
                val poly = tracePolyline
                if (poly != null) {
                    if (traceStyleChanged) {
                        poly.applyMapLineStyle(traceColor, widthDp = 4.5f, density = density)
                    }
                    for (pt in patch.newPoints) {
                        poly.addPoint(OsmPoint(pt.latitude, pt.longitude))
                    }
                    contentChanged = true
                } else {
                    tracePolyline = buildMapPolyline(
                        MapLine(trace, traceColor, widthDp = 4.5f),
                        density,
                    )
                    overlaysChanged = true
                    contentChanged = true
                }
            }
            is TracePatch.Replace -> {
                val poly = tracePolyline
                if (poly != null) {
                    if (traceStyleChanged) {
                        poly.applyMapLineStyle(traceColor, widthDp = 4.5f, density = density)
                    }
                    poly.setPoints(patch.points.map { OsmPoint(it.latitude, it.longitude) })
                    contentChanged = true
                } else {
                    tracePolyline = buildMapPolyline(
                        MapLine(patch.points, traceColor, widthDp = 4.5f),
                        density,
                    )
                    overlaysChanged = true
                    contentChanged = true
                }
            }
        }
        renderedTrace = trace
        renderedTraceColor = traceColor
        renderedDensity = density

        // 3. Mốc vị trí hiện tại (tái sử dụng cùng một Marker, chỉ đổi tọa độ).
        if (displayedLocation != renderedLocation) {
            if (displayedLocation != null) {
                val existing = currentMarker
                if (existing != null) {
                    existing.position = OsmPoint(displayedLocation.latitude, displayedLocation.longitude)
                } else {
                    currentMarker = mapView.buildMapMarker(
                        MapMarker(displayedLocation, "Vị trí hiện tại"),
                        density,
                    )
                    overlaysChanged = true
                }
            } else if (currentMarker != null) {
                currentMarker = null
                overlaysChanged = true
            }
            renderedLocation = displayedLocation
            contentChanged = true
        }

        if (overlaysChanged) {
            mapView.overlays.clear()
            mapView.overlays.add(copyrightOverlay)
            plannedPolyline?.let { mapView.overlays.add(it) }
            tracePolyline?.let { mapView.overlays.add(it) }
            mapView.overlays.addAll(plannedMarkers)
            currentMarker?.let { mapView.overlays.add(it) }
            attached = true
        }

        if (contentChanged) {
            mapView.invalidate()
        }
    }
}
