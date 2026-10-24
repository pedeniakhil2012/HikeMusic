package com.hikemusic.app.ui.theme

import androidx.compose.ui.graphics.Color

// =========================================================================
// Emerald-Tinted Liquid Glass System (2026 UI/UX Redesign)
// =========================================================================

// Base Canvas: Deep obsidian space canvas (#07080B to #0D1117)
val EmeraldCanvas = Color(0xFF07080B)
val EmeraldCanvasDark = Color(0xFF0D1117)
val EmeraldCanvasGlow = Color(0xFF0E1F16)
val LiquidCanvas = Color(0xFF07080B)
val LiquidCanvasPure = Color(0xFF07080B)
val ObsidianSpaceCanvas = Color(0xFF07080B)
val ObsidianSpaceDark = Color(0xFF0D1117)

// Apple Music Style Glass Surfaces: Translucent frosted glass containers (Color(0x241F2633))
val AppleMusicGlassSurface = Color(0x241F2633)
val AppleMusicGlassBorder = Color(0x1FFFFFFF) // Color.White.copy(alpha = 0.12f)
val EmeraldSurfaceContainer = Color(0x241F2633)
val EmeraldSurfaceCard = Color(0x38192820)
val EmeraldSurfaceElevated = Color(0x4D1F3127)
val LiquidSurfaceDark = Color(0x241F2633)
val LiquidSurfaceLight = Color(0x38192820)
val LiquidSurfaceCard = Color(0x241F2633)
val LiquidPillBackground = Color(0x241F2633)
val LiquidPillElevated = Color(0x3D1B2D24)

// Borders: Thin, crisp frosted outer stroke (1.dp frosted borders)
val LiquidBorderCrisp = Color(0x1FFFFFFF) // Color.White.copy(alpha = 0.12f)
val LiquidBorderSubtle = Color(0x14FFFFFF)
val EmeraldBorderFrosted = Color(0x1FFFFFFF) // Color.White.copy(alpha = 0.12f)
val EmeraldBorderCrisp = Color(0x3DFFFFFF)

// Accent / Active Glow (Lush Forest Emerald Green - Zero Blue)
val LiquidAccentCyan = Color(0xFF10B981)
val LiquidAccentSlate = Color(0xFF10B981)
val LiquidAccentGlow = Color(0x3310B981)
val EmeraldAccentGreen = Color(0xFF10B981)
val EmeraldAccentLeaf = Color(0xFF10B981)
val EmeraldAccentGlow = Color(0x3310B981)
val GlowingSearchBlue = Color(0xFF10B981)
val GlowingSearchEmerald = Color(0xFF10B981)

// Google Pixel / Material You Control Elements
val PixelPlayButtonLight = Color(0xFFE2E8F0)
val PixelPlayIconDark = Color(0xFF0F172A)
val LiquidControlPlay = Color(0xFFE2E8F0)
val LiquidControlIconDark = Color(0xFF0F172A)
val LiquidDurationText = Color(0xFF8E8E93)
val EmeraldDockBackdrop = Color(0xCC0D1117)

// Backward-compatible obsidian & glass aliases
val ObsidianBase = LiquidCanvas
val ObsidianElevated = Color(0xFF0E1015)
val ObsidianSurface = Color(0xFF141720)
val ObsidianCard = Color(0xFF161A24)

// Frosted Glass Tints
val GlassSurface = LiquidPillBackground
val GlassSurfaceElevated = LiquidPillElevated
val GlassSurfaceHover = Color(0x2AFFFFFF)
val GlassBorder = LiquidBorderCrisp
val GlassBorderSubtle = LiquidBorderSubtle
val GlassGlow = LiquidAccentGlow

// Monochromatic Text & Frost
val FrostWhite = Color(0xFFFFFFFF)
val FrostSilver = Color(0xFFD4D8E2)
val FrostIce = Color(0xFFE2E8F0)
val IceMuted = Color(0xFF94A3B8)
val GlassTint = Color(0x33CBD5E1)

// Typography
val TextPureWhite = Color(0xFFFFFFFF)
val TextLight = Color(0xFFE2E8F0)
val TextMuted = LiquidDurationText
val TextSubtle = Color(0xFF64748B)

// Functional Status
val SuccessGlass = Color(0xFF34D399)
val ErrorGlass = Color(0xFFF87171)
val YouTubeRed = Color(0xFFFF0033)
val YouTubeGlass = Color(0x26FF0033)

// Aliases
val NeonCyan = FrostWhite
val NeonPurple = FrostSilver
val OledBlack = ObsidianBase
val OledDarkSurface = ObsidianElevated
val OledCardSurface = ObsidianElevated
val OledCardBorder = GlassBorderSubtle
val GlassDark = ObsidianSurface
val GlassWhite = GlassSurface
val GlassWhiteBorder = GlassBorder
val EmeraldGreen = SuccessGlass
val TextPrimary = TextPureWhite
val TextSecondary = TextLight
val TextTertiary = TextMuted
