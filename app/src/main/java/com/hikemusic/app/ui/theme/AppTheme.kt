package com.hikemusic.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

// Apple-style color palette (light & dark)
private val LightColors = lightColorScheme(
    primary = Color(0xFF007AFF), // Apple blue
    onPrimary = Color.White,
    secondary = Color(0xFF34C759), // Apple green
    background = Color(0xFFF2F2F7), // light gray
    surface = Color.White,
    onBackground = Color(0xFF1C1C1E),
    onSurface = Color(0xFF1C1C1E)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF0A84FF),
    onPrimary = Color.Black,
    secondary = Color(0xFF30D158),
    background = Color(0xFF1C1C1E),
    surface = Color(0xFF2C2C2E),
    onBackground = Color.White,
    onSurface = Color.White
)

/**
 * Top-level theme composable used throughout the app. It applies the Apple-like
 * color scheme and also provides a simple glass-morphic surface modifier.
 */
@Composable
fun AppleMusicTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography = Typography,
        content = content
    )
}

fun Modifier.glassMorphic(): Modifier = this
    .graphicsLayer {
        alpha = 0.75f
    }
    .blur(12.dp)
    .background(
        brush = Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.05f))
        )
    )
