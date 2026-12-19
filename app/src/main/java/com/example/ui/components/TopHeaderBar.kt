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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PrismThemeTokens

@Composable
fun TopHeaderBar(
    deepThinkingEnabled: Boolean,
    isDarkMode: Boolean,
    showMenuButton: Boolean,
    onMenuClick: () -> Unit,
    onToggleDeepThinking: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenVoiceChat: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onNewChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismThemeTokens.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.loungeHeaderBrush)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showMenuButton) {
                IconButton(
                    onClick = onMenuClick,
                    modifier = Modifier.testTag("sidebar_toggle_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = "Toggle chat history",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(8.dp))
            }

            // Glowing gold-bordered diamond emblem badge
            Box(
                modifier = Modifier
                    .shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(10.dp),
                        ambientColor = colors.gold.copy(alpha = 0.55f),
                        spotColor = colors.accentStart.copy(alpha = 0.55f)
                    )
            ) {
                BrandEmblemMark(size = 30.dp)
            }
            Spacer(modifier = Modifier.width(8.dp))

            // Glowing Champagne Gold Think toggle pill
            Row(
                modifier = Modifier
                    .height(34.dp)
                    .then(
                        if (deepThinkingEnabled) {
                            Modifier.shadow(
                                elevation = 12.dp,
                                shape = RoundedCornerShape(50),
                                ambientColor = colors.gold.copy(alpha = 0.6f),
                                spotColor = colors.gold.copy(alpha = 0.65f)
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (deepThinkingEnabled) {
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0x55E4B56F),
                                    Color(0x33A8762E)
                                )
                            )
                        } else {
                            Brush.horizontalGradient(
                                listOf(colors.surfaceElevated, colors.surfaceElevated)
                            )
                        }
                    )
                    .border(
                        width = if (deepThinkingEnabled) 1.4.dp else 1.dp,
                        color = if (deepThinkingEnabled) colors.gold else colors.border,
                        shape = RoundedCornerShape(50)
                    )
                    .clickable(onClick = onToggleDeepThinking)
                    .padding(horizontal = 11.dp)
                    .testTag("top_thinking_pill"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (deepThinkingEnabled) colors.gold else colors.textMuted)
                )
                Icon(
                    imageVector = Icons.Outlined.Psychology,
                    contentDescription = null,
                    tint = if (deepThinkingEnabled) colors.gold else colors.textMuted,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (deepThinkingEnabled) "Think" else "Fast",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (deepThinkingEnabled) colors.textPrimary else colors.textMuted,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            IconButton(
                onClick = onOpenScanner,
                modifier = Modifier.testTag("top_scanner_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DocumentScanner,
                    contentDescription = "Scan any app or document",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onOpenVoiceChat,
                modifier = Modifier.testTag("top_voice_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.GraphicEq,
                    contentDescription = "Open live voice chat",
                    tint = colors.accentEnd,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onToggleTheme,
                modifier = Modifier.testTag("theme_toggle_button")
            ) {
                Icon(
                    imageVector = if (isDarkMode) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = if (isDarkMode) "Switch to light mode" else "Switch to dark mode",
                    tint = if (isDarkMode) colors.gold else colors.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = "Model and tuning settings",
                    tint = colors.textSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onNewChat,
                modifier = Modifier.testTag("top_new_chat_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "New chat",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = colors.border)
    }
}
