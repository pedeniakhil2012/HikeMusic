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
import com.hikemusic.app.ui.theme.NeonCyan
import com.hikemusic.app.ui.theme.NeonPurple
import com.hikemusic.app.ui.theme.OledBlack
import com.hikemusic.app.ui.theme.OledCardBorder
import com.hikemusic.app.ui.theme.OledCardSurface
import com.hikemusic.app.ui.theme.TextPrimary
import com.hikemusic.app.ui.theme.TextSecondary
import com.hikemusic.app.ui.theme.TextTertiary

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
            .background(OledBlack)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .padding(bottom = 80.dp)
    ) {
        // Title
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 18.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = null,
                tint = NeonCyan,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Settings",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }

        // Section: Visual Hierarchy & Themes
        SectionTitle(title = "APPEARANCE & THEME")
        GlassmorphicCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                ThemeOptionRow(
                    title = "OLED True Black",
                    description = "Pitch-black #000000 background, vibrant album art palette, high battery efficiency.",
                    isSelected = currentTheme == AppThemeMode.OLED_TRUE_BLACK,
                    onClick = { onThemeChanged(AppThemeMode.OLED_TRUE_BLACK) }
                )

                Divider(
                    color = Color(0x18FFFFFF),
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                ThemeOptionRow(
                    title = "Frosted Glassmorphism",
                    description = "Translucent blurry panels, subtle border highlights, glowing radial gradients.",
                    isSelected = currentTheme == AppThemeMode.FROSTED_GLASSMORPHISM,
                    onClick = { onThemeChanged(AppThemeMode.FROSTED_GLASSMORPHISM) }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Section: Audio Quality & Ingestion
        SectionTitle(title = "AUDIO & INGESTION ENGINE")
        GlassmorphicCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                val qualities = listOf(
                    "OPUS 160 kbps (High Fidelity)" to "Near-lossless stereo field, ideal for 3D Spatial processing.",
                    "AAC 256 kbps (Maximum Bitrate)" to "Studio master compression curve for expansive acoustics.",
                    "Auto (Adaptive)" to "Dynamically selects best bitrate based on network speed."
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
                            colors = RadioButtonDefaults.colors(selectedColor = NeonCyan)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(text = title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                            Text(text = desc, fontSize = 11.sp, color = TextSecondary)
                        }
                    }

                    if (idx < qualities.size - 1) {
                        Divider(
                            color = Color(0x14FFFFFF),
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Section: Default 3D Spatial Preset
        SectionTitle(title = "3D SPATIAL & DOLBY VIRTUALIZER")
        GlassmorphicCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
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
                            colors = RadioButtonDefaults.colors(selectedColor = NeonPurple)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(text = preset.label, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = TextPrimary)
                            Text(text = preset.description, fontSize = 11.sp, color = TextSecondary)
                        }
                    }

                    if (idx < SpatialPreset.values().size - 1) {
                        Divider(
                            color = Color(0x14FFFFFF),
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Section: About & System Info
        SectionTitle(title = "ABOUT HIKEMUSIC")
        GlassmorphicCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "HikeMusic v1.0.0 (Open Source)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = TextPrimary
                )
                Text(
                    text = "Engineered with 100% Kotlin & Jetpack Compose, Media3 ExoPlayer, and native AudioEffect 3D Spatial Soundstage Virtualizer.",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Zero Laptop Dependency • Scoped Offline Storage • Dolby Atmos Acoustic Emulation",
                    fontSize = 11.sp,
                    color = NeonCyan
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
        color = TextTertiary,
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
            colors = RadioButtonDefaults.colors(selectedColor = NeonCyan)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = if (isSelected) NeonCyan else TextPrimary
            )
            Text(
                text = description,
                fontSize = 12.sp,
                color = TextSecondary
            )
        }
    }
}
