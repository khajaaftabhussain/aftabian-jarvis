package com.example.feature.worldmonitor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.feature.worldmonitor.model.GlobeCountryPin
import com.example.feature.worldmonitor.model.VerificationStatus
import com.example.feature.worldmonitor.theme.WorldMonitorColors

@Composable
fun GlobeCalloutCard(
    pin: GlobeCountryPin,
    onViewFullFeed: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val badgeColor = when (pin.verification) {
        VerificationStatus.CONFIRMED -> WorldMonitorColors.PinConfirmed
        VerificationStatus.DEVELOPING -> WorldMonitorColors.PinDeveloping
        VerificationStatus.UNVERIFIED -> WorldMonitorColors.TextSecondary
    }

    Column(
        modifier = modifier
            .widthIn(min = 230.dp, max = 290.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(WorldMonitorColors.SurfaceGlass)
            .border(1.2.dp, WorldMonitorColors.NeonCyan.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
            .padding(12.dp)
            .testTag("wm_globe_callout"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(text = pin.country.flagEmoji, fontSize = 18.sp)
                Text(
                    text = pin.country.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = WorldMonitorColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onDismiss)
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Close preview",
                    tint = WorldMonitorColors.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Text(
            text = pin.headlineSummary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall.copy(color = WorldMonitorColors.TextPrimary)
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(badgeColor.copy(alpha = 0.16f))
                    .border(1.dp, badgeColor.copy(alpha = 0.6f), RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = pin.verification.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = badgeColor,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }

            pin.activeAlertLabel?.let { alertLabel ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(WorldMonitorColors.PinDisaster.copy(alpha = 0.18f))
                        .border(1.dp, WorldMonitorColors.PinDisaster.copy(alpha = 0.65f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = WorldMonitorColors.PinDisaster,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = alertLabel,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = WorldMonitorColors.PinDisaster,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                }
            }
        }

        Button(
            onClick = onViewFullFeed,
            colors = ButtonDefaults.buttonColors(
                containerColor = WorldMonitorColors.NeonCyan,
                contentColor = WorldMonitorColors.Background
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("wm_view_country_feed_btn")
        ) {
            Text(
                text = "View Full Country Feed",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}
