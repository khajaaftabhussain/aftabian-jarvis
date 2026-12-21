package com.example.feature.worldmonitor.globe

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.example.feature.worldmonitor.model.GlobeCountryPin
import com.example.feature.worldmonitor.model.LatLon
import com.example.feature.worldmonitor.model.PinUrgency
import com.example.feature.worldmonitor.model.ProjectedPin
import com.example.feature.worldmonitor.model.WorldPolygon
import com.example.feature.worldmonitor.theme.WorldMonitorColors
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.math.min
import kotlin.random.Random

/**
 * Hardware-accelerated native Compose 3D rotating Earth Globe.
 * Supports drag rotation, pinch-to-zoom, smooth fly-to transitions, pulsing live event pins,
 * clustering, atmospheric Fresnel glow, day/night shading, and floating callout projection.
 */
@Composable
fun EarthGlobeCanvas(
    polygons: List<WorldPolygon>,
    pins: List<GlobeCountryPin>,
    selectedIso2: String?,
    flyToTarget: LatLon?,
    zoom: Float,
    autoRotate: Boolean,
    onZoomChange: (Float) -> Unit,
    onSelectPin: (GlobeCountryPin, Offset) -> Unit,
    onSelectedPinMoved: (Offset?) -> Unit,
    onClearSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var centerLat by remember { mutableDoubleStateOf(20.0) }
    var centerLon by remember { mutableDoubleStateOf(30.0) }
    var lastInteractionMs by remember { mutableStateOf(0L) }

    val pulseTransition = rememberInfiniteTransition(label = "globe_pin_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    // Precompute deterministic starfield once (zero allocations per frame)
    val stars = remember {
        val rng = Random(42)
        List(75) {
            Triple(rng.nextFloat(), rng.nextFloat(), 0.7f + rng.nextFloat() * 1.4f)
        }
    }

    // Gentle auto-rotation when idle
    LaunchedEffect(autoRotate, selectedIso2) {
        if (!autoRotate || selectedIso2 != null) return@LaunchedEffect
        while (true) {
            delay(50L)
            if (System.currentTimeMillis() - lastInteractionMs > 3000L) {
                centerLon = GlobeMath.normalizeLon(centerLon + 0.14)
            }
        }
    }

    // Smooth great-circle fly-to when a country/pin is selected
    LaunchedEffect(flyToTarget) {
        if (flyToTarget != null) {
            val startLat = centerLat
            val startLon = centerLon
            val dLat = flyToTarget.lat.coerceIn(-75.0, 75.0) - startLat
            val dLon = GlobeMath.shortestLonDelta(startLon, flyToTarget.lon)
            val anim = Animatable(0f)
            anim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
            ) {
                centerLat = (startLat + dLat * value).coerceIn(-78.0, 78.0)
                centerLon = GlobeMath.normalizeLon(startLon + dLon * value)
            }
        }
    }

    // Report live screen anchor of the selected pin so the floating callout stays pinned
    LaunchedEffect(centerLat, centerLon, zoom, selectedIso2, canvasSize, pins) {
        if (selectedIso2 == null || canvasSize.width == 0 || canvasSize.height == 0) {
            onSelectedPinMoved(null)
            return@LaunchedEffect
        }
        val selected = pins.firstOrNull { it.country.iso2 == selectedIso2 } ?: run {
            onSelectedPinMoved(null)
            return@LaunchedEffect
        }
        val cx = canvasSize.width / 2f
        val cy = canvasSize.height / 2f
        val baseRadius = min(canvasSize.width, canvasSize.height) * 0.41f
        val radius = baseRadius * zoom
        val proj = GlobeMath.project(
            selected.country.lat, selected.country.lon, centerLat, centerLon, radius, cx, cy
        )
        if (proj.z > 0.05f) {
            onSelectedPinMoved(Offset(proj.x, proj.y))
        } else {
            onSelectedPinMoved(null)
        }
    }

    var latestProjected by remember { mutableStateOf<List<ProjectedPin>>(emptyList()) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    lastInteractionMs = System.currentTimeMillis()
                    if (gestureZoom != 1f) {
                        val nextZoom = (zoom * gestureZoom).coerceIn(0.78f, 2.4f)
                        onZoomChange(nextZoom)
                    }
                    val sensitivity = 0.24 / zoom.coerceAtLeast(0.8f)
                    centerLon = GlobeMath.normalizeLon(centerLon - pan.x * sensitivity)
                    centerLat = (centerLat + pan.y * sensitivity).coerceIn(-78.0, 78.0)
                }
            }
            .pointerInput(pins) {
                detectTapGestures { tap ->
                    lastInteractionMs = System.currentTimeMillis()
                    val hit = latestProjected.minByOrNull { p ->
                        hypot(p.screenX - tap.x, p.screenY - tap.y)
                    }
                    if (hit != null && hypot(hit.screenX - tap.x, hit.screenY - tap.y) <= 44f) {
                        onSelectPin(hit.pin, Offset(hit.screenX, hit.screenY))
                    } else {
                        onClearSelection()
                    }
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val radius = min(w, h) * 0.41f * zoom

        // 1. Subtle starfield backdrop
        for ((sx, sy, sr) in stars) {
            drawCircle(
                color = Color.White.copy(alpha = 0.22f + (sr - 0.7f) * 0.35f),
                radius = sr,
                center = Offset(sx * w, sy * h)
            )
        }

        // 2. Outer atmospheric Fresnel glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    WorldMonitorColors.NeonCyan.copy(alpha = 0.24f),
                    WorldMonitorColors.ElectricBlue.copy(alpha = 0.08f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = radius * 1.28f
            ),
            radius = radius * 1.28f,
            center = Offset(cx, cy)
        )

        // 3. Ocean sphere body with directional lighting
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    WorldMonitorColors.OceanTop,
                    Color(0xFF061633),
                    WorldMonitorColors.OceanDeep
                ),
                center = Offset(cx - radius * 0.30f, cy - radius * 0.30f),
                radius = radius * 1.35f
            ),
            radius = radius,
            center = Offset(cx, cy)
        )

        // 4. Lat/Lon graticule lines (every 30 degrees)
        val gratPath = Path()
        for (lat in -60..60 step 30) {
            gratPath.reset()
            var started = false
            for (lon in -180..180 step 10) {
                val p = GlobeMath.project(lat.toDouble(), lon.toDouble(), centerLat, centerLon, radius, cx, cy)
                if (p.z > 0.0f) {
                    if (!started) { gratPath.moveTo(p.x, p.y); started = true }
                    else gratPath.lineTo(p.x, p.y)
                } else started = false
            }
            drawPath(gratPath, color = WorldMonitorColors.Graticule, style = Stroke(width = 1f))
        }
        for (lon in -150..180 step 30) {
            gratPath.reset()
            var started = false
            for (lat in -80..80 step 8) {
                val p = GlobeMath.project(lat.toDouble(), lon.toDouble(), centerLat, centerLon, radius, cx, cy)
                if (p.z > 0.0f) {
                    if (!started) { gratPath.moveTo(p.x, p.y); started = true }
                    else gratPath.lineTo(p.x, p.y)
                } else started = false
            }
            drawPath(gratPath, color = WorldMonitorColors.Graticule, style = Stroke(width = 1f))
        }

        // 5. Continent & country outlines
        val polyPath = Path()
        for (poly in polygons) {
            polyPath.reset()
            var visibleCount = 0
            var penDown = false
            for (pt in poly.points) {
                val p = GlobeMath.project(pt.lat, pt.lon, centerLat, centerLon, radius, cx, cy)
                if (p.z >= 0.02f) {
                    visibleCount++
                    if (!penDown) { polyPath.moveTo(p.x, p.y); penDown = true }
                    else polyPath.lineTo(p.x, p.y)
                } else {
                    penDown = false
                }
            }
            if (visibleCount >= 2) {
                val isSelectedPoly = selectedIso2 != null && poly.iso2 == selectedIso2
                drawPath(
                    path = polyPath,
                    color = if (isSelectedPoly) WorldMonitorColors.SelectedLand.copy(alpha = 0.8f)
                    else WorldMonitorColors.LandFill.copy(alpha = 0.86f)
                )
                drawPath(
                    path = polyPath,
                    color = if (isSelectedPoly) WorldMonitorColors.NeonCyan else WorldMonitorColors.LandStroke,
                    style = Stroke(
                        width = if (isSelectedPoly) 2.2f else 1.25f,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }

        // 6. Subtle rim highlight + shadow terminator
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.35f)
                ),
                center = Offset(cx - radius * 0.22f, cy - radius * 0.22f),
                radius = radius * 1.05f
            ),
            radius = radius,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = WorldMonitorColors.HighlightCyan.copy(alpha = 0.45f),
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = 1.6f)
        )

        // 7. Live color-coded pulsing pins with zoom-adaptive clustering
        val projected = GlobeMath.projectAndClusterPins(pins, centerLat, centerLon, radius, cx, cy, zoom)
        latestProjected = projected
        for (item in projected) {
            val isSelected = selectedIso2 != null && item.pin.country.iso2 == selectedIso2
            val pinColor = when (item.pin.urgency) {
                PinUrgency.DISASTER_ALERT -> WorldMonitorColors.PinDisaster
                PinUrgency.DEVELOPING_WEATHER -> WorldMonitorColors.PinDeveloping
                PinUrgency.TECH_ECONOMY -> WorldMonitorColors.PinTechEconomy
                PinUrgency.CONFIRMED_NEWS -> WorldMonitorColors.PinConfirmed
            }
            val pos = Offset(item.screenX, item.screenY)
            val baseDot = if (isSelected) 9.5f else if (item.clusterCount > 1) 8f else 6f

            // Pulsing halo ring
            val ringRadius = baseDot + (if (isSelected) 22f else 16f) * pulse
            drawCircle(
                color = pinColor.copy(alpha = (1f - pulse) * if (isSelected) 0.72f else 0.52f),
                radius = ringRadius,
                center = pos,
                style = Stroke(width = if (isSelected) 2.5f else 1.8f)
            )
            // Soft inner glow
            drawCircle(
                color = pinColor.copy(alpha = 0.32f),
                radius = baseDot * 1.85f,
                center = pos
            )
            // Solid core dot
            drawCircle(color = pinColor, radius = baseDot, center = pos)
            drawCircle(color = Color.White, radius = baseDot * 0.4f, center = pos)
        }
    }
}
