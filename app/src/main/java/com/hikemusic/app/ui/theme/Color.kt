package com.hikemusic.app.ui.theme

import androidx.compose.ui.graphics.Color

// =========================================================================
// Emerald-Tinted Liquid Glass System (2026 UI/UX Redesign)
// =========================================================================

// Base Canvas: Deep obsidian with soft forest/emerald radial ambient gradients
val EmeraldCanvas = Color(0xFF060B08)
val EmeraldCanvasDark = Color(0xFF0A140F)
val EmeraldCanvasGlow = Color(0xFF0E1F16)
val LiquidCanvas = Color(0xFF060B08)
val LiquidCanvasPure = Color(0xFF060B08)

// Surface Elevation: Translucent dark-slate containers
val EmeraldSurfaceContainer = Color(0x2E14211A)
val EmeraldSurfaceCard = Color(0x38192820)
val EmeraldSurfaceElevated = Color(0x4D1F3127)
val LiquidSurfaceDark = Color(0x2E14211A)
val LiquidSurfaceLight = Color(0x38192820)
val LiquidSurfaceCard = Color(0x2A15221B)
val LiquidPillBackground = Color(0x2E14211A)
val LiquidPillElevated = Color(0x3D1B2D24)

// Borders: Thin, crisp frosted outer stroke
val LiquidBorderCrisp = Color(0x26FFFFFF)
val LiquidBorderSubtle = Color(0x1AFFFFFF)
val EmeraldBorderFrosted = Color(0x26FFFFFF)
val EmeraldBorderCrisp = Color(0x3DFFFFFF)

// Accent / Active Glow
val LiquidAccentCyan = Color(0xFF2DD4BF)
val LiquidAccentSlate = Color(0xFF10B981)
val LiquidAccentGlow = Color(0x332DD4BF)
val EmeraldAccentGreen = Color(0xFF2DD4BF)
val EmeraldAccentLeaf = Color(0xFF10B981)
val EmeraldAccentGlow = Color(0x332DD4BF)
val GlowingSearchBlue = Color(0xFF007AFF)

// Control Elements
val LiquidControlPlay = Color(0xFFFFFFFF)
val LiquidControlIconDark = Color(0xFF060B08)
val LiquidDurationText = Color(0xFF8E8E93)
val EmeraldDockBackdrop = Color(0xD9121E18)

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
