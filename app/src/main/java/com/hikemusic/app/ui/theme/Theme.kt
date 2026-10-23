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

private val LiquidGlassColorScheme = darkColorScheme(
    primary = FrostWhite,
    secondary = FrostSilver,
    background = ObsidianBase,
    surface = ObsidianSurface,
    onPrimary = ObsidianBase,
    onSecondary = TextPureWhite,
    onBackground = TextPureWhite,
    onSurface = TextPureWhite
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
            window.statusBarColor = ObsidianBase.toArgb()
            window.navigationBarColor = ObsidianBase.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
        }
    }

    CompositionLocalProvider(LocalAppThemeMode provides themeMode) {
        MaterialTheme(
            colorScheme = LiquidGlassColorScheme,
            typography = Typography,
            content = content
        )
    }
}
