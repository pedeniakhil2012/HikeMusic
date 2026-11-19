package com.hikemusic.app.ui.screens.stats

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hikemusic.app.stats.Achievement
import com.hikemusic.app.stats.UserListeningStats
import com.hikemusic.app.stats.UserStatsManager
import com.hikemusic.app.ui.theme.AppleDynamicBlue
import com.hikemusic.app.ui.theme.HikeTheme
import com.hikemusic.app.ui.theme.LiquidCanvas

@Composable
fun StatsScreen(
    statsManager: UserStatsManager,
    modifier: Modifier = Modifier
) {
    val stats by statsManager.stats.collectAsState()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(LiquidCanvas),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 150.dp)
    ) {
        // 1. Screen Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(AppleDynamicBlue.copy(alpha = 0.15f))
                        .border(1.dp, AppleDynamicBlue.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Stats",
                        tint = AppleDynamicBlue,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Listening Insights",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = HikeTheme.colors.textPrimary
                    )
                    Text(
                        text = "Real-time playtime & milestone achievements",
                        fontSize = 12.sp,
                        color = HikeTheme.colors.textSecondary
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // 2. Metrics 2x2 Grid (Liquid Glass Slabs)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricGlassCard(
                        title = "Songs Played",
                        value = "${stats.totalSongsPlayed}",
                        subtitle = "Total unique sessions",
                        icon = Icons.Rounded.MusicNote,
                        iconTint = AppleDynamicBlue,
                        modifier = Modifier.weight(1f)
                    )
                    MetricGlassCard(
                        title = "Playback Time",
                        value = stats.formattedDuration,
                        subtitle = "${stats.totalMinutes} total minutes",
                        icon = Icons.Rounded.Schedule,
                        iconTint = Color(0xFF10B981),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricGlassCard(
                        title = "Achievements",
                        value = "${stats.unlockedCount} / ${stats.achievements.size}",
                        subtitle = "Unlocked trophies",
                        icon = Icons.Rounded.Star,
                        iconTint = Color(0xFFF59E0B),
                        modifier = Modifier.weight(1f)
                    )
                    MetricGlassCard(
                        title = "Top Artist",
                        value = stats.topArtist,
                        subtitle = "Most played artist",
                        icon = Icons.Rounded.Headphones,
                        iconTint = Color(0xFF8B5CF6),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // 3. Section Label: Achievements Showcase
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "AWARDS & MILESTONES",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = AppleDynamicBlue
                )
                val pct = if (stats.achievements.isNotEmpty()) {
                    (stats.unlockedCount.toFloat() / stats.achievements.size * 100).toInt()
                } else 0
                Text(
                    text = "$pct% COMPLETED",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = HikeTheme.colors.textSecondary
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }

        // 4. Achievement Items
        items(stats.achievements, key = { it.id }) { ach ->
            AchievementGlassCard(achievement = ach)
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Bottom spacer for floating bottom navigation dock
        item {
            Spacer(modifier = Modifier.height(110.dp))
        }
    }
}

@Composable
private fun MetricGlassCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = HikeTheme.colors.cardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(20.dp),
                spotColor = if (HikeTheme.colors.isLight) Color(0x18000000) else Color(0x33000000)
            )
            .border(1.dp, HikeTheme.colors.cardBorder, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title.uppercase(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = HikeTheme.colors.textSecondary
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold,
                color = HikeTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = HikeTheme.colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AchievementGlassCard(achievement: Achievement) {
    val animProgress by animateFloatAsState(
        targetValue = achievement.progress,
        animationSpec = tween(durationMillis = 600),
        label = "achProgress"
    )

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (achievement.isUnlocked) {
                if (HikeTheme.colors.isLight) Color(0xF2FFFFFF) else Color(0xEE24242C)
            } else {
                HikeTheme.colors.cardBackground
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (achievement.isUnlocked) 1.2.dp else 0.8.dp,
                color = if (achievement.isUnlocked) AppleDynamicBlue.copy(alpha = 0.5f) else HikeTheme.colors.cardBorder,
                shape = RoundedCornerShape(20.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Trophy badge icon
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        if (achievement.isUnlocked) {
                            Brush.verticalGradient(listOf(Color(0xFF0D7EFA), Color(0xFF0067D9)))
                        } else {
                            Brush.verticalGradient(
                                listOf(
                                    HikeTheme.colors.cardBorder.copy(alpha = 0.2f),
                                    HikeTheme.colors.cardBorder.copy(alpha = 0.05f)
                                )
                            )
                        }
                    )
                    .border(
                        1.dp,
                        if (achievement.isUnlocked) Color.White.copy(alpha = 0.6f) else HikeTheme.colors.cardBorder,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (achievement.isUnlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Star,
                    contentDescription = null,
                    tint = if (achievement.isUnlocked) Color.White else HikeTheme.colors.textTertiary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = achievement.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = HikeTheme.colors.textPrimary
                    )
                    if (achievement.isUnlocked) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AppleDynamicBlue.copy(alpha = 0.15f))
                                .border(0.8.dp, AppleDynamicBlue.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "UNLOCKED ✨",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppleDynamicBlue
                            )
                        }
                    } else {
                        val progressText = if (achievement.id.contains("min") || achievement.id.contains("hour")) {
                            "${achievement.current / 60}/${achievement.target / 60}m"
                        } else {
                            "${achievement.current}/${achievement.target}"
                        }
                        Text(
                            text = progressText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = HikeTheme.colors.textTertiary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = achievement.description,
                    fontSize = 12.sp,
                    color = HikeTheme.colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (!achievement.isUnlocked) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { animProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape),
                        color = AppleDynamicBlue,
                        trackColor = if (HikeTheme.colors.isLight) Color(0xFFE2E8F0) else Color(0xFF33333E)
                    )
                }
            }
        }
    }
}
