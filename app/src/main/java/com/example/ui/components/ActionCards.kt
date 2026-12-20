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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.CallMode
import com.example.core.CommandRouter
import com.example.data.model.ContactChoice
import com.example.data.model.MessageActionCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PrismThemeTokens
import com.example.ui.theme.ToolTeal

@Composable
fun MessageActionCardView(
    card: MessageActionCard,
    onCallNow: (String) -> Unit,
    onSelectContactChoice: (ContactChoice) -> Unit,
    onSelectWhatsAppChoice: (ContactChoice, String) -> Unit,
    onRecordVoiceNote: (String?) -> Unit,
    onSaveMissingContact: (String) -> Unit,
    onToast: (String) -> Unit,
    weatherEffectsEnabled: Boolean = true,
    onToggleWeatherEffects: (Boolean) -> Unit = {},
    onRefreshWeather: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = PrismThemeTokens.colors

    when (card) {
        is MessageActionCard.CallingCard -> {
            val isDirect = card.callMode == CallMode.DIRECT.wireValue
            val statusText = if (isDirect) {
                "Calling ${card.name}..."
            } else {
                "Opening dialer for ${card.name}..."
            }

            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.goldBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp)
                    .testTag("calling_card"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Status indicator row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isDirect) {
                        PulsingLavenderGoldDot()
                    } else {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(colors.gold.copy(alpha = 0.7f))
                        )
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (isDirect) colors.goldText else colors.textSecondary,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.testTag("calling_card_status")
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(colors.goldSoft)
                            .border(1.dp, colors.goldBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Call,
                            contentDescription = null,
                            tint = colors.gold,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (card.nickname.isNotBlank()) "${card.name} (${card.nickname})" else card.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = CommandRouter.cleanDialNumber(card.phone),
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = colors.goldText,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onCallNow(card.phone) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.gold,
                            contentColor = colors.onGold
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("call_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Call,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Call Now")
                    }

                    OutlinedButton(
                        onClick = {
                            if (!CommandRouter.launchWhatsApp(context, card.phone)) {
                                onToast("Could not open WhatsApp.")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_whatsapp_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Chat,
                            contentDescription = null,
                            tint = colors.success,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("WhatsApp", color = colors.textPrimary)
                    }
                }
            }
        }

        is MessageActionCard.ContactChoices -> {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.goldBorder.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Multiple contacts match \"${card.query}\":",
                    style = MaterialTheme.typography.labelLarge.copy(color = colors.textPrimary)
                )
                card.matches.forEach { choice ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                            .clickable { onSelectContactChoice(choice) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (choice.nickname.isNotBlank()) "${choice.name} (${choice.nickname})" else choice.name,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            Text(
                                text = choice.phone,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = colors.textMuted,
                                    fontFamily = JetBrainsMonoFontFamily
                                )
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.Call,
                            contentDescription = "Call ${choice.name}",
                            tint = colors.gold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        is MessageActionCard.SaveContactPrompt -> {
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.goldBorder.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Not found in your contacts",
                    style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onSaveMissingContact(card.suggestedName) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.gold,
                        contentColor = colors.onGold
                    ),
                    modifier = Modifier.testTag("save_missing_contact_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("+ Save ${card.suggestedName}")
                }
            }
        }

        is MessageActionCard.WhatsAppDraftCard -> {
            var draftText by remember(card.phone, card.messageText) { mutableStateOf(card.messageText) }
            var isEditingText by remember(card.phone, card.messageText) { mutableStateOf(false) }
            val cleanedDisplay = remember(card.phone) {
                val digits = CommandRouter.cleanDigits(card.phone)
                if (digits.length == 10) "+91 $digits" else CommandRouter.cleanDialNumber(card.phone)
            }

            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surfaceElevated)
                    .border(1.2.dp, ToolTeal.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
                    .padding(14.dp)
                    .testTag("whatsapp_draft_card"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ToolTeal.copy(alpha = 0.18f))
                            .border(1.dp, ToolTeal.copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Chat,
                            contentDescription = null,
                            tint = ToolTeal,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (card.nickname.isNotBlank()) "${card.name} (${card.nickname})" else card.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = "WhatsApp • $cleanedDisplay",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = ToolTeal,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        )
                    }
                    OutlinedButton(
                        onClick = { isEditingText = !isEditingText },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("whatsapp_draft_edit_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit message",
                            tint = colors.gold,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isEditingText) "Done" else "Edit", color = colors.goldText)
                    }
                }

                // Editable message preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface.copy(alpha = 0.72f))
                        .border(
                            1.dp,
                            if (isEditingText) colors.gold else colors.borderStrong,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    if (isEditingText) {
                        BasicTextField(
                            value = draftText,
                            onValueChange = { draftText = it },
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.gold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("whatsapp_draft_input")
                        )
                    } else {
                        Text(
                            text = draftText.ifBlank { "(Empty message)" },
                            style = MaterialTheme.typography.bodyMedium.copy(color = colors.textPrimary)
                        )
                    }
                }

                // Primary action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (!CommandRouter.launchWhatsApp(context, card.phone, draftText)) {
                                onToast("Could not open WhatsApp.")
                            }
                        },
                        enabled = draftText.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF10B981),
                            contentColor = Color(0xFF062118)
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("whatsapp_draft_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Send on WhatsApp", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cb?.setPrimaryClip(ClipData.newPlainText("WhatsApp Draft", draftText))
                            onToast("Message copied to clipboard")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("whatsapp_draft_copy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copy text",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    OutlinedButton(
                        onClick = { onRecordVoiceNote(card.name) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("whatsapp_draft_voicenote_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.GraphicEq,
                            contentDescription = "Record voice note for WhatsApp",
                            tint = colors.gold,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        is MessageActionCard.WhatsAppContactChoices -> {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surfaceElevated)
                    .border(1.dp, ToolTeal.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Multiple contacts match \"${card.query}\". Choose who to message:",
                    style = MaterialTheme.typography.labelLarge.copy(color = colors.textPrimary)
                )
                card.matches.forEach { choice ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                            .clickable { onSelectWhatsAppChoice(choice, card.messageText) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (choice.nickname.isNotBlank()) "${choice.name} (${choice.nickname})" else choice.name,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            Text(
                                text = choice.phone,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = colors.textMuted,
                                    fontFamily = JetBrainsMonoFontFamily
                                )
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.Chat,
                            contentDescription = "Draft WhatsApp message for ${choice.name}",
                            tint = ToolTeal,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        is MessageActionCard.WeatherCard -> {
            WeatherEffectCard(
                report = card.report,
                effectsEnabled = weatherEffectsEnabled,
                onToggleEffects = onToggleWeatherEffects,
                onRefresh = { onRefreshWeather(card.report.city) },
                modifier = modifier
            )
        }
    }
}

@Composable
private fun PulsingLavenderGoldDot() {
    val colors = PrismThemeTokens.colors
    val infinite = rememberInfiniteTransition(label = "direct_call_pulse")
    val scale by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val alpha by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .scale(scale)
                .alpha(alpha * 0.4f)
                .clip(CircleShape)
                .background(colors.visualizerBrush)
        )
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(colors.visualizerBrush)
        )
    }
}
