package com.hikemusic.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// =========================================================================
// Glassy UI Design System (github.com/alexburlis/glassyui)
// Adaptive light/dark glass surfaces, prominent blue glass buttons (#0067d9),
// and restrained Vermilion accents (#f04a28).
// =========================================================================

// Fixed Brand & Accent Tokens
val GlassyProminentBlue = Color(0xFF0067D9)
val GlassyProminentBlueGlow = Color(0x400067D9)
val GlassyVermilion = Color(0xFFF04A28) // Glassy UI ribbon signature underside accent

val AppleDynamicBlue = GlassyProminentBlue
val AppleDynamicBlueGlow = GlassyProminentBlueGlow
val AppleDynamicBlueLight = Color(0x330067D9)
val AppleAccentEmerald = Color(0xFF33D69F) // Glassy UI Jade tone

val LiquidAccentCyan = GlassyProminentBlue
val LiquidAccentSlate = GlassyProminentBlue
val LiquidAccentGlow = GlassyProminentBlueGlow
val EmeraldAccentGreen = AppleAccentEmerald
val EmeraldAccentLeaf = AppleAccentEmerald
val EmeraldAccentGlow = Color(0x3333D69F)
val GlowingSearchBlue = GlassyProminentBlue
val GlowingSearchEmerald = GlassyProminentBlue

// Control Elements
val PixelPlayButtonLight = GlassyProminentBlue
val PixelPlayIconDark = Color(0xFFFFFFFF)
val LiquidControlPlay = GlassyProminentBlue
val LiquidControlIconDark = Color(0xFFFFFFFF)

// Functional Status
val SuccessGlass = Color(0xFF33D69F) // Jade
val ErrorGlass = Color(0xFFFF5C7A) // Rose
val WarningGlass = Color(0xFFFFBD38) // Gold
val YouTubeRed = Color(0xFFFF0033)
val YouTubeGlass = Color(0x26FF0033)
val NeonCyan = GlassyProminentBlue
val NeonPurple = Color(0xFF9B80FF)

// Static Fallback Constants (when outside composable tree)
val GlassyCanvasDarkStatic = Color(0xFF1C1C1E)
val GlassyCanvasLightStatic = Color(0xFFF2F2F7)
val GlassySurfaceStatic = Color(0xB326262C)

// =========================================================================
// Adaptive Theme Properties (Dynamically react to Light & Dark themes)
// =========================================================================

val LiquidCanvas: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.canvas

val LiquidCanvasPure: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.canvas

val GlassyCanvasDark: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.canvas

val GlassyCanvasTile: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.canvasTile

val GlassyCanvasElevated: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.canvasElevated

val CeramicCanvasLight: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.canvas

val CeramicCanvasDark: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.canvas

val EmeraldCanvas: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.canvas

val EmeraldCanvasDark: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.canvas

val ObsidianSpaceCanvas: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.canvas

val ObsidianSpaceDark: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.canvas

val OledBlack: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.canvas

val OledDarkSurface: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.surface

// Glass Surfaces
val GlassySurface: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.surface

val GlassySurfaceElevated: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.surfaceElevated

val AppleLiquidGlassSurface: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.surface

val AppleLiquidGlassSurfaceElevated: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.surfaceElevated

val AppleMusicGlassSurface: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.surface

val EmeraldSurfaceContainer: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.surface

val EmeraldSurfaceCard: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.surfaceElevated

val EmeraldSurfaceElevated: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.surfaceElevated

val LiquidSurfaceDark: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.surface

val LiquidSurfaceLight: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.surfaceElevated

val LiquidSurfaceCard: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.cardBackground

val GlassSurface: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.surface

val GlassSurfaceElevated: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.surfaceElevated

val ObsidianSurface: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.surface

val ObsidianCard: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.cardBackground

val ObsidianBase: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.canvas

val ObsidianElevated: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.canvasTile

val LiquidPillBackground: Color
    @Composable
    @ReadOnlyComposable
    get() = if (HikeTheme.colors.isLight) Color(0x18000000) else Color(0x33FFFFFF)

val LiquidPillElevated: Color
    @Composable
    @ReadOnlyComposable
    get() = if (HikeTheme.colors.isLight) Color(0x28000000) else Color(0x4DFFFFFF)

// Borders
val GlassyBorderCrisp: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.borderCrisp

val GlassyBorderSubtle: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.borderSubtle

val AppleLiquidGlassBorder: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.borderCrisp

val AppleLiquidGlassBorderCrisp: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.borderCrisp

val AppleMusicGlassBorder: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.borderCrisp

val LiquidBorderCrisp: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.borderCrisp

val LiquidBorderSubtle: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.borderSubtle

val EmeraldBorderFrosted: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.borderCrisp

val EmeraldBorderCrisp: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.borderCrisp

val GlassBorder: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.borderCrisp

val GlassBorderSubtle: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.borderSubtle

// Typography & Legibility (Adapts properly between Light and Dark themes)
val TextPureWhite: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.textPrimary

val FrostWhite: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.textPrimary

val FrostSilver: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.textSecondary

val FrostIce: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.textSecondary

val IceMuted: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.textTertiary

val TextPrimary: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.textPrimary

val TextSecondary: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.textSecondary

val TextTertiary: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.textTertiary

val TextMuted: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.textTertiary

val TextSubtle: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.textTertiary

val LiquidDurationText: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.textSecondary

val GlassTint: Color
    @Composable
    @ReadOnlyComposable
    get() = if (HikeTheme.colors.isLight) Color(0x10000000) else Color(0x1AFFFFFF)

val GlassGlow = GlassyProminentBlueGlow
val GlassSurfaceHover: Color
    @Composable
    @ReadOnlyComposable
    get() = if (HikeTheme.colors.isLight) Color(0x1A000000) else Color(0x33FFFFFF)

val GlassyDockBackdrop: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.surfaceElevated

val EmeraldDockBackdrop: Color
    @Composable
    @ReadOnlyComposable
    get() = HikeTheme.colors.surfaceElevated

val CeramicCanvasGlow = Color(0xFF24242A)

/**
 * Glassy UI Refractive Surface Modifier
 * Translucent frosted glass slab with specular top rim light and subtle ambient border
 */
@Composable
fun Modifier.appleLiquidGlass(
    cornerRadius: Dp = 22.dp,
    alpha: Float = 0.75f
): Modifier {
    val colors = HikeTheme.colors
    val bgBrush = if (colors.isLight) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = alpha.coerceAtLeast(0.85f)),
                Color(0xFFEAEAEE).copy(alpha = alpha.coerceAtLeast(0.85f))
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF2C2C34).copy(alpha = alpha),
                Color(0xFF1E1E24).copy(alpha = alpha)
            )
        )
    }

    val borderBrush = if (colors.isLight) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.95f),
                Color.Black.copy(alpha = 0.08f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.32f),
                Color.White.copy(alpha = 0.08f)
            )
        )
    }

    return this
        .clip(RoundedCornerShape(cornerRadius))
        .background(bgBrush)
        .border(width = 1.dp, brush = borderBrush, shape = RoundedCornerShape(cornerRadius))
}

/**
 * Glassy UI Prominent Button Modifier (Blue Tinted Glass)
 */
fun Modifier.glassyProminentButton(
    cornerRadius: Dp = 24.dp
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .background(
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0D7EFA),
                Color(0xFF0067D9)
            )
        )
    )
    .border(
        width = 1.dp,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.45f), // Top rim highlight
                Color.White.copy(alpha = 0.12f)
            )
        ),
        shape = RoundedCornerShape(cornerRadius)
    )
