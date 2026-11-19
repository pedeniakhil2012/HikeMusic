package com.hikemusic.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// =========================================================================
// Glassy UI Design System (github.com/alexburlis/glassyui)
// Charcoal background, refractive glass surfaces, prominent blue glass buttons,
// and restrained Vermilion accents (#f04a28).
// =========================================================================

// Canvas & Base Surfaces: Charcoal (#1C1C1E) allows glass to refract artwork and light
val GlassyCanvasDark = Color(0xFF1C1C1E)
val GlassyCanvasTile = Color(0xFF2C2C2E)
val GlassyCanvasElevated = Color(0xFF222226)

val CeramicCanvasLight = GlassyCanvasDark
val CeramicCanvasDark = GlassyCanvasDark
val CeramicCanvasGlow = Color(0xFF24242A)

val EmeraldCanvas = GlassyCanvasDark
val EmeraldCanvasDark = GlassyCanvasDark
val EmeraldCanvasGlow = CeramicCanvasGlow
val LiquidCanvas = GlassyCanvasDark
val LiquidCanvasPure = GlassyCanvasDark
val ObsidianSpaceCanvas = GlassyCanvasDark
val ObsidianSpaceDark = GlassyCanvasDark

// Glass Surfaces: Frosted translucent slabs with specular rim light reflections
val GlassySurface = Color(0xB326262C) // 70% opacity frosted charcoal
val GlassySurfaceElevated = Color(0xD92E2E36) // 85% opacity
val GlassyBorderCrisp = Color(0x38FFFFFF) // Specular top rim light
val GlassyBorderSubtle = Color(0x1AFFFFFF) // Ambient border
val GlassyDockBackdrop = Color(0xDD202026) // Floating glass dock shelf

val AppleLiquidGlassSurface = GlassySurface
val AppleLiquidGlassSurfaceElevated = GlassySurfaceElevated
val AppleLiquidGlassBorder = GlassyBorderCrisp
val AppleLiquidGlassBorderCrisp = GlassyBorderCrisp

val AppleMusicGlassSurface = GlassySurface
val AppleMusicGlassBorder = GlassyBorderCrisp
val EmeraldSurfaceContainer = GlassySurface
val EmeraldSurfaceCard = GlassySurfaceElevated
val EmeraldSurfaceElevated = GlassySurfaceElevated
val LiquidSurfaceDark = GlassySurface
val LiquidSurfaceLight = GlassySurfaceElevated
val LiquidSurfaceCard = GlassySurfaceElevated
val LiquidPillBackground = Color(0x33FFFFFF)
val LiquidPillElevated = Color(0x4DFFFFFF)

// Borders
val LiquidBorderCrisp = GlassyBorderCrisp
val LiquidBorderSubtle = GlassyBorderSubtle
val EmeraldBorderFrosted = GlassyBorderCrisp
val EmeraldBorderCrisp = GlassyBorderCrisp

// Accent & Prominent Actions (Glassy UI Blue #0067d9 & Vermilion #f04a28)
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

// Interactive Control Elements
val PixelPlayButtonLight = GlassyProminentBlue
val PixelPlayIconDark = Color(0xFFFFFFFF)
val LiquidControlPlay = GlassyProminentBlue
val LiquidControlIconDark = Color(0xFFFFFFFF)
val EmeraldDockBackdrop = GlassyDockBackdrop

// Typography & Legibility (SF Pro inspired high-contrast palette)
val TextPureWhite = Color(0xFFF5F5F7) // Pure crisp white
val FrostWhite = Color(0xFFF5F5F7)
val FrostSilver = Color(0xFFB8B8BE) // Soft silver secondary
val FrostIce = Color(0xFFD4D4D8)
val IceMuted = Color(0xFF8E8E93)
val GlassTint = Color(0x1AFFFFFF)
val LiquidDurationText = Color(0xFFB8B8BE)

val TextPrimary = Color(0xFFF5F5F7)
val TextSecondary = Color(0xFFB8B8BE)
val TextTertiary = Color(0xFF8E8E93)
val TextMuted = Color(0xFF8E8E93) // Tertiary text
val TextSubtle = Color(0xFF71717A)

// Backward-compatible obsidian & glass aliases
val ObsidianBase = GlassyCanvasDark
val ObsidianElevated = GlassyCanvasTile
val ObsidianSurface = GlassySurface
val ObsidianCard = GlassySurfaceElevated

val GlassSurface = GlassySurface
val GlassSurfaceElevated = GlassySurfaceElevated
val GlassSurfaceHover = Color(0x33FFFFFF)
val GlassBorder = GlassyBorderCrisp
val GlassBorderSubtle = GlassyBorderSubtle
val GlassGlow = GlassyProminentBlueGlow

// Functional Status (Glassy UI Tones)
val SuccessGlass = Color(0xFF33D69F) // Jade
val ErrorGlass = Color(0xFFFF5C7A) // Rose
val WarningGlass = Color(0xFFFFBD38) // Gold
val YouTubeRed = Color(0xFFFF0033)
val YouTubeGlass = Color(0x26FF0033)

val NeonCyan = GlassyProminentBlue
val NeonPurple = Color(0xFF9B80FF) // Violet
val OledBlack = GlassyCanvasDark
val OledDarkSurface = GlassyCanvasTile

/**
 * Glassy UI Refractive Surface Modifier
 * Translucent frosted glass slab with specular top rim light and subtle ambient border
 */
fun Modifier.appleLiquidGlass(
    cornerRadius: Dp = 22.dp,
    alpha: Float = 0.75f
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .background(
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF2C2C34).copy(alpha = alpha),
                Color(0xFF1E1E24).copy(alpha = alpha)
            )
        )
    )
    .border(
        width = 1.dp,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.32f), // Specular rim reflection
                Color.White.copy(alpha = 0.08f)  // Soft ambient edge
            )
        ),
        shape = RoundedCornerShape(cornerRadius)
    )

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
