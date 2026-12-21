package com.example.feature.worldmonitor.ui

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.feature.worldmonitor.data.CountryDirectory
import com.example.feature.worldmonitor.data.CountryIntelRepository
import com.example.feature.worldmonitor.data.DisastersRepository
import com.example.feature.worldmonitor.data.WorldMonitorCache
import com.example.feature.worldmonitor.data.WorldNewsRepository
import com.example.feature.worldmonitor.model.AlertSeverity
import com.example.feature.worldmonitor.model.CountryEntry
import com.example.feature.worldmonitor.model.CountryIntelState
import com.example.feature.worldmonitor.model.DisasterAlert
import com.example.feature.worldmonitor.model.GlobeCountryPin
import com.example.feature.worldmonitor.model.LatLon
import com.example.feature.worldmonitor.model.MonitorCategory
import com.example.feature.worldmonitor.model.NewsArticle
import com.example.feature.worldmonitor.model.PinUrgency
import com.example.feature.worldmonitor.model.VerificationStatus
import com.example.feature.worldmonitor.model.WorldPolygon
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class WorldMonitorUiState(
    val polygons: List<WorldPolygon> = emptyList(),
    val allNews: List<NewsArticle> = emptyList(),
    val allAlerts: List<DisasterAlert> = emptyList(),
    val pins: List<GlobeCountryPin> = emptyList(),
    val selectedCategory: MonitorCategory = MonitorCategory.ALL,
    val selectedContinent: String? = null,
    val searchQuery: String = "",
    val searchSuggestions: List<CountryEntry> = emptyList(),
    val selectedCountry: CountryEntry? = null,
    val countryIntel: CountryIntelState? = null,
    val flyToTarget: LatLon? = null,
    val isPanelExpanded: Boolean = false,
    val use2DFallback: Boolean = false,
    val globeZoom: Float = 1.0f,
    val isRefreshing: Boolean = false,
    val isFromCache: Boolean = false,
    val lastUpdatedLabel: String = "Connecting...",
    val errorBanner: String? = null
) {
    val activePins: List<GlobeCountryPin>
        get() = pins.filter { pin ->
            val catOk = selectedCategory == MonitorCategory.ALL ||
                selectedCategory in pin.matchingCategories ||
                (selectedCategory == MonitorCategory.DISASTERS && pin.alertCount > 0)
            val contOk = selectedContinent == null || pin.country.continent == selectedContinent
            catOk && contOk
        }

    val selectedPin: GlobeCountryPin?
        get() = selectedCountry?.let { sel -> pins.firstOrNull { it.country.iso2 == sel.iso2 } }

    val selectedCountryNews: List<NewsArticle>
        get() = selectedCountry?.let { sel ->
            allNews.filter { it.countryIso2 == sel.iso2 }
        }.orEmpty()

    val selectedCountryAlerts: List<DisasterAlert>
        get() = selectedCountry?.let { sel ->
            allAlerts.filter { it.countryIso2 == sel.iso2 }
        }.orEmpty()

    val tickerHeadlines: List<String>
        get() {
            val alertLines = allAlerts.take(4).map { "⚠ ${it.source}: ${it.title} — ${it.locationLabel}" }
            val newsLines = allNews.take(10).map { "${it.source}: ${it.title}" }
            return (alertLines + newsLines).ifEmpty { listOf("Waiting for live global news and hazard feeds...") }
        }
}

class WorldMonitorViewModel(appContext: Context) : ViewModel() {

    private val directory = CountryDirectory(appContext.applicationContext)
    private val cache = WorldMonitorCache(appContext.applicationContext)
    private val newsRepo = WorldNewsRepository(directory, cache)
    private val disastersRepo = DisastersRepository(directory, cache)
    private val intelRepo = CountryIntelRepository()

    private val _uiState = MutableStateFlow(
        WorldMonitorUiState(polygons = directory.polygons)
    )
    val uiState: StateFlow<WorldMonitorUiState> = _uiState.asStateFlow()

    init {
        refreshAll(forceRefresh = false)
    }

    fun refreshAll(forceRefresh: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, errorBanner = null) }
            val newsDef = async { newsRepo.loadNews(forceRefresh) }
            val alertsDef = async { disastersRepo.loadAlerts(forceRefresh) }
            val newsRes = newsDef.await()
            val alertsRes = alertsDef.await()

            val pins = buildCountryPins(newsRes.articles, alertsRes.alerts)
            val stamp = SimpleDateFormat("HH:mm", Locale.US).format(Date())
            val fromCache = newsRes.fromCache && alertsRes.fromCache
            val err = listOfNotNull(newsRes.error, alertsRes.error)
                .takeIf { it.isNotEmpty() }
                ?.joinToString(" • ")

            _uiState.update { state ->
                state.copy(
                    allNews = newsRes.articles,
                    allAlerts = alertsRes.alerts,
                    pins = pins,
                    isRefreshing = false,
                    isFromCache = fromCache,
                    lastUpdatedLabel = if (fromCache) "Cached • $stamp" else "Live • $stamp",
                    errorBanner = err
                )
            }
        }
    }

    fun selectCategory(category: MonitorCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun setZoom(zoom: Float) {
        _uiState.update { it.copy(globeZoom = zoom.coerceIn(0.78f, 2.8f)) }
    }

    fun toggle2DMode() {
        _uiState.update { it.copy(use2DFallback = !it.use2DFallback) }
    }

    fun force2DFallback() {
        _uiState.update { it.copy(use2DFallback = true) }
    }

    fun onSearchChange(query: String) {
        val matches = if (query.trim().length >= 2) directory.search(query).take(6) else emptyList()
        _uiState.update { it.copy(searchQuery = query, searchSuggestions = matches) }
    }

    fun selectCountry(country: CountryEntry, openFullPanel: Boolean = false) {
        _uiState.update { state ->
            state.copy(
                selectedCountry = country,
                flyToTarget = LatLon(country.lat, country.lon),
                searchQuery = "",
                searchSuggestions = emptyList(),
                isPanelExpanded = openFullPanel || state.isPanelExpanded,
                countryIntel = CountryIntelState(
                    country = country,
                    isLoadingProfile = true,
                    isLoadingWeather = true
                )
            )
        }
        loadCountryIntel(country)
    }

    fun openCountryPanel() {
        val current = _uiState.value.selectedCountry ?: return
        _uiState.update { it.copy(isPanelExpanded = true) }
        if (_uiState.value.countryIntel?.profile == null) {
            loadCountryIntel(current)
        }
    }

    fun closeCountryPanel() {
        _uiState.update { it.copy(isPanelExpanded = false) }
    }

    fun clearSelection() {
        _uiState.update {
            it.copy(
                selectedCountry = null,
                isPanelExpanded = false,
                flyToTarget = null
            )
        }
    }

    private fun loadCountryIntel(country: CountryEntry) {
        viewModelScope.launch {
            val profileJob = async { intelRepo.fetchCountryProfile(country) }
            val weatherJob = async { intelRepo.fetchCountryWeather(country.lat, country.lon, country.iso2) }
            val pRes = profileJob.await()
            val wRes = weatherJob.await()

            _uiState.update { state ->
                if (state.selectedCountry?.iso2 != country.iso2) return@update state
                state.copy(
                    countryIntel = CountryIntelState(
                        country = country,
                        profile = pRes.getOrNull(),
                        weather = wRes.getOrNull(),
                        isLoadingProfile = false,
                        isLoadingWeather = false,
                        profileError = pRes.exceptionOrNull()?.localizedMessage,
                        weatherError = wRes.exceptionOrNull()?.localizedMessage
                    )
                )
            }
        }
    }

    /**
     * Groups REAL retrieved news & alerts by country ISO code.
     * Countries without real retrieved items NEVER receive fabricated pins.
     */
    private fun buildCountryPins(
        articles: List<NewsArticle>,
        alerts: List<DisasterAlert>
    ): List<GlobeCountryPin> {
        val newsByIso = articles.filter { !it.countryIso2.isNullOrBlank() }.groupBy { it.countryIso2!! }
        val alertsByIso = alerts.filter { !it.countryIso2.isNullOrBlank() }.groupBy { it.countryIso2!! }
        val allIsos = (newsByIso.keys + alertsByIso.keys)

        return allIsos.mapNotNull { iso ->
            val country = directory.findByIso2(iso) ?: return@mapNotNull null
            val cNews = newsByIso[iso].orEmpty()
            val cAlerts = alertsByIso[iso].orEmpty()
            if (cNews.isEmpty() && cAlerts.isEmpty()) return@mapNotNull null

            val topAlert = cAlerts.maxByOrNull { it.severity.rank }
            val topNews = cNews.maxByOrNull { it.timestampMs }

            val headline = topAlert?.let { "${it.title} (${it.source})" }
                ?: topNews?.title
                ?: "${cNews.size} active report(s)"

            val verification = when {
                topAlert != null -> VerificationStatus.CONFIRMED
                topNews != null -> topNews.verification
                else -> VerificationStatus.UNVERIFIED
            }

            val urgency = when {
                topAlert != null && topAlert.severity.rank >= AlertSeverity.WARNING.rank -> PinUrgency.DISASTER_ALERT
                topAlert != null -> PinUrgency.DISASTER_ALERT
                cNews.any { it.verification == VerificationStatus.DEVELOPING } -> PinUrgency.DEVELOPING_WEATHER
                cNews.any { it.category in setOf(MonitorCategory.TECH, MonitorCategory.SCIENCE, MonitorCategory.ECONOMY) } -> PinUrgency.TECH_ECONOMY
                else -> PinUrgency.CONFIRMED_NEWS
            }

            val cats = buildSet {
                cNews.forEach { add(it.category) }
                if (cAlerts.isNotEmpty()) add(MonitorCategory.DISASTERS)
                if (cNews.isNotEmpty()) add(MonitorCategory.TOP_NEWS)
            }

            GlobeCountryPin(
                country = country,
                headlineSummary = headline,
                verification = verification,
                urgency = urgency,
                activeAlertLabel = topAlert?.let { "${it.category} • ${it.severity.label}" },
                newsCount = cNews.size,
                alertCount = cAlerts.size,
                matchingCategories = cats
            )
        }.sortedByDescending { it.urgency.priority }
    }
}
