package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.model.AppLanguage
import com.example.data.model.VoiceGender
import com.example.ui.theme.PrismThemeTokens
import com.example.ui.theme.cabinLoungeAmbientBackground
import com.example.ui.theme.luxuryGlassPanel
import kotlin.math.sin

@Composable
fun FullScreenVoiceModal(
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    voiceGender: VoiceGender,
    onSelectVoiceGender: (VoiceGender) -> Unit,
    selectedLanguage: AppLanguage,
    replyInSelectedLanguage: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleReplyInSelectedLanguage: (Boolean) -> Unit,
    rmsLevel: Float,
    elapsedSeconds: Int,
    partialTranscript: String,
    lastUserTranscript: String,
    lastAiReply: String,
    onStartOrCommitMic: () -> Unit,
    onInterruptOrStop: () -> Unit,
    onClose: () -> Unit
) {
    val colors = PrismThemeTokens.colors
    val infinite = rememberInfiniteTransition(label = "voice_modal_wave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val statusText = when {
        isListening -> "Listening… ${elapsedSeconds}s"
        isThinking -> "Thinking…"
        isSpeaking -> "Speaking reply…"
        else -> "Tap the mic to speak naturally"
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .cabinLoungeAmbientBackground()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp)
        ) {
            // Top bar + compact voice persona switcher
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BrandEmblemMark(size = 30.dp)
                        Column {
                            Text(
                                text = "Live Voice Chat",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (isListening || isSpeaking) colors.gold else colors.textMuted
                                )
                            )
                        }
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("voice_modal_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close live voice chat",
                            tint = colors.textPrimary
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VoicePersonaSwitcher(
                        selected = voiceGender,
                        onSelect = onSelectVoiceGender,
                        compact = true
                    )
                    LanguageSelectorPill(
                        selectedLanguage = selectedLanguage,
                        replyInSelectedLanguage = replyInSelectedLanguage,
                        onSelectLanguage = onSelectLanguage,
                        onToggleReplyInSelectedLanguage = onToggleReplyInSelectedLanguage,
                        compact = true
                    )
                }
            }

            // Center visualizer & transcript
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .padding(vertical = 64.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Full-width frequency bar visualizer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .luxuryGlassPanel(
                            shape = RoundedCornerShape(26.dp),
                            borderColor = if (isListening || isSpeaking) colors.goldBorder else colors.borderStrong
                        )
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                ) {
                    val barCount = 18
                    repeat(barCount) { idx ->
                        val activeEnergy = when {
                            isListening -> 0.25f + rmsLevel * 0.75f
                            isSpeaking -> 0.55f
                            isThinking -> 0.28f
                            else -> 0.12f
                        }
                        val wave = ((sin(phase + idx * 0.55f) + 1f) * 0.5f)
                        val barFraction = (0.14f + activeEnergy * wave * 0.82f).coerceIn(0.12f, 0.96f)
                        Box(
                            modifier = Modifier
                                .width(8.dp)
                                .height((82f * barFraction).dp)
                                .clip(RoundedCornerShape(50))
                                .background(colors.visualizerBrush)
                        )
                    }
                }

                // Live transcript & AI reply cards
                if (partialTranscript.isNotBlank() || lastUserTranscript.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .luxuryGlassPanel(shape = RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isListening) "YOU (LIVE)" else "YOU",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.accentEnd,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        CompositionLocalProvider(
                            LocalLayoutDirection provides if (selectedLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                        ) {
                            Text(
                                text = if (isListening && partialTranscript.isNotBlank()) partialTranscript else lastUserTranscript,
                                style = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                if (lastAiReply.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .luxuryGlassPanel(
                                shape = RoundedCornerShape(18.dp),
                                borderColor = colors.goldBorder
                            )
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "AFTABIAN JARVIS • ${selectedLanguage.shortBadge}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = colors.gold,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        CompositionLocalProvider(
                            LocalLayoutDirection provides if (selectedLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                        ) {
                            Text(
                                text = lastAiReply,
                                style = MaterialTheme.typography.bodyMedium.copy(color = colors.textSecondary),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                } else if (!isListening && !isThinking && !isSpeaking) {
                    Text(
                        text = "Ask anything aloud, add a To-Do, take a note, or say \"Call [name]\".",
                        style = MaterialTheme.typography.bodyMedium.copy(color = colors.textMuted),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Bottom controls: Interrupt/Stop + Primary Mic
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                if (isListening || isThinking || isSpeaking) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(colors.errorSoft)
                            .border(1.5.dp, colors.error.copy(alpha = 0.7f), CircleShape)
                            .clickable(onClick = onInterruptOrStop)
                            .testTag("voice_modal_stop_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Interrupt or stop",
                            tint = colors.error,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(CircleShape)
                        .background(colors.sendBrush)
                        .border(2.dp, colors.gold, CircleShape)
                        .clickable(enabled = !isThinking, onClick = onStartOrCommitMic)
                        .testTag("voice_modal_mic_button"),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isThinking -> CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp)
                        )
                        isListening -> Icon(
                            imageVector = Icons.Outlined.Stop,
                            contentDescription = "Send spoken query",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                        else -> Icon(
                            imageVector = Icons.Outlined.Mic,
                            contentDescription = "Start speaking",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(1.dp))
        }
    }
}
