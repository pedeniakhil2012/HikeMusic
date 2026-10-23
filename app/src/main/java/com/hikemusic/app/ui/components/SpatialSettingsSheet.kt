package com.hikemusic.app.ui.components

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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hikemusic.app.model.SpatialAudioSettings
import com.hikemusic.app.model.SpatialPreset
import com.hikemusic.app.ui.theme.FrostIce
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import com.hikemusic.app.ui.theme.GlassBorder
import com.hikemusic.app.ui.theme.GlassBorderSubtle
import com.hikemusic.app.ui.theme.GlassSurface
import com.hikemusic.app.ui.theme.GlassSurfaceElevated
import com.hikemusic.app.ui.theme.ObsidianBase
import com.hikemusic.app.ui.theme.ObsidianElevated
import com.hikemusic.app.ui.theme.TextMuted
import com.hikemusic.app.ui.theme.TextPureWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpatialSettingsSheet(
    settings: SpatialAudioSettings,
    onSettingsChanged: (SpatialAudioSettings) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianBase,
        scrimColor = Color(0x99000000),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 8.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header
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
                            .border(1.dp, GlassBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SurroundSound,
                            contentDescription = null,
                            tint = FrostWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "3D Spatial Audio Virtualizer",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPureWhite
                        )
                        Text(
                            text = "Dolby soundstage widening for headphones",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(GlassSurface)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = FrostSilver,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Master Toggle Row
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(GlassSurface)
                    .border(1.dp, GlassBorderSubtle, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Enable Virtualizer",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPureWhite
                        )
                        Text(
                            text = if (settings.isEnabled) "Simulating multi-channel audio" else "Standard stereo bypass",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }

                    Switch(
                        checked = settings.isEnabled,
                        onCheckedChange = { onSettingsChanged(settings.copy(isEnabled = it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBase,
                            checkedTrackColor = FrostWhite,
                            uncheckedThumbColor = TextMuted,
                            uncheckedTrackColor = ObsidianElevated
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Soundstage Width Slider
            Text(
                text = "SOUNDSTAGE EXPANSION (${(settings.soundstageWidth * 100).toInt()}%)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = FrostSilver,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Slider(
                value = settings.soundstageWidth,
                onValueChange = { onSettingsChanged(settings.copy(soundstageWidth = it)) },
                valueRange = 0f..1f,
                enabled = settings.isEnabled,
                colors = SliderDefaults.colors(
                    thumbColor = FrostWhite,
                    activeTrackColor = FrostWhite,
                    inactiveTrackColor = Color(0x33FFFFFF)
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Bass Boost Slider
            Text(
                text = "SUB-BASS BOOST (${settings.bassBoostStrength / 10}%)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = FrostSilver,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Slider(
                value = settings.bassBoostStrength.toFloat(),
                onValueChange = { onSettingsChanged(settings.copy(bassBoostStrength = it.toInt())) },
                valueRange = 0f..1000f,
                enabled = settings.isEnabled,
                colors = SliderDefaults.colors(
                    thumbColor = FrostWhite,
                    activeTrackColor = FrostWhite,
                    inactiveTrackColor = Color(0x33FFFFFF)
                )
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Presets
            Text(
                text = "SPATIAL PRESETS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = FrostSilver,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpatialPreset.values().forEach { preset ->
                    val isSelected = settings.preset == preset
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) GlassSurfaceElevated else GlassSurface)
                            .border(
                                1.dp,
                                if (isSelected) GlassBorder else GlassBorderSubtle,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable(enabled = settings.isEnabled) {
                                val newWidth = when (preset) {
                                    SpatialPreset.INTIMATE_STUDIO -> 0.4f
                                    SpatialPreset.WIDE_SOUNDSTAGE -> 0.7f
                                    SpatialPreset.DOLBY_EXPANSIVE -> 0.85f
                                    SpatialPreset.CONCERT_HALL -> 1.0f
                                }
                                val newBass = when (preset) {
                                    SpatialPreset.DOLBY_EXPANSIVE -> 450
                                    SpatialPreset.CONCERT_HALL -> 300
                                    SpatialPreset.WIDE_SOUNDSTAGE -> 250
                                    SpatialPreset.INTIMATE_STUDIO -> 150
                                }
                                onSettingsChanged(
                                    settings.copy(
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
