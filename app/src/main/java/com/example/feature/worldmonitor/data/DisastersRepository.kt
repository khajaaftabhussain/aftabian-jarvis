package com.example.feature.worldmonitor.data

import com.example.feature.worldmonitor.model.AlertSeverity
import com.example.feature.worldmonitor.model.DisasterAlert
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Fetches REAL authoritative disaster & hazard alerts with zero API keys:
 * 1. USGS Earthquake Hazards GeoJSON feed (4.5+ day / significant)
 * 2. NASA EONET v3 open natural events (storms, wildfires, volcanoes, floods)
 */
class DisastersRepository(
    private val directory: CountryDirectory,
    private val cache: WorldMonitorCache
) {
    companion object {
        private const val USGS_URL = "https://earthquake.usgs.gov/earthquakes/feed/v1.0/summary/4.5_day.geojson"
        private const val EONET_URL = "https://eonet.gsfc.nasa.gov/api/v3/events?status=open&limit=40"
        private const val TIMEOUT_MS = 10_000
    }

    data class FetchOutcome(
        val alerts: List<DisasterAlert>,
        val fromCache: Boolean,
        val error: String? = null
    )

    suspend fun loadAlerts(forceRefresh: Boolean = false): FetchOutcome = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            val cached = cache.readDisasters()
            if (cached != null && (System.currentTimeMillis() - cached.savedAtMs) < 10 * 60_000L) {
                val parsed = decodeCache(cached.json)
                if (parsed.isNotEmpty()) {
                    return@withContext FetchOutcome(parsed, fromCache = true)
                }
            }
        }

        val combined = mutableListOf<DisasterAlert>()
        val errors = mutableListOf<String>()

        runCatching { fetchUsgs() }
            .onSuccess { combined.addAll(it) }
            .onFailure { errors.add("USGS: ${it.localizedMessage ?: "unreachable"}") }

        runCatching { fetchNasaEonet() }
            .onSuccess { combined.addAll(it) }
            .onFailure { errors.add("NASA EONET: ${it.localizedMessage ?: "unreachable"}") }

        val deduped = combined
            .distinctBy { "${it.source}:${it.title.lowercase()}" }
            .sortedWith(compareByDescending<DisasterAlert> { it.severity.rank }.thenByDescending { it.timestampMs })
            .take(60)

        if (deduped.isNotEmpty()) {
            cache.saveDisasters(encodeCache(deduped))
            FetchOutcome(
                alerts = deduped,
                fromCache = false,
                error = errors.takeIf { it.isNotEmpty() }?.joinToString(" • ")
            )
        } else {
            val fallback = cache.readDisasters()?.let { decodeCache(it.json) }.orEmpty()
            FetchOutcome(
                alerts = fallback,
                fromCache = fallback.isNotEmpty(),
                error = errors.joinToString(" • ").ifBlank { "No live hazard data available right now." }
            )
        }
    }

    private fun fetchUsgs(): List<DisasterAlert> {
        val json = JSONObject(httpGet(USGS_URL))
        val features = json.optJSONArray("features") ?: return emptyList()
        val fmt = utcFormat()
        return buildList {
            for (i in 0 until features.length()) {
                val f = features.optJSONObject(i) ?: continue
                val props = f.optJSONObject("properties") ?: continue
                val geom = f.optJSONObject("geometry") ?: continue
                val coords = geom.optJSONArray("coordinates") ?: continue
                if (coords.length() < 2) continue
                val lon = coords.optDouble(0, 0.0)
                val lat = coords.optDouble(1, 0.0)
                val mag = props.optDouble("mag", 0.0)
                val place = props.optString("place", "Open Ocean").trim()
                val timeMs = props.optLong("time", System.currentTimeMillis())
                val tsunami = props.optInt("tsunami", 0) == 1
                val url = props.optString("url", "https://earthquake.usgs.gov/")
                val severity = when {
                    tsunami || mag >= 6.5 -> AlertSeverity.CRITICAL
                    mag >= 5.5 -> AlertSeverity.WARNING
                    else -> AlertSeverity.ADVISORY
                }
                val country = directory.findByNameOrAlias(place)
                    ?: directory.nearestCountry(lat, lon, maxDegDistance = 18.0)

                add(
                    DisasterAlert(
                        id = "usgs_${f.optString("id", "$i")}",
                        title = "M${String.format(Locale.US, "%.1f", mag)} Earthquake${if (tsunami) " • Tsunami Watch" else ""}",
                        category = "Earthquake",
                        locationLabel = place,
                        countryIso2 = country?.iso2,
                        lat = lat,
                        lon = lon,
                        severity = severity,
                        updatedLabel = fmt.format(Date(timeMs)),
                        timestampMs = timeMs,
                        source = "USGS",
                        url = url
                    )
                )
            }
        }
    }

    private fun fetchNasaEonet(): List<DisasterAlert> {
        val json = JSONObject(httpGet(EONET_URL))
        val events = json.optJSONArray("events") ?: return emptyList()
        val isoParser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val outFmt = utcFormat()
        return buildList {
            for (i in 0 until events.length()) {
                val ev = events.optJSONObject(i) ?: continue
                val title = ev.optString("title").trim()
                if (title.isEmpty()) continue
                val cats = ev.optJSONArray("categories")
                val catTitle = cats?.optJSONObject(0)?.optString("title", "Hazard") ?: "Hazard"
                val geoms = ev.optJSONArray("geometry") ?: continue
                if (geoms.length() == 0) continue
                val latest = geoms.optJSONObject(geoms.length() - 1) ?: continue
                val coords = latest.optJSONArray("coordinates") ?: continue
                if (coords.length() < 2) continue
                val lon = coords.optDouble(0, Double.NaN)
                val lat = coords.optDouble(1, Double.NaN)
                if (lon.isNaN() || lat.isNaN()) continue
                val dateStr = latest.optString("date", "")
                val ts = runCatching { isoParser.parse(dateStr)?.time }.getOrNull() ?: System.currentTimeMillis()
                val sources = ev.optJSONArray("sources")
                val sourceUrl = sources?.optJSONObject(0)?.optString("url")
                    ?: ev.optString("link", "https://eonet.gsfc.nasa.gov/")
                val severity = when {
                    catTitle.contains("Volcano", true) || catTitle.contains("Storm", true) -> AlertSeverity.WARNING
                    catTitle.contains("Wildfire", true) || catTitle.contains("Flood", true) -> AlertSeverity.ADVISORY
                    else -> AlertSeverity.INFO
                }
                val country = directory.findByNameOrAlias(title)
                    ?: directory.nearestCountry(lat, lon, maxDegDistance = 20.0)
                add(
                    DisasterAlert(
                        id = "eonet_${ev.optString("id", "$i")}",
                        title = title,
                        category = catTitle,
                        locationLabel = country?.name ?: "${String.format(Locale.US, "%.1f", lat)}, ${String.format(Locale.US, "%.1f", lon)}",
                        countryIso2 = country?.iso2,
                        lat = lat,
                        lon = lon,
                        severity = severity,
                        updatedLabel = outFmt.format(Date(ts)),
                        timestampMs = ts,
                        source = "NASA EONET",
                        url = sourceUrl
                    )
                )
            }
        }
    }

    private fun encodeCache(alerts: List<DisasterAlert>): String {
        val arr = JSONArray()
        alerts.forEach { a ->
            arr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("title", a.title)
                    put("category", a.category)
                    put("locationLabel", a.locationLabel)
                    put("countryIso2", a.countryIso2 ?: "")
                    put("lat", a.lat)
                    put("lon", a.lon)
                    put("severity", a.severity.name)
                    put("updatedLabel", a.updatedLabel)
                    put("timestampMs", a.timestampMs)
                    put("source", a.source)
                    put("url", a.url)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeCache(raw: String): List<DisasterAlert> = runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    DisasterAlert(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        category = o.optString("category"),
                        locationLabel = o.optString("locationLabel"),
                        countryIso2 = o.optString("countryIso2").ifBlank { null },
                        lat = o.optDouble("lat"),
                        lon = o.optDouble("lon"),
                        severity = runCatching { AlertSeverity.valueOf(o.optString("severity")) }.getOrDefault(AlertSeverity.INFO),
                        updatedLabel = o.optString("updatedLabel"),
                        timestampMs = o.optLong("timestampMs"),
                        source = o.optString("source"),
                        url = o.optString("url")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    private fun utcFormat() = SimpleDateFormat("MMM d, HH:mm 'UTC'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "AftabianJarvisAndroid/1.0")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) throw IllegalStateException("HTTP $code")
            body
        } finally {
            conn.disconnect()
        }
    }
}
