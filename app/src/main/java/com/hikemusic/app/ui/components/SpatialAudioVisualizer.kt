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
import com.hikemusic.app.ui.theme.NeonCyan
import com.hikemusic.app.ui.theme.NeonPurple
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

    Canvas(modifier = modifier) {
        val centerX = size.width / 2f
        val centerY = size.height / 2f

        // Center Listener Head
        drawCircle(
            color = if (settings.isEnabled) NeonCyan else Color(0x44FFFFFF),
            radius = 12.dp.toPx(),
            center = Offset(centerX, centerY),
            style = Stroke(width = 3.dp.toPx())
        )
        drawCircle(
            color = if (settings.isEnabled) NeonCyan.copy(alpha = 0.3f) else Color(0x18FFFFFF),
            radius = 6.dp.toPx(),
            center = Offset(centerX, centerY)
        )

        if (settings.isEnabled) {
            // Expand 3 concentric soundstage wave rings
            for (i in 1..3) {
                val waveProgress = (phase + i * 0.33f) % 1f
                val maxRadius = 55.dp.toPx() * (0.6f + widthFactor * 0.6f)
                val currentRadius = 16.dp.toPx() + waveProgress * maxRadius
                val alpha = (1f - waveProgress).coerceIn(0f, 0.8f)

                drawCircle(
                    color = if (i % 2 == 0) NeonPurple.copy(alpha = alpha) else NeonCyan.copy(alpha = alpha),
                    radius = currentRadius,
                    center = Offset(centerX, centerY),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            // Virtual Surround Speakers positions (Left, Right, Rear-Left, Rear-Right, Center)
            val angles = listOf(-135f, -90f, -45f, 45f, 90f, 135f)
            val speakerDist = 44.dp.toPx() * (0.8f + widthFactor * 0.4f)

            for (angle in angles) {
                val rad = Math.toRadians(angle.toDouble())
                val px = centerX + (sin(rad) * speakerDist).toFloat()
                val py = centerY - (cos(rad) * speakerDist).toFloat()

                drawCircle(
                    color = NeonCyan,
                    radius = 3.5.dp.toPx(),
                    center = Offset(px, py)
                )

                // Sub-arc connecting to center
                drawLine(
                    color = NeonCyan.copy(alpha = 0.2f),
                    start = Offset(centerX, centerY),
                    end = Offset(px, py),
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
