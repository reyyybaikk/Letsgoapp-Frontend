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
    outline = PlnDarkBorder
)

private val LightColorScheme = lightColorScheme(
    primary = PlnDeepCyan,
    onPrimary = Color.White,
    primaryContainer = PlnIceBlue,
    onPrimaryContainer = PlnDeepCyan,
    secondary = PlnVibrantCyan,
    onSecondary = Color.White,
    tertiary = PlnYellow,
    background = Color.White,
    onBackground = PlnTextDark,
    surface = Color.White,
    onSurface = PlnTextDark,
    surfaceVariant = PlnIceBlue,
    onSurfaceVariant = PlnTextDark,
    outline = PlnGrayBorder
)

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
            val statusBarColor = if (darkTheme) PlnDarkBackground else PlnDeepCyan
            window.statusBarColor = statusBarColor.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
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
