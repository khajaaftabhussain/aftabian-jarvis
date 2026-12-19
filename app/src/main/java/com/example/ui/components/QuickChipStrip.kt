package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PrismThemeTokens
import com.example.ui.theme.luxuryGlassInteractive

@Composable
fun QuickChipStrip(
    deepThinkingEnabled: Boolean,
    onToggleDeepThinking: () -> Unit,
    onOpenTools: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenContacts: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismThemeTokens.colors
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "chip_thinking") {
            StripPill(
                label = if (deepThinkingEnabled) "Deep Thinking: On" else "Deep Thinking: Off",
                icon = Icons.Outlined.Psychology,
                accentColor = if (deepThinkingEnabled) colors.gold else colors.textMuted,
                isActive = deepThinkingEnabled,
                onClick = onToggleDeepThinking,
                testTag = "quick_chip_thinking"
            )
        }
        item(key = "chip_tools") {
            StripPill(
                label = "Tools",
                icon = Icons.Outlined.GridView,
                accentColor = Color(0xFF22D3EE),
                isActive = false,
                onClick = onOpenTools,
                testTag = "quick_chip_tools"
            )
        }
        item(key = "chip_notes") {
            StripPill(
                label = "Notes",
                icon = Icons.Outlined.EditNote,
                accentColor = Color(0xFFC084FC),
                isActive = false,
                onClick = onOpenNotes,
                testTag = "quick_chip_notes"
            )
        }
        item(key = "chip_calendar") {
            StripPill(
                label = "Calendar",
                icon = Icons.Outlined.CalendarMonth,
                accentColor = colors.accentEnd,
                isActive = false,
                onClick = onOpenCalendar,
                testTag = "quick_chip_calendar"
            )
        }
        item(key = "chip_contacts") {
            StripPill(
                label = "Contacts",
                icon = Icons.Outlined.Contacts,
                accentColor = Color(0xFFFB923C),
                isActive = false,
                onClick = onOpenContacts,
                testTag = "quick_chip_contacts"
            )
        }
    }
}

@Composable
private fun StripPill(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    isActive: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = PrismThemeTokens.colors
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .height(36.dp)
            .then(
                if (isActive) {
                    Modifier.shadow(
                        elevation = 12.dp,
                        shape = shape,
                        ambientColor = accentColor.copy(alpha = 0.6f),
                        spotColor = accentColor.copy(alpha = 0.65f)
                    )
                } else {
                    Modifier
                }
            )
            .luxuryGlassInteractive(
                shape = shape,
                baseColor = if (isActive) accentColor.copy(alpha = 0.22f) else colors.surfaceGlass,
                baseBorderColor = if (isActive) accentColor else accentColor.copy(alpha = 0.36f),
                hoverBorderColor = accentColor,
                glowTint = accentColor,
                onClick = onClick
            )
            .padding(horizontal = 13.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = if (isActive) colors.textPrimary else colors.textSecondary,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium
            )
        )
    }
}
