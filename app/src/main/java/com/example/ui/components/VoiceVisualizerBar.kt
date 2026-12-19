package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PrismThemeTokens
import java.util.Locale
import kotlin.math.sin

@Composable
fun VoiceVisualizerPanel(
    rmsLevel: Float,
    elapsedSeconds: Int,
    partialTranscript: String,
    onCancel: () -> Unit,
    onStopAndSend: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismThemeTokens.colors
    val infinite = rememberInfiniteTransition(label = "voice_wave")
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val badgeScale by infinite.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "badge_scale"
    )

    val formattedTime = String.format(
        Locale.US,
        "%d:%02d",
        elapsedSeconds / 60,
        elapsedSeconds % 60
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.goldBorder.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .scale(badgeScale)
                        .clip(CircleShape)
                        .background(colors.gold)
                )
                Text(
                    text = "Listening",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = colors.goldText,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.borderStrong, RoundedCornerShape(10.dp))
                        .clickable(onClick = onCancel)
                        .padding(horizontal = 10.dp)
                        .testTag("voice_cancel_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Cancel recording",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.textSecondary)
                    )
                }

                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.sendBrush)
                        .border(1.dp, colors.goldBorder, RoundedCornerShape(10.dp))
                        .clickable(onClick = onStopAndSend)
                        .padding(horizontal = 10.dp)
                        .testTag("voice_send_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Stop and send",
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Send",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }

        // Animated frequency bar visualizer (reacts to live RMS amplitude with graceful fallback oscillation)
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
        ) {
            val barCount = 28
            val spacing = size.width / barCount
            val barWidth = (spacing * 0.52f).coerceAtLeast(3.dp.toPx())
            val centerY = size.height / 2f
            val brush = colors.visualizerBrush

            for (i in 0 until barCount) {
                val norm = i.toFloat() / barCount
                val centerWeight = 1f - kotlin.math.abs(norm - 0.5f) * 1.6f
                val fallbackWave = (sin(wavePhase + i * 0.55f) * 0.5f + 0.5f)
                val amp = if (rmsLevel > 0.06f) {
                    (rmsLevel * 0.85f + fallbackWave * 0.35f) * centerWeight.coerceAtLeast(0.25f)
                } else {
                    (0.18f + fallbackWave * 0.52f) * centerWeight.coerceAtLeast(0.25f)
                }
                val barHeight = (size.height * amp.coerceIn(0.14f, 0.96f))
                val x = i * spacing + (spacing - barWidth) / 2f
                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(x, centerY - barHeight / 2f),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                )
            }
        }

        if (partialTranscript.isNotBlank()) {
            Text(
                text = partialTranscript,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
            )
        } else {
            Spacer(modifier = Modifier.width(1.dp))
        }
    }
}
