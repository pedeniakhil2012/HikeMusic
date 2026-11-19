package com.hikemusic.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.hikemusic.app.model.AppThemeMode

data class HikeColorScheme(
    val canvas: Color,
    val canvasTile: Color,
    val canvasElevated: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceHighlight: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val dockGradient: List<Color>,
    val dockBorder: List<Color>,
    val miniPlayerGradient: List<Color>,
    val miniPlayerBorder: List<Color>,
    val borderCrisp: Color,
    val borderSubtle: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val prominentAccent: Color,
    val accentEmerald: Color,
    val isLight: Boolean
)

val DarkGlassyColors = HikeColorScheme(
    canvas = Color(0xFF1C1C1E),
    canvasTile = Color(0xFF2C2C2E),
    canvasElevated = Color(0xFF222226),
    surface = Color(0xCC26262C),
    surfaceElevated = Color(0xD92E2E36),
    surfaceHighlight = Color(0x33FFFFFF),
    cardBackground = Color(0xEE26262E),
    cardBorder = Color(0x38FFFFFF),
    dockGradient = listOf(Color(0xEE2A2A32), Color(0xDD1C1C20)),
    dockBorder = listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.08f)),
    miniPlayerGradient = listOf(Color(0xEE2A2A32), Color(0xDD1C1C22)),
    miniPlayerBorder = listOf(Color.White.copy(alpha = 0.38f), Color.White.copy(alpha = 0.08f)),
    borderCrisp = Color(0x38FFFFFF),
    borderSubtle = Color(0x1AFFFFFF),
    textPrimary = Color(0xFFF5F5F7),
    textSecondary = Color(0xFFB8B8BE),
    textTertiary = Color(0xFF8E8E93),
    prominentAccent = Color(0xFF0067D9),
    accentEmerald = Color(0xFF33D69F),
    isLight = false
)

val LightGlassyColors = HikeColorScheme(
    canvas = Color(0xFFF2F2F7),
    canvasTile = Color(0xFFFFFFFF),
    canvasElevated = Color(0xFFE5E5EA),
    surface = Color(0xE6FFFFFF),
    surfaceElevated = Color(0xF5FFFFFF),
    surfaceHighlight = Color(0x66FFFFFF),
    cardBackground = Color(0xE8FFFFFF),
    cardBorder = Color(0x22000000),
    dockGradient = listOf(Color(0xF5FFFFFF), Color(0xE6F0F0F5)),
    dockBorder = listOf(Color.White.copy(alpha = 0.95f), Color(0x18000000)),
    miniPlayerGradient = listOf(Color(0xF8FFFFFF), Color(0xEEF2F2F7)),
    miniPlayerBorder = listOf(Color.White.copy(alpha = 0.95f), Color(0x20000000)),
    borderCrisp = Color(0x2E000000),
    borderSubtle = Color(0x12000000),
    textPrimary = Color(0xFF1C1C1E),
    textSecondary = Color(0xFF636366),
    textTertiary = Color(0xFF8E8E93),
    prominentAccent = Color(0xFF0067D9),
    accentEmerald = Color(0xFF10B981),
    isLight = true
)

val OledPitchBlackColors = HikeColorScheme(
    canvas = Color(0xFF000000),
    canvasTile = Color(0xFF101012),
    canvasElevated = Color(0xFF161618),
    surface = Color(0xFF121214),
    surfaceElevated = Color(0xFF1A1A1E),
    surfaceHighlight = Color(0x28FFFFFF),
    cardBackground = Color(0xEE121214),
    cardBorder = Color(0x2EFFFFFF),
    dockGradient = listOf(Color(0xEE141416), Color(0xDD08080A)),
    dockBorder = listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.05f)),
    miniPlayerGradient = listOf(Color(0xEE141416), Color(0xDD08080A)),
    miniPlayerBorder = listOf(Color.White.copy(alpha = 0.32f), Color.White.copy(alpha = 0.05f)),
    borderCrisp = Color(0x33FFFFFF),
    borderSubtle = Color(0x18FFFFFF),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFA0A0A5),
    textTertiary = Color(0xFF707075),
    prominentAccent = Color(0xFF0A84FF),
    accentEmerald = Color(0xFF33D69F),
    isLight = false
)

val LocalAppThemeMode = compositionLocalOf { AppThemeMode.DARK_GLASSY }
val LocalHikeColors = staticCompositionLocalOf { DarkGlassyColors }

object HikeTheme {
    val colors: HikeColorScheme
        @Composable
        @ReadOnlyComposable
        get() = LocalHikeColors.current
}

@Composable
fun HikeMusicTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK_GLASSY,
    content: @Composable () -> Unit
) {
    val hikeColors = when (themeMode) {
        AppThemeMode.LIGHT_GLASSY -> LightGlassyColors
        AppThemeMode.OLED_TRUE_BLACK -> OledPitchBlackColors
        AppThemeMode.DARK_GLASSY -> DarkGlassyColors
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = hikeColors.canvas.toArgb()
            window.navigationBarColor = hikeColors.canvas.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = hikeColors.isLight
            controller.isAppearanceLightNavigationBars = hikeColors.isLight
        }
    }

    val m3ColorScheme = if (hikeColors.isLight) {
        lightColorScheme(
            primary = hikeColors.prominentAccent,
            secondary = hikeColors.accentEmerald,
            tertiary = GlassyVermilion,
            background = hikeColors.canvas,
            surface = hikeColors.surface,
            onPrimary = Color.White,
            onSecondary = Color.White,
            onBackground = hikeColors.textPrimary,
            onSurface = hikeColors.textPrimary
        )
    } else {
        darkColorScheme(
            primary = hikeColors.prominentAccent,
            secondary = hikeColors.accentEmerald,
            tertiary = GlassyVermilion,
            background = hikeColors.canvas,
            surface = hikeColors.surface,
            onPrimary = Color.White,
            onSecondary = Color.White,
            onBackground = hikeColors.textPrimary,
            onSurface = hikeColors.textPrimary
        )
    }

    CompositionLocalProvider(
        LocalAppThemeMode provides themeMode,
        LocalHikeColors provides hikeColors
    ) {
        MaterialTheme(
            colorScheme = m3ColorScheme,
            typography = Typography,
            content = content
        )
    }
}
