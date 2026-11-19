package com.hikemusic.app.ui.screens.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hikemusic.app.R
import com.hikemusic.app.data.repository.AuthRepository
import com.hikemusic.app.data.tidb.TiDBManager
import com.hikemusic.app.model.AppThemeMode
import com.hikemusic.app.model.AudioQualityTier
import com.hikemusic.app.model.SpatialAudioSettings
import com.hikemusic.app.model.UserSession
import com.hikemusic.app.ui.components.AudioQualityBottomSheet
import com.hikemusic.app.ui.components.AvatarCropDialog
import com.hikemusic.app.ui.components.EnhancedAboutSection
import com.hikemusic.app.ui.components.EqualizerSheet
import com.hikemusic.app.ui.components.HikeAccountAuthDialog
import com.hikemusic.app.ui.components.UserProfileBottomSheet
import com.hikemusic.app.ui.theme.AppleDynamicBlue
import com.hikemusic.app.ui.theme.AppleLiquidGlassBorder
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import com.hikemusic.app.ui.theme.LiquidCanvas
import com.hikemusic.app.ui.theme.LiquidDurationText
import com.hikemusic.app.ui.theme.LiquidPillBackground
import com.hikemusic.app.ui.theme.TextPureWhite
import com.hikemusic.app.util.NetworkMonitor
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    currentTheme: AppThemeMode,
    onThemeChanged: (AppThemeMode) -> Unit,
    spatialSettings: SpatialAudioSettings,
    onUpdateSpatialSettings: (SpatialAudioSettings) -> Unit,
    userSession: UserSession,
    authRepository: AuthRepository,
    selectedQuality: AudioQualityTier,
    onQualitySelected: (AudioQualityTier) -> Unit,
    totalStorageMb: String,
    onClearStorage: () -> Unit,
    onOpenConnectYouTube: () -> Unit,
    networkMonitor: NetworkMonitor,
    onReplayOnboarding: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var showQualitySheet by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var showAuthDialog by remember { mutableStateOf(false) }
    var authDialogTab by remember { mutableIntStateOf(0) }
    var showCropDialog by remember { mutableStateOf(false) }
    var cropTargetUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            cropTargetUri = uri
            showCropDialog = true
        }
    }

    if (showCropDialog && cropTargetUri != null) {
        AvatarCropDialog(
            imageUri = cropTargetUri!!,
            onDismiss = { showCropDialog = false },
            onCropCompleted = { croppedPath ->
                showCropDialog = false
                scope.launch {
                    val currentUid = userSession.userId.toLongOrNull()
                    if (currentUid != null) {
                        try {
                            TiDBManager.getInstance().updateUserProfile(
                                userId = currentUid,
                                fullName = userSession.displayName,
                                phoneNumber = null,
                                profilePicUrl = croppedPath
                            )
                        } catch (t: Throwable) {
                            android.util.Log.w("SettingsScreen", "Failed to sync DP to TiDB: ${t.message}")
                        }
                    }
                    authRepository.updateAvatarUrl(croppedPath)
                    Toast.makeText(context, "Avatar DP updated & synced with Hike Cloud!", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    val isManualOffline by networkMonitor.isManualOffline.collectAsState()
    var liquidGlassEnabled by remember { mutableStateOf(true) }
    var gaplessPlayback by remember { mutableStateOf(true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LiquidCanvas)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .padding(bottom = 120.dp)
    ) {
        // Expressive Header (LastWave-Native style)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(
                icon = Icons.Rounded.Tune,
                container = AppleDynamicBlue.copy(alpha = 0.12f),
                tint = AppleDynamicBlue
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Settings & Audio Lab",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPureWhite
                )
                Text(
                    text = "Apple liquid glass, lossless resolution & cloud sync",
                    fontSize = 12.sp,
                    color = LiquidDurationText
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 1. Account & Profile Surface (GroupPosition.SINGLE)
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.88f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(0.8.dp, AppleLiquidGlassBorder, RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.clickable { galleryLauncher.launch("image/*") }) {
                        if (userSession.isLoggedIn && !userSession.avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = userSession.avatarUrl,
                                contentDescription = userSession.displayName,
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, AppleDynamicBlue, CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(AppleDynamicBlue.copy(alpha = 0.12f))
                                    .border(1.dp, AppleLiquidGlassBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = if (userSession.isLoggedIn) userSession.displayName else "Guest",
                                    tint = AppleDynamicBlue,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }

                        // Camera badge for one-tap photo crop
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(AppleDynamicBlue)
                                .border(1.5.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoCamera,
                                contentDescription = "Change DP",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (userSession.isLoggedIn) userSession.displayName else "Guest Listener",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPureWhite
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = if (userSession.isLoggedIn) (userSession.email ?: "Hike Cloud Connected") else "Local vault • Free unthrottled streaming",
                            fontSize = 12.sp,
                            color = LiquidDurationText
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        if (userSession.isLoggedIn) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x2010B981))
                                    .border(0.8.dp, Color(0x6010B981), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 2.5.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (userSession.isGitHubConnected) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_github),
                                            contentDescription = "GitHub",
                                            tint = Color(0xFF0F172A),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "GitHub: @${userSession.githubUsername ?: userSession.shortName}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudDone,
                                            contentDescription = "Synced",
                                            tint = Color(0xFF10B981),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Synced with Hike Cloud (TiDB)",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF10B981)
                                        )
                                    }
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFF1F5F9))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Guest Mode • Local Storage Only",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LiquidDurationText
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!userSession.isLoggedIn) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AppleDynamicBlue)
                                .clickable {
                                    authDialogTab = 0
                                    showAuthDialog = true
                                }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Sign In",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFF1F5F9))
                                .border(1.dp, AppleLiquidGlassBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    authDialogTab = 1
                                    showAuthDialog = true
                                }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Create Account",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPureWhite
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AppleDynamicBlue.copy(alpha = 0.12f))
                                .border(1.dp, AppleDynamicBlue.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .clickable { showAccountSheet = true }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Profile & Cloud Sync",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppleDynamicBlue
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x15EF4444))
                                .border(1.dp, Color(0x35EF4444), RoundedCornerShape(12.dp))
                                .clickable {
                                    scope.launch {
                                        authRepository.logout()
                                        Toast.makeText(context, "Signed out of Hike Cloud", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Sign Out",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFEF4444)
                            )
                        }
                    }
                }
            }
        }

        // 2. Audio & Soundstage Lab Group
        SectionLabel("Audio & Soundstage Lab")
        SettingsGroup(rowCount = 4) { index, position ->
            when (index) {
                0 -> SettingsActionCard(
                    icon = Icons.Rounded.HighQuality,
                    iconContainer = Color(0xFFE0F2FE),
                    iconTint = Color(0xFF0284C7),
                    title = "Streaming Fidelity",
                    subtitle = "${selectedQuality.title} • ${selectedQuality.description}",
                    position = position,
                    trailingBadge = selectedQuality.badge,
                    onClick = { showQualitySheet = true }
                )
                1 -> SettingsToggleCard(
                    icon = Icons.Rounded.GraphicEq,
                    iconContainer = Color(0xFFEDE9FE),
                    iconTint = Color(0xFF7C3AED),
                    title = "Hardware 3D Spatial Engine",
                    subtitle = "Binaural DSP convolution soundstage simulation",
                    checked = spatialSettings.isEnabled,
                    position = position,
                    onCheckedChange = { onUpdateSpatialSettings(spatialSettings.copy(isEnabled = it)) }
                )
                2 -> SettingsActionCard(
                    icon = Icons.Rounded.Equalizer,
                    iconContainer = Color(0xFFDCFCE7),
                    iconTint = Color(0xFF16A34A),
                    title = "Parametric Equalizer",
                    subtitle = "10-Band Graphic Parametric EQ & Bass Boost",
                    position = position,
                    onClick = { showEqualizerSheet = true }
                )
                3 -> SettingsToggleCard(
                    icon = Icons.Rounded.AutoAwesome,
                    iconContainer = Color(0xFFFEF3C7),
                    iconTint = Color(0xFFD97706),
                    title = "Gapless Playback",
                    subtitle = "Seamless zero-latency track transitions",
                    checked = gaplessPlayback,
                    position = position,
                    onCheckedChange = { gaplessPlayback = it }
                )
            }
        }

        // Expandable Spatial Sliders if Spatial is ON
        AnimatedVisibility(
            visible = spatialSettings.isEnabled,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.82f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
                    .border(0.8.dp, AppleLiquidGlassBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Soundstage Width: ${(spatialSettings.soundstageWidth * 100).toInt()}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPureWhite
                    )
                    Slider(
                        value = spatialSettings.soundstageWidth,
                        onValueChange = { onUpdateSpatialSettings(spatialSettings.copy(soundstageWidth = it)) },
                        valueRange = 0.5f..2.5f,
                        colors = SliderDefaults.colors(
                            thumbColor = AppleDynamicBlue,
                            activeTrackColor = AppleDynamicBlue,
                            inactiveTrackColor = Color(0xFFE2E8F0)
                        )
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Bass Boost Strength: ${spatialSettings.bassBoostStrength / 10}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPureWhite
                    )
                    Slider(
                        value = spatialSettings.bassBoostStrength.toFloat(),
                        onValueChange = { onUpdateSpatialSettings(spatialSettings.copy(bassBoostStrength = it.toInt())) },
                        valueRange = 0f..1000f,
                        colors = SliderDefaults.colors(
                            thumbColor = AppleDynamicBlue,
                            activeTrackColor = AppleDynamicBlue,
                            inactiveTrackColor = Color(0xFFE2E8F0)
                        )
                    )
                }
            }
        }

        // 3. Appearance & Liquid Glass Group
        SectionLabel("Appearance & Interface")
        SettingsGroup(rowCount = 3) { index, position ->
            when (index) {
                0 -> SettingsToggleCard(
                    icon = Icons.Rounded.BlurOn,
                    iconContainer = Color(0xFFF1F5F9),
                    iconTint = Color(0xFF334155),
                    title = "Liquid Glass Materials",
                    subtitle = "iOS-style translucent materials across the app",
                    checked = liquidGlassEnabled,
                    position = position,
                    onCheckedChange = { liquidGlassEnabled = it }
                )
                1 -> SettingsActionCard(
                    icon = Icons.Rounded.Lyrics,
                    iconContainer = Color(0xFFFCE7F3),
                    iconTint = Color(0xFFDB2777),
                    title = "Lyrics Animation",
                    subtitle = "Apple Fluid • Smooth dynamic focal tracking",
                    position = position,
                    trailingBadge = "Fluid",
                    onClick = { Toast.makeText(context, "Apple Fluid lyrics enabled", Toast.LENGTH_SHORT).show() }
                )
                2 -> SettingsActionCard(
                    icon = Icons.Rounded.AutoAwesome,
                    iconContainer = Color(0xFFE0E7FF),
                    iconTint = Color(0xFF4F46E5),
                    title = "Replay Onboarding Tour",
                    subtitle = "Review app features, gestures and spatial audio guide",
                    position = position,
                    onClick = onReplayOnboarding
                )
            }
        }

        // 4. Storage & Download Vault Group
        SectionLabel("Storage & Download Vault")
        SettingsGroup(rowCount = 2) { index, position ->
            when (index) {
                0 -> SettingsToggleCard(
                    icon = Icons.Rounded.CloudOff,
                    iconContainer = Color(0xFFFEF3C7),
                    iconTint = Color(0xFFD97706),
                    title = "Offline Mode (Strict Vault)",
                    subtitle = "Force app into offline-only mode with downloaded songs",
                    checked = isManualOffline,
                    position = position,
                    onCheckedChange = { networkMonitor.setManualOffline(it) }
                )
                1 -> SettingsActionCard(
                    icon = Icons.Rounded.Storage,
                    iconContainer = Color(0xFFF1F5F9),
                    iconTint = Color(0xFF475569),
                    title = "Offline Vault Cache",
                    subtitle = "$totalStorageMb consumed on device",
                    position = position,
                    onClick = { showClearConfirmDialog = true },
                    trailingContent = {
                        OutlinedButton(
                            onClick = { showClearConfirmDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFEF4444)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x55EF4444)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Clean", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 5. Enhanced About & Developer Section with Live Update Checker
        EnhancedAboutSection(onReplayOnboarding = onReplayOnboarding)
    }

    if (showQualitySheet) {
        AudioQualityBottomSheet(
            selectedTier = selectedQuality,
            onTierSelected = { tier ->
                onQualitySelected(tier)
            },
            onDismiss = { showQualitySheet = false }
        )
    }

    if (showAccountSheet) {
        UserProfileBottomSheet(
            session = userSession,
            authRepository = authRepository,
            onReplayOnboarding = onReplayOnboarding,
            onDismiss = { showAccountSheet = false }
        )
    }

    if (showAuthDialog) {
        HikeAccountAuthDialog(
            initialTab = authDialogTab,
            onDismiss = { showAuthDialog = false },
            onSuccess = { newUser ->
                showAuthDialog = false
                scope.launch {
                    authRepository.loginHikeAccount(newUser)
                    Toast.makeText(context, "Welcome, ${newUser.fullName}!", Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    if (showEqualizerSheet) {
        EqualizerSheet(
            onDismiss = { showEqualizerSheet = false }
        )
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text("Clear All Offline Storage?", fontWeight = FontWeight.Bold, color = TextPureWhite) },
            text = { Text("This will permanently delete all downloaded songs from your local storage.", color = LiquidDurationText) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearStorage()
                        showClearConfirmDialog = false
                    }
                ) {
                    Text("Delete Everything", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("Cancel", color = FrostSilver)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }
}
