package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Immutable
data class PrismExtendedColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceGlass: Color,
    val headerGlass: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val userBubble: Color,
    val codeBg: Color,
    val codeHeader: Color,
    val royalIndigo: Color,
    val midnightNavy: Color,
    val accentStart: Color,
    val accentEnd: Color,
    val gold: Color,
    val goldText: Color,
    val goldSoft: Color,
    val goldBorder: Color,
    val onGold: Color,
    val ambientLavender: Color,
    val error: Color,
    val errorSoft: Color,
    val success: Color,
    val warning: Color,
    val innerHighlight: Color
) {
    /** Desert lavender gradient for glowing icons, active focus rings, and streaming indicator */
    val accentBrush: Brush
        get() = Brush.linearGradient(listOf(accentStart, accentEnd))

    /** Signature Royal Indigo -> Champagne Gold gradient for primary CTAs and send button */
    val sendBrush: Brush
        get() = Brush.linearGradient(listOf(royalIndigo, gold))

    /** Desert Lavender -> Champagne Gold gradient for live mic visualizer & welcome aura */
    val visualizerBrush: Brush
        get() = Brush.horizontalGradient(listOf(DesertLavender, ChampagneGold))

    /** Deep Royal Indigo -> Midnight Navy subtle cabin-lounge surface wash */
    val loungeHeaderBrush: Brush
        get() = Brush.horizontalGradient(
            if (isDark) listOf(RoyalIndigo.copy(alpha = 0.85f), MidnightNavy.copy(alpha = 0.65f))
            else listOf(PearlSurfaceElevated, PearlHeaderGlass)
        )
}

private val DarkExtendedColors = PrismExtendedColors(
    isDark = true,
    background = TwilightBg,
    surface = TwilightSurface,
    surfaceElevated = TwilightSurfaceElevated,
    surfaceGlass = TwilightSurfaceGlass,
    headerGlass = TwilightHeaderGlass,
    border = TwilightBorder,
    borderStrong = TwilightBorderStrong,
    textPrimary = TwilightTextPrimary,
    textSecondary = TwilightTextSecondary,
    textMuted = TwilightTextMuted,
    userBubble = TwilightUserBubble,
    codeBg = TwilightCodeBg,
    codeHeader = TwilightCodeHeader,
    royalIndigo = RoyalIndigo,
    midnightNavy = MidnightNavy,
    accentStart = DesertLavender,
    accentEnd = TwilightLavender,
    gold = ChampagneGold,
    goldText = ChampagneGold,
    goldSoft = ChampagneGoldSoft,
    goldBorder = ChampagneGoldBorder,
    onGold = TwilightBg,
    ambientLavender = TwilightAmbientLavender,
    error = StatusError,
    errorSoft = StatusErrorSoft,
    success = StatusSuccess,
    warning = StatusWarning,
    innerHighlight = TwilightInnerHighlight
)

private val LightExtendedColors = PrismExtendedColors(
    isDark = false,
    background = PearlBg,
    surface = PearlSurface,
    surfaceElevated = PearlSurfaceElevated,
    surfaceGlass = PearlSurfaceGlass,
    headerGlass = PearlHeaderGlass,
    border = PearlBorder,
    borderStrong = PearlBorderStrong,
    textPrimary = PearlTextPrimary,
    textSecondary = PearlTextSecondary,
    textMuted = PearlTextMuted,
    userBubble = PearlUserBubble,
    codeBg = PearlCodeBg,
    codeHeader = PearlCodeHeader,
    royalIndigo = RoyalIndigo,
    midnightNavy = MidnightNavy,
    accentStart = RoyalIndigo,
    accentEnd = DesertLavender,
    gold = ChampagneGold,
    goldText = ChampagneGoldDeep,
    goldSoft = Color(0x1FE4B56F),
    goldBorder = Color(0x88D1A054),
    onGold = RoyalIndigo,
    ambientLavender = PearlAmbientLavender,
    error = Color(0xFFE11D48),
    errorSoft = Color(0x1CE11D48),
    success = Color(0xFF059669),
    warning = ChampagneGoldDeep,
    innerHighlight = PearlInnerHighlight
)

private val PrismDarkColorScheme = darkColorScheme(
    primary = DesertLavender,
    onPrimary = TwilightBg,
    primaryContainer = RoyalIndigo,
    onPrimaryContainer = TwilightLavender,
    secondary = ChampagneGold,
    onSecondary = TwilightBg,
    secondaryContainer = Color(0xFF3A2811),
    onSecondaryContainer = ChampagneGold,
    background = TwilightBg,
    onBackground = TwilightTextPrimary,
    surface = TwilightSurface,
    onSurface = TwilightTextPrimary,
    surfaceVariant = TwilightSurfaceElevated,
    onSurfaceVariant = TwilightTextSecondary,
    outline = TwilightBorderStrong,
    outlineVariant = TwilightBorder,
    error = StatusError,
    onError = Color.White
)

private val PrismLightColorScheme = lightColorScheme(
    primary = RoyalIndigo,
    onPrimary = Color.White,
    primaryContainer = PearlSurfaceElevated,
    onPrimaryContainer = RoyalIndigo,
    secondary = ChampagneGoldDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFBF2E1),
    onSecondaryContainer = RoyalIndigo,
    background = PearlBg,
    onBackground = PearlTextPrimary,
    surface = PearlSurface,
    onSurface = PearlTextPrimary,
    surfaceVariant = PearlSurfaceElevated,
    onSurfaceVariant = PearlTextSecondary,
    outline = PearlBorderStrong,
    outlineVariant = PearlBorder,
    error = Color(0xFFE11D48),
    onError = Color.White
)

val LocalPrismColors = staticCompositionLocalOf { DarkExtendedColors }

object PrismThemeTokens {
    val colors: PrismExtendedColors
        @Composable get() = LocalPrismColors.current
}

@Composable
fun PrismChatTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val colorScheme = if (darkTheme) PrismDarkColorScheme else PrismLightColorScheme

    CompositionLocalProvider(LocalPrismColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = PrismTypography,
            content = content
        )
    }
}
