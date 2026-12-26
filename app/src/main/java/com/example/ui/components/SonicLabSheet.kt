package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.EqPreset
import com.example.data.model.SonicPresets
import com.example.data.model.VibePreset
import com.example.player.PlaybackState
import com.example.player.SoundscapeState
import com.example.ui.theme.ElevatedGlass
import com.example.ui.theme.LocalAmbientPalette
import com.example.ui.theme.PearlPrimary
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SonicLabSheet(
    playbackState: PlaybackState,
    soundscapeState: SoundscapeState,
    onDismiss: () -> Unit,
    onRainChange: (Float) -> Unit,
    onVinylChange: (Float) -> Unit,
    onDroneChange: (Float) -> Unit,
    onBreezeChange: (Float) -> Unit,
    onApplySoundscapePreset: (rain: Float, vinyl: Float, drone: Float, breeze: Float, label: String) -> Unit,
    onApplyVibePreset: (VibePreset) -> Unit,
    onSpeedPitchChange: (speed: Float, pitch: Float) -> Unit,
    onApplyEqPreset: (EqPreset) -> Unit,
    onEqBandChange: (Int, Float) -> Unit,
    onBassBoostChange: (Float) -> Unit,
) {
    val palette = LocalAmbientPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ElevatedGlass,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.primary.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "Sonic Lab",
                            style = MaterialTheme.typography.headlineMedium,
                            color = PearlPrimary,
                        )
                        Text(
                            text = "Live ambient layers, tempo, pitch & EQ",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary,
                        )
                    }
                }
                if (soundscapeState.isAnyActive || playbackState.activeVibeId != "original" || playbackState.activeEqPresetId != "flat") {
                    TextButton(
                        onClick = {
                            onApplySoundscapePreset(0f, 0f, 0f, 0f, "Cleared")
                            onApplyVibePreset(SonicPresets.vibes.first())
                            onApplyEqPreset(SonicPresets.eqPresets.first())
                        },
                        modifier = Modifier.testTag("sonic_reset_all"),
                    ) {
                        Text("Reset", color = palette.secondary)
                    }
                }
            }

            // 1. Live Soundscape Mixer
            GlassSurface(
                shape = RoundedCornerShape(22.dp),
                alpha = 0.56f,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Waves, contentDescription = null, tint = palette.secondary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Ambient Soundscape",
                                style = MaterialTheme.typography.titleMedium,
                                color = PearlPrimary,
                            )
                        }
                        if (soundscapeState.isAnyActive) {
                            Text(
                                text = "${soundscapeState.activeCount} ON",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondary,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LabPill(
                            label = "Rainy Night",
                            selected = soundscapeState.rainLevel > 0.5f && soundscapeState.breezeLevel > 0.2f,
                            accent = palette.secondary,
                            onClick = { onApplySoundscapePreset(0.68f, 0.15f, 0.0f, 0.38f, "Rainy Night") },
                        )
                        LabPill(
                            label = "Vinyl Study",
                            selected = soundscapeState.vinylLevel > 0.45f && soundscapeState.rainLevel > 0.2f,
                            accent = palette.tertiary,
                            onClick = { onApplySoundscapePreset(0.32f, 0.65f, 0.0f, 0.0f, "Vinyl Study") },
                        )
                        LabPill(
                            label = "Deep Space",
                            selected = soundscapeState.droneLevel > 0.45f,
                            accent = palette.primary,
                            onClick = { onApplySoundscapePreset(0.0f, 0.0f, 0.58f, 0.35f, "Deep Space") },
                        )
                        LabPill(
                            label = "Off",
                            selected = !soundscapeState.isAnyActive,
                            accent = SlateSecondary,
                            onClick = { onApplySoundscapePreset(0f, 0f, 0f, 0f, "Off") },
                        )
                    }

                    AmbientSliderRow(
                        label = "Soft Rain",
                        icon = Icons.Rounded.WaterDrop,
                        value = soundscapeState.rainLevel,
                        accent = palette.secondary,
                        onValueChange = onRainChange,
                    )
                    AmbientSliderRow(
                        label = "Vinyl Warmth",
                        icon = Icons.Rounded.Album,
                        value = soundscapeState.vinylLevel,
                        accent = palette.tertiary,
                        onValueChange = onVinylChange,
                    )
                    AmbientSliderRow(
                        label = "Cosmic Drone",
                        icon = Icons.Rounded.GraphicEq,
                        value = soundscapeState.droneLevel,
                        accent = palette.primary,
                        onValueChange = onDroneChange,
                    )
                    AmbientSliderRow(
                        label = "Night Breeze",
                        icon = Icons.Rounded.Air,
                        value = soundscapeState.breezeLevel,
                        accent = Color(0xFF5EEAD4),
                        onValueChange = onBreezeChange,
                    )
                }
            }

            // 2. Speed & Pitch Vibe Studio
            GlassSurface(
                shape = RoundedCornerShape(22.dp),
                alpha = 0.56f,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Speed, contentDescription = null, tint = palette.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Vibe, Tempo & Pitch",
                            style = MaterialTheme.typography.titleMedium,
                            color = PearlPrimary,
                        )
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SonicPresets.vibes.forEach { vibe ->
                            LabPill(
                                label = vibe.label,
                                selected = playbackState.activeVibeId == vibe.id,
                                accent = palette.primary,
                                onClick = { onApplyVibePreset(vibe) },
                            )
                        }
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Speed", style = MaterialTheme.typography.bodySmall, color = SlateSecondary)
                            Text(
                                "%.2f×".format(playbackState.speed),
                                style = MaterialTheme.typography.labelMedium,
                                color = PearlPrimary,
                            )
                        }
                        Slider(
                            value = playbackState.speed,
                            onValueChange = { onSpeedPitchChange(it, playbackState.pitch) },
                            valueRange = 0.65f..1.40f,
                            colors = SliderDefaults.colors(
                                thumbColor = PearlPrimary,
                                activeTrackColor = palette.primary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.14f),
                            ),
                        )
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Pitch", style = MaterialTheme.typography.bodySmall, color = SlateSecondary)
                            Text(
                                "%.2f×".format(playbackState.pitch),
                                style = MaterialTheme.typography.labelMedium,
                                color = PearlPrimary,
                            )
                        }
                        Slider(
                            value = playbackState.pitch,
                            onValueChange = { onSpeedPitchChange(playbackState.speed, it) },
                            valueRange = 0.65f..1.40f,
                            colors = SliderDefaults.colors(
                                thumbColor = PearlPrimary,
                                activeTrackColor = palette.tertiary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.14f),
                            ),
                        )
                    }
                }
            }

            // 3. Hardware 5-Band EQ & Bass Boost
            GlassSurface(
                shape = RoundedCornerShape(22.dp),
                alpha = 0.56f,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = palette.tertiary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Equalizer & Bass Boost",
                            style = MaterialTheme.typography.titleMedium,
                            color = PearlPrimary,
                        )
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SonicPresets.eqPresets.forEach { preset ->
                            LabPill(
                                label = preset.label,
                                selected = playbackState.activeEqPresetId == preset.id,
                                accent = palette.tertiary,
                                onClick = { onApplyEqPreset(preset) },
                            )
                        }
                    }

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Bass Boost", style = MaterialTheme.typography.bodySmall, color = SlateSecondary)
                            Text(
                                "${(playbackState.bassBoost * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = PearlPrimary,
                            )
                        }
                        Slider(
                            value = playbackState.bassBoost,
                            onValueChange = onBassBoostChange,
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = PearlPrimary,
                                activeTrackColor = palette.secondary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.14f),
                            ),
                        )
                    }

                    SonicPresets.eqLabels.forEachIndexed { idx, freq ->
                        val gain = playbackState.eqGains.getOrElse(idx) { 0f }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = freq,
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted,
                                modifier = Modifier.width(44.dp),
                            )
                            Slider(
                                value = gain,
                                onValueChange = { onEqBandChange(idx, it) },
                                valueRange = -1f..1f,
                                colors = SliderDefaults.colors(
                                    thumbColor = PearlPrimary,
                                    activeTrackColor = palette.primary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.14f),
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "%+d".format((gain * 12f).toInt()),
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateSecondary,
                                modifier = Modifier.width(28.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AmbientSliderRow(
    label: String,
    icon: ImageVector,
    value: Float,
    accent: Color,
    onValueChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (value > 0.01f) accent else SlateMuted,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (value > 0.01f) PearlPrimary else SlateSecondary,
            modifier = Modifier.width(96.dp),
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = PearlPrimary,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.12f),
            ),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LabPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = if (selected) accent.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.06f),
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) accent.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.12f),
        ),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) PearlPrimary else SlateSecondary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            maxLines = 1,
        )
    }
}
