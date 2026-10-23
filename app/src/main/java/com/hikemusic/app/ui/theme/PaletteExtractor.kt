package com.hikemusic.app.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ExtractedColors(
    val dominant: Color = NeonCyan,
    val vibrant: Color = NeonPurple,
    val darkMuted: Color = OledCardSurface,
    val accentGlow: Color = NeonCyan.copy(alpha = 0.35f)
)

@Composable
fun rememberArtworkColors(imageUrl: String?): ExtractedColors {
    val context = LocalContext.current
    val colorsState = remember(imageUrl) {
        mutableStateOf(ExtractedColors())
    }

    LaunchedEffect(imageUrl) {
        if (imageUrl.isNullOrBlank()) {
            colorsState.value = ExtractedColors()
            return@LaunchedEffect
        }

        withContext(Dispatchers.IO) {
            try {
                val loader = ImageLoader(context)
                val request = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .allowHardware(false)
                    .build()

                val result = loader.execute(request)
                if (result is SuccessResult) {
                    val bitmap = (result.drawable as? BitmapDrawable)?.bitmap
                    if (bitmap != null) {
                        val palette = Palette.from(bitmap).generate()
                        val dominantRgb = palette.getDominantColor(android.graphics.Color.parseColor("#00E5FF"))
                        val vibrantRgb = palette.getVibrantColor(android.graphics.Color.parseColor("#7C4DFF"))
                        val darkMutedRgb = palette.getDarkMutedColor(android.graphics.Color.parseColor("#121620"))

                        val dominantColor = Color(dominantRgb)
                        val vibrantColor = Color(vibrantRgb)
                        val darkMutedColor = Color(darkMutedRgb)

                        withContext(Dispatchers.Main) {
                            colorsState.value = ExtractedColors(
                                dominant = dominantColor,
                                vibrant = vibrantColor,
                                darkMuted = darkMutedColor,
                                accentGlow = dominantColor.copy(alpha = 0.4f)
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                // Keep default neon accents on error
            }
        }
    }

    return colorsState.value
}
