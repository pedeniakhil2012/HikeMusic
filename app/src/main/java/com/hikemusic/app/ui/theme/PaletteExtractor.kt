package com.hikemusic.app.ui.theme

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
    val dominant: Color = Color(0xFFF5F5F7),
    val vibrant: Color = Color(0xFFB8B8BE),
    val darkMuted: Color = Color(0xB326262C),
    val accentGlow: Color = Color(0x18FFFFFF)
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
                        val dominantRgb = palette.getDominantColor(android.graphics.Color.WHITE)
                        val vibrantRgb = palette.getVibrantColor(android.graphics.Color.LTGRAY)
                        val darkMutedRgb = palette.getDarkMutedColor(android.graphics.Color.DKGRAY)

                        val dom = Color(dominantRgb)
                        val vib = Color(vibrantRgb)
                        val dark = Color(darkMutedRgb)

                        withContext(Dispatchers.Main) {
                            colorsState.value = ExtractedColors(
                                dominant = dom,
                                vibrant = vib,
                                darkMuted = dark,
                                accentGlow = dom.copy(alpha = 0.22f)
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                // Fallback to elegant frosted silver
            }
        }
    }

    return colorsState.value
}
