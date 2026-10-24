package com.hikemusic.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// =========================================================================
// Apple Light-Mode Liquid Glass Design System
// =========================================================================

// Base Canvas: Pure ceramic / soft snow white (#F8FAFC to #FFFFFF)
val CeramicCanvasLight = Color(0xFFF8FAFC)
val CeramicCanvasDark = Color(0xFFFFFFFF)
val CeramicCanvasGlow = Color(0xFFF1F5F9)

val EmeraldCanvas = CeramicCanvasLight
val EmeraldCanvasDark = CeramicCanvasDark
val EmeraldCanvasGlow = CeramicCanvasGlow
val LiquidCanvas = CeramicCanvasLight
val LiquidCanvasPure = Color(0xFFFFFFFF)
val ObsidianSpaceCanvas = CeramicCanvasLight
val ObsidianSpaceDark = CeramicCanvasDark

// Liquid Glass Cards: Translucent pure-white surfaces with frosted backdrop blur
val AppleLiquidGlassSurface = Color(0xB3FFFFFF) // Color.White.copy(alpha = 0.70f)
val AppleLiquidGlassSurfaceElevated = Color(0xCCFFFFFF) // Color.White.copy(alpha = 0.80f)
val AppleLiquidGlassBorder = Color(0xE6FFFFFF) // Color.White.copy(alpha = 0.90f)
val AppleLiquidGlassBorderCrisp = Color(0xE6FFFFFF) // Color.White.copy(alpha = 0.90f)

val AppleMusicGlassSurface = AppleLiquidGlassSurface
val AppleMusicGlassBorder = AppleLiquidGlassBorder
val EmeraldSurfaceContainer = AppleLiquidGlassSurface
val EmeraldSurfaceCard = AppleLiquidGlassSurfaceElevated
val EmeraldSurfaceElevated = AppleLiquidGlassSurfaceElevated
val LiquidSurfaceDark = AppleLiquidGlassSurface
val LiquidSurfaceLight = AppleLiquidGlassSurfaceElevated
val LiquidSurfaceCard = AppleLiquidGlassSurface
val LiquidPillBackground = Color(0xB3FFFFFF) // Color.White.copy(alpha = 0.70f)
val LiquidPillElevated = Color(0xE6FFFFFF)

// Borders: Thin, crisp frosted outer stroke
val LiquidBorderCrisp = AppleLiquidGlassBorder
val LiquidBorderSubtle = Color(0x1F0F172A)
val EmeraldBorderFrosted = AppleLiquidGlassBorder
val EmeraldBorderCrisp = AppleLiquidGlassBorderCrisp

// Accent & Dynamic Colors
val AppleDynamicBlue = Color(0xFF007AFF)
val AppleDynamicBlueGlow = Color(0x1A007AFF)
val AppleDynamicBlueLight = Color(0x33007AFF)
val AppleAccentEmerald = Color(0xFF10B981)

val LiquidAccentCyan = AppleDynamicBlue
val LiquidAccentSlate = AppleDynamicBlue
val LiquidAccentGlow = AppleDynamicBlueGlow
val EmeraldAccentGreen = AppleAccentEmerald
val EmeraldAccentLeaf = AppleAccentEmerald
val EmeraldAccentGlow = Color(0x3310B981)
val GlowingSearchBlue = AppleDynamicBlue
val GlowingSearchEmerald = AppleDynamicBlue

// Interactive Control Elements
val PixelPlayButtonLight = Color(0xFF0F172A) // High-contrast deep charcoal pill play button on light canvas
val PixelPlayIconDark = Color(0xFFFFFFFF)
val LiquidControlPlay = Color(0xFF0F172A)
val LiquidControlIconDark = Color(0xFFFFFFFF)
val EmeraldDockBackdrop = Color(0xB3FFFFFF) // Color.White.copy(alpha = 0.70f)

// Typography & Legibility (Deep charcoal/black #0F172A for titles, soft slate #475569 for metadata)
val TextPureWhite = Color(0xFF0F172A)
val FrostWhite = Color(0xFF0F172A)
val FrostSilver = Color(0xFF475569) // Soft slate
val FrostIce = Color(0xFF334155)
val IceMuted = Color(0xFF64748B)
val GlassTint = Color(0x1A0F172A)
val LiquidDurationText = Color(0xFF475569)

val TextPrimary = Color(0xFF0F172A)
val TextSecondary = Color(0xFF475569)
val TextMuted = Color(0xFF64748B)
val TextSubtle = Color(0xFF475569)

// Backward-compatible obsidian & glass aliases
val ObsidianBase = CeramicCanvasLight
val ObsidianElevated = Color(0xFFF1F5F9)
val ObsidianSurface = AppleLiquidGlassSurface
val ObsidianCard = AppleLiquidGlassSurfaceElevated

val GlassSurface = LiquidPillBackground
val GlassSurfaceElevated = LiquidPillElevated
val GlassSurfaceHover = Color(0x33000000)
val GlassBorder = LiquidBorderCrisp
val GlassBorderSubtle = LiquidBorderSubtle
val GlassGlow = LiquidAccentGlow

// Functional Status
val SuccessGlass = Color(0xFF10B981)
val ErrorGlass = Color(0xFFEF4444)
val YouTubeRed = Color(0xFFFF0033)
val YouTubeGlass = Color(0x1AFF0033)

val NeonCyan = AppleDynamicBlue
val NeonPurple = Color(0xFF8B5CF6)
val OledBlack = CeramicCanvasLight
val OledDarkSurface = CeramicCanvasDark
val OledCardSurface = AppleLiquidGlassSurface
val OledCardBorder = GlassBorderSubtle
val GlassDark = AppleLiquidGlassSurface
val GlassWhite = GlassSurface
val GlassWhiteBorder = GlassBorder
val EmeraldGreen = SuccessGlass
val TextTertiary = TextMuted

/**
 * Apple Light-Mode Liquid Glass Modifier
 * Translucent pure-white surfaces with frosted white borders
 */
fun Modifier.appleLiquidGlass(
    cornerRadius: Dp = 22.dp,
    alpha: Float = 0.70f
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .background(Color.White.copy(alpha = alpha))
    .border(
        width = 1.dp,
        color = Color.White.copy(alpha = 0.90f),
        shape = RoundedCornerShape(cornerRadius)
    )
