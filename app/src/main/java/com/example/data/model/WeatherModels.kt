package com.example.data.model

import androidx.compose.runtime.Immutable

enum class WeatherEffect(val id: String, val label: String) {
    RAIN("rain", "Rain"),
    DRIZZLE("drizzle", "Drizzle"),
    STORM("storm", "Storm"),
    SUNNY("sunny", "Sunny"),
    CLOUDY("cloudy", "Cloudy"),
    SNOW("snow", "Snow"),
    COLD("cold", "Cold"),
    MIST("mist", "Mist");

    companion object {
        fun fromId(raw: String?): WeatherEffect =
            entries.firstOrNull { it.id.equals(raw, ignoreCase = true) } ?: CLOUDY
    }
}

@Immutable
data class WeatherReport(
    val city: String,
    val region: String = "",
    val country: String = "",
    val temperatureC: Double,
    val feelsLikeC: Double,
    val humidityPercent: Int,
    val windKmh: Double,
    val weatherCode: Int,
    val conditionLabel: String,
    val isDay: Boolean = true,
    val localTimeIso: String = "",
    val effect: WeatherEffect,
    val fetchedAt: Long = System.currentTimeMillis()
) {
    val locationSubtitle: String
        get() = listOf(region, country).filter { it.isNotBlank() }.joinToString(", ")

    val formattedLocalTime: String
        get() {
            val timePart = localTimeIso.substringAfter('T', missingDelimiterValue = "")
            if (timePart.length < 5) return "Live"
            val hour = timePart.substring(0, 2).toIntOrNull() ?: return timePart.take(5)
            val minute = timePart.substring(3, 5)
            val suffix = if (hour >= 12) "PM" else "AM"
            val hour12 = when {
                hour == 0 -> 12
                hour > 12 -> hour - 12
                else -> hour
            }
            return "$hour12:$minute $suffix"
        }
}
