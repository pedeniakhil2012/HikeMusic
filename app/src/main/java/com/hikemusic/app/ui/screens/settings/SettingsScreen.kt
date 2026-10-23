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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hikemusic.app.model.AppThemeMode
import com.hikemusic.app.model.SpatialAudioSettings
import com.hikemusic.app.model.SpatialPreset
import com.hikemusic.app.ui.components.GlassmorphicCard
import com.hikemusic.app.ui.components.SpatialAudioVisualizer
import com.hikemusic.app.ui.theme.FrostIce
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import com.hikemusic.app.ui.theme.GlassBorder
import com.hikemusic.app.ui.theme.GlassBorderSubtle
import com.hikemusic.app.ui.theme.GlassSurface
import com.hikemusic.app.ui.theme.GlassSurfaceElevated
import com.hikemusic.app.ui.theme.ObsidianBase
import com.hikemusic.app.ui.theme.ObsidianCard
import com.hikemusic.app.ui.theme.ObsidianElevated
import com.hikemusic.app.ui.theme.TextMuted
import com.hikemusic.app.ui.theme.TextPureWhite
import com.hikemusic.app.ui.theme.YouTubeRed

@Composable
fun SettingsScreen(
    currentTheme: AppThemeMode,
    onThemeChanged: (AppThemeMode) -> Unit,
    spatialSettings: SpatialAudioSettings,
    onUpdateSpatialSettings: (SpatialAudioSettings) -> Unit,
    totalStorageMb: String,
    onClearStorage: () -> Unit,
    onOpenConnectYouTube: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedAudioQuality by remember { mutableStateOf("OPUS 160 kbps (High Fidelity)") }
    var pauseOnDisconnect by remember { mutableStateOf(true) }
    var gaplessPlayback by remember { mutableStateOf(true) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBase)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .padding(bottom = 120.dp)
    ) {
        // Settings Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 18.dp, top = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(GlassSurfaceElevated)
                    .border(1.dp, GlassBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    tint = FrostWhite,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Audio & App Settings",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPureWhite
                )
                Text(
                    text = "Configure 3D Spatial Audio, YouTube sync & storage",
                    fontSize = 12.sp,
                    color = TextMuted
                )
            }
        }

        // ==========================================
        // 1. 3D SPATIAL AUDIO & DOLBY VIRTUALIZER SUITE
        // ==========================================
        SectionTitle(title = "3D SPATIAL AUDIO & DOLBY VIRTUALIZER")

        GlassmorphicCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                // Master Enable Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (spatialSettings.isEnabled) GlassSurfaceElevated else GlassSurface)
                                .border(1.dp, if (spatialSettings.isEnabled) GlassBorder else GlassBorderSubtle, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SurroundSound,
                                contentDescription = null,
                                tint = if (spatialSettings.isEnabled) FrostWhite else TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Real-time 3D Soundstage",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPureWhite
                            )
                            Text(
                                text = if (spatialSettings.isEnabled) "Virtual multi-channel soundfield active" else "Stereo bypass mode",
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                        }
                    }

                    Switch(
                        checked = spatialSettings.isEnabled,
                        onCheckedChange = { onUpdateSpatialSettings(spatialSettings.copy(isEnabled = it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBase,
                            checkedTrackColor = FrostWhite,
                            uncheckedThumbColor = TextMuted,
                            uncheckedTrackColor = ObsidianElevated
                        )
                    )
                }

                AnimatedVisibility(visible = spatialSettings.isEnabled) {
                    Column {
                        Spacer(modifier = Modifier.height(16.dp))

                        // Live Visualizer Preview
                        SpatialAudioVisualizer(
                            settings = spatialSettings,
                            isPlaying = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianElevated)
                                .border(1.dp, GlassBorderSubtle, RoundedCornerShape(12.dp))
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        // Soundstage Expansion Width Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "SOUNDSTAGE EXPANSION",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = FrostSilver,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "${(spatialSettings.soundstageWidth * 100).toInt()}%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = FrostWhite
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Slider(
                            value = spatialSettings.soundstageWidth,
                            onValueChange = { onUpdateSpatialSettings(spatialSettings.copy(soundstageWidth = it)) },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = FrostWhite,
                                activeTrackColor = FrostWhite,
                                inactiveTrackColor = Color(0x33FFFFFF)
                            )
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Sub-Bass Boost Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "ACOUSTIC SUB-BASS DEPTH",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = FrostSilver,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "${spatialSettings.bassBoostStrength / 10}%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = FrostWhite
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Slider(
                            value = spatialSettings.bassBoostStrength.toFloat(),
                            onValueChange = { onUpdateSpatialSettings(spatialSettings.copy(bassBoostStrength = it.toInt())) },
                            valueRange = 0f..1000f,
                            colors = SliderDefaults.colors(
                                thumbColor = FrostWhite,
                                activeTrackColor = FrostWhite,
                                inactiveTrackColor = Color(0x33FFFFFF)
                            )
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Spatial Presets Grid
                        Text(
                            text = "ACOUSTIC PRESETS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = FrostSilver,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SpatialPreset.values().forEach { preset ->
                                val isSelected = spatialSettings.preset == preset
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) GlassSurfaceElevated else GlassSurface)
                                        .border(1.dp, if (isSelected) GlassBorder else GlassBorderSubtle, RoundedCornerShape(12.dp))
                                    .clickable {
                                        val (newWidth, newBass) = when (preset) {
                                            SpatialPreset.INTIMATE_STUDIO -> 0.4f to 150
                                            SpatialPreset.WIDE_SOUNDSTAGE -> 0.7f to 250
                                            SpatialPreset.DOLBY_EXPANSIVE -> 0.85f to 450
                                            SpatialPreset.CONCERT_HALL -> 1.0f to 300
                                        }
                                        onUpdateSpatialSettings(
                                            spatialSettings.copy(
                                                preset = preset,
                                                soundstageWidth = newWidth,
                                                bassBoostStrength = newBass
                                            )
                                        )
                                    }
                                    .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = when (preset) {
                                            SpatialPreset.INTIMATE_STUDIO -> "Studio"
                                            SpatialPreset.WIDE_SOUNDSTAGE -> "Wide"
                                            SpatialPreset.DOLBY_EXPANSIVE -> "Dolby"
                                            SpatialPreset.CONCERT_HALL -> "Concert"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) TextPureWhite else TextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ==========================================
        // 2. YOUTUBE MUSIC & STREAMING INTEGRATION
        // ==========================================
        SectionTitle(title = "YOUTUBE MUSIC INTEGRATION")

        GlassmorphicCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(YouTubeRed.copy(alpha = 0.15f))
                                .border(1.dp, YouTubeRed.copy(alpha = 0.4f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayCircle,
                                contentDescription = null,
                                tint = YouTubeRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "YouTube Music Sync",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPureWhite
                            )
                            Text(
                                text = "Import playlists, likes & curated charts",
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(GlassSurfaceElevated)
                            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
                            .clickable { onOpenConnectYouTube() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Connect",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = FrostWhite
                        )
                    }
                }

                HorizontalDivider(
                    color = GlassBorderSubtle,
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                // Audio Quality Bitrate Selector
                Text(
                    text = "STREAMING AUDIO BITRATE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = FrostSilver,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(6.dp))

                val qualities = listOf(
                    "OPUS 160 kbps (High Fidelity)" to "Near-lossless stereo field, optimal for real-time 3D Spatial processing.",
                    "AAC 256 kbps (Maximum Bitrate)" to "Clean studio sound reproduction with high acoustic dynamic range.",
                    "Adaptive Stream" to "Dynamically selects best bitrate based on connection."
                )

                qualities.forEachIndexed { idx, (title, desc) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedAudioQuality = title }
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedAudioQuality == title,
                            onClick = { selectedAudioQuality = title },
                            colors = RadioButtonDefaults.colors(selectedColor = FrostWhite)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(text = title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = TextPureWhite)
                            Text(text = desc, fontSize = 11.sp, color = TextMuted)
                        }
                    }

                    if (idx < qualities.size - 1) {
                        HorizontalDivider(
                            color = GlassBorderSubtle,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ==========================================
        // 3. OFFLINE STORAGE & VAULT MANAGER
        // ==========================================
        SectionTitle(title = "OFFLINE VAULT & STORAGE")

        GlassmorphicCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(GlassSurfaceElevated)
                                .border(1.dp, GlassBorderSubtle, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storage,
                                contentDescription = null,
                                tint = FrostWhite,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Downloaded Audio Vault",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPureWhite
                            )
                            Text(
                                text = "$totalStorageMb consumed on device",
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { showClearConfirmDialog = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFF87171)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x55F87171)),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("Clean", fontSize = 11.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ==========================================
        // 4. PLAYBACK ENGINE BEHAVIORS
        // ==========================================
        SectionTitle(title = "PLAYBACK ENGINE BEHAVIOR")

        GlassmorphicCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Pause on Disconnect",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPureWhite
                        )
                        Text(
                            text = "Automatically pause playback when headphones unplug",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                    Switch(
                        checked = pauseOnDisconnect,
                        onCheckedChange = { pauseOnDisconnect = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBase,
                            checkedTrackColor = FrostWhite,
                            uncheckedThumbColor = TextMuted,
                            uncheckedTrackColor = ObsidianElevated
                        )
                    )
                }

                HorizontalDivider(
                    color = GlassBorderSubtle,
                    modifier = Modifier.padding(vertical = 10.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Seamless Gapless Playback",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPureWhite
                        )
                        Text(
                            text = "Crossfade audio queue transitions without silence",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                    Switch(
                        checked = gaplessPlayback,
                        onCheckedChange = { gaplessPlayback = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBase,
                            checkedTrackColor = FrostWhite,
                            uncheckedThumbColor = TextMuted,
                            uncheckedTrackColor = ObsidianElevated
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ==========================================
        // 5. THEME & APPEARANCE
        // ==========================================
        SectionTitle(title = "LIQUID GLASS THEME")

        GlassmorphicCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = true,
                        onClick = { onThemeChanged(AppThemeMode.FROSTED_GLASSMORPHISM) },
                        colors = RadioButtonDefaults.colors(selectedColor = FrostWhite)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Liquid Glass & Obsidian (LastWave)",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = FrostWhite
                        )
                        Text(
                            text = "Ultra-dark obsidian backdrop (#08090C), translucent frosted glass surfaces, and clean monochromatic typography.",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ==========================================
        // 6. ABOUT HIKEMUSIC
        // ==========================================
        SectionTitle(title = "ABOUT HIKEMUSIC")

        GlassmorphicCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "HikeMusic v1.1.0",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = TextPureWhite
                )
                Text(
                    text = "High-performance, open-source Android music streaming and offline player app featuring real-time 3D Spatial Audio and YouTube Music integration.",
                    fontSize = 12.sp,
                    color = TextMuted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Pure Liquid Glassmorphism • Zero Laptop Dependency • YouTube Music Sync • 3D Dolby Virtualizer",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = FrostSilver
                )
            }
        }

        // Clean Storage Confirmation Dialog
        if (showClearConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showClearConfirmDialog = false },
                containerColor = ObsidianCard,
                title = {
                    Text(
                        text = "Clean Offline Storage?",
                        fontWeight = FontWeight.Bold,
                        color = TextPureWhite
                    )
                },
                text = {
                    Text(
                        text = "This will delete all $totalStorageMb of downloaded tracks from your device. You can stream or re-download them anytime.",
                        color = TextMuted,
                        fontSize = 13.sp
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onClearStorage()
                            showClearConfirmDialog = false
                        }
                    ) {
                        Text("Delete All", color = Color(0xFFF87171), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearConfirmDialog = false }) {
                        Text("Cancel", color = FrostWhite)
                    }
                }
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = FrostSilver,
        modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
    )
}
