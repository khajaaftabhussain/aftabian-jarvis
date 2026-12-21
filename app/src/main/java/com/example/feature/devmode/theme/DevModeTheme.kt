package com.example.feature.devmode.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.PrismTypography

@Immutable
data class DevModeColors(
    val isDark: Boolean,
    val background: Color,
    val editorBg: Color,
    val panelBg: Color,
    val panelElevated: Color,
    val border: Color,
    val borderFocus: Color,
    val accent: Color,
    val secondary: Color,
    val text: Color,
    val textMuted: Color,
    val comment: Color,
    val keyword: Color,
    val type: Color,
    val string: Color,
    val number: Color,
    val function: Color,
    val annotation: Color,
    val gutterBg: Color,
    val gutterText: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val chipBg: Color
)

private val DevDarkColors = DevModeColors(
    isDark = true,
    background = Color(0xFF0D1117),
    editorBg = Color(0xFF090D14),
    panelBg = Color(0xFF161B22),
    panelElevated = Color(0xFF1F2630),
    border = Color(0xFF30363D),
    borderFocus = Color(0xFF00D9FF),
    accent = Color(0xFF00D9FF),
    secondary = Color(0xFF6C8CFF),
    text = Color(0xFFE6EDF3),
    textMuted = Color(0xFF9EAAB8),
    comment = Color(0xFF8B949E),
    keyword = Color(0xFFFF7B72),
    type = Color(0xFF79C0FF),
    string = Color(0xFFA5D6FF),
    number = Color(0xFFF2CC60),
    function = Color(0xFFD2A8FF),
    annotation = Color(0xFFFFA657),
    gutterBg = Color(0xFF0C1018),
    gutterText = Color(0xFF5A6574),
    success = Color(0xFF3FB950),
    warning = Color(0xFFD29922),
    error = Color(0xFFF85149),
    chipBg = Color(0xFF1C232D)
)

private val DevLightColors = DevModeColors(
    isDark = false,
    background = Color(0xFFF4F7FC),
    editorBg = Color(0xFFFFFFFF),
    panelBg = Color(0xFFEAF0F8),
    panelElevated = Color(0xFFDDE7F4),
    border = Color(0xFFCBD5E1),
    borderFocus = Color(0xFF1769FF),
    accent = Color(0xFF1769FF),
    secondary = Color(0xFF625BFF),
    text = Color(0xFF172033),
    textMuted = Color(0xFF475569),
    comment = Color(0xFF718096),
    keyword = Color(0xFFC53030),
    type = Color(0xFF1769FF),
    string = Color(0xFF047857),
    number = Color(0xFFB45309),
    function = Color(0xFF625BFF),
    annotation = Color(0xFFC05621),
    gutterBg = Color(0xFFF1F5FB),
    gutterText = Color(0xFF8492A6),
    success = Color(0xFF0F7B43),
    warning = Color(0xFFB7791F),
    error = Color(0xFFD93025),
    chipBg = Color(0xFFE1E9F5)
)

private val DevDarkMaterialScheme = darkColorScheme(
    primary = Color(0xFF00D9FF),
    onPrimary = Color(0xFF090D14),
    secondary = Color(0xFF6C8CFF),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFF0D1117),
    onBackground = Color(0xFFE6EDF3),
    surface = Color(0xFF161B22),
    onSurface = Color(0xFFE6EDF3),
    surfaceVariant = Color(0xFF1F2630),
    onSurfaceVariant = Color(0xFF9EAAB8),
    outline = Color(0xFF30363D),
    error = Color(0xFFF85149),
    onError = Color(0xFFFFFFFF)
)

private val DevLightMaterialScheme = lightColorScheme(
    primary = Color(0xFF1769FF),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF625BFF),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF4F7FC),
    onBackground = Color(0xFF172033),
    surface = Color(0xFFEAF0F8),
    onSurface = Color(0xFF172033),
    surfaceVariant = Color(0xFFDDE7F4),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFD93025),
    onError = Color(0xFFFFFFFF)
)

val LocalDevModeColors = staticCompositionLocalOf { DevDarkColors }

object DevModeTokens {
    val colors: DevModeColors
        @Composable get() = LocalDevModeColors.current
}

/**
 * Scoped theme exclusively for Developer Mode. Never modifies the global Aftabian Jarvis theme.
 */
@Composable
fun DevModeTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DevDarkColors else DevLightColors
    val scheme = if (darkTheme) DevDarkMaterialScheme else DevLightMaterialScheme
    CompositionLocalProvider(LocalDevModeColors provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = PrismTypography,
            content = content
        )
    }
}
