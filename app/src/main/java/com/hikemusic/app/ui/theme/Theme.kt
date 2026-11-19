package com.hikemusic.app.ui.theme

import android.app.Activity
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

val LocalAppThemeMode = compositionLocalOf { AppThemeMode.FROSTED_GLASSMORPHISM }

// Glassy UI Dark Color Scheme (Charcoal #1C1C1E, Refractive Glass, Prominent Blue #0067D9)
private val GlassyUiColorScheme = darkColorScheme(
    primary = GlassyProminentBlue,
    secondary = AppleAccentEmerald,
    tertiary = GlassyVermilion,
    background = GlassyCanvasDark,
    surface = GlassySurface,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = TextPrimary,
    onSurface = TextPrimary
)

@Composable
fun HikeMusicTheme(
    themeMode: AppThemeMode = AppThemeMode.FROSTED_GLASSMORPHISM,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = GlassyCanvasDark.toArgb()
            window.navigationBarColor = GlassyCanvasDark.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
        }
    }

    CompositionLocalProvider(LocalAppThemeMode provides themeMode) {
        MaterialTheme(
            colorScheme = GlassyUiColorScheme,
            typography = Typography,
            content = content
        )
    }
}
