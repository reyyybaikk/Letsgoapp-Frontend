package com.example.letsgoapp.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val LocalIsDarkMode = compositionLocalOf { false }

private val DarkColorScheme = darkColorScheme(
    primary = PlnVibrantCyan,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E3A47),
    onPrimaryContainer = PlnIceBlue,
    secondary = PlnVibrantCyan,
    onSecondary = Color.White,
    tertiary = PlnYellow,
    background = PlnDarkBackground,
    onBackground = PlnDarkTextPrimary,
    surface = PlnDarkSurface,
    onSurface = PlnDarkTextPrimary,
    surfaceVariant = PlnDarkCard,
    onSurfaceVariant = PlnDarkTextMuted,
    outline = PlnDarkBorder,
    surfaceDim = PlnDarkBackground,
    surfaceBright = Color(0xFF3B4D66),
    surfaceContainerLowest = Color(0xFF151E2E),
    surfaceContainerLow = PlnDarkSurface,
    surfaceContainer = PlnDarkCard,
    surfaceContainerHigh = Color(0xFF2A3950),
    surfaceContainerHighest = Color(0xFF334155)
)

private val LightColorScheme = lightColorScheme(
    primary = PlnDeepCyan,
    onPrimary = Color.White,
    primaryContainer = PlnIceBlue,
    onPrimaryContainer = PlnDeepCyan,
    secondary = PlnVibrantCyan,
    onSecondary = Color.White,
    tertiary = PlnYellow,
    background = PlnGraySurface,
    onBackground = PlnTextDark,
    surface = Color.White,
    onSurface = PlnTextDark,
    surfaceVariant = PlnIceBlue,
    onSurfaceVariant = PlnTextDark,
    outline = PlnGrayBorder,
    surfaceDim = Color(0xFFE0E9ED),
    surfaceBright = Color.White,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF8FAFC),
    surfaceContainerHigh = Color(0xFFF1F6F8),
    surfaceContainerHighest = Color(0xFFE7F0F3)
)

@Suppress("DEPRECATION")
@Composable
fun LetsGoAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // statusBarColor deprecated pada API 35+ (edge-to-edge). Tetap dipertahankan
            // agar tampilan status bar pada perangkat lama tidak berubah.
            val statusBarColor = if (darkTheme) PlnDarkBackground else PlnDeepCyan
            window.statusBarColor = statusBarColor.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalIsDarkMode provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
