package com.hikemusic.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.hikemusic.app.model.SpatialAudioSettings
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SpatialAudioVisualizer(
    settings: SpatialAudioSettings,
    isPlaying: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth().height(120.dp)
) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isPlaying) 1800 else 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val widthFactor = settings.soundstageWidth
    val primaryColor = com.hikemusic.app.ui.theme.HikeTheme.colors.textPrimary
    val secondaryColor = com.hikemusic.app.ui.theme.HikeTheme.colors.textSecondary

    Canvas(modifier = modifier) {
        val centerX = size.width / 2f
        val centerY = size.height / 2f

        // Center Listener Head
        drawCircle(
            color = if (settings.isEnabled) primaryColor else Color(0x44FFFFFF),
            radius = 12.dp.toPx(),
            center = Offset(centerX, centerY),
            style = Stroke(width = 2.5.dp.toPx())
        )
        drawCircle(
            color = if (settings.isEnabled) primaryColor.copy(alpha = 0.25f) else Color(0x18FFFFFF),
            radius = 6.dp.toPx(),
            center = Offset(centerX, centerY)
        )

        if (settings.isEnabled) {
            val ringCount = 3
            val maxRadius = (size.width / 2.3f) * (0.6f + (widthFactor * 0.4f))

            for (i in 0 until ringCount) {
                val progress = ((phase + (i.toFloat() / ringCount)) % 1f)
                val currentRadius = 24.dp.toPx() + (progress * (maxRadius - 24.dp.toPx()))
                val alpha = (1f - progress) * 0.5f

                drawCircle(
                    color = primaryColor.copy(alpha = alpha),
                    radius = currentRadius,
                    center = Offset(centerX, centerY),
                    style = Stroke(
                        width = (2.5f * (1f - progress)).coerceAtLeast(0.8f).dp.toPx(),
                        cap = StrokeCap.Round
                    )
                )
            }

            // Virtual Speaker Orbit Nodes
            val angles = listOf(-60f, -25f, 25f, 60f, -120f, 120f)
            val orbitRadius = maxRadius * 0.85f

            angles.forEach { deg ->
                val rad = Math.toRadians(deg.toDouble())
                val x = centerX + (orbitRadius * sin(rad)).toFloat()
                val y = centerY - (orbitRadius * cos(rad) * 0.65f).toFloat()

                drawCircle(
                    color = secondaryColor.copy(alpha = 0.85f),
                    radius = 3.5.dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }
    }
}
