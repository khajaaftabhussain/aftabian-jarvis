package com.example.feature.worldmonitor.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.feature.worldmonitor.model.CountryIntelState
import com.example.feature.worldmonitor.model.DisasterAlert
import com.example.feature.worldmonitor.model.NewsArticle
import com.example.feature.worldmonitor.model.VerificationStatus
import com.example.feature.worldmonitor.theme.WorldMonitorColors
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CountryIntelPanel(
    intel: CountryIntelState,
    news: List<NewsArticle>,
    alerts: List<DisasterAlert>,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val numFmt = NumberFormat.getNumberInstance(Locale.US)

    fun openExternal(url: String) {
        if (url.isBlank()) return
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 420.dp)
            .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .background(WorldMonitorColors.SurfaceSecondary)
            .border(1.dp, WorldMonitorColors.BorderHighlight.copy(alpha = 0.55f), RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("wm_country_intel_panel")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = intel.country.flagEmoji, fontSize = 24.sp)
                Column {
                    Text(
                        text = intel.profile?.name ?: intel.country.name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = WorldMonitorColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = "${intel.profile?.continent ?: intel.country.continent} • Capital: ${intel.profile?.capital ?: "—"}",
                        style = MaterialTheme.typography.labelSmall.copy(color = WorldMonitorColors.TextSecondary)
                    )
                }
            }
            IconButton(onClick = onClose, modifier = Modifier.testTag("wm_close_panel_btn")) {
                Icon(Icons.Outlined.Close, contentDescription = "Collapse country panel", tint = WorldMonitorColors.TextSecondary)
            }
        }

        HorizontalDivider(color = WorldMonitorColors.Border, modifier = Modifier.padding(vertical = 8.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Country Metadata
            item(key = "meta") {
                if (intel.isLoadingProfile) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = WorldMonitorColors.NeonCyan)
                        Text("Loading country metadata...", style = MaterialTheme.typography.bodySmall.copy(color = WorldMonitorColors.TextSecondary))
                    }
                } else {
                    val p = intel.profile
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(WorldMonitorColors.SurfaceElevated)
                            .border(1.dp, WorldMonitorColors.Border, RoundedCornerShape(12.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MetaLine("Population", p?.population?.let { "${numFmt.format(it)} (${p.populationSource})" } ?: "Unavailable")
                        MetaLine("Languages", p?.languages?.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "—")
                        MetaLine("Currency", p?.currency ?: "—")
                        intel.profileError?.let {
                            Text("Metadata error: $it", style = MaterialTheme.typography.labelSmall.copy(color = WorldMonitorColors.PinDeveloping))
                        }
                    }
                }
            }

            // Local Weather
            item(key = "weather") {
                if (intel.isLoadingWeather) {
                    Text("Loading local weather...", style = MaterialTheme.typography.bodySmall.copy(color = WorldMonitorColors.TextSecondary))
                } else {
                    val w = intel.weather
                    if (w != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(WorldMonitorColors.SurfaceElevated)
                                .border(1.dp, WorldMonitorColors.Border, RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.WbSunny, contentDescription = null, tint = WorldMonitorColors.HighlightCyan, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${w.tempC}°C • ${w.condition} • Humidity ${w.humidityPercent}% • Wind ${w.windKmh} km/h",
                                    style = MaterialTheme.typography.bodySmall.copy(color = WorldMonitorColors.TextPrimary, fontWeight = FontWeight.Medium)
                                )
                            }
                            Text(
                                text = "Source: Open-Meteo • Updated ${w.updatedLabel}",
                                style = MaterialTheme.typography.labelSmall.copy(color = WorldMonitorColors.TextSecondary)
                            )
                            w.severeWarning?.let { warn ->
                                Text(
                                    text = "⚠ $warn",
                                    style = MaterialTheme.typography.labelSmall.copy(color = WorldMonitorColors.PinDeveloping, fontWeight = FontWeight.SemiBold)
                                )
                            }
                            if (w.forecast.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    w.forecast.take(3).forEach { day ->
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(WorldMonitorColors.SurfaceSecondary)
                                                .padding(6.dp)
                                        ) {
                                            Text(day.dateLabel.takeLast(5), style = MaterialTheme.typography.labelSmall.copy(color = WorldMonitorColors.NeonCyan))
                                            Text("${day.maxC.toInt()}° / ${day.minC.toInt()}°", style = MaterialTheme.typography.labelSmall.copy(color = WorldMonitorColors.TextPrimary))
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        intel.weatherError?.let {
                            Text("Weather unavailable: $it", style = MaterialTheme.typography.labelSmall.copy(color = WorldMonitorColors.TextSecondary))
                        }
                    }
                }
            }

            // Authoritative Alerts
            if (alerts.isNotEmpty()) {
                item(key = "alerts_hdr") {
                    Text(
                        text = "ACTIVE ALERTS (${alerts.size})",
                        style = MaterialTheme.typography.labelSmall.copy(color = WorldMonitorColors.PinDisaster, fontWeight = FontWeight.SemiBold)
                    )
                }
                items(alerts, key = { it.id }) { alert ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(WorldMonitorColors.PinDisaster.copy(alpha = 0.12f))
                            .border(1.dp, WorldMonitorColors.PinDisaster.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                            .clickable { openExternal(alert.url) }
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = WorldMonitorColors.PinDisaster, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(alert.title, style = MaterialTheme.typography.bodySmall.copy(color = WorldMonitorColors.TextPrimary, fontWeight = FontWeight.SemiBold))
                            Text("${alert.category} • ${alert.severity.label} • ${alert.source} • ${alert.updatedLabel}", style = MaterialTheme.typography.labelSmall.copy(color = WorldMonitorColors.TextSecondary))
                        }
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "Open source", tint = WorldMonitorColors.TextSecondary, modifier = Modifier.size(15.dp))
                    }
                }
            }

            // Country News
            item(key = "news_hdr") {
                Text(
                    text = "COUNTRY NEWS (${news.size})",
                    style = MaterialTheme.typography.labelSmall.copy(color = WorldMonitorColors.NeonCyan, fontWeight = FontWeight.SemiBold)
                )
            }
            if (news.isEmpty()) {
                item(key = "no_news") {
                    Text(
                        text = "No matching live headlines for ${intel.country.name} in the latest feed batch.",
                        style = MaterialTheme.typography.bodySmall.copy(color = WorldMonitorColors.TextSecondary)
                    )
                }
            } else {
                items(news, key = { it.id }) { article ->
                    val statusColor = when (article.verification) {
                        VerificationStatus.CONFIRMED -> WorldMonitorColors.PinConfirmed
                        VerificationStatus.DEVELOPING -> WorldMonitorColors.PinDeveloping
                        VerificationStatus.UNVERIFIED -> WorldMonitorColors.TextSecondary
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(WorldMonitorColors.SurfaceElevated)
                            .border(1.dp, WorldMonitorColors.Border, RoundedCornerShape(12.dp))
                            .clickable { openExternal(article.url) }
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(article.title, style = MaterialTheme.typography.bodySmall.copy(color = WorldMonitorColors.TextPrimary, fontWeight = FontWeight.Medium))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(article.verification.label, style = MaterialTheme.typography.labelSmall.copy(color = statusColor, fontWeight = FontWeight.SemiBold))
                                Text("${article.source} • ${article.publishedLabel}", style = MaterialTheme.typography.labelSmall.copy(color = WorldMonitorColors.TextSecondary))
                            }
                        }
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "Open article", tint = WorldMonitorColors.TextSecondary, modifier = Modifier.size(15.dp))
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(6.dp)) }
        }
    }
}

@Composable
private fun MetaLine(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelSmall.copy(color = WorldMonitorColors.TextSecondary, fontWeight = FontWeight.SemiBold)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(color = WorldMonitorColors.TextPrimary)
        )
    }
}
