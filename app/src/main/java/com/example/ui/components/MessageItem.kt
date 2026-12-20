package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.AttachmentHelper
import com.example.data.model.AttachmentKind
import com.example.data.model.ChatAttachment
import com.example.data.model.ChatMessage
import com.example.data.model.ContactChoice
import com.example.data.model.MessageRole
import com.example.ui.theme.PrismThemeTokens
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun MessageItem(
    message: ChatMessage,
    isEditing: Boolean,
    isSpeaking: Boolean,
    onCopyMessage: () -> Unit,
    onSaveToNotes: () -> Unit,
    onCallNow: (String) -> Unit,
    onSelectContactChoice: (ContactChoice) -> Unit,
    onSelectWhatsAppChoice: (ContactChoice, String) -> Unit,
    onRecordVoiceNote: (String?) -> Unit,
    onSaveMissingContact: (String) -> Unit,
    onToast: (String) -> Unit,
    onRegenerate: () -> Unit,
    onStartEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onSubmitEdit: (String) -> Unit,
    onToggleReadAloud: () -> Unit,
    isRtl: Boolean = false,
    weatherEffectsEnabled: Boolean = true,
    onToggleWeatherEffects: (Boolean) -> Unit = {},
    onRefreshWeather: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var visible by remember(message.id) { mutableStateOf(false) }
    LaunchedEffect(message.id) { visible = true }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 8 },
        modifier = modifier
    ) {
        if (message.role == MessageRole.USER) {
            UserMessageBlock(
                message = message,
                isEditing = isEditing,
                isRtl = isRtl,
                onCopy = onCopyMessage,
                onSaveToNotes = onSaveToNotes,
                onStartEdit = onStartEdit,
                onCancelEdit = onCancelEdit,
                onSubmitEdit = onSubmitEdit
            )
        } else {
            AssistantMessageBlock(
                message = message,
                isSpeaking = isSpeaking,
                isRtl = isRtl,
                weatherEffectsEnabled = weatherEffectsEnabled,
                onToggleWeatherEffects = onToggleWeatherEffects,
                onRefreshWeather = onRefreshWeather,
                onCopy = onCopyMessage,
                onSaveToNotes = onSaveToNotes,
                onCallNow = onCallNow,
                onSelectContactChoice = onSelectContactChoice,
                onSelectWhatsAppChoice = onSelectWhatsAppChoice,
                onRecordVoiceNote = onRecordVoiceNote,
                onSaveMissingContact = onSaveMissingContact,
                onToast = onToast,
                onRegenerate = onRegenerate,
                onToggleReadAloud = onToggleReadAloud
            )
        }
    }
}

@Composable
private fun UserMessageBlock(
    message: ChatMessage,
    isEditing: Boolean,
    isRtl: Boolean,
    onCopy: () -> Unit,
    onSaveToNotes: () -> Unit,
    onStartEdit: () -> Unit,
    onCancelEdit: () -> Unit,
    onSubmitEdit: (String) -> Unit
) {
    val colors = PrismThemeTokens.colors
    val context = LocalContext.current
    var draft by remember(message.id, isEditing) { mutableStateOf(message.content) }
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1600L)
            copied = false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        if (message.attachments.isNotEmpty()) {
            MessageAttachmentsRow(
                attachments = message.attachments,
                alignEnd = true
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        if (isEditing) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.accentStart, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                BasicTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.accentEnd),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_message_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onCancelEdit) {
                        Text("Cancel", color = colors.textSecondary)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = { onSubmitEdit(draft) },
                        enabled = draft.isNotBlank() || message.attachments.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accentStart,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("save_edit_button")
                    ) {
                        Text("Save & Submit")
                    }
                }
            }
        } else {
            if (message.content.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.userBubble)
                        .border(1.dp, colors.borderStrong, RoundedCornerShape(18.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        Text(
                            text = message.content,
                            style = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ActionIconButton(
                    icon = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                    label = if (copied) "Copied" else "Copy",
                    tint = if (copied) colors.success else colors.textMuted,
                    onClick = {
                        copyText(context, message.content)
                        copied = true
                        onCopy()
                    }
                )
                ActionIconButton(
                    icon = Icons.Outlined.Edit,
                    label = "Edit",
                    tint = colors.textMuted,
                    onClick = onStartEdit
                )
                if (message.content.isNotBlank()) {
                    ActionIconButton(
                        icon = Icons.Outlined.BookmarkAdd,
                        label = "Save to Notes",
                        tint = colors.textMuted,
                        onClick = onSaveToNotes
                    )
                }
            }
        }
    }
}

@Composable
private fun AssistantMessageBlock(
    message: ChatMessage,
    isSpeaking: Boolean,
    isRtl: Boolean,
    weatherEffectsEnabled: Boolean,
    onToggleWeatherEffects: (Boolean) -> Unit,
    onRefreshWeather: (String) -> Unit,
    onCopy: () -> Unit,
    onSaveToNotes: () -> Unit,
    onCallNow: (String) -> Unit,
    onSelectContactChoice: (ContactChoice) -> Unit,
    onSelectWhatsAppChoice: (ContactChoice, String) -> Unit,
    onRecordVoiceNote: (String?) -> Unit,
    onSaveMissingContact: (String) -> Unit,
    onToast: (String) -> Unit,
    onRegenerate: () -> Unit,
    onToggleReadAloud: () -> Unit
) {
    val colors = PrismThemeTokens.colors
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1600L)
            copied = false
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            if (message.isStreaming) {
                PulsingStreamDot()
            } else {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(colors.visualizerBrush)
                )
            }
            Text(
                text = "Aftabian Jarvis",
                style = MaterialTheme.typography.labelLarge.copy(
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            )
            if (message.isStreaming) {
                Text(
                    text = "Streaming…",
                    style = MaterialTheme.typography.labelSmall.copy(color = colors.accentEnd)
                )
            }
        }

        if (message.content.isNotEmpty()) {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                MarkdownRenderer(
                    markdown = message.content,
                    onCopied = onCopy,
                    modifier = Modifier.padding(start = 2.dp)
                )
            }
        } else if (message.isStreaming) {
            ThinkingSkeletonRow()
        }

        if (message.errorMessage != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.errorSoft)
                    .border(1.dp, colors.error.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = "Error",
                    tint = colors.error,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = message.errorMessage,
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.error),
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.error)
                        .clickable(onClick = onRegenerate)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("retry_message_button")
                ) {
                    Text(
                        text = "Retry",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }

        if (message.actionCard != null) {
            Spacer(modifier = Modifier.height(10.dp))
            MessageActionCardView(
                card = message.actionCard,
                onCallNow = onCallNow,
                onSelectContactChoice = onSelectContactChoice,
                onSelectWhatsAppChoice = onSelectWhatsAppChoice,
                onRecordVoiceNote = onRecordVoiceNote,
                onSaveMissingContact = onSaveMissingContact,
                onToast = onToast,
                weatherEffectsEnabled = weatherEffectsEnabled,
                onToggleWeatherEffects = onToggleWeatherEffects,
                onRefreshWeather = onRefreshWeather
            )
        }

        if (!message.isStreaming) {
            Row(
                modifier = Modifier.padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (message.content.isNotBlank()) {
                    ActionIconButton(
                        icon = if (copied) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                        label = if (copied) "Copied" else "Copy",
                        tint = if (copied) colors.success else colors.textMuted,
                        onClick = {
                            copyText(context, message.content)
                            copied = true
                            onCopy()
                        }
                    )
                }
                ActionIconButton(
                    icon = Icons.Outlined.Refresh,
                    label = "Regenerate",
                    tint = colors.textMuted,
                    onClick = onRegenerate
                )
                if (message.content.isNotBlank()) {
                    ActionIconButton(
                        icon = if (isSpeaking) Icons.Outlined.StopCircle else Icons.Outlined.VolumeUp,
                        label = if (isSpeaking) "Stop reading" else "Read aloud",
                        tint = if (isSpeaking) colors.accentEnd else colors.textMuted,
                        onClick = onToggleReadAloud
                    )
                    ActionIconButton(
                        icon = Icons.Outlined.BookmarkAdd,
                        label = "Save to Notes",
                        tint = colors.textMuted,
                        onClick = onSaveToNotes
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageAttachmentsRow(
    attachments: List<ChatAttachment>,
    alignEnd: Boolean
) {
    val colors = PrismThemeTokens.colors
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp, if (alignEnd) Alignment.End else Alignment.Start)
    ) {
        items(attachments, key = { it.id }) { att ->
            if (att.kind == AttachmentKind.IMAGE && att.localPath != null) {
                AsyncImage(
                    model = File(att.localPath),
                    contentDescription = att.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, colors.borderStrong, RoundedCornerShape(12.dp))
                )
            } else {
                Row(
                    modifier = Modifier
                        .widthIn(max = 200.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surfaceElevated)
                        .border(1.dp, colors.borderStrong, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        tint = colors.accentEnd,
                        modifier = Modifier.size(16.dp)
                    )
                    Column {
                        Text(
                            text = att.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelMedium.copy(color = colors.textPrimary)
                        )
                        Text(
                            text = AttachmentHelper.formatSize(att.sizeBytes),
                            style = MaterialTheme.typography.labelSmall.copy(color = colors.textMuted)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PulsingStreamDot() {
    val colors = PrismThemeTokens.colors
    val infinite = rememberInfiniteTransition(label = "stream_pulse")
    val alpha by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    Box(
        modifier = Modifier
            .size(20.dp)
            .alpha(alpha)
            .clip(CircleShape)
            .background(colors.visualizerBrush)
    )
}

@Composable
private fun ThinkingSkeletonRow() {
    val colors = PrismThemeTokens.colors
    val infinite = rememberInfiniteTransition(label = "thinking_dots")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    Row(
        modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { idx ->
            val active = (phase - idx).let { d -> (1f - kotlin.math.abs(d)).coerceIn(0.28f, 1f) }
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(active)
                    .clip(CircleShape)
                    .background(colors.accentBrush)
            )
        }
    }
}

@Composable
private fun ActionIconButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

private fun copyText(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("Aftabian Jarvis message", text))
}
