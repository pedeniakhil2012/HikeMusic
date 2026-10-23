package com.hikemusic.app.ui.screens.settings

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var showQualitySheet by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }
    var showSpatialSheet by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }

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

        // 1. Google / YouTube Music Account Section
        GlassmorphicCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (userSession.isLoggedIn && !userSession.avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = userSession.avatarUrl,
                                contentDescription = userSession.displayName,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, Color.White.copy(alpha = 0.2f), CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(LiquidAccentGlow)
                                    .border(1.dp, LiquidBorderCrisp, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = "Guest",
                                    tint = LiquidAccentCyan,
                                    modifier = Modifier.size(42.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column {
                            Text(
                                text = if (userSession.isLoggedIn) userSession.displayName else "Guest User",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = FrostWhite
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = if (userSession.isLoggedIn) (userSession.email ?: "Google Account Connected") else "Unlimited streaming & downloads (No login required)",
                                fontSize = 11.sp,
                                color = Color(0xFF8E8E93)
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            if (userSession.isLoggedIn) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0x2E34A853))
                                        .border(1.dp, Color(0x6634A853), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudDone,
                                            contentDescription = "Synced",
                                            tint = Color(0xFF34A853),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Synced with Google Cloud",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF34A853)
                                        )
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
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF4285F4))
                                .clickable { showAccountSheet = true }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Connect YouTube Music",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x22F87171))
                                .border(1.dp, Color(0x44F87171), RoundedCornerShape(12.dp))
                            .clickable {
                                scope.launch { authRepository.logout() }
                            }
                            .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Disconnect / Revert to Guest",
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
                        .clickable { showSpatialSheet = true },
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

        // Section 1: Developer Credits & Social Support Module ("About Developer")
        Text(
            text = "ABOUT DEVELOPER",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = LiquidDurationText,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0x1AFFFFFF))
                .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Created by Pedeni Akhil",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = "Love",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Follow & Support Ongoing Development",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF8E8E93)
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Card 1: @pedeniakhil
                DeveloperSocialCard(
                    username = "pedeniakhil",
                    subtitle = "Personal & Developer Updates",
                    onClick = {
                        SocialIntentHelper.openInstagramProfile(context, "pedeniakhil")
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Card 2: @pslakhil
                DeveloperSocialCard(
                    username = "pslakhil",
                    subtitle = "Creative & Official Support",
                    onClick = {
                        SocialIntentHelper.openInstagramProfile(context, "pslakhil")
                    }
                )
            }
        }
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
        AccountProfileBottomSheet(
            session = userSession,
            authRepository = authRepository,
            onDismiss = { showAccountSheet = false }
        )
    }

    if (showSpatialSheet) {
        SpatialSettingsSheet(
            settings = spatialSettings,
            onSettingsChanged = { onUpdateSpatialSettings(it) },
            onDismiss = { showSpatialSheet = false }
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

@Composable
fun DeveloperSocialCard(
    username: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x1F222B).copy(alpha = 0.65f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
            .clickable { onClick() }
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
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(LiquidPillBackground)
                        .border(1.dp, LiquidBorderCrisp, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Instagram",
                        tint = LiquidAccentCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "@$username",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = Color(0xFF8E8E93)
                    )
                }
            }

            Icon(
                imageVector = Icons.Rounded.OpenInNew,
                contentDescription = "Open profile",
                tint = FrostSilver,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

