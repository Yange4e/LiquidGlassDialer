package com.liquidglass.dialer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@Immutable
data class AppColors(
    val isDark: Boolean,
    val bg: Color,
    val card: Color,
    val fill: Color,        // подложка внутри карточек (клавиши, аватары, чипы)
    val text: Color,
    val secondary: Color,
    val accent: Color,
    val navFill: Color      // матовая подложка нижней капсулы
)

val DarkColors = AppColors(
    isDark = true,
    bg = Color(0xFF000000),
    card = Color(0xFF161618),
    fill = Color(0xFF2C2C2E),
    text = Color(0xFFFFFFFF),
    secondary = Color(0xFF8E8E93),
    accent = Color(0xFF0A84FF),
    navFill = Color(0xFF2C2C2E).copy(alpha = 0.78f)
)

val LightColors = AppColors(
    isDark = false,
    bg = Color(0xFFF2F2F7),
    card = Color(0xFFFFFFFF),
    fill = Color(0xFFE5E5EA),
    text = Color(0xFF000000),
    secondary = Color(0xFF6C6C70),
    accent = Color(0xFF007AFF),
    navFill = Color(0xFFE5E5EA).copy(alpha = 0.82f)
)

val LocalAppColors = staticCompositionLocalOf { DarkColors }

object AppTheme {
    val colors: AppColors
        @Composable get() = LocalAppColors.current
}

// SIM-акценты (нейтральные, без зелёного)
val NeonSim1 = Color(0xFF0A84FF)
val NeonSim2 = Color(0xFFFF9F0A)
val MissedRed = Color(0xFFFF3B30)
val CallGreen = Color(0xFF34C759)
val EndRed = Color(0xFFFF3B30)

@Composable
fun DialerTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val c = if (dark) DarkColors else LightColors
    val scheme = if (dark) {
        darkColorScheme(primary = c.accent, background = c.bg, surface = c.card, onBackground = c.text, onSurface = c.text)
    } else {
        lightColorScheme(primary = c.accent, background = c.bg, surface = c.card, onBackground = c.text, onSurface = c.text)
    }
    CompositionLocalProvider(LocalAppColors provides c) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

@Composable
fun AppBackground(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().background(AppTheme.colors.bg))
}
