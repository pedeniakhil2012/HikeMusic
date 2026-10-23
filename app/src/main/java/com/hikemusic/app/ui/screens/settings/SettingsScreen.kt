package com.hikemusic.app.ui.screens.settings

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
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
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
import com.hikemusic.app.ui.theme.FrostIce
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import com.hikemusic.app.ui.theme.GlassBorderSubtle
import com.hikemusic.app.ui.theme.GlassSurface
import com.hikemusic.app.ui.theme.ObsidianBase
import com.hikemusic.app.ui.theme.ObsidianElevated
import com.hikemusic.app.ui.theme.TextMuted
import com.hikemusic.app.ui.theme.TextPureWhite

@Composable
fun SettingsScreen(
    currentTheme: AppThemeMode,
    onThemeChanged: (AppThemeMode) -> Unit,
    spatialSettings: SpatialAudioSettings,
    onUpdateSpatialSettings: (SpatialAudioSettings) -> Unit,
    totalStorageMb: String,
    onClearStorage: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedAudioQuality by remember { mutableStateOf("OPUS 160 kbps (High Fidelity)") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBase)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .padding(bottom = 100.dp)
    ) {
        // Title
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 18.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = null,
                tint = FrostWhite,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Settings",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextPureWhite
            )
        }

        // Section: Appearance
        SectionTitle(title = "LIQUID GLASS THEME")
        GlassmorphicCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                ThemeOptionRow(
                    title = "Liquid Glass & Obsidian (LastWave)",
                    description = "Ultra-dark obsidian backdrop (#08090C), translucent frosted glass surfaces, and monochromatic silver typography.",
                    isSelected = true,
                    onClick = { onThemeChanged(AppThemeMode.FROSTED_GLASSMORPHISM) }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Section: Audio Quality & Bitrate
        SectionTitle(title = "AUDIO BITRATE & STREAMING")
        GlassmorphicCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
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
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedAudioQuality == title,
                            onClick = { selectedAudioQuality = title },
                            colors = RadioButtonDefaults.colors(selectedColor = FrostWhite)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(text = title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPureWhite)
                            Text(text = desc, fontSize = 11.sp, color = TextMuted)
                        }
                    }

                    if (idx < qualities.size - 1) {
                        Divider(
                            color = GlassBorderSubtle,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Section: Spatial Presets
        SectionTitle(title = "3D SPATIAL PRESET")
        GlassmorphicCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                SpatialPreset.values().forEachIndexed { idx, preset ->
                    val isSelected = spatialSettings.preset == preset
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onUpdateSpatialSettings(spatialSettings.copy(preset = preset, isEnabled = true))
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = {
                                onUpdateSpatialSettings(spatialSettings.copy(preset = preset, isEnabled = true))
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = FrostWhite)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(text = preset.label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPureWhite)
                            Text(text = preset.description, fontSize = 11.sp, color = TextMuted)
                        }
                    }

                    if (idx < SpatialPreset.values().size - 1) {
                        Divider(
                            color = GlassBorderSubtle,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Section: About
        SectionTitle(title = "ABOUT HIKEMUSIC")
        GlassmorphicCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "HikeMusic v1.0.0",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TextPureWhite
                )
                Text(
                    text = "High-performance, open-source Android music streaming and offline player app featuring real-time 3D Spatial Audio and YouTube Music integration.",
                    fontSize = 12.sp,
                    color = TextMuted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Pure Liquid Glassmorphism • Zero Laptop Dependency • YouTube Music Sync",
                    fontSize = 11.sp,
                    color = FrostSilver
                )
            }
        }
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(
        text = title,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = TextMuted,
        modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
    )
}

@Composable
fun ThemeOptionRow(
    title: String,
    description: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = isSelected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(selectedColor = FrostWhite)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = if (isSelected) FrostWhite else TextPureWhite
            )
            Text(
                text = description,
                fontSize = 12.sp,
                color = TextMuted
            )
        }
    }
}
