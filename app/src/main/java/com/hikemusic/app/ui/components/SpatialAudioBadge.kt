package com.hikemusic.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hikemusic.app.model.SpatialAudioSettings
import com.hikemusic.app.ui.theme.NeonCyan
import com.hikemusic.app.ui.theme.NeonPurple
import com.hikemusic.app.ui.theme.TextPrimary
import com.hikemusic.app.ui.theme.TextSecondary

@Composable
fun SpatialAudioBadge(
    settings: SpatialAudioSettings,
    onToggle: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val isEnabled = settings.isEnabled

    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val currentScale = if (isEnabled) pulseScale else 1f

    val borderColor by animateColorAsState(
        targetValue = if (isEnabled) NeonCyan else Color(0x337C4DFF),
        label = "badgeBorder"
    )

    val glowBrush = if (isEnabled) {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0x3300E5FF),
                Color(0x337C4DFF)
            )
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0x15FFFFFF),
                Color(0x08FFFFFF)
            )
        )
    }

    Box(
        modifier = modifier
            .scale(currentScale)
            .clip(RoundedCornerShape(20.dp))
            .border(BorderStroke(1.5.dp, borderColor), RoundedCornerShape(20.dp))
            .background(glowBrush)
            .clickable {
                view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                onToggle()
            }
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            // Little pulsing dot indicator
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isEnabled) NeonCyan else Color(0x55FFFFFF))
            )

            Spacer(modifier = Modifier.width(7.dp))

            Icon(
                imageVector = Icons.Default.SurroundSound,
                contentDescription = "Spatial Audio",
                tint = if (isEnabled) NeonCyan else TextSecondary,
                modifier = Modifier.size(16.dp)
            )

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = if (isEnabled) "3D SPATIAL • ATMOS FX" else "3D SPATIAL OFF",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = if (isEnabled) TextPrimary else TextSecondary
            )
        }
    }
}
