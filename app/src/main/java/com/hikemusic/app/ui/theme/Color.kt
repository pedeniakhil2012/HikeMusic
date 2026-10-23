package com.hikemusic.app.ui.theme

import androidx.compose.ui.graphics.Color

// Liquid Glass & Obsidian Palette (LastWave Aesthetic)
val ObsidianBase = Color(0xFF08090C)
val ObsidianElevated = Color(0xFF0D0F15)
val ObsidianSurface = Color(0xFF141720)
val ObsidianCard = Color(0xFF161A24)

// Frosted Glass Tints
val GlassSurface = Color(0x14FFFFFF)
val GlassSurfaceElevated = Color(0x1FFFFFFF)
val GlassSurfaceHover = Color(0x2AFFFFFF)
val GlassBorder = Color(0x2EFFFFFF)
val GlassBorderSubtle = Color(0x14FFFFFF)
val GlassGlow = Color(0x1AFFFFFF)

// Accent Glass Accents (Clean Monochrome & Ice Frost - No clashing neon colors)
val FrostWhite = Color(0xFFFFFFFF)
val FrostSilver = Color(0xFFD4D8E2)
val FrostIce = Color(0xFFE2E8F0)
val IceMuted = Color(0xFF94A3B8)
val GlassTint = Color(0x33CBD5E1)

// Typography
val TextPureWhite = Color(0xFFFFFFFF)
val TextLight = Color(0xFFE2E8F0)
val TextMuted = Color(0xFF94A3B8)
val TextSubtle = Color(0xFF64748B)

// Functional Status
val SuccessGlass = Color(0xFF34D399)
val ErrorGlass = Color(0xFFF87171)
val YouTubeRed = Color(0xFFFF0033)
val YouTubeGlass = Color(0x26FF0033)

// Backward-compatibility aliases (mapped to monochromatic & pure glass tones - ZERO neon)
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
