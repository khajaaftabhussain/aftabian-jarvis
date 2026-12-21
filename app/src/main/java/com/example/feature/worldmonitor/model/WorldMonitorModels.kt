package com.example.feature.worldmonitor.model

import androidx.compose.runtime.Immutable

enum class MonitorCategory(val id: String, val label: String) {
    ALL("all", "All"),
    TOP_NEWS("top_news", "Top News"),
    DISASTERS("disasters", "Disasters"),
    TECH("tech", "Tech"),
    ECONOMY("economy", "Economy"),
    SPORTS("sports", "Sports"),
    POLITICS("politics", "Politics"),
    SCIENCE("science", "Science"),
    ENVIRONMENT("environment", "Environment"),
    RELATIONS("relations", "World Affairs")
}

enum class VerificationStatus(val label: String) {
    CONFIRMED("Confirmed"),
    DEVELOPING("Developing"),
    UNVERIFIED("Unverified")
}

enum class AlertSeverity(val label: String, val rank: Int) {
    INFO("Info", 1),
    ADVISORY("Advisory", 2),
    WARNING("Warning", 3),
    CRITICAL("Critical", 4)
}

@Immutable
data class LatLon(val lat: Double, val lon: Double)

@Immutable
data class WorldPolygon(
    val id: String,
    val name: String,
    val iso2: String?,
    val points: List<LatLon>
)

@Immutable
data class CountryEntry(
    val iso2: String,
    val name: String,
    val continent: String,
    val flagEmoji: String,
    val lat: Double,
    val lon: Double,
    val aliases: List<String> = emptyList()
)

@Immutable
data class NewsArticle(
    val id: String,
    val title: String,
    val summary: String,
    val source: String,
    val publishedLabel: String,
    val timestampMs: Long,
    val url: String,
    val category: MonitorCategory,
    val countryIso2: String?,
    val continent: String?,
    val verification: VerificationStatus
)

@Immutable
data class DisasterAlert(
    val id: String,
    val title: String,
    val category: String,
    val locationLabel: String,
    val countryIso2: String?,
    val lat: Double,
    val lon: Double,
    val severity: AlertSeverity,
    val updatedLabel: String,
    val timestampMs: Long,
    val source: String,
    val url: String
)

@Immutable
data class MonitorWeatherDay(
    val dateLabel: String,
    val maxC: Double,
    val minC: Double,
    val condition: String,
    val warning: String?
)

@Immutable
data class MonitorWeather(
    val tempC: Double,
    val humidityPercent: Int,
    val windKmh: Double,
    val condition: String,
    val severeWarning: String?,
    val updatedLabel: String,
    val forecast: List<MonitorWeatherDay>
)

@Immutable
data class CountryProfile(
    val iso2: String,
    val name: String,
    val flagEmoji: String,
    val capital: String,
    val continent: String,
    val population: Long?,
    val populationSource: String,
    val languages: List<String>,
    val currency: String,
    val lat: Double,
    val lon: Double
)

@Immutable
data class CountryIntelState(
    val country: CountryEntry,
    val profile: CountryProfile? = null,
    val weather: MonitorWeather? = null,
    val isLoadingProfile: Boolean = false,
    val isLoadingWeather: Boolean = false,
    val profileError: String? = null,
    val weatherError: String? = null
)

enum class PinUrgency(val priority: Int) {
    CONFIRMED_NEWS(1),
    TECH_ECONOMY(2),
    DEVELOPING_WEATHER(3),
    DISASTER_ALERT(4)
}

@Immutable
data class GlobeCountryPin(
    val country: CountryEntry,
    val headlineSummary: String,
    val verification: VerificationStatus,
    val urgency: PinUrgency,
    val activeAlertLabel: String?,
    val newsCount: Int,
    val alertCount: Int,
    val matchingCategories: Set<MonitorCategory>
)

@Immutable
data class ProjectedPin(
    val pin: GlobeCountryPin,
    val screenX: Float,
    val screenY: Float,
    val depthZ: Float,
    val clusterCount: Int = 1
)
