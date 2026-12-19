package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsBike
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.DirectionsTransit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.TripOrigin
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.ai.ToolsAiHelper
import com.example.data.model.DirectionsResult
import com.example.data.model.MapPlaceItem
import com.example.data.model.TravelMode
import com.example.ui.theme.PrismThemeTokens
import com.example.ui.theme.ToolTeal
import com.example.ui.theme.luxuryGlassInteractive
import com.example.ui.theme.luxuryGlassPanel
import java.util.Locale

private const val PRESET_ORIGIN = "Rajiv Gandhi International Airport"
private const val PRESET_DESTINATION = "Inorbit Mall"

@Composable
fun MapsTabScreen(
    places: List<MapPlaceItem>,
    isSearching: Boolean,
    lastQuery: String,
    origin: String,
    destination: String,
    travelMode: TravelMode,
    directionsResult: DirectionsResult?,
    isLoadingDirections: Boolean,
    onOriginChange: (String) -> Unit,
    onDestinationChange: (String) -> Unit,
    onSwapEndpoints: () -> Unit,
    onSelectTravelMode: (TravelMode) -> Unit,
    onRequestDirections: () -> Unit,
    onApplyPresetRoute: (String, String) -> Unit,
    onSearchPlaces: (String) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismThemeTokens.colors
    val context = LocalContext.current
    var showPlacesMode by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf(lastQuery) }
    val presets = remember {
        listOf("Coffee shops", "Airports", "Coworking spaces", "Pharmacies", "Bookstores")
    }

    @SuppressLint("MissingPermission")
    fun resolveCurrentLocation() {
        runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            val best = providers.mapNotNull { provider ->
                runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
            }.maxByOrNull { it.time }

            if (best != null) {
                val formatted = String.format(Locale.US, "%.5f, %.5f", best.latitude, best.longitude)
                onOriginChange(formatted)
            } else {
                onError("No recent GPS fix yet — enter your starting point manually.")
            }
        }.onFailure {
            onError("Unable to read device location.")
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (ok) {
            resolveCurrentLocation()
        } else {
            onError("Location permission denied. Type a starting point instead.")
        }
    }

    fun onUsePreciseLocationClick() {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            resolveCurrentLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    fun openExternalUrl(primaryUri: String, fallbackWebUri: String) {
        val ok = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(primaryUri)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.isSuccess
        if (!ok) {
            runCatching {
                val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackWebUri)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(webIntent)
            }.onFailure {
                onError("No Maps app or browser available.")
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item("maps_header") {
            Column(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "MAPS & DIRECTIONS",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.goldText,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (showPlacesMode) "Explore places" else "Plan your route",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    // Compact toggle: Directions | Places
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceElevated)
                            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf(false to "Directions", true to "Places").forEach { (isPlaces, label) ->
                            val selected = showPlacesMode == isPlaces
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) colors.royalIndigo else Color.Transparent)
                                    .border(
                                        if (selected) 1.dp else 0.dp,
                                        if (selected) colors.goldBorder else Color.Transparent,
                                        RoundedCornerShape(9.dp)
                                    )
                                    .clickable { showPlacesMode = isPlaces }
                                    .padding(horizontal = 11.dp, vertical = 6.dp)
                                    .testTag("maps_mode_${label.lowercase()}")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (selected) colors.gold else colors.textMuted,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!showPlacesMode) {
            // === GOOGLE MAPS–STYLE DIRECTIONS COMPOSER ===
            item("directions_composer") {
                Column(
                    modifier = Modifier
                        .widthIn(max = 700.dp)
                        .fillMaxWidth()
                        .luxuryGlassPanel(
                            shape = RoundedCornerShape(24.dp),
                            borderColor = colors.goldBorder.copy(alpha = 0.7f)
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Travel Mode pills: Drive, Transit, Walk, Bike
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TravelMode.entries.forEach { mode ->
                            val selected = travelMode == mode
                            val icon = when (mode) {
                                TravelMode.DRIVE -> Icons.Outlined.DirectionsCar
                                TravelMode.TRANSIT -> Icons.Outlined.DirectionsTransit
                                TravelMode.WALK -> Icons.AutoMirrored.Outlined.DirectionsWalk
                                TravelMode.BIKE -> Icons.AutoMirrored.Outlined.DirectionsBike
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .luxuryGlassInteractive(
                                        shape = RoundedCornerShape(12.dp),
                                        baseColor = if (selected) colors.royalIndigo else colors.surfaceElevated,
                                        baseBorderColor = if (selected) colors.gold else colors.border,
                                        hoverBorderColor = colors.gold,
                                        glowTint = if (selected) colors.gold else colors.accentStart,
                                        onClick = { onSelectTravelMode(mode) }
                                    )
                                    .testTag("travel_mode_${mode.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = mode.label,
                                    tint = if (selected) colors.gold else colors.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = mode.label,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (selected) Color.White else colors.textSecondary,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                )
                            }
                        }
                    }

                    // Origin + Destination rows with Swap (↕) button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RouteInputField(
                                value = origin,
                                onValueChange = onOriginChange,
                                placeholder = "Choose starting point",
                                leadingIcon = Icons.Outlined.TripOrigin,
                                iconTint = colors.accentEnd,
                                testTag = "directions_origin_input"
                            )
                            RouteInputField(
                                value = destination,
                                onValueChange = onDestinationChange,
                                placeholder = "Choose destination (e.g. Inorbit Mall)",
                                leadingIcon = Icons.Outlined.LocationOn,
                                iconTint = colors.gold,
                                testTag = "directions_destination_input"
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .luxuryGlassInteractive(
                                    shape = CircleShape,
                                    baseColor = colors.surfaceElevated,
                                    baseBorderColor = colors.borderStrong,
                                    hoverBorderColor = colors.gold,
                                    glowTint = colors.accentStart,
                                    onClick = onSwapEndpoints
                                )
                                .testTag("directions_swap_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SwapVert,
                                contentDescription = "Swap starting point and destination",
                                tint = colors.gold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // "Use precise location" pill + Quick example route chip
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item("loc_pill") {
                            Row(
                                modifier = Modifier
                                    .height(34.dp)
                                    .luxuryGlassInteractive(
                                        shape = RoundedCornerShape(50),
                                        baseColor = ToolTeal.copy(alpha = 0.14f),
                                        baseBorderColor = ToolTeal.copy(alpha = 0.5f),
                                        hoverBorderColor = ToolTeal,
                                        glowTint = ToolTeal,
                                        onClick = ::onUsePreciseLocationClick
                                    )
                                    .padding(horizontal = 12.dp)
                                    .testTag("directions_precise_location_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MyLocation,
                                    contentDescription = null,
                                    tint = ToolTeal,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Use precise location",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }

                        item("preset_hyd") {
                            Row(
                                modifier = Modifier
                                    .height(34.dp)
                                    .luxuryGlassInteractive(
                                        shape = RoundedCornerShape(50),
                                        baseColor = colors.goldSoft,
                                        baseBorderColor = colors.goldBorder,
                                        hoverBorderColor = colors.gold,
                                        glowTint = colors.gold,
                                        onClick = { onApplyPresetRoute(PRESET_ORIGIN, PRESET_DESTINATION) }
                                    )
                                    .padding(horizontal = 12.dp)
                                    .testTag("directions_preset_rgia_inorbit"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Directions,
                                    contentDescription = null,
                                    tint = colors.gold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "RGIA Airport → Inorbit Mall",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = colors.goldText,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }

                    // Action Buttons: Get Directions + Open in Google Maps
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .luxuryGlassInteractive(
                                    shape = RoundedCornerShape(14.dp),
                                    baseColor = colors.royalIndigo,
                                    baseBorderColor = colors.goldBorder,
                                    hoverBorderColor = colors.gold,
                                    glowTint = colors.accentStart,
                                    enabled = !isLoadingDirections,
                                    onClick = onRequestDirections
                                )
                                .testTag("directions_get_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally)
                        ) {
                            if (isLoadingDirections) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(17.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Directions,
                                    contentDescription = null,
                                    tint = colors.gold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = if (isLoadingDirections) "Calculating…" else "Get Directions",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }

                        if (destination.isNotBlank()) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .luxuryGlassInteractive(
                                        shape = RoundedCornerShape(14.dp),
                                        baseColor = ToolTeal.copy(alpha = 0.2f),
                                        baseBorderColor = ToolTeal.copy(alpha = 0.6f),
                                        hoverBorderColor = ToolTeal,
                                        glowTint = ToolTeal,
                                        onClick = {
                                            val url = ToolsAiHelper.buildGoogleMapsDirectionsUrl(
                                                origin = origin,
                                                destination = destination,
                                                travelMode = travelMode
                                            )
                                            openExternalUrl(url, url)
                                        }
                                    )
                                    .testTag("directions_open_google_maps_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Navigation,
                                    contentDescription = null,
                                    tint = ToolTeal,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = "Open Maps",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Directions Output Card
            if (directionsResult != null) {
                item("directions_result_card") {
                    val isFallback = directionsResult.sourceLabel.contains("Offline", ignoreCase = true)
                    Column(
                        modifier = Modifier
                            .widthIn(max = 700.dp)
                            .fillMaxWidth()
                            .luxuryGlassPanel(
                                shape = RoundedCornerShape(24.dp),
                                borderColor = if (isFallback) colors.borderStrong else ToolTeal.copy(alpha = 0.55f)
                            )
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${directionsResult.durationSummary} • ${directionsResult.distanceSummary}",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                Text(
                                    text = "${directionsResult.travelMode.label}: ${directionsResult.origin} → ${directionsResult.destination}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = colors.goldText)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isFallback) colors.surfaceElevated else colors.goldSoft)
                                    .border(
                                        1.dp,
                                        if (isFallback) colors.borderStrong else colors.goldBorder,
                                        RoundedCornerShape(50)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = directionsResult.sourceLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (isFallback) colors.textMuted else colors.goldText,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }

                        if (directionsResult.routeNotes.isNotBlank()) {
                            Text(
                                text = directionsResult.routeNotes,
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                            )
                        }

                        HorizontalDivider(thickness = 1.dp, color = colors.border)

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            directionsResult.steps.forEachIndexed { idx, step ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(colors.royalIndigo)
                                            .border(1.dp, colors.goldBorder, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = colors.gold,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = step.instruction,
                                            style = MaterialTheme.typography.bodySmall.copy(color = colors.textPrimary)
                                        )
                                        if (step.distance.isNotBlank()) {
                                            Text(
                                                text = step.distance,
                                                style = MaterialTheme.typography.labelSmall.copy(color = colors.textMuted)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Primary Open in Google Maps handoff button
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .luxuryGlassInteractive(
                                    shape = RoundedCornerShape(14.dp),
                                    baseColor = colors.royalIndigo,
                                    baseBorderColor = colors.gold,
                                    hoverBorderColor = colors.gold,
                                    glowTint = colors.gold,
                                    onClick = {
                                        val url = ToolsAiHelper.buildGoogleMapsDirectionsUrl(
                                            origin = directionsResult.origin,
                                            destination = directionsResult.destination,
                                            travelMode = directionsResult.travelMode
                                        )
                                        openExternalUrl(url, url)
                                    }
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                        ) {
                            Icon(Icons.Outlined.Navigation, null, tint = colors.gold, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Open in Google Maps",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }
            }
        } else {
            // === EXPLORE PLACES MODE ===
            item("maps_search") {
                Row(
                    modifier = Modifier
                        .widthIn(max = 700.dp)
                        .fillMaxWidth()
                        .height(52.dp)
                        .luxuryGlassPanel(
                            shape = RoundedCornerShape(18.dp),
                            borderColor = colors.borderStrong
                        )
                        .padding(start = 14.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Search, null, tint = colors.gold, modifier = Modifier.size(19.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search city, landmark, or place…",
                                style = MaterialTheme.typography.bodyMedium.copy(color = colors.textMuted)
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.gold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("maps_search_input")
                        )
                    }
                    IconButton(
                        enabled = query.isNotBlank() && !isSearching,
                        onClick = { onSearchPlaces(query.trim()) },
                        modifier = Modifier.testTag("maps_search_button")
                    ) {
                        if (isSearching) {
                            CircularProgressIndicator(color = colors.gold, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Directions,
                                contentDescription = "Search places",
                                tint = if (query.isNotBlank()) colors.gold else colors.textMuted
                            )
                        }
                    }
                }
            }

            item("maps_presets") {
                LazyRow(
                    modifier = Modifier
                        .widthIn(max = 700.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(presets) { preset ->
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .luxuryGlassInteractive(
                                    shape = RoundedCornerShape(50),
                                    baseColor = colors.surfaceGlass,
                                    baseBorderColor = colors.border,
                                    hoverBorderColor = colors.gold,
                                    glowTint = colors.accentStart,
                                    onClick = {
                                        query = preset
                                        onSearchPlaces(preset)
                                    }
                                )
                                .padding(horizontal = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }
                    }
                }
            }

            items(places, key = { it.id }) { place ->
                val isOfflineFallback = place.sourceLabel.contains("Fallback", ignoreCase = true) ||
                    place.sourceLabel.contains("Offline", ignoreCase = true)
                Column(
                    modifier = Modifier
                        .widthIn(max = 700.dp)
                        .fillMaxWidth()
                        .luxuryGlassInteractive(
                            shape = RoundedCornerShape(22.dp),
                            baseColor = colors.surfaceGlass,
                            baseBorderColor = if (isOfflineFallback) colors.borderStrong else colors.goldBorder.copy(alpha = 0.7f),
                            hoverBorderColor = colors.gold,
                            glowTint = colors.accentStart,
                            onClick = {
                                val enc = Uri.encode("${place.name} ${place.address}")
                                openExternalUrl("geo:0,0?q=$enc", "https://maps.google.com/?q=$enc")
                            }
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.LocationOn, null, tint = colors.gold, modifier = Modifier.size(19.dp))
                            Text(
                                text = place.name,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (isOfflineFallback) colors.surfaceElevated else ToolTeal.copy(alpha = 0.16f))
                                .border(
                                    1.dp,
                                    if (isOfflineFallback) colors.borderStrong else ToolTeal.copy(alpha = 0.45f),
                                    RoundedCornerShape(50)
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = place.sourceLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isOfflineFallback) colors.textMuted else ToolTeal,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }

                    Text(
                        text = "${place.category} • ${place.address}",
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.goldText)
                    )
                    Text(
                        text = place.description,
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (!place.rating.isNullOrBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Outlined.StarOutline, null, tint = colors.gold, modifier = Modifier.size(14.dp))
                                Text(
                                    text = place.rating,
                                    style = MaterialTheme.typography.labelSmall.copy(color = colors.textMuted)
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.size(1.dp))
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.clickable {
                                onDestinationChange(place.name)
                                showPlacesMode = false
                            }
                        ) {
                            Icon(Icons.Outlined.Directions, null, tint = colors.accentEnd, modifier = Modifier.size(15.dp))
                            Text(
                                text = "Directions here",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = colors.accentEnd,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    testTag: String
) {
    val colors = PrismThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.borderStrong, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = leadingIcon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    maxLines = 1,
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textMuted)
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.gold),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag)
            )
        }
    }
}
