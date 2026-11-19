package com.hikemusic.app.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

// =========================================================================
// LastWave-Native Expressive Geometric Shapes Scale
// =========================================================================

val HeroCardShape = RoundedCornerShape(28.dp)
val HeroInnerShape = RoundedCornerShape(24.dp)
val NowPlayingCardShape = RoundedCornerShape(24.dp)
val ListContainerShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
val TrackRowShape = RoundedCornerShape(18.dp)
val ArtworkShape = RoundedCornerShape(14.dp)
val IconBadgeShape = RoundedCornerShape(13.dp)
val DockShape = RoundedCornerShape(32.dp)
val BadgePillShape = RoundedCornerShape(50)
val StatPillShape = RoundedCornerShape(20.dp)
val PillShape = CircleShape

val HikeShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)
