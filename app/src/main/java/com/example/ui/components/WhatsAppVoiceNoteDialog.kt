package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PrismThemeTokens
import com.example.ui.theme.StatusError
import com.example.ui.theme.ToolTeal
import com.example.ui.theme.luxuryGlassPanel
import java.io.File
import java.util.Locale

@Composable
fun WhatsAppVoiceNoteDialog(
    isRecording: Boolean,
    elapsedSeconds: Int,
    amplitudeLevel: Float,
    recordedFile: File?,
    recipientHint: String?,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onDiscard: () -> Unit,
    onShareToWhatsApp: (File) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PrismThemeTokens.colors
    val formattedTime = String.format(Locale.US, "%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .luxuryGlassPanel(
                    shape = RoundedCornerShape(24.dp),
                    borderColor = colors.goldBorder,
                    backgroundColor = colors.surface.copy(alpha = 0.96f)
                )
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(ToolTeal.copy(alpha = 0.2f))
                            .border(1.dp, ToolTeal.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.GraphicEq,
                            contentDescription = null,
                            tint = ToolTeal,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "WHATSAPP VOICE NOTE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.goldText,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = if (!recipientHint.isNullOrBlank()) "For $recipientHint" else "Record & share audio (.m4a)",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close voice note recorder",
                        tint = colors.textMuted
                    )
                }
            }

            // Elapsed timer & waveform visualizer bars
            Text(
                text = formattedTime,
                style = MaterialTheme.typography.headlineMedium.copy(
                    color = if (isRecording) colors.gold else colors.textPrimary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surfaceElevated.copy(alpha = 0.7f))
                    .border(1.dp, colors.borderStrong, RoundedCornerShape(14.dp))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
            ) {
                val weights = listOf(0.35f, 0.6f, 0.85f, 0.55f, 1f, 0.7f, 0.9f, 0.5f, 0.8f, 0.65f, 0.4f, 0.75f, 0.5f)
                weights.forEachIndexed { idx, w ->
                    val targetHeight by animateDpAsState(
                        targetValue = when {
                            isRecording -> (10f + 32f * (amplitudeLevel * w + ((idx % 3) * 0.08f)).coerceIn(0f, 1f)).dp
                            recordedFile != null -> (12f + 16f * w).dp
                            else -> 6.dp
                        },
                        animationSpec = tween(100),
                        label = "vn_bar_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(targetHeight)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.verticalGradient(
                                    if (isRecording) {
                                        listOf(colors.gold, colors.accentEnd, Color(0xFF22D3EE))
                                    } else if (recordedFile != null) {
                                        listOf(ToolTeal, colors.accentStart)
                                    } else {
                                        listOf(colors.textMuted.copy(alpha = 0.45f), colors.textMuted.copy(alpha = 0.45f))
                                    }
                                )
                            )
                    )
                }
            }

            // Status caption
            Text(
                text = when {
                    isRecording -> "Recording… tap Stop when finished."
                    recordedFile != null -> "Voice note ready (${(recordedFile.length() / 1024L).coerceAtLeast(1L)} KB). Share directly to WhatsApp."
                    else -> "Tap Record to capture a playable voice clip (.m4a) for WhatsApp."
                },
                style = MaterialTheme.typography.bodySmall.copy(color = colors.textMuted),
                textAlign = TextAlign.Center
            )

            // Primary circular Record / Stop button
            if (recordedFile == null || isRecording) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .shadow(
                            elevation = 16.dp,
                            shape = CircleShape,
                            ambientColor = (if (isRecording) StatusError else ToolTeal).copy(alpha = 0.6f),
                            spotColor = (if (isRecording) StatusError else colors.gold).copy(alpha = 0.6f)
                        )
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                if (isRecording) {
                                    listOf(StatusError, Color(0xFFBE123C))
                                } else {
                                    listOf(Color(0xFF0D9488), colors.gold)
                                }
                            )
                        )
                        .border(2.dp, colors.goldBorder, CircleShape)
                        .clickable {
                            if (isRecording) onStopRecording() else onStartRecording()
                        }
                        .testTag("whatsapp_voicenote_record_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Outlined.Mic,
                        contentDescription = if (isRecording) "Stop recording" else "Start recording",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDiscard,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("whatsapp_voicenote_discard")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Re-record", color = colors.textPrimary)
                    }

                    Button(
                        onClick = { onShareToWhatsApp(recordedFile) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF10B981),
                            contentColor = Color(0xFF062118)
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("whatsapp_voicenote_share")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share to WhatsApp", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
