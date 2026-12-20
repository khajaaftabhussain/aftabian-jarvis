package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.WeatherEffect
import com.example.data.model.WeatherReport
import com.example.ui.theme.PrismThemeTokens
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun WeatherEffectCard(
    report: WeatherReport,
    effectsEnabled: Boolean,
    onToggleEffects: (Boolean) -> Unit,
    onRefresh: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = PrismThemeTokens.colors
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    val accentColor = when (report.effect) {
        WeatherEffect.SUNNY -> Color(0xFFE4B56F)
        WeatherEffect.STORM -> Color(0xFFA78BFA)
        WeatherEffect.RAIN, WeatherEffect.DRIZZLE -> Color(0xFF38BDF8)
        WeatherEffect.SNOW, WeatherEffect.COLD -> Color(0xFF7DD3FC)
        WeatherEffect.MIST -> Color(0xFFC4B5FD)
        WeatherEffect.CLOUDY -> Color(0xFF94A3B8)
    }
    val baseTint = when (report.effect) {
        WeatherEffect.SUNNY -> Color(0xCC281D0C)
        WeatherEffect.STORM -> Color(0xCC1B1038)
        WeatherEffect.RAIN, WeatherEffect.DRIZZLE -> Color(0xCC0D1B36)
        WeatherEffect.SNOW, WeatherEffect.COLD -> Color(0xCC102238)
        WeatherEffect.MIST -> Color(0xCC1B1530)
        WeatherEffect.CLOUDY -> Color(0xCC16182F)
    }
    val weatherIcon: ImageVector = when (report.effect) {
        WeatherEffect.SUNNY -> Icons.Outlined.WbSunny
        WeatherEffect.STORM -> Icons.Outlined.Thunderstorm
        WeatherEffect.RAIN -> Icons.Outlined.WaterDrop
        WeatherEffect.DRIZZLE -> Icons.Outlined.Grain
        WeatherEffect.SNOW, WeatherEffect.COLD -> Icons.Outlined.AcUnit
        WeatherEffect.CLOUDY, WeatherEffect.MIST -> Icons.Outlined.Cloud
    }

    val shape = RoundedCornerShape(22.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = accentColor.copy(alpha = 0.42f),
                spotColor = accentColor.copy(alpha = 0.36f)
            )
            .clip(shape)
            .background(if (colors.isDark) baseTint else colors.surfaceElevated)
            .border(1.4.dp, accentColor.copy(alpha = 0.65f), shape)
            .testTag("weather_effect_card")
    ) {
        // Non-interactive dynamic weather overlay behind card text
        if (effectsEnabled && !reducedMotion) {
            WeatherEffectOverlay(
                effect = report.effect,
                modifier = Modifier.matchParentSize()
            )
        } else if (effectsEnabled && reducedMotion) {
            // Static atmospheric tint when reduced motion is enabled on device
            StaticWeatherTint(
                effect = report.effect,
                modifier = Modifier.matchParentSize()
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // City & refresh row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.2f))
                            .border(1.dp, accentColor.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = weatherIcon,
                            contentDescription = report.conditionLabel,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = report.city,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = Color(0xFFF8F7FC),
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        val sub = buildString {
                            if (report.locationSubtitle.isNotBlank()) {
                                append(report.locationSubtitle)
                                append(" • ")
                            }
                            append(report.formattedLocalTime)
                        }
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color(0xFFD0C9E6)
                            )
                        )
                    }
                }

                if (onRefresh != null) {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("weather_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Refresh weather",
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Big temperature + condition pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${report.temperatureC.roundToInt()}°C",
                    style = MaterialTheme.typography.displaySmall.copy(
                        color = Color(0xFFF8F7FC),
                        fontWeight = FontWeight.Bold
                    )
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accentColor.copy(alpha = 0.22f))
                        .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = report.conditionLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = Color(0xFFF8F7FC),
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }

            // Metrics strip: Feels like, Humidity, Wind
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WeatherMetricPill(
                    icon = Icons.Outlined.Thermostat,
                    label = "Feels",
                    value = "${report.feelsLikeC.roundToInt()}°C",
                    tint = accentColor,
                    modifier = Modifier.weight(1f)
                )
                WeatherMetricPill(
                    icon = Icons.Outlined.WaterDrop,
                    label = "Humidity",
                    value = "${report.humidityPercent}%",
                    tint = accentColor,
                    modifier = Modifier.weight(1f)
                )
                WeatherMetricPill(
                    icon = Icons.Outlined.Air,
                    label = "Wind",
                    value = "${report.windKmh.roundToInt()} km/h",
                    tint = accentColor,
                    modifier = Modifier.weight(1f)
                )
            }

            // Toggle Effects switch row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x28FFFFFF))
                    .border(0.8.dp, Color(0x2EFFFFFF), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Toggle Effects",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = Color(0xFFF8F7FC),
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = when {
                            reducedMotion -> "Reduced motion active (static sheen)"
                            effectsEnabled -> "${report.effect.label} live animation on"
                            else -> "Effects paused"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFD0C9E6))
                    )
                }
                Switch(
                    checked = effectsEnabled,
                    onCheckedChange = onToggleEffects,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF1A0F03),
                        checkedTrackColor = accentColor,
                        uncheckedThumbColor = Color(0xFFD0C9E6),
                        uncheckedTrackColor = Color(0x33150A2E),
                        uncheckedBorderColor = Color(0x55FFFFFF)
                    ),
                    modifier = Modifier.testTag("weather_effects_toggle")
                )
            }
        }
    }
}

@Composable
private fun WeatherMetricPill(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x280D061F))
            .border(0.8.dp, Color(0x2BFFFFFF), RoundedCornerShape(12.dp))
            .padding(horizontal = 9.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFD0C9E6))
            )
        }
        Text(
            text = value,
            maxLines = 1,
            style = MaterialTheme.typography.labelMedium.copy(
                color = Color(0xFFF8F7FC),
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
private fun WeatherEffectOverlay(
    effect: WeatherEffect,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "weather_effect_anim")
    val progress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (effect) {
                    WeatherEffect.STORM -> 950
                    WeatherEffect.RAIN -> 1200
                    WeatherEffect.DRIZZLE -> 1850
                    WeatherEffect.SNOW -> 4200
                    WeatherEffect.COLD -> 5000
                    WeatherEffect.SUNNY -> 6000
                    WeatherEffect.CLOUDY, WeatherEffect.MIST -> 7000
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "weather_progress"
    )
    val flash by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "storm_flash"
    )

    val particles = remember {
        List(28) { idx ->
            val seedX = ((idx * 37 + 13) % 100) / 100f
            val seedY = ((idx * 53 + 7) % 100) / 100f
            val speed = 0.7f + ((idx * 19) % 45) / 100f
            val radius = 1.6f + ((idx * 11) % 24) / 10f
            Quad(seedX, seedY, speed, radius)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        when (effect) {
            WeatherEffect.RAIN, WeatherEffect.DRIZZLE, WeatherEffect.STORM -> {
                val isDrizzle = effect == WeatherEffect.DRIZZLE
                val isStorm = effect == WeatherEffect.STORM
                val count = if (isDrizzle) 16 else if (isStorm) 28 else 22
                val streakLen = if (isDrizzle) 18f else if (isStorm) 34f else 26f
                val slantX = if (isStorm) -10f else -6f
                val alphaBase = if (isDrizzle) 0.24f else if (isStorm) 0.42f else 0.34f
                val dropColor = if (isStorm) Color(0xFFBAE6FD) else Color(0xFF7DD3FC)

                for (i in 0 until count) {
                    val p = particles[i]
                    val yNorm = (p.y + progress * p.speed) % 1f
                    val x = (p.x * w + yNorm * slantX * 3f + w) % w
                    val y = yNorm * (h + streakLen) - streakLen
                    drawLine(
                        color = dropColor.copy(alpha = alphaBase),
                        start = Offset(x, y),
                        end = Offset(x + slantX, y + streakLen),
                        strokeWidth = if (isDrizzle) 1.5f else 2.1f,
                        cap = StrokeCap.Round
                    )
                }

                // Subtle lightning flash ONLY on STORM
                if (isStorm && (flash in 0.14f..0.17f || flash in 0.72f..0.74f)) {
                    drawRect(color = Color(0x38EDE9FE))
                }
            }

            WeatherEffect.SUNNY -> {
                val pulse = 0.85f + 0.15f * sin(progress * Math.PI * 2).toFloat()
                val center = Offset(w * 0.88f, h * 0.12f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0x55E4B56F).copy(alpha = 0.42f * pulse),
                            Color(0x28FBBF24).copy(alpha = 0.22f * pulse),
                            Color.Transparent
                        ),
                        center = center,
                        radius = w * 0.78f
                    ),
                    radius = w * 0.78f,
                    center = center
                )
                for (ray in 0 until 6) {
                    val angle = (ray * 0.32f + 1.8f + progress * 0.25f)
                    val end = Offset(
                        center.x + cos(angle) * w * 0.7f,
                        center.y + sin(angle) * h * 1.15f
                    )
                    drawLine(
                        color = Color(0x1EE4B56F),
                        start = center,
                        end = end,
                        strokeWidth = 18f,
                        cap = StrokeCap.Round
                    )
                }
            }

            WeatherEffect.SNOW, WeatherEffect.COLD -> {
                val isSnow = effect == WeatherEffect.SNOW
                // Cool frost-tint edge glow
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0x307DD3FC)),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = maxOf(w, h) * 0.72f
                    )
                )
                val count = if (isSnow) 24 else 10
                for (i in 0 until count) {
                    val p = particles[i]
                    val yNorm = (p.y + progress * p.speed) % 1f
                    val drift = sin((progress * Math.PI * 2 + i).toDouble()).toFloat() * 14f
                    val x = (p.x * w + drift + w) % w
                    val y = yNorm * h
                    drawCircle(
                        color = Color.White.copy(alpha = if (isSnow) 0.58f else 0.24f),
                        radius = if (isSnow) p.radius * 1.4f else p.radius * 0.9f,
                        center = Offset(x, y)
                    )
                }
            }

            WeatherEffect.CLOUDY, WeatherEffect.MIST -> {
                val shiftA = (progress * w * 0.35f)
                val shiftB = ((1f - progress) * w * 0.28f)
                val hazeColor = if (effect == WeatherEffect.MIST) Color(0x28C4B5FD) else Color(0x2294A3B8)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(hazeColor, Color.Transparent),
                        center = Offset(w * 0.2f + shiftA, h * 0.28f),
                        radius = w * 0.58f
                    ),
                    radius = w * 0.58f,
                    center = Offset(w * 0.2f + shiftA, h * 0.28f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(hazeColor, Color.Transparent),
                        center = Offset(w * 0.8f - shiftB, h * 0.78f),
                        radius = w * 0.62f
                    ),
                    radius = w * 0.62f,
                    center = Offset(w * 0.8f - shiftB, h * 0.78f)
                )
            }
        }
    }
}

@Composable
private fun StaticWeatherTint(
    effect: WeatherEffect,
    modifier: Modifier = Modifier
) {
    val color = when (effect) {
        WeatherEffect.SUNNY -> Color(0x2CE4B56F)
        WeatherEffect.STORM -> Color(0x2A7C3AED)
        WeatherEffect.RAIN, WeatherEffect.DRIZZLE -> Color(0x2638BDF8)
        WeatherEffect.SNOW, WeatherEffect.COLD -> Color(0x2A7DD3FC)
        WeatherEffect.MIST, WeatherEffect.CLOUDY -> Color(0x2294A3B8)
    }
    Box(
        modifier = modifier.background(
            Brush.linearGradient(listOf(color, Color.Transparent))
        )
    )
}

private data class Quad(val x: Float, val y: Float, val speed: Float, val radius: Float)
