package com.example.feature.worldmonitor.globe

import com.example.feature.worldmonitor.model.GlobeCountryPin
import com.example.feature.worldmonitor.model.ProjectedPin
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

object GlobeMath {

    data class ProjectedPoint(val x: Float, val y: Float, val z: Float)

    /**
     * Orthographic 3D projection of (lat, lon) onto a sphere rotated by (centerLat, centerLon).
     * Positive z faces the viewer; z < 0 is on the hidden hemisphere.
     */
    fun project(
        latDeg: Double,
        lonDeg: Double,
        centerLatDeg: Double,
        centerLonDeg: Double,
        radius: Float,
        cx: Float,
        cy: Float
    ): ProjectedPoint {
        val phi = latDeg * PI / 180.0
        val lam = lonDeg * PI / 180.0
        val phi0 = centerLatDeg * PI / 180.0
        val lam0 = centerLonDeg * PI / 180.0
        val dLam = lam - lam0

        val cosPhi = cos(phi)
        val sinPhi = sin(phi)
        val cosPhi0 = cos(phi0)
        val sinPhi0 = sin(phi0)

        val x = cosPhi * sin(dLam)
        val y = cosPhi0 * sinPhi - sinPhi0 * cosPhi * cos(dLam)
        val z = sinPhi0 * sinPhi + cosPhi0 * cosPhi * cos(dLam)

        return ProjectedPoint(
            x = cx + (x * radius).toFloat(),
            y = cy - (y * radius).toFloat(),
            z = z.toFloat()
        )
    }

    /**
     * Normalizes longitude delta to [-180, 180] for smooth camera transitions.
     */
    fun shortestLonDelta(fromDeg: Double, toDeg: Double): Double {
        var delta = (toDeg - fromDeg) % 360.0
        if (delta > 180.0) delta -= 360.0
        if (delta < -180.0) delta += 360.0
        return delta
    }

    fun normalizeLon(lon: Double): Double {
        var v = ((lon + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
        if (v == -180.0) v = 180.0
        return v
    }

    /**
     * Zoom-adaptive pin clustering so markers never overlap into clutter when zoomed out.
     * Always keeps the highest urgency pin as cluster representative.
     */
    fun projectAndClusterPins(
        pins: List<GlobeCountryPin>,
        centerLat: Double,
        centerLon: Double,
        radius: Float,
        cx: Float,
        cy: Float,
        zoom: Float
    ): List<ProjectedPin> {
        val visible = pins.mapNotNull { pin ->
            val p = project(pin.country.lat, pin.country.lon, centerLat, centerLon, radius, cx, cy)
            if (p.z > 0.08f) ProjectedPin(pin, p.x, p.y, p.z, clusterCount = 1) else null
        }.sortedWith(compareByDescending<ProjectedPin> { it.pin.urgency.priority }.thenByDescending { it.pin.newsCount + it.pin.alertCount })

        val clusterRadiusPx = when {
            zoom < 1.15f -> 46f
            zoom < 1.6f -> 28f
            else -> 16f
        }
        val clustered = mutableListOf<ProjectedPin>()
        for (candidate in visible) {
            val existingIdx = clustered.indexOfFirst { other ->
                hypot(candidate.screenX - other.screenX, candidate.screenY - other.screenY) < clusterRadiusPx
            }
            if (existingIdx == -1) {
                clustered.add(candidate)
            } else {
                val prev = clustered[existingIdx]
                clustered[existingIdx] = prev.copy(clusterCount = prev.clusterCount + 1)
            }
        }
        return clustered
    }
}
