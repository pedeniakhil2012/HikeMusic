package com.hikemusic.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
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

private val AppleLiquidGlassColorScheme = lightColorScheme(
    primary = AppleDynamicBlue,
    secondary = AppleAccentEmerald,
    background = CeramicCanvasLight,
    surface = AppleLiquidGlassSurface,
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
            window.statusBarColor = CeramicCanvasLight.toArgb()
            window.navigationBarColor = CeramicCanvasLight.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = true
        }
    }

    CompositionLocalProvider(LocalAppThemeMode provides themeMode) {
        MaterialTheme(
            colorScheme = AppleLiquidGlassColorScheme,
            typography = Typography,
            content = content
        )
    }
}
