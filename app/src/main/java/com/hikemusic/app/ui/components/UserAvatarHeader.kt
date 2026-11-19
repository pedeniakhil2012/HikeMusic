package com.hikemusic.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.hikemusic.app.R
import com.hikemusic.app.model.UserProfile
import com.hikemusic.app.ui.theme.AppleDynamicBlue

/**
 * Clean, circular Apple-style profile button matching LastWave-Native design principles.
 * Maintains strict 40dp circular proportions and never stretches, wraps, or distorts
 * regardless of parent layout constraints.
 */
@Composable
fun UserAvatarHeader(
    userProfile: UserProfile,
    isGuest: Boolean = userProfile.email.isBlank(),
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Box(
        modifier = modifier
            .size(40.dp)
            .shadow(
                elevation = 4.dp,
                shape = CircleShape,
                spotColor = Color(0x1F007AFF),
                ambientColor = Color(0x0D000000)
            )
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.88f))
            .border(
                width = 1.2.dp,
                color = Color.White.copy(alpha = 0.95f),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (!userProfile.avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(userProfile.avatarUrl)
                    .crossfade(true)
                    .error(R.drawable.ic_default_avatar)
                    .placeholder(R.drawable.ic_default_avatar)
                    .build(),
                contentDescription = "User Profile Picture",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0x26007AFF),
                                Color(0x1A10B981)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = "User",
                    tint = AppleDynamicBlue,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Tiny status dot (green when synced, subtle gray when guest)
        val badgeColor = if (isGuest) Color(0xFF9CA3AF) else Color(0xFF10B981)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-1).dp, y = (-1).dp)
                .size(9.dp)
                .clip(CircleShape)
                .background(badgeColor)
                .border(1.5.dp, Color.White, CircleShape)
        )
    }
}

