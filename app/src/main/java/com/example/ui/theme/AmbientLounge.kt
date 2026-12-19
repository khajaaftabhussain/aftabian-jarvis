package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke

/**
 * Renders the Aurora Glass + Riyadh Air cabin-lounge backdrop using cached gradients & paths:
 * - Deep twilight-indigo / midnight-navy base (#0D061F / #010D55)
 * - Layered cyan, violet, and soft amber-gold aurora wave ribbons behind the hero emblem
 * - Subtle floating glow orbs (prominent on Chat Home, softened on secondary tabs for crisp reading)
 */
@Composable
fun Modifier.cabinLoungeAmbientBackground(
    auroraIntensity: Float = 0.45f
): Modifier {
    val colors = PrismThemeTokens.colors
    return this.drawWithCache {
        val w = size.width
        val h = size.height
        val maxDim = maxOf(w, h)
        val intensity = auroraIntensity.coerceIn(0f, 1f)
        val isDark = colors.isDark

        val topRightBrush = Brush.radialGradient(
            colors = if (isDark) {
                listOf(
                    colors.ambientLavender.copy(alpha = 0.24f + 0.14f * intensity),
                    colors.royalIndigo.copy(alpha = 0.62f),
                    colors.midnightNavy.copy(alpha = 0.22f),
                    Color.Transparent
                )
            } else {
                listOf(
                    colors.ambientLavender,
                    colors.surfaceElevated.copy(alpha = 0.65f),
                    Color.Transparent
                )
            },
            center = Offset(w * 0.85f, h * 0.08f),
            radius = maxDim * 0.72f
        )

        val topLeftBrush = Brush.radialGradient(
            colors = if (isDark) {
                listOf(
                    colors.midnightNavy.copy(alpha = 0.48f),
                    Color(0xFF0E7490).copy(alpha = 0.18f * intensity),
                    Color.Transparent
                )
            } else {
                listOf(
                    colors.goldSoft.copy(alpha = 0.18f),
                    Color.Transparent
                )
            },
            center = Offset(w * 0.08f, h * 0.24f),
            radius = maxDim * 0.56f
        )

        val bottomAmberBrush = if (isDark) {
            Brush.radialGradient(
                colors = listOf(
                    colors.gold.copy(alpha = 0.09f * (0.5f + intensity)),
                    colors.royalIndigo.copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.86f),
                radius = maxDim * 0.52f
            )
        } else {
            null
        }

        // Layered aurora ribbons centered around upper-middle hero region (~31% height)
        val bandY = h * 0.30f
        val cyanWave = Path().apply {
            moveTo(-w * 0.08f, bandY + h * 0.03f)
            cubicTo(
                w * 0.18f, bandY + h * 0.07f,
                w * 0.36f, bandY - h * 0.05f,
                w * 0.58f, bandY + h * 0.01f
            )
            cubicTo(
                w * 0.78f, bandY + h * 0.06f,
                w * 0.92f, bandY - h * 0.03f,
                w * 1.08f, bandY - h * 0.01f
            )
        }
        val cyanFill = Path().apply {
            addPath(cyanWave)
            lineTo(w * 1.08f, bandY + h * 0.09f)
            cubicTo(
                w * 0.82f, bandY + h * 0.10f,
                w * 0.48f, bandY + h * 0.02f,
                w * 0.20f, bandY + h * 0.11f
            )
            lineTo(-w * 0.08f, bandY + h * 0.09f)
            close()
        }

        val violetWave = Path().apply {
            moveTo(-w * 0.08f, bandY - h * 0.02f)
            cubicTo(
                w * 0.22f, bandY - h * 0.07f,
                w * 0.44f, bandY + h * 0.06f,
                w * 0.68f, bandY - h * 0.03f
            )
            cubicTo(
                w * 0.84f, bandY - h * 0.08f,
                w * 0.96f, bandY - h * 0.02f,
                w * 1.08f, bandY + h * 0.02f
            )
        }
        val violetFill = Path().apply {
            addPath(violetWave)
            lineTo(w * 1.08f, bandY + h * 0.08f)
            cubicTo(
                w * 0.80f, bandY + h * 0.02f,
                w * 0.48f, bandY + h * 0.11f,
                w * 0.18f, bandY + h * 0.03f
            )
            lineTo(-w * 0.08f, bandY + h * 0.06f)
            close()
        }

        val cyanStrokeBrush = Brush.horizontalGradient(
            listOf(
                Color.Transparent,
                Color(0xFF22D3EE).copy(alpha = 0.42f * intensity),
                Color(0xFF38BDF8).copy(alpha = 0.30f * intensity),
                Color(0xFFA78BFA).copy(alpha = 0.35f * intensity),
                Color.Transparent
            )
        )
        val cyanAreaBrush = Brush.horizontalGradient(
            listOf(
                Color.Transparent,
                Color(0xFF06B6D4).copy(alpha = 0.18f * intensity),
                Color(0xFF6366F1).copy(alpha = 0.11f * intensity),
                Color.Transparent
            )
        )
        val violetStrokeBrush = Brush.horizontalGradient(
            listOf(
                Color.Transparent,
                Color(0xFF8B5CF6).copy(alpha = 0.28f * intensity),
                Color(0xFFC4B5FD).copy(alpha = 0.38f * intensity),
                Color(0xFFE4B56F).copy(alpha = 0.26f * intensity),
                Color.Transparent
            )
        )
        val violetAreaBrush = Brush.horizontalGradient(
            listOf(
                Color.Transparent,
                Color(0xFF7C3AED).copy(alpha = 0.12f * intensity),
                Color(0xFFA78BFA).copy(alpha = 0.20f * intensity),
                Color(0xFFF59E0B).copy(alpha = 0.07f * intensity),
                Color.Transparent
            )
        )

        // Floating luminous glow orbs matching the hero redesign
        data class Orb(val x: Float, val y: Float, val radius: Float, val color: Color)
        val orbs = listOf(
            Orb(w * 0.24f, h * 0.24f, w * 0.045f, Color(0xFF22D3EE)),
            Orb(w * 0.80f, h * 0.22f, w * 0.068f, Color(0xFFFB923C)),
            Orb(w * 0.20f, h * 0.37f, w * 0.062f, Color(0xFFA78BFA)),
            Orb(w * 0.77f, h * 0.35f, w * 0.042f, Color(0xFFE4B56F)),
            Orb(w * 0.18f, h * 0.28f, w * 0.022f, Color(0xFFF59E0B)),
            Orb(w * 0.82f, h * 0.31f, w * 0.026f, Color(0xFFC4B5FD))
        )
        val orbBrushes = orbs.map { orb ->
            orb to Brush.radialGradient(
                colors = listOf(
                    orb.color.copy(alpha = 0.78f * intensity),
                    orb.color.copy(alpha = 0.22f * intensity),
                    Color.Transparent
                ),
                center = Offset(orb.x, orb.y),
                radius = orb.radius
            )
        }

        onDrawBehind {
            drawRect(color = colors.background)
            drawRect(brush = topRightBrush)
            drawRect(brush = topLeftBrush)
            if (bottomAmberBrush != null) {
                drawRect(brush = bottomAmberBrush)
            }

            if (isDark && intensity > 0.05f) {
                drawPath(path = cyanFill, brush = cyanAreaBrush)
                drawPath(path = violetFill, brush = violetAreaBrush)
                drawPath(
                    path = cyanWave,
                    brush = cyanStrokeBrush,
                    style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                )
                drawPath(
                    path = violetWave,
                    brush = violetStrokeBrush,
                    style = Stroke(width = 2.6f, cap = StrokeCap.Round)
                )
                orbBrushes.forEach { (orb, brush) ->
                    drawCircle(
                        brush = brush,
                        radius = orb.radius,
                        center = Offset(orb.x, orb.y)
                    )
                    drawCircle(
                        color = orb.color.copy(alpha = 0.90f * intensity),
                        radius = orb.radius * 0.19f,
                        center = Offset(orb.x, orb.y)
                    )
                }
            }
        }
    }
}
