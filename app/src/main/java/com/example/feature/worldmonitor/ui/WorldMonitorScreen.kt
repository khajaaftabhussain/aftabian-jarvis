package com.example.feature.worldmonitor.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.feature.worldmonitor.globe.EarthGlobeCanvas
import com.example.feature.worldmonitor.globe.WorldMap2DFallback
import com.example.feature.worldmonitor.model.MonitorCategory
import com.example.feature.worldmonitor.theme.WorldMonitorColors
import kotlinx.coroutines.delay

@Composable
fun WorldMonitorScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val vm: WorldMonitorViewModel = viewModel(
        factory = viewModelFactory {
            initializer { WorldMonitorViewModel(context.applicationContext) }
        }
    )
    val state by vm.uiState.collectAsStateWithLifecycle()

    var showSearch by remember { mutableStateOf(false) }
    var selectedPinScreenPos by remember { mutableStateOf<Offset?>(null) }
    var tickerIndex by remember { mutableIntStateOf(0) }

    val tickerItems = state.tickerHeadlines
    LaunchedEffect(tickerItems) {
        while (true) {
            delay(4500L)
            if (tickerItems.isNotEmpty()) {
                tickerIndex = (tickerIndex + 1) % tickerItems.size
            }
        }
    }

    BackHandler(onBack = {
        if (state.isPanelExpanded) vm.closeCountryPanel() else onClose()
    })

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(WorldMonitorColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Command Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(WorldMonitorColors.SurfaceSecondary)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onClose, modifier = Modifier.testTag("wm_back_btn")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to Tools", tint = WorldMonitorColors.TextPrimary)
                }
                Icon(Icons.Outlined.Public, contentDescription = null, tint = WorldMonitorColors.NeonCyan, modifier = Modifier.size(20.dp))
                Column {
                    Text(
                        text = "World Monitor",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = WorldMonitorColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = "${state.lastUpdatedLabel} • ${state.activePins.size} active",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (state.isFromCache) WorldMonitorColors.PinDeveloping else WorldMonitorColors.NeonCyan
                        )
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { showSearch = !showSearch }, modifier = Modifier.testTag("wm_search_toggle_btn")) {
                    Icon(Icons.Outlined.Search, contentDescription = "Search country", tint = WorldMonitorColors.TextPrimary)
                }
                IconButton(onClick = vm::toggle2DMode, modifier = Modifier.testTag("wm_toggle_3d_2d_btn")) {
                    Icon(
                        imageVector = if (state.use2DFallback) Icons.Outlined.Public else Icons.Outlined.Map,
                        contentDescription = if (state.use2DFallback) "Switch to 3D Globe" else "Switch to 2D Map",
                        tint = WorldMonitorColors.HighlightCyan
                    )
                }
                IconButton(onClick = { vm.refreshAll(true) }, enabled = !state.isRefreshing, modifier = Modifier.testTag("wm_refresh_btn")) {
                    if (state.isRefreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = WorldMonitorColors.NeonCyan)
                    } else {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh live feeds", tint = WorldMonitorColors.NeonCyan)
                    }
                }
            }
        }

        // Collapsible country search bar
        AnimatedVisibility(visible = showSearch) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WorldMonitorColors.SurfaceSecondary)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = vm::onSearchChange,
                    placeholder = { Text("Search country (e.g., India, Japan, USA, Saudi Arabia)", color = WorldMonitorColors.TextSecondary, style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = WorldMonitorColors.NeonCyan,
                        unfocusedBorderColor = WorldMonitorColors.Border,
                        focusedContainerColor = WorldMonitorColors.Background,
                        unfocusedContainerColor = WorldMonitorColors.Background,
                        focusedTextColor = WorldMonitorColors.TextPrimary,
                        unfocusedTextColor = WorldMonitorColors.TextPrimary,
                        cursorColor = WorldMonitorColors.NeonCyan
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("wm_country_search_input")
                )
                if (state.searchSuggestions.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.searchSuggestions.forEach { country ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(WorldMonitorColors.SurfaceElevated)
                                    .border(1.dp, WorldMonitorColors.NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(50))
                                    .clickable {
                                        showSearch = false
                                        vm.selectCountry(country, openFullPanel = false)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "${country.flagEmoji} ${country.name}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = WorldMonitorColors.TextPrimary)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Category Filter Bar
        val primaryFilters = listOf(
            MonitorCategory.ALL,
            MonitorCategory.TOP_NEWS,
            MonitorCategory.DISASTERS,
            MonitorCategory.TECH,
            MonitorCategory.ECONOMY,
            MonitorCategory.SPORTS
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(WorldMonitorColors.SurfaceSecondary)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            primaryFilters.forEach { cat ->
                val active = state.selectedCategory == cat
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(if (active) WorldMonitorColors.ElectricBlue.copy(alpha = 0.25f) else WorldMonitorColors.SurfaceElevated)
                        .border(1.dp, if (active) WorldMonitorColors.NeonCyan else WorldMonitorColors.Border, RoundedCornerShape(50))
                        .clickable { vm.selectCategory(cat) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("wm_filter_${cat.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = cat.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (active) WorldMonitorColors.NeonCyan else WorldMonitorColors.TextSecondary,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                        )
                    )
                }
            }
        }

        // Optional non-blocking API notice
        state.errorBanner?.let { err ->
            Text(
                text = err,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall.copy(color = WorldMonitorColors.PinDeveloping),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(WorldMonitorColors.PinDeveloping.copy(alpha = 0.1f))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }

        // Main Interactive 3D Globe / 2D Fallback
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (!state.use2DFallback) {
                EarthGlobeCanvas(
                    polygons = state.polygons,
                    pins = state.activePins,
                    selectedIso2 = state.selectedCountry?.iso2,
                    flyToTarget = state.flyToTarget,
                    zoom = state.globeZoom,
                    autoRotate = !state.isPanelExpanded,
                    onZoomChange = vm::setZoom,
                    onSelectPin = { pin, offset ->
                        selectedPinScreenPos = offset
                        vm.selectCountry(pin.country, openFullPanel = false)
                    },
                    onSelectedPinMoved = { selectedPinScreenPos = it },
                    onClearSelection = vm::clearSelection
                )
            } else {
                WorldMap2DFallback(
                    polygons = state.polygons,
                    pins = state.activePins,
                    selectedIso2 = state.selectedCountry?.iso2,
                    zoom = state.globeZoom,
                    onZoomChange = vm::setZoom,
                    onSelectPin = { pin, offset ->
                        selectedPinScreenPos = offset
                        vm.selectCountry(pin.country, openFullPanel = false)
                    },
                    onClearSelection = vm::clearSelection
                )
            }

            // Legend badge (top-left)
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(WorldMonitorColors.SurfaceGlass)
                    .border(1.dp, WorldMonitorColors.Border, RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot("News", WorldMonitorColors.PinConfirmed)
                LegendDot("Tech", WorldMonitorColors.PinTechEconomy)
                LegendDot("Live", WorldMonitorColors.PinDeveloping)
                LegendDot("Alert", WorldMonitorColors.PinDisaster)
            }

            // Zoom +/- controls (right)
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = { vm.setZoom(state.globeZoom + 0.25f) },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(WorldMonitorColors.SurfaceGlass)
                        .border(1.dp, WorldMonitorColors.Border, CircleShape)
                        .testTag("wm_zoom_in_btn")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Zoom in", tint = WorldMonitorColors.NeonCyan)
                }
                IconButton(
                    onClick = { vm.setZoom(state.globeZoom - 0.25f) },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(WorldMonitorColors.SurfaceGlass)
                        .border(1.dp, WorldMonitorColors.Border, CircleShape)
                        .testTag("wm_zoom_out_btn")
                ) {
                    Icon(Icons.Outlined.Remove, contentDescription = "Zoom out", tint = WorldMonitorColors.NeonCyan)
                }
            }

            // Floating on-globe callout preview
            val selectedPin = state.selectedPin
            androidx.compose.animation.AnimatedVisibility(
                visible = selectedPin != null && !state.isPanelExpanded,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp, start = 16.dp, end = 16.dp)
            ) {
                if (selectedPin != null) {
                    GlobeCalloutCard(
                        pin = selectedPin,
                        onViewFullFeed = vm::openCountryPanel,
                        onDismiss = vm::clearSelection
                    )
                }
            }

            // Collapsible full country briefing panel
            androidx.compose.animation.AnimatedVisibility(
                visible = state.isPanelExpanded && state.countryIntel != null,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                state.countryIntel?.let { intel ->
                    CountryIntelPanel(
                        intel = intel,
                        news = state.selectedCountryNews,
                        alerts = state.selectedCountryAlerts,
                        onClose = vm::closeCountryPanel
                    )
                }
            }
        }

        // Bottom Global News Ticker
        HorizontalDivider(color = WorldMonitorColors.Border)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(WorldMonitorColors.SurfaceSecondary)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(WorldMonitorColors.PinDisaster.copy(alpha = 0.2f))
                    .border(1.dp, WorldMonitorColors.PinDisaster.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "LIVE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = WorldMonitorColors.PinDisaster,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                )
            }
            Text(
                text = tickerItems.getOrElse(tickerIndex % tickerItems.size.coerceAtLeast(1)) { "" },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall.copy(color = WorldMonitorColors.TextPrimary),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun LegendDot(label: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
        Text(text = label, style = MaterialTheme.typography.labelSmall.copy(color = WorldMonitorColors.TextSecondary, fontSize = 10.sp))
    }
}
