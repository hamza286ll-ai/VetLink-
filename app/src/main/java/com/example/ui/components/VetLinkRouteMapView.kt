package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint as AndroidPaint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.ui.theme.VetCanvas
import com.example.ui.theme.VetMintBorder
import com.example.ui.theme.VetNavy
import com.example.ui.theme.VetSurface
import com.example.ui.theme.VetTeal
import com.example.ui.theme.VetTealBright
import com.example.ui.theme.VetTealDeep
import com.example.ui.util.MapPoint
import com.example.ui.util.RouteSnapshot
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.MapTileProviderBasic
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.TilesOverlay
import java.io.File
import kotlin.math.max

enum class RouteMapStyle {
    SATELLITE,
    STREETS,
    OFFLINE,
}

/**
 * High-resolution real satellite imagery from Esri World Imagery (no API key required).
 * ArcGIS REST tile URLs use {z}/{y}/{x} order.
 */
private val EsriWorldImagerySource = object : OnlineTileSourceBase(
    "EsriWorldImagery",
    0,
    18,
    256,
    ".jpg",
    arrayOf("https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/"),
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return "$baseUrl$z/$y/$x"
    }
}

/**
 * Transparent boundaries and place-name labels overlay stacked over satellite imagery
 * for a hybrid Google-Maps-style satellite view.
 */
private val EsriBoundariesAndPlacesSource = object : OnlineTileSourceBase(
    "EsriBoundariesAndPlaces",
    0,
    18,
    256,
    ".png",
    arrayOf("https://services.arcgisonline.com/ArcGIS/rest/services/Reference/World_Boundaries_and_Places/MapServer/tile/"),
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val z = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return "$baseUrl$z/$y/$x"
    }
}

/**
 * Interactive map powered by osmdroid (no API key required).
 * Defaults to real Esri World Imagery hybrid satellite view with city/street labels,
 * and supports instant switching to OpenStreetMap street tiles.
 * Tiles are cached inside app-private cacheDir (no storage permissions).
 */
@Composable
fun VetLinkOsmRouteMap(
    snapshot: RouteSnapshot,
    mapStyle: RouteMapStyle,
    zoomInTick: Int,
    zoomOutTick: Int,
    recenterTick: Int,
    customerTitle: String,
    vetTitle: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    remember(context) {
        val osmdroidBase = File(context.cacheDir, "osmdroid").apply { mkdirs() }
        val osmdroidTiles = File(osmdroidBase, "tiles").apply { mkdirs() }
        Configuration.getInstance().apply {
            userAgentValue = BuildConfig.APPLICATION_ID
            osmdroidBasePath = osmdroidBase
            osmdroidTileCache = osmdroidTiles
        }
        true
    }

    val customerIcon = remember(context) { createPinDrawable(context, isVet = false) }
    val vetIcon = remember(context) { createPinDrawable(context, isVet = true) }

    val mapView = remember(context) {
        MapView(context).apply {
            setTileSource(
                if (mapStyle == RouteMapStyle.SATELLITE) EsriWorldImagerySource
                else TileSourceFactory.MAPNIK,
            )
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            isTilesScaledToDpi = true
            minZoomLevel = 9.0
            maxZoomLevel = 21.0
            // Boost tile scale slightly so streets, buildings, and labels look larger and easier to read on phones
            setTilesScaleFactor((tilesScaleFactor * 1.2f).coerceAtLeast(1.2f))
            controller.setZoom(16.0)
            // Prevent outer scrollable lists from intercepting drag/pinch gestures on the map
            setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN,
                    MotionEvent.ACTION_MOVE,
                    MotionEvent.ACTION_POINTER_DOWN -> v.parent?.requestDisallowInterceptTouchEvent(true)
                    MotionEvent.ACTION_UP,
                    MotionEvent.ACTION_CANCEL -> v.parent?.requestDisallowInterceptTouchEvent(false)
                }
                false
            }
            controller.setCenter(
                GeoPoint(
                    (snapshot.waypoints.first().latitude + snapshot.customerPosition.latitude) / 2.0,
                    (snapshot.waypoints.first().longitude + snapshot.customerPosition.longitude) / 2.0,
                ),
            )
        }
    }

    val labelsProvider = remember(context) {
        MapTileProviderBasic(context, EsriBoundariesAndPlacesSource)
    }
    val labelsOverlay = remember(context, labelsProvider) {
        TilesOverlay(labelsProvider, context).apply {
            loadingBackgroundColor = AndroidColor.TRANSPARENT
            loadingLineColor = AndroidColor.TRANSPARENT
        }
    }

    val routeCasingLine = remember(mapView) {
        Polyline(mapView).apply {
            outlinePaint.color = AndroidColor.argb(215, 255, 255, 255)
            outlinePaint.strokeWidth = 20f
            outlinePaint.strokeCap = AndroidPaint.Cap.ROUND
            outlinePaint.strokeJoin = AndroidPaint.Join.ROUND
        }
    }
    val completedLine = remember(mapView) {
        Polyline(mapView).apply {
            outlinePaint.color = AndroidColor.parseColor("#B0BEC5")
            outlinePaint.strokeWidth = 10f
            outlinePaint.strokeCap = AndroidPaint.Cap.ROUND
            outlinePaint.strokeJoin = AndroidPaint.Join.ROUND
        }
    }
    val remainingLine = remember(mapView) {
        Polyline(mapView).apply {
            outlinePaint.color = AndroidColor.parseColor("#18B8B3")
            outlinePaint.strokeWidth = 13f
            outlinePaint.strokeCap = AndroidPaint.Cap.ROUND
            outlinePaint.strokeJoin = AndroidPaint.Join.ROUND
        }
    }
    val customerMarker = remember(mapView, customerIcon) {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            icon = customerIcon
            title = customerTitle
        }
    }
    val vetMarker = remember(mapView, vetIcon) {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            icon = vetIcon
            title = vetTitle
        }
    }

    LaunchedEffect(mapStyle, mapView) {
        val isSat = mapStyle == RouteMapStyle.SATELLITE
        mapView.setTileSource(if (isSat) EsriWorldImagerySource else TileSourceFactory.MAPNIK)
        mapView.maxZoomLevel = 21.0
        mapView.overlays.clear()
        if (isSat) {
            mapView.overlays.add(labelsOverlay)
            mapView.overlays.add(routeCasingLine)
        }
        mapView.overlays.add(completedLine)
        mapView.overlays.add(remainingLine)
        mapView.overlays.add(customerMarker)
        mapView.overlays.add(vetMarker)
        mapView.invalidate()
    }

    DisposableEffect(lifecycleOwner, mapView) {
        mapView.onResume()

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            labelsProvider.detach()
            mapView.onDetach()
        }
    }

    LaunchedEffect(zoomInTick) {
        if (zoomInTick > 0) {
            val targetZoom = (mapView.zoomLevelDouble + 1.5).coerceAtMost(mapView.maxZoomLevel)
            mapView.controller.zoomTo(targetZoom)
        }
    }
    LaunchedEffect(zoomOutTick) {
        if (zoomOutTick > 0) {
            val targetZoom = (mapView.zoomLevelDouble - 1.5).coerceAtLeast(mapView.minZoomLevel)
            mapView.controller.zoomTo(targetZoom)
        }
    }
    LaunchedEffect(recenterTick, snapshot.waypoints) {
        val bounds = computeBoundingBox(snapshot.waypoints)
        mapView.post {
            runCatching {
                mapView.zoomToBoundingBox(bounds, true, 64)
            }
        }
    }

    AndroidView(
        factory = { mapView },
        update = { view ->
            val allPts = snapshot.waypoints.map { GeoPoint(it.latitude, it.longitude) }
            routeCasingLine.setPoints(allPts)
            completedLine.setPoints(snapshot.completedPoints.map { GeoPoint(it.latitude, it.longitude) })
            remainingLine.setPoints(snapshot.remainingPoints.map { GeoPoint(it.latitude, it.longitude) })
            customerMarker.position = GeoPoint(snapshot.customerPosition.latitude, snapshot.customerPosition.longitude)
            vetMarker.position = GeoPoint(snapshot.vetPosition.latitude, snapshot.vetPosition.longitude)
            view.invalidate()
        },
        modifier = modifier.fillMaxSize(),
    )
}

/**
 * Offline-safe Google-Maps-style route schematic rendered on Compose Canvas.
 * Works immediately without internet and cleanly renders in JVM tests.
 */
@Composable
fun VetLinkOfflineRouteMap(
    snapshot: RouteSnapshot,
    modifier: Modifier = Modifier,
) {
    val pulseTransition = rememberInfiniteTransition(label = "customer_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_scale",
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulse_alpha",
    )

    val minLat = remember(snapshot.waypoints) { snapshot.waypoints.minOf { it.latitude } }
    val maxLat = remember(snapshot.waypoints) { snapshot.waypoints.maxOf { it.latitude } }
    val minLon = remember(snapshot.waypoints) { snapshot.waypoints.minOf { it.longitude } }
    val maxLon = remember(snapshot.waypoints) { snapshot.waypoints.maxOf { it.longitude } }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFEDF3F1)),
    ) {
        val w = size.width
        val h = size.height
        val padX = w * 0.14f
        val padY = h * 0.16f
        val latSpan = max(maxLat - minLat, 0.001)
        val lonSpan = max(maxLon - minLon, 0.001)

        fun toOffset(point: MapPoint): Offset {
            val nx = ((point.longitude - minLon) / lonSpan).toFloat()
            val ny = (1.0 - ((point.latitude - minLat) / latSpan)).toFloat()
            return Offset(
                x = padX + nx * (w - padX * 2f),
                y = padY + ny * (h - padY * 2f),
            )
        }

        // Subtle urban blocks (Google-Maps-style neutral tiles)
        val blockColor = Color(0xFFE1EAE7)
        drawRoundRect(
            color = blockColor,
            topLeft = Offset(w * 0.06f, h * 0.08f),
            size = Size(w * 0.24f, h * 0.18f),
            cornerRadius = CornerRadius(14f, 14f),
        )
        drawRoundRect(
            color = Color(0xFFDDEEE5),
            topLeft = Offset(w * 0.68f, h * 0.10f),
            size = Size(w * 0.26f, h * 0.20f),
            cornerRadius = CornerRadius(18f, 18f),
        )
        drawRoundRect(
            color = blockColor,
            topLeft = Offset(w * 0.08f, h * 0.62f),
            size = Size(w * 0.28f, h * 0.24f),
            cornerRadius = CornerRadius(16f, 16f),
        )
        drawRoundRect(
            color = Color(0xFFDDEEE5),
            topLeft = Offset(w * 0.66f, h * 0.66f),
            size = Size(w * 0.25f, h * 0.19f),
            cornerRadius = CornerRadius(16f, 16f),
        )

        // Subtle river curve (evoking the Nile crossing Khartoum/Omdurman/Bahri)
        val riverPath = Path().apply {
            moveTo(0f, h * 0.34f)
            cubicTo(w * 0.28f, h * 0.28f, w * 0.56f, h * 0.56f, w, h * 0.44f)
        }
        drawPath(
            path = riverPath,
            color = Color(0xFFCAE5EE),
            style = Stroke(width = 34f, cap = StrokeCap.Round),
        )

        // Soft street grid lines
        val roadColor = Color.White.copy(alpha = 0.85f)
        listOf(0.22f, 0.48f, 0.74f).forEach { frac ->
            drawLine(
                color = roadColor,
                start = Offset(0f, h * frac),
                end = Offset(w, h * frac),
                strokeWidth = 10f,
            )
            drawLine(
                color = roadColor,
                start = Offset(w * frac, 0f),
                end = Offset(w * frac, h),
                strokeWidth = 9f,
            )
        }

        // Route casing shadow
        val fullPath = Path().apply {
            snapshot.waypoints.forEachIndexed { idx, pt ->
                val p = toOffset(pt)
                if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
        }
        drawPath(
            path = fullPath,
            color = VetNavy.copy(alpha = 0.14f),
            style = Stroke(width = 22f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        // Completed segment (muted grey-teal)
        if (snapshot.completedPoints.size >= 2) {
            val donePath = Path().apply {
                snapshot.completedPoints.forEachIndexed { idx, pt ->
                    val p = toOffset(pt)
                    if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                }
            }
            drawPath(
                path = donePath,
                color = Color(0xFF9EB1B7),
                style = Stroke(width = 13f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }

        // Remaining segment (bold VetTeal with subtle dashes)
        if (snapshot.remainingPoints.size >= 2) {
            val remainPath = Path().apply {
                snapshot.remainingPoints.forEachIndexed { idx, pt ->
                    val p = toOffset(pt)
                    if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                }
            }
            drawPath(
                path = remainPath,
                color = VetTeal,
                style = Stroke(
                    width = 14f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
            drawPath(
                path = remainPath,
                color = VetTealBright.copy(alpha = 0.7f),
                style = Stroke(
                    width = 4f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 16f), 0f),
                ),
            )
        }

        // Customer pin with animated arrival pulse halo
        val customerOffset = toOffset(snapshot.customerPosition)
        drawCircle(
            color = VetNavy.copy(alpha = pulseAlpha),
            radius = 28f * pulseScale,
            center = customerOffset,
        )
        drawCircle(
            color = VetSurface,
            radius = 18f,
            center = customerOffset,
        )
        drawCircle(
            color = VetNavy,
            radius = 11f,
            center = customerOffset,
        )

        // Start depot subtle dot
        val startOffset = toOffset(snapshot.waypoints.first())
        drawCircle(
            color = VetSurface,
            radius = 10f,
            center = startOffset,
        )
        drawCircle(
            color = VetMintBorder,
            radius = 7f,
            center = startOffset,
        )

        // Moving Vet pin (bold teal medical circle with white ring)
        val vetOffset = toOffset(snapshot.vetPosition)
        drawCircle(
            color = VetTeal.copy(alpha = 0.22f),
            radius = 30f,
            center = vetOffset,
        )
        drawCircle(
            color = VetSurface,
            radius = 22f,
            center = vetOffset,
        )
        drawCircle(
            color = VetTealDeep,
            radius = 16f,
            center = vetOffset,
        )
        // Small white medical cross inside vet pin
        drawLine(
            color = Color.White,
            start = Offset(vetOffset.x - 6f, vetOffset.y),
            end = Offset(vetOffset.x + 6f, vetOffset.y),
            strokeWidth = 3.5f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Color.White,
            start = Offset(vetOffset.x, vetOffset.y - 6f),
            end = Offset(vetOffset.x, vetOffset.y + 6f),
            strokeWidth = 3.5f,
            cap = StrokeCap.Round,
        )
    }
}

private fun computeBoundingBox(points: List<MapPoint>): BoundingBox {
    val maxLat = points.maxOf { it.latitude } + 0.0018
    val minLat = points.minOf { it.latitude } - 0.0018
    val maxLon = points.maxOf { it.longitude } + 0.0018
    val minLon = points.minOf { it.longitude } - 0.0018
    return BoundingBox(maxLat, maxLon, minLat, minLon)
}

private fun createPinDrawable(context: Context, isVet: Boolean): Drawable {
    val sizePx = (36 * context.resources.displayMetrics.density).toInt().coerceAtLeast(64)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val cx = sizePx / 2f
    val cy = sizePx / 2f
    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG)

    // Soft halo
    paint.color = if (isVet) AndroidColor.argb(65, 21, 158, 154) else AndroidColor.argb(60, 16, 45, 59)
    canvas.drawCircle(cx, cy, sizePx * 0.46f, paint)

    // White ring
    paint.color = AndroidColor.WHITE
    canvas.drawCircle(cx, cy, sizePx * 0.34f, paint)

    // Core dot
    paint.color = if (isVet) AndroidColor.parseColor("#128683") else AndroidColor.parseColor("#102D3B")
    canvas.drawCircle(cx, cy, sizePx * 0.25f, paint)

    if (isVet) {
        paint.color = AndroidColor.WHITE
        paint.strokeWidth = sizePx * 0.065f
        paint.strokeCap = AndroidPaint.Cap.ROUND
        val arm = sizePx * 0.11f
        canvas.drawLine(cx - arm, cy, cx + arm, cy, paint)
        canvas.drawLine(cx, cy - arm, cx, cy + arm, paint)
    }

    return BitmapDrawable(context.resources, bitmap)
}
