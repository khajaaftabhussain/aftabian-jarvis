package com.example.feature.worldmonitor.globe

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import com.example.feature.worldmonitor.model.GlobeCountryPin
import com.example.feature.worldmonitor.model.PinUrgency
import com.example.feature.worldmonitor.model.WorldPolygon
import com.example.feature.worldmonitor.theme.WorldMonitorColors
import kotlin.math.hypot

/**
 * Optimized interactive 2D equirectangular map fallback using the same offline polygons
 * and live event pins. Never crashes if 3D rendering is toggled off or unavailable.
 */
@Composable
fun WorldMap2DFallback(
    polygons: List<WorldPolygon>,
    pins: List<GlobeCountryPin>,
    selectedIso2: String?,
    zoom: Float,
    onZoomChange: (Float) -> Unit,
    onSelectPin: (GlobeCountryPin, Offset) -> Unit,
    onClearSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var lastPinPoints by remember { mutableStateOf<List<Pair<GlobeCountryPin, Offset>>>(emptyList()) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    if (gestureZoom != 1f) {
                        onZoomChange((zoom * gestureZoom).coerceIn(1f, 3.2f))
                    }
                    panX = (panX + pan.x).coerceIn(-size.width * 0.6f * zoom, size.width * 0.6f * zoom)
                    panY = (panY + pan.y).coerceIn(-size.height * 0.45f * zoom, size.height * 0.45f * zoom)
                }
            }
            .pointerInput(pins) {
                detectTapGestures { tap ->
                    val hit = lastPinPoints.minByOrNull { (_, pos) -> hypot(pos.x - tap.x, pos.y - tap.y) }
                    if (hit != null && hypot(hit.second.x - tap.x, hit.second.y - tap.y) <= 44f) {
                        onSelectPin(hit.first, hit.second)
                    } else {
                        onClearSelection()
                    }
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val mapW = w * zoom
        val mapH = (w * 0.52f) * zoom
        val left = (w - mapW) / 2f + panX
        val top = (h - mapH) / 2f + panY

        fun toScreen(lat: Double, lon: Double): Offset {
            val sx = left + ((lon + 180.0) / 360.0 * mapW).toFloat()
            val sy = top + ((90.0 - lat) / 180.0 * mapH).toFloat()
            return Offset(sx, sy)
        }

        // Background grid
        drawRect(color = WorldMonitorColors.OceanDeep)
        for (lat in -60..60 step 30) {
            val y = toScreen(lat.toDouble(), 0.0).y
            drawLine(WorldMonitorColors.Graticule, Offset(left, y), Offset(left + mapW, y), strokeWidth = 1f)
        }
        for (lon in -180..180 step 30) {
            val x = toScreen(0.0, lon.toDouble()).x
            drawLine(WorldMonitorColors.Graticule, Offset(x, top), Offset(x, top + mapH), strokeWidth = 1f)
        }

        // Vector landmasses
        val path = Path()
        for (poly in polygons) {
            path.reset()
            poly.points.forEachIndexed { idx, pt ->
                val p = toScreen(pt.lat, pt.lon)
                if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            path.close()
            val selected = selectedIso2 != null && poly.iso2 == selectedIso2
            drawPath(path, color = if (selected) WorldMonitorColors.SelectedLand else WorldMonitorColors.LandFill)
            drawPath(
                path,
                color = if (selected) WorldMonitorColors.NeonCyan else WorldMonitorColors.LandStroke,
                style = Stroke(width = if (selected) 2f else 1.2f)
            )
        }

        // Event pins
        val pts = mutableListOf<Pair<GlobeCountryPin, Offset>>()
        for (pin in pins) {
            val pos = toScreen(pin.country.lat, pin.country.lon)
            pts.add(pin to pos)
            val color = when (pin.urgency) {
                PinUrgency.DISASTER_ALERT -> WorldMonitorColors.PinDisaster
                PinUrgency.DEVELOPING_WEATHER -> WorldMonitorColors.PinDeveloping
                PinUrgency.TECH_ECONOMY -> WorldMonitorColors.PinTechEconomy
                PinUrgency.CONFIRMED_NEWS -> WorldMonitorColors.PinConfirmed
            }
            val selected = selectedIso2 != null && pin.country.iso2 == selectedIso2
            val r = if (selected) 9f else 6f
            drawCircle(color.copy(alpha = 0.35f), radius = r * 2f, center = pos)
            drawCircle(color, radius = r, center = pos)
            drawCircle(Color.White, radius = r * 0.42f, center = pos)
        }
        lastPinPoints = pts
    }
}
