package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.WeatherReport
import com.example.ui.theme.PrismThemeTokens
import com.example.ui.theme.luxuryGlassPanel

@Composable
fun WeatherModal(
    report: WeatherReport?,
    isLoading: Boolean,
    errorMessage: String?,
    effectsEnabled: Boolean,
    onToggleEffects: (Boolean) -> Unit,
    onSearchCity: (String) -> Unit,
    onUseCurrentLocation: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PrismThemeTokens.colors
    var query by remember { mutableStateOf(report?.city.orEmpty()) }
    val presets = remember { listOf("Kochi, Kerala", "Medina", "Hyderabad", "Paris", "New York") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 540.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .luxuryGlassPanel(
                    shape = RoundedCornerShape(26.dp),
                    borderColor = colors.goldBorder
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "LIVE WEATHER",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.goldText,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "Reports & Dynamic Effects",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("weather_modal_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close weather modal",
                        tint = colors.textPrimary
                    )
                }
            }

            // City search row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.borderStrong, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = colors.gold,
                        modifier = Modifier.size(18.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = "City (e.g., Kochi, Medina)",
                                style = MaterialTheme.typography.bodyMedium.copy(color = colors.textMuted)
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.gold),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onSearchCity(query) }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("weather_city_input")
                        )
                    }
                }
                Button(
                    onClick = { onSearchCity(query) },
                    enabled = !isLoading && query.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.gold,
                        contentColor = colors.onGold
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("weather_search_button")
                ) {
                    Text("Go", fontWeight = FontWeight.Bold)
                }
            }

            // Quick preset chips + My Location
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.goldSoft)
                        .border(1.dp, colors.goldBorder, RoundedCornerShape(50))
                        .clickable { onUseCurrentLocation() }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("weather_my_location_chip"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MyLocation,
                        contentDescription = null,
                        tint = colors.gold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "My Location",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.goldText,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
                presets.forEach { city ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(colors.surface)
                            .border(1.dp, colors.borderStrong, RoundedCornerShape(50))
                            .clickable {
                                query = city
                                onSearchCity(city)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = city,
                            style = MaterialTheme.typography.labelSmall.copy(color = colors.textSecondary)
                        )
                    }
                }
            }

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = colors.gold, strokeWidth = 2.5.dp)
                            Text(
                                text = "Fetching live forecast…",
                                style = MaterialTheme.typography.bodySmall.copy(color = colors.textMuted)
                            )
                        }
                    }
                }

                report != null -> {
                    WeatherEffectCard(
                        report = report,
                        effectsEnabled = effectsEnabled,
                        onToggleEffects = onToggleEffects,
                        onRefresh = { onSearchCity(report.city) }
                    )
                }

                errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.errorSoft)
                            .border(1.dp, colors.error.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.error)
                        )
                        OutlinedButton(
                            onClick = { onSearchCity(query.ifBlank { "Kochi, Kerala" }) },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Retry", color = colors.textPrimary)
                        }
                    }
                }

                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surface.copy(alpha = 0.6f))
                            .border(1.dp, colors.border, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Pick a city above or type \"weather in Kochi\" in chat.",
                            style = MaterialTheme.typography.bodySmall.copy(color = colors.textMuted)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
