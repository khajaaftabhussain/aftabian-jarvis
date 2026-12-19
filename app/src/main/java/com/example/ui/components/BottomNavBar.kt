package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppTab
import com.example.ui.theme.PrismThemeTokens
import com.example.ui.theme.luxuryGlassInteractive

@Composable
fun BottomNavBar(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismThemeTokens.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.headerGlass)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(thickness = 1.dp, color = colors.borderStrong)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val icon = when (tab) {
                    AppTab.CHAT -> if (selected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
                    AppTab.TOOLS -> if (selected) Icons.Rounded.GridView else Icons.Outlined.GridView
                    AppTab.CALENDAR -> if (selected) Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth
                    AppTab.MAPS -> if (selected) Icons.Rounded.Map else Icons.Outlined.Map
                    AppTab.VELTRIX -> if (selected) Icons.Rounded.Info else Icons.Outlined.Info
                }
                val activeTint = colors.gold
                val pillShape = RoundedCornerShape(50)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .luxuryGlassInteractive(
                            shape = RoundedCornerShape(16.dp),
                            baseColor = Color.Transparent,
                            baseBorderColor = Color.Transparent,
                            hoverBorderColor = colors.goldBorder,
                            glowTint = colors.gold,
                            onClick = { onSelectTab(tab) }
                        )
                        .testTag("bottom_nav_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .then(
                                    if (selected) {
                                        Modifier
                                            .shadow(
                                                elevation = 14.dp,
                                                shape = pillShape,
                                                ambientColor = colors.gold.copy(alpha = 0.65f),
                                                spotColor = colors.accentStart.copy(alpha = 0.65f)
                                            )
                                            .clip(pillShape)
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        Color(0x885B21B6),
                                                        Color(0x66E4B56F)
                                                    )
                                                )
                                            )
                                            .border(
                                                width = 1.4.dp,
                                                brush = Brush.horizontalGradient(
                                                    listOf(colors.accentEnd, colors.gold)
                                                ),
                                                shape = pillShape
                                            )
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = if (selected) activeTint else colors.textMuted,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Text(
                            text = tab.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (selected) activeTint else colors.textMuted,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        )
                    }
                }
            }
        }
    }
}
