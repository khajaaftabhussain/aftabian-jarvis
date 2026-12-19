package com.example.ui.components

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.GeminiModelOption
import com.example.data.model.PersonaId
import com.example.data.model.TuningSettings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PrismThemeTokens
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun SettingsPopoverDialog(
    settings: TuningSettings,
    canExportChat: Boolean,
    onDismiss: () -> Unit,
    onSelectModel: (GeminiModelOption) -> Unit,
    onTemperatureChange: (Float) -> Unit,
    onMaxTokensChange: (Int) -> Unit,
    onEditCustomPersona: () -> Unit,
    onExportSaveFile: () -> Unit,
    onExportShare: () -> Unit,
    onClearAllHistory: () -> Unit
) {
    val colors = PrismThemeTokens.colors
    var confirmClear by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surface)
                .border(1.dp, colors.borderStrong, RoundedCornerShape(20.dp))
                .verticalScroll(rememberScrollState())
                .padding(bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Model & Tuning",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close settings",
                        tint = colors.textSecondary
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = colors.border)

            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Model picker
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "GEMINI MODEL",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.textMuted,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    GeminiModelOption.entries.forEach { option ->
                        val selected = option == settings.selectedModel
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) colors.accentStart.copy(alpha = 0.14f)
                                    else colors.surfaceElevated
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) colors.accentStart else colors.border,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onSelectModel(option) }
                                .padding(12.dp)
                                .testTag("model_option_${option.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = option.displayName,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                    Text(
                                        text = option.badge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = colors.goldText
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(colors.goldSoft)
                                            .border(1.dp, colors.goldBorder.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = option.description,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = colors.textMuted
                                    )
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = colors.accentEnd,
                                    modifier = Modifier
                                        .padding(start = 8.dp)
                                        .size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Temperature slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Temperature",
                            style = MaterialTheme.typography.labelLarge.copy(color = colors.textPrimary)
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f", settings.temperature),
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = colors.goldText,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        )
                    }
                    Slider(
                        value = settings.temperature,
                        onValueChange = { raw ->
                            val stepped = (raw * 10f).roundToInt() / 10f
                            onTemperatureChange(stepped)
                        },
                        valueRange = 0f..2f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.gold,
                            activeTrackColor = colors.accentStart,
                            inactiveTrackColor = colors.borderStrong
                        ),
                        modifier = Modifier.testTag("temperature_slider")
                    )
                    Text(
                        text = "Lower values are focused and deterministic; higher values are more creative.",
                        style = MaterialTheme.typography.bodySmall.copy(color = colors.textMuted)
                    )
                }

                // Max output tokens slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Max Output Tokens",
                            style = MaterialTheme.typography.labelLarge.copy(color = colors.textPrimary)
                        )
                        Text(
                            text = "${settings.maxOutputTokens}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = colors.goldText,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        )
                    }
                    Slider(
                        value = settings.maxOutputTokens.toFloat(),
                        onValueChange = { raw ->
                            val rounded = ((raw / 512f).roundToInt() * 512).coerceIn(512, 8192)
                            onMaxTokensChange(rounded)
                        },
                        valueRange = 512f..8192f,
                        steps = 14,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.gold,
                            activeTrackColor = colors.accentStart,
                            inactiveTrackColor = colors.borderStrong
                        ),
                        modifier = Modifier.testTag("max_tokens_slider")
                    )
                }

                // Custom Persona quick edit
                OutlinedButton(
                    onClick = onEditCustomPersona,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (settings.selectedPersonaId == PersonaId.CUSTOM) {
                            "Edit Custom System Instruction"
                        } else {
                            "Configure Custom Persona"
                        },
                        color = colors.textPrimary
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = colors.border)

                // Export chat as Markdown
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "EXPORT & HISTORY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = colors.textMuted,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onExportSaveFile,
                            enabled = canExportChat,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accentStart,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("export_md_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Save .md")
                        }
                        OutlinedButton(
                            onClick = onExportShare,
                            enabled = canExportChat,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Share")
                        }
                    }

                    if (!confirmClear) {
                        TextButton(
                            onClick = { confirmClear = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteSweep,
                                contentDescription = null,
                                tint = colors.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Clear all chat history", color = colors.error)
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.errorSoft)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Delete all chats?",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = colors.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Row {
                                TextButton(onClick = { confirmClear = false }) {
                                    Text("Cancel", color = colors.textSecondary)
                                }
                                TextButton(
                                    onClick = {
                                        confirmClear = false
                                        onClearAllHistory()
                                    }
                                ) {
                                    Text("Delete", color = colors.error, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomPersonaDialog(
    initialInstruction: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val colors = PrismThemeTokens.colors
    var draft by remember(initialInstruction) { mutableStateOf(initialInstruction) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(colors.surface)
                .border(1.dp, colors.borderStrong, RoundedCornerShape(20.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Custom Persona",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Text(
                text = "Define how Aftabian Jarvis should think, format responses, and speak when Custom Persona is selected.",
                style = MaterialTheme.typography.bodySmall.copy(color = colors.textSecondary)
            )
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                minLines = 4,
                maxLines = 8,
                placeholder = { Text("e.g., Answer concisely like a principal Android engineer…") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_persona_input")
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = colors.textSecondary)
                }
                Spacer(modifier = Modifier.size(6.dp))
                Button(
                    onClick = { onSave(draft) },
                    enabled = draft.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accentStart,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("save_custom_persona_button")
                ) {
                    Text("Save Persona")
                }
            }
        }
    }
}
