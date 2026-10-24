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

// Base Canvas: Soft off-white / light ceramic background (#F6F8FA to #EDF1F7)
val CeramicCanvasLight = Color(0xFFF6F8FA)
val CeramicCanvasDark = Color(0xFFEDF1F7)
val CeramicCanvasGlow = Color(0xFFE2E8F0)

val EmeraldCanvas = CeramicCanvasLight
val EmeraldCanvasDark = CeramicCanvasDark
val EmeraldCanvasGlow = CeramicCanvasGlow
val LiquidCanvas = CeramicCanvasLight
val LiquidCanvasPure = CeramicCanvasLight
val ObsidianSpaceCanvas = CeramicCanvasLight
val ObsidianSpaceDark = CeramicCanvasDark

// Liquid Glass Cards: Translucent pure-white surfaces with frosted backdrop blur
val AppleLiquidGlassSurface = Color(0xA6FFFFFF) // Color.White.copy(alpha = 0.65f)
val AppleLiquidGlassSurfaceElevated = Color(0xCCFFFFFF) // Color.White.copy(alpha = 0.80f)
val AppleLiquidGlassBorder = Color(0xD9FFFFFF) // Color.White.copy(alpha = 0.85f)
val AppleLiquidGlassBorderCrisp = Color(0xE6FFFFFF) // Color.White.copy(alpha = 0.90f)

val AppleMusicGlassSurface = AppleLiquidGlassSurface
val AppleMusicGlassBorder = AppleLiquidGlassBorder
val EmeraldSurfaceContainer = AppleLiquidGlassSurface
val EmeraldSurfaceCard = AppleLiquidGlassSurfaceElevated
val EmeraldSurfaceElevated = AppleLiquidGlassSurfaceElevated
val LiquidSurfaceDark = AppleLiquidGlassSurface
val LiquidSurfaceLight = AppleLiquidGlassSurfaceElevated
val LiquidSurfaceCard = AppleLiquidGlassSurface
val LiquidPillBackground = Color(0xBFFFFFFF) // Color.White.copy(alpha = 0.75f)
val LiquidPillElevated = Color(0xE6FFFFFF)

// Borders: Thin, crisp frosted outer stroke
val LiquidBorderCrisp = AppleLiquidGlassBorder
val LiquidBorderSubtle = Color(0x1F000000)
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
val PixelPlayButtonLight = Color(0xFF111827) // High-contrast dark pill play button on light canvas
val PixelPlayIconDark = Color(0xFFFFFFFF)
val LiquidControlPlay = Color(0xFF111827)
val LiquidControlIconDark = Color(0xFFFFFFFF)
val EmeraldDockBackdrop = Color(0xBFFFFFFF) // Color.White.copy(alpha = 0.75f)

// Typography & Legibility (Dark graphite/black on white canvas)
val TextPureWhite = Color(0xFF111827)
val FrostWhite = Color(0xFF111827)
val FrostSilver = Color(0xFF6B7280) // Muted slate
val FrostIce = Color(0xFF374151)
val IceMuted = Color(0xFF9CA3AF)
val GlassTint = Color(0x1A000000)
val LiquidDurationText = Color(0xFF6B7280)

val TextPrimary = Color(0xFF111827)
val TextSecondary = Color(0xFF6B7280)
val TextMuted = Color(0xFF9CA3AF)
val TextSubtle = Color(0xFF6B7280)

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
    alpha: Float = 0.65f
): Modifier = this
    .clip(RoundedCornerShape(cornerRadius))
    .background(Color.White.copy(alpha = alpha))
    .border(
        width = 1.dp,
        color = Color.White.copy(alpha = 0.85f),
        shape = RoundedCornerShape(cornerRadius)
    )
