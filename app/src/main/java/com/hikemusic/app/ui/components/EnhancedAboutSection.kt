package com.hikemusic.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Tour
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hikemusic.app.ui.theme.AppleDynamicBlue
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.LiquidBorderCrisp
import com.hikemusic.app.ui.theme.LiquidDurationText
import com.hikemusic.app.ui.theme.LiquidPillBackground
import com.hikemusic.app.util.AppUpdateManager
import com.hikemusic.app.util.SocialIntentHelper
import com.hikemusic.app.util.UpdateInfo
import kotlinx.coroutines.launch

@Composable
fun EnhancedAboutSection(
    onReplayOnboarding: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val updateManager = remember { AppUpdateManager(context) }

    val currentVersion = remember { updateManager.getCurrentVersionName() }
    val currentBuild = remember { updateManager.getCurrentVersionCode() }

    var isCheckingUpdates by remember { mutableStateOf(false) }
    var updateResultText by remember { mutableStateOf<String?>(null) }
    var isUpToDate by remember { mutableStateOf(false) }
    var pendingUpdate by remember { mutableStateOf<UpdateInfo?>(null) }
    var showUpdateSheet by remember { mutableStateOf(false) }

    fun checkUpdates() {
        if (isCheckingUpdates) return
        scope.launch {
            isCheckingUpdates = true
            updateResultText = null
            isUpToDate = false

            val result = updateManager.checkForUpdates(owner = "pedeniakhil")
            isCheckingUpdates = false

            result.onSuccess { info ->
                if (info.hasUpdate) {
                    pendingUpdate = info
                    showUpdateSheet = true
                    updateResultText = "Update v${info.latestVersion} available!"
                    isUpToDate = false
                } else {
                    isUpToDate = true
                    updateResultText = "HikeMusic v$currentVersion is up to date"
                }
            }.onFailure { error ->
                updateResultText = error.localizedMessage ?: "Unable to check updates"
                isUpToDate = false
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "ABOUT & DEVELOPER",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = LiquidDurationText,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
        )

        // Main Glass Container
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White.copy(alpha = 0.75f))
                .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            Column {
                // Header: App Logo, Title, Version Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF0F172A))
                                .border(1.dp, Color.White.copy(alpha = 0.9f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "HikeMusic Logo",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "HikeMusic",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF111827)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0x1F007AFF))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "PRO",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = AppleDynamicBlue
                                    )
                                }
                            }
                            Text(
                                text = "High-Fidelity Liquid Audio Streaming",
                                fontSize = 11.sp,
                                color = Color(0xFF6B7280)
                            )
                        }
                    }

                    // Version Tag
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFF1F5F9))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(10.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "v$currentVersion ($currentBuild)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF475569)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // In-App Update Checker Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFF8FAFC))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(16.dp))
                        .clickable { checkUpdates() }
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isUpToDate) Color(0x1F10B981) else Color(0x1F007AFF)
                                    )
                                    .border(
                                        1.dp,
                                        if (isUpToDate) Color(0x3310B981) else Color(0x33007AFF),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isCheckingUpdates) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = AppleDynamicBlue
                                    )
                                } else if (isUpToDate) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Up to date",
                                        tint = Color(0xFF10B981),
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDownload,
                                        contentDescription = "Update",
                                        tint = AppleDynamicBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = if (isCheckingUpdates) "Checking for Updates..." else "Check for Updates",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF111827)
                                )
                                Text(
                                    text = updateResultText ?: "Tap to verify latest GitHub release",
                                    fontSize = 11.sp,
                                    color = if (isUpToDate) Color(0xFF10B981) else Color(0xFF6B7280)
                                )
                            }
                        }

                        if (!isCheckingUpdates) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFE2E8F0))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Check",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E293B)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Developer Header
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Created by Pedeni Akhil",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF111827)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Love",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = "Verified Developer",
                        tint = AppleDynamicBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Principal Mobile Systems Architect & Lead Designer",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF6B7280)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Developer Social Cards
                DeveloperSocialCard(
                    username = "pedeniakhil",
                    subtitle = "Personal & Developer Updates",
                    onClick = {
                        SocialIntentHelper.openInstagramProfile(context, "pedeniakhil")
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                DeveloperSocialCard(
                    username = "pslakhil",
                    subtitle = "Creative & Official Support",
                    onClick = {
                        SocialIntentHelper.openInstagramProfile(context, "pslakhil")
                    }
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Open Source & Repository Links
                Text(
                    text = "PROJECT & REPOSITORY",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = Color(0xFF6B7280),
                    modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp)
                )

                AboutLinkRow(
                    icon = Icons.Rounded.Code,
                    title = "GitHub Repository",
                    subtitle = "pedeniakhil/HikeMusic",
                    onClick = {
                        SocialIntentHelper.openUrl(context, "https://github.com/pedeniakhil/HikeMusic")
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                AboutLinkRow(
                    icon = Icons.Rounded.CloudDownload,
                    title = "Releases & Changelogs",
                    subtitle = "Download official APK builds",
                    onClick = {
                        SocialIntentHelper.openUrl(context, "https://github.com/pedeniakhil/HikeMusic/releases")
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                AboutLinkRow(
                    icon = Icons.Rounded.BugReport,
                    title = "Feedback & Bug Reports",
                    subtitle = "Submit issue on GitHub",
                    onClick = {
                        SocialIntentHelper.openUrl(context, "https://github.com/pedeniakhil/HikeMusic/issues")
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                AboutLinkRow(
                    icon = Icons.Rounded.Tour,
                    title = "Welcome Tour & Feature Guide",
                    subtitle = "Replay the interactive onboarding walkthrough",
                    onClick = {
                        onReplayOnboarding()
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Architecture Specifications
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF8FAFC))
                        .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Column {
                        Text(
                            text = "ARCHITECTURE & AUDIO SPECIFICATIONS",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = Color(0xFF94A3B8)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        SpecItem(label = "Cloud Database", value = "TiDB Serverless Distributed SQL (MySQL 8.0)")
                        SpecItem(label = "Media Engine", value = "AndroidX Media3 ExoPlayer 1.3+")
                        SpecItem(label = "Audio DSP", value = "10-Band Hardware Equalizer & 3D Spatial Audio")
                        SpecItem(label = "Stream Resolver", value = "Native InnerTube ANDROID_VR & Piped Failover")
                        SpecItem(label = "UI System", value = "Jetpack Compose Liquid Glass (Material 3)")
                        SpecItem(label = "Persistence", value = "Room DB & Android Scoped Storage")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Copyright
                Text(
                    text = "© 2026 Pedeni Akhil. Open-source under Apache 2.0 / MIT.",
                    fontSize = 11.sp,
                    color = Color(0xFF94A3B8),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }

    if (showUpdateSheet && pendingUpdate != null) {
        UpdateBottomSheet(
            updateInfo = pendingUpdate!!,
            currentVersion = currentVersion,
            onDismiss = { showUpdateSheet = false }
        )
    }
}

@Composable
fun AboutLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFF8FAFC))
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AppleDynamicBlue,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF111827)
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = Color(0xFF6B7280)
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Open link",
                tint = FrostSilver,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun SpecItem(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 11.sp, color = Color(0xFF6B7280))
        Text(text = value, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Color(0xFF1E293B))
    }
}
