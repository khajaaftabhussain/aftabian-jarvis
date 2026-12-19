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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.PrismThemeTokens

/**
 * Clean Calendar header matching the Aftabian Jarvis reference screenshot:
 * Brand emblem + "Aftabian Jarvis" on the left, warm champagne-gold calendar icon on the right.
 */
@Composable
fun CalendarTopBar(
    onJumpToday: () -> Unit,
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
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.surfaceElevated.copy(alpha = 0.85f))
                        .border(1.dp, colors.goldBorder.copy(alpha = 0.7f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    BrandEmblemMark(size = 24.dp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Aftabian Jarvis",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }

            IconButton(
                onClick = onJumpToday,
                modifier = Modifier.testTag("calendar_header_today_icon")
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = "Jump to today",
                    tint = colors.gold,
                    modifier = Modifier.size(23.dp)
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = colors.border)
    }
}
