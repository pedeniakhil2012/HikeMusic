package com.hikemusic.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hikemusic.app.model.AppThemeMode
import com.hikemusic.app.ui.theme.GlassDark
import com.hikemusic.app.ui.theme.GlassWhite
import com.hikemusic.app.ui.theme.GlassWhiteBorder
import com.hikemusic.app.ui.theme.LocalAppThemeMode
import com.hikemusic.app.ui.theme.OledCardBorder
import com.hikemusic.app.ui.theme.OledCardSurface

@Composable
fun GlassmorphicCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val themeMode = LocalAppThemeMode.current

    val (bgModifier, borderStroke) = when (themeMode) {
        AppThemeMode.OLED_TRUE_BLACK -> {
            Modifier.background(OledCardSurface) to BorderStroke(borderWidth, OledCardBorder)
        }
        AppThemeMode.FROSTED_GLASSMORPHISM -> {
            Modifier.background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0x2E25334D),
                        Color(0x18101826)
                    )
                )
            ) to BorderStroke(borderWidth, GlassWhiteBorder)
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .border(borderStroke, shape)
            .then(bgModifier),
        content = content
    )
}
