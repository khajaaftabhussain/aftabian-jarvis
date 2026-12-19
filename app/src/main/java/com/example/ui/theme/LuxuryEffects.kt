package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Heavy frosted-glass surface with an inner top specular highlight (rgba(255,255,255,0.16))
 * and thick interactive hover/press feedback: border shift to Champagne Gold / Lavender,
 * glowing lavender-gold shadow, -4dp lift on hover, and 0.98 press scale.
 */
fun Modifier.luxuryGlassInteractive(
    shape: Shape = RoundedCornerShape(22.dp),
    baseColor: Color? = null,
    baseBorderColor: Color? = null,
    hoverBorderColor: Color? = null,
    glowTint: Color? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val colors = PrismThemeTokens.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    val surfaceFill = baseColor ?: colors.surfaceGlass
    val restingBorder = baseBorderColor ?: colors.borderStrong
    val activeBorder = hoverBorderColor ?: colors.gold
    val activeGlow = glowTint ?: colors.accentStart

    val borderColor by animateColorAsState(
        targetValue = when {
            isHovered && enabled -> activeBorder
            isPressed && enabled -> colors.accentEnd
            else -> restingBorder
        },
        animationSpec = tween(160),
        label = "glass_border"
    )
    val borderWidth by animateDpAsState(
        targetValue = if ((isHovered || isPressed) && enabled) 2.dp else 1.dp,
        animationSpec = tween(140),
        label = "glass_border_w"
    )
    val translationY by animateFloatAsState(
        targetValue = if (isHovered && enabled) -10f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "glass_lift"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.98f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "glass_press"
    )
    val elevation by animateDpAsState(
        targetValue = when {
            isHovered && enabled -> 18.dp
            isPressed && enabled -> 6.dp
            else -> 4.dp
        },
        animationSpec = tween(160),
        label = "glass_elev"
    )

    val ringModifier = if (isHovered && enabled) {
        Modifier.border(
            width = 3.dp,
            color = colors.gold.copy(alpha = 0.28f),
            shape = shape
        )
    } else {
        Modifier
    }

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(
                color = colors.accentEnd.copy(alpha = 0.25f)
            ),
            enabled = enabled,
            onClick = onClick
        )
    } else {
        Modifier
    }

    this
        .graphicsLayer {
            this.translationY = translationY
            this.scaleX = scale
            this.scaleY = scale
        }
        .shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = if (isHovered) activeGlow.copy(alpha = 0.45f) else colors.royalIndigo.copy(alpha = 0.35f),
            spotColor = if (isHovered) activeGlow.copy(alpha = 0.55f) else colors.royalIndigo.copy(alpha = 0.4f)
        )
        .clip(shape)
        .background(
            Brush.verticalGradient(
                listOf(
                    surfaceFill.copy(alpha = (surfaceFill.alpha + 0.08f).coerceAtMost(0.95f)),
                    surfaceFill
                )
            )
        )
        .then(ringModifier)
        .border(width = borderWidth, color = borderColor, shape = shape)
        .drawWithContent {
            drawContent()
            // Subtle inner top specular hairline highlight
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        colors.innerHighlight,
                        Color.Transparent
                    )
                ),
                start = Offset(16f, 1.5f),
                end = Offset(size.width - 16f, 1.5f),
                strokeWidth = 1.6f
            )
        }
        .hoverable(interactionSource = interactionSource, enabled = enabled)
        .then(clickModifier)
}

/**
 * Lightweight frosted glass container with top inner highlight (non-interactive).
 */
@Composable
fun Modifier.luxuryGlassPanel(
    shape: Shape = RoundedCornerShape(20.dp),
    borderWidth: Dp = 1.dp,
    borderColor: Color? = null,
    backgroundColor: Color? = null
): Modifier {
    val colors = PrismThemeTokens.colors
    val fill = backgroundColor ?: colors.surfaceGlass
    val stroke = borderColor ?: colors.borderStrong
    return this
        .clip(shape)
        .background(fill)
        .border(borderWidth, stroke, shape)
        .drawWithContent {
            drawContent()
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        colors.innerHighlight,
                        Color.Transparent
                    )
                ),
                start = Offset(12f, 1.2f),
                end = Offset(size.width - 12f, 1.2f),
                strokeWidth = 1.4f
            )
        }
}
