package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Face3
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.VoiceGender
import com.example.ui.theme.PrismThemeTokens

/**
 * Compact dual gold-ringed avatar switcher for selecting the Male or Female voice persona.
 */
@Composable
fun VoicePersonaSwitcher(
    selected: VoiceGender,
    onSelect: (VoiceGender) -> Unit,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true,
    compact: Boolean = false
) {
    val colors = PrismThemeTokens.colors
    val containerShape = RoundedCornerShape(50)

    Row(
        modifier = modifier
            .clip(containerShape)
            .background(colors.surfaceGlass)
            .border(1.dp, colors.goldBorder.copy(alpha = 0.45f), containerShape)
            .padding(horizontal = if (compact) 4.dp else 8.dp, vertical = if (compact) 2.dp else 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 10.dp)
    ) {
        PersonaAvatarButton(
            gender = VoiceGender.FEMALE,
            icon = Icons.Outlined.Face3,
            isSelected = selected == VoiceGender.FEMALE,
            showLabel = showLabels,
            compact = compact,
            onClick = { onSelect(VoiceGender.FEMALE) },
            testTag = "voice_gender_female"
        )
        PersonaAvatarButton(
            gender = VoiceGender.MALE,
            icon = Icons.Outlined.Face,
            isSelected = selected == VoiceGender.MALE,
            showLabel = showLabels,
            compact = compact,
            onClick = { onSelect(VoiceGender.MALE) },
            testTag = "voice_gender_male"
        )
    }
}

@Composable
private fun PersonaAvatarButton(
    gender: VoiceGender,
    icon: ImageVector,
    isSelected: Boolean,
    showLabel: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = PrismThemeTokens.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val ringWidth by animateDpAsState(
        targetValue = when {
            isSelected -> 2.5.dp
            isHovered -> 1.8.dp
            else -> 1.dp
        },
        animationSpec = tween(durationMillis = 180),
        label = "voice_ring_width"
    )
    val ringColor by animateColorAsState(
        targetValue = when {
            isSelected -> colors.gold
            isHovered -> colors.gold.copy(alpha = 0.72f)
            else -> colors.goldBorder.copy(alpha = 0.4f)
        },
        animationSpec = tween(durationMillis = 180),
        label = "voice_ring_color"
    )
    val labelColor by animateColorAsState(
        targetValue = if (isSelected) colors.goldText else colors.textMuted,
        animationSpec = tween(durationMillis = 180),
        label = "voice_label_color"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isSelected) colors.gold else colors.textSecondary,
        animationSpec = tween(durationMillis = 180),
        label = "voice_icon_tint"
    )

    val circleSize = if (compact) 32.dp else 36.dp
    val iconSize = if (compact) 18.dp else 20.dp
    val bgBrush = if (isSelected) {
        Brush.radialGradient(
            listOf(colors.gold.copy(alpha = 0.28f), colors.goldSoft.copy(alpha = 0.55f))
        )
    } else {
        Brush.radialGradient(
            listOf(colors.surfaceElevated, colors.surfaceGlass)
        )
    }

    val stateDesc = if (isSelected) "selected" else "not selected"

    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = colors.gold),
                role = Role.RadioButton,
                onClick = onClick
            )
            .semantics {
                this.selected = isSelected
                contentDescription = "${gender.label} voice persona, $stateDesc"
            }
            .padding(horizontal = if (compact) 4.dp else 6.dp, vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(circleSize)
                .then(
                    if (isSelected) {
                        Modifier.shadow(
                            elevation = 10.dp,
                            shape = CircleShape,
                            ambientColor = colors.gold.copy(alpha = 0.85f),
                            spotColor = colors.gold.copy(alpha = 0.9f)
                        )
                    } else {
                        Modifier
                    }
                )
                .clip(CircleShape)
                .background(bgBrush)
                .border(width = ringWidth, color = ringColor, shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }

        if (showLabel) {
            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = gender.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = labelColor,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                )
            }
        }
    }
}
