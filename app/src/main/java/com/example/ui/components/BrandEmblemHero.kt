package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DesertLavender
import com.example.ui.theme.PrismThemeTokens
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.TwilightLavender
import com.example.ui.theme.luxuryGlassInteractive

/**
 * Compact custom brand emblem (angled jet-wing / compass diamond fused with a soundwave arc).
 * Uses zero user/character avatars.
 */
@Composable
fun BrandEmblemMark(
    modifier: Modifier = Modifier,
    size: Dp = 30.dp
) {
    val colors = PrismThemeTokens.colors
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(
                Brush.linearGradient(
                    listOf(RoyalIndigo, colors.midnightNavy)
                )
            )
            .border(1.2.dp, ChampagneGold.copy(alpha = 0.85f), RoundedCornerShape(size * 0.28f)),
        contentAlignment = Alignment.Center
    ) {
        VeltrixWingCanvas(modifier = Modifier.fillMaxSize(0.76f))
    }
}

/**
 * Orbital frosted-glass Brand Emblem Hero matching the aurora redesign screenshot:
 * concentric soft halos, dual tilted gold/lavender orbital rings, glowing rounded-square emblem,
 * and a crisp "Tap to greet" glass pill directly below.
 */
@Composable
fun BrandEmblemHero(
    isGreetingPlaying: Boolean,
    onTapGreeting: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = PrismThemeTokens.colors
    val infinite = rememberInfiniteTransition(label = "emblem_glow")
    val glowAlpha by infinite.animateFloat(
        initialValue = if (isGreetingPlaying) 0.52f else 0.30f,
        targetValue = if (isGreetingPlaying) 0.92f else 0.64f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isGreetingPlaying) 900 else 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )
    val glowBrush = remember {
        Brush.radialGradient(
            listOf(
                ChampagneGold.copy(alpha = 0.42f),
                DesertLavender.copy(alpha = 0.44f),
                Color(0xFF22D3EE).copy(alpha = 0.16f),
                Color.Transparent
            )
        )
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(width = 212.dp, height = 136.dp),
            contentAlignment = Alignment.Center
        ) {
            // Pulsing ambient halo
            Box(
                modifier = Modifier
                    .size(148.dp)
                    .graphicsLayer { alpha = glowAlpha }
                    .clip(CircleShape)
                    .background(glowBrush)
            )

            // Concentric frosted circles + dual tilted orbital rings
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f

                // Outer delicate halo rings
                drawCircle(
                    color = ChampagneGold.copy(alpha = 0.22f),
                    radius = size.height * 0.46f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.4f)
                )
                drawCircle(
                    color = TwilightLavender.copy(alpha = 0.16f),
                    radius = size.height * 0.53f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.1f)
                )

                // Back tilted gold-to-lavender orbital ellipse
                rotate(degrees = -18f, pivot = Offset(cx, cy)) {
                    drawOval(
                        brush = Brush.horizontalGradient(
                            listOf(
                                ChampagneGold.copy(alpha = 0.12f),
                                ChampagneGold.copy(alpha = 0.72f),
                                TwilightLavender.copy(alpha = 0.55f),
                                ChampagneGold.copy(alpha = 0.18f)
                            )
                        ),
                        topLeft = Offset(cx - 88.dp.toPx(), cy - 26.dp.toPx()),
                        size = Size(176.dp.toPx(), 52.dp.toPx()),
                        style = Stroke(width = 1.8f, cap = StrokeCap.Round)
                    )
                }

                // Secondary subtle cross-orbit
                rotate(degrees = 14f, pivot = Offset(cx, cy)) {
                    drawOval(
                        brush = Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                Color(0xFF22D3EE).copy(alpha = 0.28f),
                                ChampagneGold.copy(alpha = 0.35f),
                                Color.Transparent
                            )
                        ),
                        topLeft = Offset(cx - 80.dp.toPx(), cy - 22.dp.toPx()),
                        size = Size(160.dp.toPx(), 44.dp.toPx()),
                        style = Stroke(width = 1.2f)
                    )
                }
            }

            // Frosted gold-rimmed rounded-square emblem badge
            val badgeShape = RoundedCornerShape(28.dp)
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .shadow(
                        elevation = 20.dp,
                        shape = badgeShape,
                        ambientColor = ChampagneGold.copy(alpha = 0.55f),
                        spotColor = DesertLavender.copy(alpha = 0.65f)
                    )
                    .luxuryGlassInteractive(
                        shape = badgeShape,
                        baseColor = if (colors.isDark) Color(0xB8180C38) else colors.surfaceGlass,
                        baseBorderColor = if (isGreetingPlaying) ChampagneGold else ChampagneGold.copy(alpha = 0.82f),
                        hoverBorderColor = ChampagneGold,
                        glowTint = ChampagneGold,
                        onClick = onTapGreeting
                    )
                    .semantics {
                        contentDescription = if (isGreetingPlaying) {
                            "Aftabian Jarvis emblem, playing greeting. Tap to stop."
                        } else {
                            "Aftabian Jarvis emblem. Tap to hear greeting."
                        }
                    }
                    .testTag("brand_emblem_hero"),
                contentAlignment = Alignment.Center
            ) {
                VeltrixWingCanvas(modifier = Modifier.size(62.dp))
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Crisp "Tap to greet" glass pill below the orbital emblem
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (isGreetingPlaying) ChampagneGold else colors.surfaceGlass.copy(alpha = 0.85f))
                .border(
                    width = 1.dp,
                    color = if (isGreetingPlaying) Color.White.copy(alpha = 0.6f) else colors.borderStrong,
                    shape = RoundedCornerShape(50)
                )
                .clickable(onClick = onTapGreeting)
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (isGreetingPlaying) Icons.Outlined.StopCircle else Icons.AutoMirrored.Outlined.VolumeUp,
                contentDescription = null,
                tint = if (isGreetingPlaying) colors.onGold else colors.gold,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = if (isGreetingPlaying) "Speaking…" else "Tap to greet",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (isGreetingPlaying) colors.onGold else colors.textPrimary,
                    fontWeight = FontWeight.Medium
                )
            )
        }
    }
}

@Composable
private fun VeltrixWingCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.48f

        // Outer compass diamond
        val diamond = Path().apply {
            moveTo(cx, h * 0.06f)
            lineTo(w * 0.92f, cy)
            lineTo(cx, h * 0.90f)
            lineTo(w * 0.08f, cy)
            close()
        }
        drawPath(
            path = diamond,
            brush = Brush.linearGradient(
                listOf(RoyalIndigo.copy(alpha = 0.88f), Color(0xFF3B1278))
            )
        )
        drawPath(
            path = diamond,
            brush = Brush.linearGradient(
                listOf(TwilightLavender, ChampagneGold)
            ),
            style = Stroke(width = w * 0.052f, join = StrokeJoin.Round)
        )

        // Angled jet-wing swoosh slicing upward-right
        val wing = Path().apply {
            moveTo(w * 0.22f, h * 0.58f)
            cubicTo(
                w * 0.36f, h * 0.42f,
                w * 0.54f, h * 0.28f,
                w * 0.78f, h * 0.28f
            )
            lineTo(w * 0.52f, h * 0.50f)
            lineTo(w * 0.66f, h * 0.60f)
            cubicTo(
                w * 0.48f, h * 0.56f,
                w * 0.34f, h * 0.58f,
                w * 0.22f, h * 0.58f
            )
            close()
        }
        drawPath(
            path = wing,
            brush = Brush.linearGradient(
                listOf(Color(0xFF22D3EE), DesertLavender, ChampagneGold),
                start = Offset(w * 0.22f, h * 0.58f),
                end = Offset(w * 0.78f, h * 0.26f)
            )
        )

        // Subtle soundwave arc near lower wing edge
        drawArc(
            color = TwilightLavender.copy(alpha = 0.94f),
            startAngle = 25f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(w * 0.26f, h * 0.42f),
            size = Size(w * 0.48f, h * 0.32f),
            style = Stroke(width = w * 0.042f, cap = StrokeCap.Round)
        )
        drawArc(
            color = ChampagneGold.copy(alpha = 0.90f),
            startAngle = 40f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(w * 0.34f, h * 0.50f),
            size = Size(w * 0.32f, h * 0.20f),
            style = Stroke(width = w * 0.036f, cap = StrokeCap.Round)
        )

        // Star glint at apex
        drawCircle(
            color = ChampagneGold,
            radius = w * 0.055f,
            center = Offset(cx, h * 0.09f)
        )
    }
}
