package com.hikemusic.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hikemusic.app.R

/**
 * Glassy UI App Mark
 * Polished glass tile with specular rim light reflection and charcoal substrate.
 */
@Composable
fun HikeAppLogo(
    modifier: Modifier = Modifier,
    size: Dp = 140.dp
) {
    val cornerRadius = size * 0.28f
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(cornerRadius),
                spotColor = Color(0x550067D9),
                ambientColor = Color(0x40000000)
            )
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF2E2E36),
                        Color(0xFF1A1A1E)
                    )
                )
            )
            .border(
                width = if (size > 60.dp) 1.5.dp else 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.45f), // Specular rim reflection
                        Color.White.copy(alpha = 0.10f)
                    )
                ),
                shape = RoundedCornerShape(cornerRadius)
            )
            .padding(size * 0.10f),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_hike_logo),
            contentDescription = "HikeMusic Glassy Logo",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
    }
}
