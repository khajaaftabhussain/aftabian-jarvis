package com.example.core

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.example.data.model.WeatherEffect
import com.example.data.model.WeatherReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale

object WeatherService {
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 12_000

    /**
     * Fetches live weather from Open-Meteo (geocoding + forecast API, no API key required).
     * Automatically retries with the primary city name if a comma-separated query like
     * "Kochi, Kerala" yields no exact geocoding hit.
     */
    suspend fun fetchWeatherByCity(rawQuery: String): Result<WeatherReport> = withContext(Dispatchers.IO) {
        val cleaned = rawQuery.trim()
        if (cleaned.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Please enter a city name."))
        }
        runCatching {
            val geo = geocodeCity(cleaned)
                ?: cleaned.substringBefore(',').trim().takeIf { it.isNotEmpty() && !it.equals(cleaned, ignoreCase = true) }
                    ?.let { geocodeCity(it) }
                ?: throw IllegalStateException("Could not find \"$cleaned\". Try another city name.")

            val report = fetchForecast(
                latitude = geo.latitude,
                longitude = geo.longitude,
                city = geo.name,
                region = geo.admin1,
                country = geo.country
            )
            report
        }
    }

    suspend fun fetchWeatherByCoordinates(
        latitude: Double,
        longitude: Double,
        cityLabel: String = "Current Location",
        regionLabel: String = "",
        countryLabel: String = ""
    ): Result<WeatherReport> = withContext(Dispatchers.IO) {
        runCatching {
            fetchForecast(
                latitude = latitude,
                longitude = longitude,
                city = cityLabel,
                region = regionLabel,
                country = countryLabel
            )
        }
    }

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    fun getLastKnownCoordinates(context: Context): Pair<Double, Double>? {
        if (!hasLocationPermission(context)) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: Location? = null
        for (provider in providers) {
            val loc = runCatching { manager.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (best == null || loc.time > best.time) {
                best = loc
            }
        }
        return best?.let { it.latitude to it.longitude }
    }

    private data class GeoPlace(
        val name: String,
        val admin1: String,
        val country: String,
        val latitude: Double,
        val longitude: Double
    )

    private fun geocodeCity(query: String): GeoPlace? {
        val encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json"
        val json = httpGetJson(url)
        val results = json.optJSONArray("results") ?: return null
        if (results.length() == 0) return null
        val first = results.getJSONObject(0)
        return GeoPlace(
            name = first.optString("name").ifBlank { query },
            admin1 = first.optString("admin1"),
            country = first.optString("country"),
            latitude = first.getDouble("latitude"),
            longitude = first.getDouble("longitude")
        )
    }

    private fun fetchForecast(
        latitude: Double,
        longitude: Double,
        city: String,
        region: String,
        country: String
    ): WeatherReport {
        val latStr = String.format(Locale.US, "%.4f", latitude)
        val lonStr = String.format(Locale.US, "%.4f", longitude)
        val url = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$latStr&longitude=$lonStr" +
            "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m" +
            "&timezone=auto"
        val json = httpGetJson(url)
        val current = json.optJSONObject("current")
            ?: throw IllegalStateException("Weather data unavailable right now.")

        val tempC = current.optDouble("temperature_2m", 0.0)
        val feelsLikeC = current.optDouble("apparent_temperature", tempC)
        val humidity = current.optInt("relative_humidity_2m", 0)
        val windKmh = current.optDouble("wind_speed_10m", 0.0)
        val code = current.optInt("weather_code", 0)
        val isDay = current.optInt("is_day", 1) == 1
        val localTimeIso = current.optString("time", "")

        val (effect, conditionLabel) = mapWmoToEffect(code, tempC)
        return WeatherReport(
            city = city,
            region = region,
            country = country,
            temperatureC = tempC,
            feelsLikeC = feelsLikeC,
            humidityPercent = humidity,
            windKmh = windKmh,
            weatherCode = code,
            conditionLabel = conditionLabel,
            isDay = isDay,
            localTimeIso = localTimeIso,
            effect = effect
        )
    }

    fun mapWmoToEffect(weatherCode: Int, temperatureC: Double): Pair<WeatherEffect, String> {
        return when (weatherCode) {
            95, 96, 99 -> WeatherEffect.STORM to when (weatherCode) {
                96, 99 -> "Thunderstorm with hail"
                else -> "Thunderstorm"
            }
            71, 73, 75, 77, 85, 86 -> WeatherEffect.SNOW to when (weatherCode) {
                75, 86 -> "Heavy snow"
                77 -> "Snow grains"
                else -> "Snowfall"
            }
            61, 63, 65, 66, 67, 80, 81, 82 -> WeatherEffect.RAIN to when (weatherCode) {
                65, 82 -> "Heavy rain"
                66, 67 -> "Freezing rain"
                63, 81 -> "Moderate rain"
                else -> "Rain showers"
            }
            51, 53, 55, 56, 57 -> WeatherEffect.DRIZZLE to when (weatherCode) {
                55 -> "Dense drizzle"
                56, 57 -> "Freezing drizzle"
                else -> "Light drizzle"
            }
            45, 48 -> {
                val eff = if (temperatureC <= 2.0) WeatherEffect.COLD else WeatherEffect.MIST
                eff to if (weatherCode == 48) "Rime fog" else "Mist & fog"
            }
            2, 3 -> {
                val eff = if (temperatureC <= 2.0) WeatherEffect.COLD else WeatherEffect.CLOUDY
                eff to if (weatherCode == 2) "Partly cloudy" else "Overcast"
            }
            0, 1 -> {
                val eff = if (temperatureC <= 3.0) WeatherEffect.COLD else WeatherEffect.SUNNY
                val label = when {
                    temperatureC <= 3.0 -> "Crisp & cold"
                    weatherCode == 0 -> "Clear sky"
                    else -> "Mostly sunny"
                }
                eff to label
            }
            else -> {
                if (temperatureC <= 2.0) WeatherEffect.COLD to "Cold conditions"
                else WeatherEffect.CLOUDY to "Variable clouds"
            }
        }
    }

    private fun httpGetJson(urlString: String): JSONObject {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "AftabianJarvisAndroid/1.0")
        }
        return try {
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("Weather service returned HTTP $code.")
            }
            JSONObject(body)
        } finally {
            connection.disconnect()
        }
    }
}
