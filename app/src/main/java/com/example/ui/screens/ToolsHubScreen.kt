package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.ImageSearch
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GeminiModelOption
import com.example.data.model.ThinkingBudget
import com.example.ui.theme.PrismThemeTokens
import com.example.ui.theme.ToolAmber
import com.example.ui.theme.ToolAmberSoft
import com.example.ui.theme.ToolIndigo
import com.example.ui.theme.ToolIndigoSoft
import com.example.ui.theme.ToolRose
import com.example.ui.theme.ToolRoseSoft
import com.example.ui.theme.ToolTeal
import com.example.ui.theme.ToolTealSoft
import com.example.ui.theme.luxuryGlassInteractive

@Composable
fun ToolsHubScreen(
    activeModel: GeminiModelOption,
    deepThinkingEnabled: Boolean,
    thinkingBudget: ThinkingBudget,
    onToggleDeepThinking: (Boolean) -> Unit,
    onSelectThinkingBudget: (ThinkingBudget) -> Unit,
    onOpenVision: () -> Unit,
    onOpenNotesAndPhotos: () -> Unit,
    onOpenPdfExpert: () -> Unit,
    onOpenPresentationMaker: () -> Unit,
    onOpenVoiceChat: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenDevMode: () -> Unit = {},
    onOpenWorldMonitor: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = PrismThemeTokens.colors

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item(key = "tools_header") {
            Column(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "TOOLS HUB",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = colors.goldText,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Text(
                    text = "First-class AI studio",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }

        // 1. Deep Thinking Mode hero card (matching screenshot top amber/gold card)
        item(key = "tool_deep_thinking") {
            Column(
                modifier = Modifier
                    .widthIn(max = 700.dp)
                    .fillMaxWidth()
                    .luxuryGlassInteractive(
                        shape = RoundedCornerShape(24.dp),
                        baseColor = if (deepThinkingEnabled) Color(0xCC2C1C0A) else colors.surfaceGlass,
                        baseBorderColor = if (deepThinkingEnabled) colors.gold else colors.borderStrong,
                        hoverBorderColor = colors.gold,
                        glowTint = ToolAmber
                    )
                    .padding(18.dp)
                    .testTag("tool_card_deep_thinking"),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ToolIconTile(
                        icon = Icons.Outlined.Psychology,
                        tint = if (deepThinkingEnabled) ToolAmber else colors.textMuted,
                        bg = if (deepThinkingEnabled) ToolAmberSoft else colors.surfaceElevated
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Deep Thinking Mode",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Text(
                            text = if (deepThinkingEnabled) {
                                "Active — ${activeModel.displayName} reasons step-by-step (${thinkingBudget.label}) for tough questions"
                            } else {
                                "Paused — switched to minimal latency responses"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = if (deepThinkingEnabled) Color(0xFFF3DEC0) else colors.textMuted
                            )
                        )
                    }
                    Switch(
                        checked = deepThinkingEnabled,
                        onCheckedChange = onToggleDeepThinking,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF1A0F03),
                            checkedTrackColor = ToolAmber,
                            uncheckedThumbColor = colors.textMuted,
                            uncheckedTrackColor = colors.surfaceElevated,
                            uncheckedBorderColor = colors.borderStrong
                        ),
                        modifier = Modifier.testTag("deep_thinking_switch")
                    )
                }

                // Thinking budget control strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ThinkingBudget.entries.forEach { budget ->
                        val active = deepThinkingEnabled && thinkingBudget == budget
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) ToolAmber.copy(alpha = 0.25f) else colors.surfaceElevated.copy(alpha = 0.7f)
                                )
                                .border(
                                    1.dp,
                                    if (active) colors.gold else colors.border,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    if (!deepThinkingEnabled) onToggleDeepThinking(true)
                                    onSelectThinkingBudget(budget)
                                }
                                .testTag("thinking_budget_${budget.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = budget.label,
                                maxLines = 1,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (active) colors.gold else colors.textSecondary,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                                )
                            )
                        }
                    }
                }
            }
        }

        // 2. Image Understanding (Vision)
        item(key = "tool_vision") {
            ToolHubCard(
                title = "Image Understanding",
                badge = "Vision",
                subtitle = "Upload or snap photos for deep step-by-step analysis & OCR",
                icon = Icons.Outlined.ImageSearch,
                accent = ToolAmber,
                accentSoft = ToolAmberSoft,
                onClick = onOpenVision,
                testTag = "tool_card_vision"
            )
        }

        // 3. Notes & Photos (Save)
        item(key = "tool_notes") {
            ToolHubCard(
                title = "Notes & Photos",
                badge = "Save",
                subtitle = "Write, save, edit notes, manage To-Dos, and attach saved images",
                icon = Icons.Outlined.EditNote,
                accent = ToolTeal,
                accentSoft = ToolTealSoft,
                onClick = onOpenNotesAndPhotos,
                testTag = "tool_card_notes"
            )
        }

        // 4. PDF Expert (Docs)
        item(key = "tool_pdf") {
            ToolHubCard(
                title = "PDF Expert",
                badge = "Docs",
                subtitle = "Read, summarize, simplify, and ask grounded questions on any PDF",
                icon = Icons.Outlined.Description,
                accent = ToolRose,
                accentSoft = ToolRoseSoft,
                onClick = onOpenPdfExpert,
                testTag = "tool_card_pdf"
            )
        }

        // 5. Presentation Maker (Slides)
        item(key = "tool_slides") {
            ToolHubCard(
                title = "Presentation Maker",
                badge = "Slides",
                subtitle = "Generate structured slide decks & export ready PDF slides",
                icon = Icons.Outlined.Slideshow,
                accent = ToolIndigo,
                accentSoft = ToolIndigoSoft,
                onClick = onOpenPresentationMaker,
                testTag = "tool_card_slides"
            )
        }

        // 6. Voice Chat (Voice)
        item(key = "tool_voice") {
            ToolHubCard(
                title = "Voice Chat",
                badge = "Voice",
                subtitle = "Speak naturally with AI to ask and clarify doubts live",
                icon = Icons.Outlined.GraphicEq,
                accent = colors.gold,
                accentSoft = colors.goldSoft,
                onClick = onOpenVoiceChat,
                testTag = "tool_card_voice"
            )
        }

        // 7. Weather Reports (Weather)
        item(key = "tool_weather") {
            ToolHubCard(
                title = "Weather Reports",
                badge = "Live",
                subtitle = "Real-time forecasts with dynamic rain, storm, snow & sun effects",
                icon = Icons.Outlined.WbSunny,
                accent = Color(0xFF38BDF8),
                accentSoft = Color(0x2838BDF8),
                onClick = onOpenWeather,
                testTag = "tool_card_weather"
            )
        }

        // 8. Developer Mode (IDE)
        item(key = "tool_dev_mode") {
            ToolHubCard(
                title = "Developer Mode",
                badge = "IDE",
                subtitle = "Code assistant, explainer, debugger, converter, DSA practice & research",
                icon = Icons.Outlined.Code,
                accent = Color(0xFF00D9FF),
                accentSoft = Color(0x2400D9FF),
                onClick = onOpenDevMode,
                testTag = "tool_card_dev_mode"
            )
        }

        // 9. World Monitor (Globe)
        item(key = "tool_world_monitor") {
            ToolHubCard(
                title = "World Monitor",
                badge = "3D Globe",
                subtitle = "Interactive rotating globe with live global news, alerts & weather pins",
                icon = Icons.Outlined.Public,
                accent = Color(0xFF168BFF),
                accentSoft = Color(0x26168BFF),
                onClick = onOpenWorldMonitor,
                testTag = "tool_card_world_monitor"
            )
        }

        item(key = "tools_bottom_spacer") {
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ToolHubCard(
    title: String,
    badge: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    accentSoft: Color,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = PrismThemeTokens.colors
    Row(
        modifier = Modifier
            .widthIn(max = 700.dp)
            .fillMaxWidth()
            .luxuryGlassInteractive(
                shape = RoundedCornerShape(24.dp),
                baseColor = colors.surfaceGlass,
                baseBorderColor = accent.copy(alpha = 0.28f),
                hoverBorderColor = accent,
                glowTint = accent,
                onClick = onClick
            )
            .padding(horizontal = 18.dp, vertical = 18.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ToolIconTile(
            icon = icon,
            tint = accent,
            bg = accentSoft
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accentSoft)
                        .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(50))
                        .padding(horizontal = 9.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = colors.textMuted
                )
            )
        }
    }
}

@Composable
private fun ToolIconTile(
    icon: ImageVector,
    tint: Color,
    bg: Color
) {
    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(bg)
            .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(15.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(25.dp)
        )
    }
}
