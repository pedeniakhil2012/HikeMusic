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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.SpatialAudio
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hikemusic.app.audio.HikeAudioEffectManager
import com.hikemusic.app.ui.theme.AppleDynamicBlue
import com.hikemusic.app.ui.theme.FrostSilver
import com.hikemusic.app.ui.theme.FrostWhite
import com.hikemusic.app.ui.theme.LiquidBorderCrisp
import com.hikemusic.app.ui.theme.LiquidBorderSubtle
import com.hikemusic.app.ui.theme.LiquidCanvas
import com.hikemusic.app.ui.theme.LiquidDurationText
import com.hikemusic.app.ui.theme.LiquidPillBackground
import com.hikemusic.app.ui.theme.LiquidSurfaceDark
import com.hikemusic.app.ui.theme.TextPureWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerSheet(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val effectManager = remember { HikeAudioEffectManager.getInstance(context) }
    val state by effectManager.state.collectAsState()
    val bands = remember { effectManager.getBandFrequencies() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val presets = listOf("Flat", "Bass Boost", "Vocal Enhance", "Rock", "Electronic")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = LiquidCanvas.copy(alpha = 0.98f),
        scrimColor = Color(0x66000000),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 8.dp)
                .padding(bottom = 36.dp)
        ) {
            // Header: Title & Master Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0x1A007AFF))
                            .border(1.dp, Color(0x33007AFF), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = AppleDynamicBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Audio Equalizer & 3D DSP",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPureWhite
                        )
                        Text(
                            text = "Hardware acoustic processing & tuning",
                            fontSize = 12.sp,
                            color = FrostSilver
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = state.isEnabled,
                        onCheckedChange = { effectManager.setEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = AppleDynamicBlue,
                            uncheckedThumbColor = Color(0xFF9CA3AF),
                            uncheckedTrackColor = Color(0x1F000000)
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(LiquidPillBackground)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = FrostSilver,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Presets Selector
            Text(
                text = "DSP PRESETS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = LiquidDurationText,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(presets) { preset ->
                    val isSelected = state.preset == preset
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) Color(0x1A007AFF) else LiquidSurfaceDark)
                            .border(
                                1.dp,
                                if (isSelected) AppleDynamicBlue else LiquidBorderCrisp,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable(enabled = state.isEnabled) {
                                effectManager.applyPreset(preset)
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = preset,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) AppleDynamicBlue else TextPureWhite
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 1: Multi-Band Frequency Equalizer Sliders
            Text(
                text = "FREQUENCY BANDS (${bands.size}-BAND HARDWARE)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = LiquidDurationText,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(LiquidSurfaceDark)
                    .border(1.dp, LiquidBorderCrisp, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    bands.forEachIndexed { index, (frequencyHz, range) ->
                        val bandIndex = index.toShort()
                        val currentLevel = effectManager.getBandLevel(bandIndex)
                        val freqLabel = formatFrequency(frequencyHz)
                        val dbVal = currentLevel.toFloat() / 100f // 100mB = 1dB
                        val dbString = if (dbVal > 0) "+%.1f dB".format(dbVal) else "%.1f dB".format(dbVal)

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = freqLabel,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPureWhite
                                )
                                Text(
                                    text = dbString,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (dbVal != 0f) AppleDynamicBlue else LiquidDurationText
                                )
                            }
                            Slider(
                                value = currentLevel.toFloat(),
                                onValueChange = { newVal ->
                                    effectManager.setBandLevel(bandIndex, newVal.toInt().toShort())
                                },
                                valueRange = range.first.toFloat()..range.last.toFloat(),
                                enabled = state.isEnabled,
                                colors = SliderDefaults.colors(
                                    thumbColor = AppleDynamicBlue,
                                    activeTrackColor = AppleDynamicBlue,
                                    inactiveTrackColor = Color(0x26007AFF)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Section 2: Hardware Bass Boost & 3D Spatial Virtualizer
            Text(
                text = "ACOUSTIC ENHANCEMENT",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = LiquidDurationText,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(LiquidSurfaceDark)
                    .border(1.dp, LiquidBorderCrisp, RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Sub-Bass Punch Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.SurroundSound,
                                    contentDescription = null,
                                    tint = AppleDynamicBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Sub-Bass Punch",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPureWhite
                                )
                            }
                            Text(
                                text = "${(state.bassStrength / 10)}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppleDynamicBlue
                            )
                        }
                        Slider(
                            value = state.bassStrength.toFloat(),
                            onValueChange = { effectManager.setBassStrength(it.toInt().toShort()) },
                            valueRange = 0f..1000f,
                            enabled = state.isEnabled,
                            colors = SliderDefaults.colors(
                                thumbColor = AppleDynamicBlue,
                                activeTrackColor = AppleDynamicBlue,
                                inactiveTrackColor = Color(0x26007AFF)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // 3D Spatial Virtualizer Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.SpatialAudio,
                                    contentDescription = null,
                                    tint = AppleDynamicBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "3D Spatial Width",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPureWhite
                                )
                            }
                            Text(
                                text = "${(state.virtualizerStrength / 10)}%",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppleDynamicBlue
                            )
                        }
                        Slider(
                            value = state.virtualizerStrength.toFloat(),
                            onValueChange = { effectManager.setVirtualizerStrength(it.toInt().toShort()) },
                            valueRange = 0f..1000f,
                            enabled = state.isEnabled,
                            colors = SliderDefaults.colors(
                                thumbColor = AppleDynamicBlue,
                                activeTrackColor = AppleDynamicBlue,
                                inactiveTrackColor = Color(0x26007AFF)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

private fun formatFrequency(hz: Int): String {
    return if (hz >= 1000) {
        val kHz = hz.toFloat() / 1000f
        if (kHz % 1f == 0f) "${kHz.toInt()} kHz" else "%.1f kHz".format(kHz)
    } else {
        "$hz Hz"
    }
}
