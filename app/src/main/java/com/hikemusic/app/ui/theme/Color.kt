package com.hikemusic.app.ui.theme

import androidx.compose.ui.graphics.Color

// =========================================================================
// Liquid Glass 2026 Design Tokens (iOS / OneUI Translucent Styling)
// =========================================================================

// Base Canvas: Deep pitch-black background
val LiquidCanvas = Color(0xFF090A0D)
val LiquidCanvasPure = Color(0xFF000000)

// Card & Container Surfaces: Layered Frosted Glass ("Liquid Glass")
val LiquidSurfaceDark = Color(0x1AFFFFFF)   // 10% translucent frosted glass card
val LiquidSurfaceLight = Color(0x28FFFFFF)  // 16% translucent glass
val LiquidSurfaceCard = Color(0x1E232E)     // Elevated card foundation
val LiquidPillBackground = Color(0x1CFFFFFF) // 11% translucent pill
val LiquidPillElevated = Color(0x2AFFFFFF)   // 16% elevated pill

// Borders: Thin, crisp frosted outer stroke
val LiquidBorderCrisp = Color(0x2EFFFFFF)    // 18% crisp frosted glass stroke
val LiquidBorderSubtle = Color(0x1CFFFFFF)   // 11% subtle frosted stroke

// Accent / Active Glow: Soft slate/cyan-tinted highlight
val LiquidAccentSlate = Color(0xFF4B7085)
val LiquidAccentCyan = Color(0xFF6C94AC)
val LiquidAccentGlow = Color(0x3D4B7085)     // rgba(75, 112, 133, 0.24)

// Control Elements
val LiquidControlPlay = Color(0xFFD3D6E0)    // Solid light-accent squircle
val LiquidControlIconDark = Color(0xFF15181F) // Deep obsidian icon
val LiquidDurationText = Color(0xFF8E8E93)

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
