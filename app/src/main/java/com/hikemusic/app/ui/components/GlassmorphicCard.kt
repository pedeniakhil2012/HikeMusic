package com.hikemusic.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hikemusic.app.ui.theme.appleLiquidGlass

@Composable
fun GlassmorphicCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    borderWidth: Dp = 1.dp,
    cornerRadius: Dp = 22.dp,
    alpha: Float = 0.65f,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier.appleLiquidGlass(cornerRadius = cornerRadius, alpha = alpha),
        content = content
    )
}
