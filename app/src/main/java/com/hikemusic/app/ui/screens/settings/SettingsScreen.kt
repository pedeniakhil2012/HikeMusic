package com.hikemusic.app.ui.screens.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.hikemusic.app.R
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.hikemusic.app.data.repository.AuthRepository
import com.hikemusic.app.model.AppThemeMode
import com.hikemusic.app.model.AudioQualityTier
import com.hikemusic.app.model.SpatialAudioSettings
import com.hikemusic.app.model.SpatialPreset
import com.hikemusic.app.model.UserSession
import com.hikemusic.app.ui.components.AccountProfileBottomSheet
import com.hikemusic.app.ui.components.AudioQualityBottomSheet
import com.hikemusic.app.ui.components.AvatarCropDialog
import com.hikemusic.app.ui.components.DeveloperCreditsSection
import com.hikemusic.app.ui.components.EnhancedAboutSection
import com.hikemusic.app.ui.components.EqualizerSheet
import com.hikemusic.app.ui.components.UserProfileBottomSheet
import com.hikemusic.app.ui.components.GlassmorphicCard
import com.hikemusic.app.ui.components.SpatialAudioVisualizer
import com.hikemusic.app.ui.components.SpatialSettingsSheet
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import com.hikemusic.app.ui.theme.LiquidAccentCyan
import com.hikemusic.app.ui.theme.LiquidAccentGlow
import com.hikemusic.app.ui.theme.LiquidAccentSlate
import com.hikemusic.app.ui.theme.LiquidBorderCrisp
import com.hikemusic.app.ui.theme.LiquidBorderSubtle
import com.hikemusic.app.ui.theme.LiquidCanvas
import com.hikemusic.app.ui.theme.LiquidDurationText
import com.hikemusic.app.ui.theme.LiquidPillBackground
import com.hikemusic.app.ui.theme.LiquidPillElevated
import com.hikemusic.app.ui.theme.LiquidSurfaceDark
import com.hikemusic.app.ui.theme.TextPureWhite
import com.hikemusic.app.util.NetworkMonitor
import com.hikemusic.app.util.SocialIntentHelper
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
    var showSpatialSheet by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    var showAuthDialog by remember { mutableStateOf(false) }
    var showGitHubLogin by remember { mutableStateOf(false) }
    var authDialogTab by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    var showCropDialog by remember { mutableStateOf(false) }
    var cropTargetUri by remember { mutableStateOf<android.net.Uri?>(null) }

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
                            com.hikemusic.app.data.tidb.TiDBManager.getInstance().updateUserProfile(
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
                    android.widget.Toast.makeText(context, "Avatar DP updated & synced with Hike Cloud!", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    val isManualOffline by networkMonitor.isManualOffline.collectAsState()

    // Experimental Liquid Glass Toggle Switch
    var liquidGlassEnabled by remember { mutableStateOf(true) }
    var gaplessPlayback by remember { mutableStateOf(true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LiquidCanvas)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .padding(bottom = 120.dp)
    ) {
        // Settings Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                tint = LiquidAccentCyan,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "Settings & Audio Lab",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPureWhite
                )
                Text(
                    text = "Preferences, streaming fidelity, and account sync",
                    fontSize = 12.sp,
                    color = LiquidDurationText
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 1. Hike Cloud Account & Profile Section (TiDB Powered)
        GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.clickable { galleryLauncher.launch("image/*") }
                        ) {
                            if (userSession.isLoggedIn && !userSession.avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = userSession.avatarUrl,
                                    contentDescription = userSession.displayName,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, com.hikemusic.app.ui.theme.AppleDynamicBlue, CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(if (userSession.isLoggedIn) com.hikemusic.app.ui.theme.AppleDynamicBlue.copy(alpha = 0.15f) else LiquidAccentGlow)
                                        .border(1.dp, LiquidBorderCrisp, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = if (userSession.isLoggedIn) userSession.displayName else "Guest",
                                        tint = if (userSession.isLoggedIn) com.hikemusic.app.ui.theme.AppleDynamicBlue else LiquidAccentCyan,
                                        modifier = Modifier.size(42.dp)
                                    )
                                }
                            }

                            // Camera badge for one-tap photo crop
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(com.hikemusic.app.ui.theme.AppleDynamicBlue)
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

                        Column {
                            Text(
                                text = if (userSession.isLoggedIn) userSession.displayName else "Guest Listener",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = FrostWhite
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = if (userSession.isLoggedIn) (userSession.email ?: "Hike Cloud Connected") else "Local storage • Free streaming (No account required)",
                                fontSize = 11.sp,
                                color = Color(0xFF8E8E93)
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            if (userSession.isLoggedIn) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0x2E10B981))
                                        .border(1.dp, Color(0x6610B981), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (userSession.isGitHubConnected) {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_github),
                                                contentDescription = "GitHub",
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "GitHub: @${userSession.githubUsername ?: userSession.shortName}",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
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
                                        .background(LiquidPillBackground)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Guest Mode • Local Storage Only",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = LiquidDurationText
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!userSession.isLoggedIn) {
                        // Sign In Button
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(com.hikemusic.app.ui.theme.AppleDynamicBlue)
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

                        // Create Account Button
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, LiquidBorderCrisp, RoundedCornerShape(12.dp))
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
                                color = FrostWhite
                            )
                        }
                    } else {
                        // Profile & Cloud Details
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(com.hikemusic.app.ui.theme.AppleDynamicBlue.copy(alpha = 0.15f))
                                .border(1.dp, com.hikemusic.app.ui.theme.AppleDynamicBlue.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .clickable { showAccountSheet = true }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Profile & Cloud Sync",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = com.hikemusic.app.ui.theme.AppleDynamicBlue
                            )
                        }

                        // Sign Out Button
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x22F87171))
                                .border(1.dp, Color(0x44F87171), RoundedCornerShape(12.dp))
                                .clickable {
                                    scope.launch {
                                        authRepository.logout()
                                        android.widget.Toast.makeText(context, "Signed out of Hike Cloud", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Sign Out",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF87171)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 2. Audio Quality Section (Tap to open AudioQualityBottomSheet)
        Text(
            text = "STREAMING RESOLUTION",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = LiquidDurationText
        )
        Spacer(modifier = Modifier.height(8.dp))

        GlassmorphicCard(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showQualitySheet = true }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(LiquidAccentGlow)
                            .border(1.dp, LiquidBorderCrisp, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HighQuality,
                            contentDescription = null,
                            tint = LiquidAccentCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = selectedQuality.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = FrostWhite
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(LiquidPillBackground)
                                    .border(1.dp, LiquidBorderSubtle, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = selectedQuality.badge,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LiquidAccentCyan
                                )
                            }
                        }
                        Text(
                            text = selectedQuality.description,
                            fontSize = 11.sp,
                            color = LiquidDurationText
                        )
                    }
                }

                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = LiquidAccentCyan,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 3. Experimental Section ("Liquid Glass" toggle switch)
        Text(
            text = "EXPERIMENTAL",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = LiquidDurationText
        )
        Spacer(modifier = Modifier.height(8.dp))

        GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(LiquidAccentGlow)
                                .border(1.dp, LiquidBorderCrisp, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BlurOn,
                                contentDescription = null,
                                tint = LiquidAccentCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Liquid Glass",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = FrostWhite
                            )
                            Text(
                                text = "iOS-style translucent materials across the app",
                                fontSize = 11.sp,
                                color = LiquidDurationText
                            )
                        }
                    }

                    Switch(
                        checked = liquidGlassEnabled,
                        onCheckedChange = { liquidGlassEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = FrostWhite,
                            checkedTrackColor = LiquidAccentCyan,
                            uncheckedThumbColor = FrostSilver,
                            uncheckedTrackColor = LiquidPillBackground
                        )
                    )
                }

                HorizontalDivider(
                    color = LiquidBorderSubtle,
                    thickness = 1.dp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                // Row 2: Lyrics Animation (Matching reference Image 4)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { /* Toggle/Configure Lyrics Animation */ },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(LiquidPillBackground)
                                .border(1.dp, LiquidBorderSubtle, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lyrics,
                                contentDescription = null,
                                tint = FrostWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Lyrics Animation",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FrostWhite
                            )
                            Text(
                                text = "Apple Fluid • Smooth spring scaling with dynamic focal tracking",
                                fontSize = 11.sp,
                                color = LiquidDurationText
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                        contentDescription = "Navigate",
                        tint = LiquidDurationText,
                        modifier = Modifier.size(14.dp)
                    )
                }

                HorizontalDivider(
                    color = LiquidBorderSubtle,
                    thickness = 1.dp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                // Row 3: Equalizer (Matching reference Image 4)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showEqualizerSheet = true },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(LiquidPillBackground)
                                .border(1.dp, LiquidBorderSubtle, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Equalizer,
                                contentDescription = null,
                                tint = FrostWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Equalizer",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FrostWhite
                            )
                            Text(
                                text = "10-Band Graphic Parametric EQ & Bass Boost",
                                fontSize = 11.sp,
                                color = LiquidDurationText
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                        contentDescription = "Navigate",
                        tint = LiquidDurationText,
                        modifier = Modifier.size(14.dp)
                    )
                }

                HorizontalDivider(
                    color = LiquidBorderSubtle,
                    thickness = 1.dp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(LiquidPillBackground)
                                .border(1.dp, LiquidBorderSubtle, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = if (isManualOffline) Color(0xFFFFA726) else FrostWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Offline Mode (Strict Vault)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = FrostWhite
                            )
                            Text(
                                text = "Force app into offline-only mode with downloaded songs",
                                fontSize = 11.sp,
                                color = LiquidDurationText
                            )
                        }
                    }

                    Switch(
                        checked = isManualOffline,
                        onCheckedChange = { networkMonitor.setManualOffline(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = FrostWhite,
                            checkedTrackColor = Color(0xFFFFA726),
                            uncheckedThumbColor = FrostSilver,
                            uncheckedTrackColor = LiquidPillBackground
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 4. 3D Spatial Audio Virtualizer Suite
        Text(
            text = "3D SPATIAL AUDIO VIRTUALIZER",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = LiquidDurationText
        )
        Spacer(modifier = Modifier.height(8.dp))

        GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hardware 3D Spatial Engine",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = FrostWhite
                        )
                        Text(
                            text = "Binaural DSP convolution soundstage simulation",
                            fontSize = 11.sp,
                            color = LiquidDurationText
                        )
                    }

                    Switch(
                        checked = spatialSettings.isEnabled,
                        onCheckedChange = {
                            onUpdateSpatialSettings(spatialSettings.copy(isEnabled = it))
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = FrostWhite,
                            checkedTrackColor = LiquidAccentCyan,
                            uncheckedThumbColor = FrostSilver,
                            uncheckedTrackColor = LiquidPillBackground
                        )
                    )
                }

                if (spatialSettings.isEnabled) {
                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Soundstage Width: ${(spatialSettings.soundstageWidth * 100).toInt()}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FrostSilver
                    )
                    Slider(
                        value = spatialSettings.soundstageWidth,
                        onValueChange = { onUpdateSpatialSettings(spatialSettings.copy(soundstageWidth = it)) },
                        valueRange = 0.5f..2.5f,
                        colors = SliderDefaults.colors(
                            thumbColor = FrostWhite,
                            activeTrackColor = LiquidAccentCyan,
                            inactiveTrackColor = LiquidPillBackground
                        )
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Bass Boost Strength: ${spatialSettings.bassBoostStrength / 10}%",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FrostSilver
                    )
                    Slider(
                        value = spatialSettings.bassBoostStrength.toFloat(),
                        onValueChange = { onUpdateSpatialSettings(spatialSettings.copy(bassBoostStrength = it.toInt())) },
                        valueRange = 0f..1000f,
                        colors = SliderDefaults.colors(
                            thumbColor = FrostWhite,
                            activeTrackColor = LiquidAccentCyan,
                            inactiveTrackColor = LiquidPillBackground
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 5. Offline Vault Storage Manager
        Text(
            text = "OFFLINE STORAGE",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = LiquidDurationText
        )
        Spacer(modifier = Modifier.height(8.dp))

        GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(LiquidPillBackground)
                            .border(1.dp, LiquidBorderSubtle, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storage,
                            contentDescription = null,
                            tint = FrostWhite,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Offline Vault Cache",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = FrostWhite
                        )
                        Text(
                            text = "$totalStorageMb consumed on device",
                            fontSize = 11.sp,
                            color = LiquidDurationText
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showClearConfirmDialog = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFF87171)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x55F87171)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Clean", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Enhanced About & Developer Section with Live In-App Update Checker & Tour Replay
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
        com.hikemusic.app.ui.components.HikeAccountAuthDialog(
            initialTab = authDialogTab,
            onDismiss = { showAuthDialog = false },
            onSuccess = { newUser ->
                showAuthDialog = false
                scope.launch {
                    authRepository.loginHikeAccount(newUser)
                    android.widget.Toast.makeText(context, "Welcome, ${newUser.fullName}!", android.widget.Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    if (showSpatialSheet) {
        SpatialSettingsSheet(
            settings = spatialSettings,
            onSettingsChanged = { onUpdateSpatialSettings(it) },
            onDismiss = { showSpatialSheet = false }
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
            title = { Text("Clear All Offline Storage?", fontWeight = FontWeight.Bold, color = FrostWhite) },
            text = { Text("This will permanently delete all downloaded songs from your local storage.", color = LiquidDurationText) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearStorage()
                        showClearConfirmDialog = false
                    }
                ) {
                    Text("Delete Everything", color = Color(0xFFF87171), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("Cancel", color = FrostSilver)
                }
            },
            containerColor = LiquidCanvas,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

