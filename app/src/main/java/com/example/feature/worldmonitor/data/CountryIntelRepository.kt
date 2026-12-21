package com.example.feature.worldmonitor.data

import com.example.feature.worldmonitor.model.CountryEntry
import com.example.feature.worldmonitor.model.CountryProfile
import com.example.feature.worldmonitor.model.MonitorWeather
import com.example.feature.worldmonitor.model.MonitorWeatherDay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Isolated per-country metadata (REST Countries v3.1) and weather forecast (Open-Meteo).
 * Uses its own memory cache and never touches existing WeatherService.kt.
 */
class CountryIntelRepository {

    private val profileCache = mutableMapOf<String, CountryProfile>()
    private val weatherCache = mutableMapOf<String, Pair<Long, MonitorWeather>>()

    suspend fun fetchCountryProfile(country: CountryEntry): Result<CountryProfile> = withContext(Dispatchers.IO) {
        profileCache[country.iso2]?.let { return@withContext Result.success(it) }
        runCatching {
            val url = "https://restcountries.com/v3.1/alpha/${country.iso2}?fields=name,capital,population,region,languages,currencies,flag,latlng"
            val raw = httpGet(url)
            val obj = if (raw.trimStart().startsWith("[")) JSONArray(raw).getJSONObject(0) else JSONObject(raw)
            val nameObj = obj.optJSONObject("name")
            val commonName = nameObj?.optString("common")?.ifBlank { country.name } ?: country.name
            val capitalArr = obj.optJSONArray("capital")
            val capital = capitalArr?.optString(0)?.ifBlank { "—" } ?: "—"
            val region = obj.optString("region").ifBlank { country.continent }
            val population = if (obj.has("population")) obj.optLong("population") else null
            val langsObj = obj.optJSONObject("languages")
            val languages = buildList {
                langsObj?.keys()?.forEach { key ->
                    val v = langsObj.optString(key).trim()
                    if (v.isNotEmpty()) add(v)
                }
            }
            val currObj = obj.optJSONObject("currencies")
            val currencyLabel = currObj?.keys()?.asSequence()?.firstOrNull()?.let { code ->
                val c = currObj.optJSONObject(code)
                val sym = c?.optString("symbol").orEmpty()
                val nm = c?.optString("name").orEmpty()
                "$code ${if (sym.isNotBlank()) "($sym) " else ""}$nm".trim()
            } ?: "—"

            val profile = CountryProfile(
                iso2 = country.iso2,
                name = commonName,
                flagEmoji = obj.optString("flag").ifBlank { country.flagEmoji },
                capital = capital,
                continent = region,
                population = population,
                populationSource = "REST Countries v3.1 (live)",
                languages = languages.take(5),
                currency = currencyLabel,
                lat = country.lat,
                lon = country.lon
            )
            profileCache[country.iso2] = profile
            profile
        }
    }

    suspend fun fetchCountryWeather(lat: Double, lon: Double, iso2: String): Result<MonitorWeather> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        weatherCache[iso2]?.let { (ts, cached) ->
            if (now - ts < 10 * 60_000L) return@withContext Result.success(cached)
        }
        runCatching {
            val latStr = String.format(Locale.US, "%.4f", lat)
            val lonStr = String.format(Locale.US, "%.4f", lon)
            val url = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$latStr&longitude=$lonStr" +
                "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min" +
                "&forecast_days=4&timezone=auto"
            val root = JSONObject(httpGet(url))
            val cur = root.optJSONObject("current") ?: throw IllegalStateException("Weather unavailable.")
            val code = cur.optInt("weather_code", 0)
            val wind = cur.optDouble("wind_speed_10m", 0.0)
            val cond = wmoLabel(code)
            val warning = severeWarningFor(code, wind)

            val daily = root.optJSONObject("daily")
            val days = buildList {
                if (daily != null) {
                    val dates = daily.optJSONArray("time")
                    val maxArr = daily.optJSONArray("temperature_2m_max")
                    val minArr = daily.optJSONArray("temperature_2m_min")
                    val codes = daily.optJSONArray("weather_code")
                    val count = dates?.length() ?: 0
                    for (i in 0 until count.coerceAtMost(4)) {
                        val dc = codes?.optInt(i, 0) ?: 0
                        add(
                            MonitorWeatherDay(
                                dateLabel = dates?.optString(i).orEmpty(),
                                maxC = maxArr?.optDouble(i, 0.0) ?: 0.0,
                                minC = minArr?.optDouble(i, 0.0) ?: 0.0,
                                condition = wmoLabel(dc),
                                warning = severeWarningFor(dc, 0.0)
                            )
                        )
                    }
                }
            }

            val weather = MonitorWeather(
                tempC = cur.optDouble("temperature_2m", 0.0),
                humidityPercent = cur.optInt("relative_humidity_2m", 0),
                windKmh = wind,
                condition = cond,
                severeWarning = warning,
                updatedLabel = cur.optString("time", "Just now").replace("T", " "),
                forecast = days
            )
            weatherCache[iso2] = now to weather
            weather
        }
    }

    private fun wmoLabel(code: Int): String = when (code) {
        0 -> "Clear sky"
        1, 2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog / Mist"
        51, 53, 55, 56, 57 -> "Drizzle"
        61, 63, 65, 66, 67 -> "Rain"
        71, 73, 75, 77, 85, 86 -> "Snow"
        80, 81, 82 -> "Rain showers"
        95 -> "Thunderstorm"
        96, 99 -> "Severe hailstorm"
        else -> "Variable conditions"
    }

    private fun severeWarningFor(code: Int, windKmh: Double): String? = when {
        code in listOf(96, 99) -> "Severe thunderstorm / hail warning"
        code == 95 -> "Thunderstorm advisory"
        code == 65 || code == 82 -> "Heavy rain advisory"
        code == 75 || code == 86 -> "Heavy snowfall advisory"
        windKmh >= 60.0 -> "High wind warning (${windKmh.toInt()} km/h)"
        else -> null
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 9_000
            readTimeout = 11_000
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
