package com.hikemusic.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.hikemusic.app.model.AppThemeMode

val LocalAppThemeMode = compositionLocalOf { AppThemeMode.OLED_TRUE_BLACK }

private val OledDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    secondary = NeonPurple,
    background = OledBlack,
    surface = OledDarkSurface,
    onPrimary = OledBlack,
    onSecondary = TextPrimary,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

private val GlassmorphicColorScheme = darkColorScheme(
    primary = NeonCyan,
    secondary = NeonPink,
    background = Color(0xFF070A10),
    surface = Color(0x33101826),
    onPrimary = OledBlack,
    onSecondary = TextPrimary,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

@Composable
fun HikeMusicTheme(
    themeMode: AppThemeMode = AppThemeMode.OLED_TRUE_BLACK,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        AppThemeMode.OLED_TRUE_BLACK -> OledDarkColorScheme
        AppThemeMode.FROSTED_GLASSMORPHISM -> GlassmorphicColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = OledBlack.toArgb()
            window.navigationBarColor = OledBlack.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
        }
    }

    CompositionLocalProvider(LocalAppThemeMode provides themeMode) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
