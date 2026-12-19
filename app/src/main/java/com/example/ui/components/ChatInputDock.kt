package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.AttachmentHelper
import com.example.data.model.AttachmentKind
import com.example.data.model.ChatAttachment
import com.example.ui.theme.PrismThemeTokens
import java.io.File

@Composable
fun ChatInputDock(
    text: String,
    attachments: List<ChatAttachment>,
    isStreaming: Boolean,
    isListening: Boolean,
    rmsLevel: Float,
    elapsedSeconds: Int,
    partialTranscript: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onCameraClick: () -> Unit,
    onAttachImageClick: () -> Unit,
    onAttachFileClick: () -> Unit,
    onRecordVoiceNoteClick: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onMicClick: () -> Unit,
    onVoiceCancel: () -> Unit,
    onVoiceSend: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismThemeTokens.colors
    var attachMenuOpen by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    val canSend = text.isNotBlank() || attachments.isNotEmpty()
    val hasGlow = isFocused || isListening

    Box(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 768.dp)
                .fillMaxWidth()
                .shadow(
                    elevation = if (hasGlow) 18.dp else 8.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = colors.accentStart.copy(alpha = 0.28f),
                    spotColor = colors.accentStart.copy(alpha = 0.34f)
                )
                .clip(RoundedCornerShape(24.dp))
                .background(colors.surfaceGlass.copy(alpha = if (colors.isDark) 0.78f else 0.92f))
                .border(
                    width = if (hasGlow) 1.4.dp else 1.dp,
                    color = if (hasGlow) colors.goldBorder else colors.borderStrong,
                    shape = RoundedCornerShape(24.dp)
                )
                .drawWithContent {
                    drawContent()
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                colors.innerHighlight,
                                Color.Transparent
                            )
                        ),
                        start = Offset(20f, 1.4f),
                        end = Offset(size.width - 20f, 1.4f),
                        strokeWidth = 1.6f
                    )
                }
                .padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 8.dp)
        ) {
            // Removable attachment previews
            AnimatedVisibility(visible = attachments.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(attachments, key = { it.id }) { attachment ->
                        PendingAttachmentChip(
                            attachment = attachment,
                            onRemove = { onRemoveAttachment(attachment.id) }
                        )
                    }
                }
            }

            // Live microphone waveform visualizer while recording
            AnimatedVisibility(
                visible = isListening,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                VoiceVisualizerPanel(
                    rmsLevel = rmsLevel,
                    elapsedSeconds = elapsedSeconds,
                    partialTranscript = partialTranscript,
                    onCancel = onVoiceCancel,
                    onStopAndSend = onVoiceSend,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            // Text input area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 38.dp, max = 148.dp)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (text.isEmpty()) {
                    Text(
                        text = "Message Aftabian Jarvis…",
                        style = MaterialTheme.typography.bodyLarge.copy(color = colors.textMuted)
                    )
                }
                BasicTextField(
                    value = text,
                    onValueChange = onTextChange,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.accentEnd),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isFocused = it.isFocused }
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown &&
                                event.key == Key.Enter &&
                                !event.isShiftPressed
                            ) {
                                if (canSend && !isStreaming) {
                                    onSend()
                                    true
                                } else {
                                    false
                                }
                            } else {
                                false
                            }
                        }
                        .testTag("chat_input_field")
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Controls bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onCameraClick,
                        modifier = Modifier.testTag("camera_capture_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = "Capture photo with camera",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    // Paperclip attachment menu
                    Box {
                        IconButton(
                            onClick = { attachMenuOpen = true },
                            modifier = Modifier.testTag("attach_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AttachFile,
                                contentDescription = "Attach image or file",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = attachMenuOpen,
                            onDismissRequest = { attachMenuOpen = false },
                            containerColor = colors.surfaceElevated,
                            modifier = Modifier.border(
                                1.dp,
                                colors.borderStrong,
                                RoundedCornerShape(12.dp)
                            )
                        ) {
                            DropdownMenuItem(
                                text = { Text("Attach Image (.png, .jpg, .webp)") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Image,
                                        contentDescription = null,
                                        tint = colors.accentEnd,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    attachMenuOpen = false
                                    onAttachImageClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Attach Text or Code File") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.InsertDriveFile,
                                        contentDescription = null,
                                        tint = colors.accentStart,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    attachMenuOpen = false
                                    onAttachFileClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("WhatsApp Voice Note (.m4a)") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.GraphicEq,
                                        contentDescription = null,
                                        tint = colors.gold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    attachMenuOpen = false
                                    onRecordVoiceNoteClick()
                                }
                            )
                        }
                    }

                    // Voice Dictation button
                    MicDictationButton(
                        isListening = isListening,
                        onClick = onMicClick
                    )
                }

                // Send / Stop Generating Button
                if (isStreaming) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.error)
                            .clickable(onClick = onStop)
                            .padding(horizontal = 14.dp)
                            .testTag("stop_generating_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = "Stop generating",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Stop",
                                style = MaterialTheme.typography.labelLarge.copy(color = Color.White)
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .shadow(
                                elevation = if (canSend) 16.dp else 10.dp,
                                shape = CircleShape,
                                ambientColor = colors.gold.copy(alpha = if (canSend) 0.7f else 0.4f),
                                spotColor = colors.accentStart.copy(alpha = if (canSend) 0.65f else 0.4f)
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    if (canSend) {
                                        listOf(Color(0xFF7C3AED), colors.gold)
                                    } else {
                                        listOf(Color(0x995B21B6), Color(0x88B88A44))
                                    }
                                )
                            )
                            .border(
                                width = if (canSend) 1.8.dp else 1.2.dp,
                                brush = Brush.linearGradient(
                                    listOf(colors.accentEnd, colors.gold)
                                ),
                                shape = CircleShape
                            )
                            .clickable(enabled = canSend, onClick = onSend)
                            .testTag("send_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send message",
                            tint = if (canSend) Color.White else Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingAttachmentChip(
    attachment: ChatAttachment,
    onRemove: () -> Unit
) {
    val colors = PrismThemeTokens.colors
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.borderStrong, RoundedCornerShape(12.dp))
    ) {
        if (attachment.kind == AttachmentKind.IMAGE && attachment.localPath != null) {
            Box(modifier = Modifier.size(64.dp)) {
                AsyncImage(
                    model = File(attachment.localPath),
                    contentDescription = attachment.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .minimumInteractiveComponentSize()
                        .size(22.dp)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(Color(0xB809090B))
                        .clickable(onClick = onRemove),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Remove ${attachment.name}",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .height(48.dp)
                    .widthIn(max = 210.dp)
                    .padding(start = 10.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.Description,
                    contentDescription = null,
                    tint = colors.accentEnd,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Text(
                        text = attachment.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium.copy(color = colors.textPrimary)
                    )
                    Text(
                        text = AttachmentHelper.formatSize(attachment.sizeBytes),
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.textMuted)
                    )
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Remove ${attachment.name}",
                        tint = colors.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MicDictationButton(
    isListening: Boolean,
    onClick: () -> Unit
) {
    val colors = PrismThemeTokens.colors
    val infinite = rememberInfiniteTransition(label = "mic_pulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Box(contentAlignment = Alignment.Center) {
        if (isListening) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(colors.accentEnd.copy(alpha = 0.25f))
            )
        }
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag("mic_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Mic,
                contentDescription = if (isListening) "Stop voice dictation" else "Start voice dictation",
                tint = if (isListening) colors.accentEnd else colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun LiveMicPulseDot() {
    val colors = PrismThemeTokens.colors
    val infinite = rememberInfiniteTransition(label = "rec_dot")
    val scale by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(550),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_scale"
    )
    Box(
        modifier = Modifier
            .size(7.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(colors.error)
    )
}
