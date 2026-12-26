package com.kyawzinlinn.sonora.feature.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.playback.model.AudioDspSettings
import com.kyawzinlinn.sonora.ui.components.SonoraGlassSheet
import kotlin.math.roundToInt

private val KARAOKE_BASS_CUTOFFS = listOf(120, 180, 240, 300)

private data class KaraokePresetSpec(
    val label: String,
    val vocalCut: Float,
    val bassCutoffHz: Int,
    val instrumentalBoost: Float,
    val vocalAirTrim: Float,
)

private val KARAOKE_PRESETS = listOf(
    KaraokePresetSpec("Balanced", 0.92f, 180, 1.35f, 0.25f),
    KaraokePresetSpec("Deep Cut", 1.00f, 140, 1.85f, 0.65f),
    KaraokePresetSpec("Backing", 0.70f, 200, 1.25f, 0.15f),
    KaraokePresetSpec("Instrumental+", 0.98f, 160, 2.40f, 0.50f),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KaraokeSettingsSheet(
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    SonoraGlassSheet(
        onDismiss = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = SonoraSpacing.xl),
        ) {
            KaraokeControlsSection()
        }
    }
}

@Composable
fun KaraokeControlsSection(
    modifier: Modifier = Modifier,
) {
    val karaoke by AudioDspSettings.karaokeState.collectAsState()
    val vocalCutPct = (karaoke.vocalCut * 100f).roundToInt()
    val instBoostPct = (karaoke.instrumentalBoost * 100f).roundToInt()
    val airTrimPct = (karaoke.vocalAirTrim * 100f).roundToInt()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SonoraSpacing.md),
        verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SonoraShapes.medium)
                .clickable { AudioDspSettings.setKaraokeEnabled(!karaoke.enabled) }
                .padding(vertical = SonoraSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
        ) {
            Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = null,
                tint = if (karaoke.enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Karaoke Mode",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Attenuate center vocals while keeping bass & stereo instruments",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = karaoke.enabled,
                onCheckedChange = AudioDspSettings::setKaraokeEnabled,
            )
        }

        Surface(
            shape = SonoraShapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f),
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (karaoke.enabled) 1f else 0.5f),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
            ) {
                Text(
                    text = "Extraction presets",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                ) {
                    KARAOKE_PRESETS.forEach { preset ->
                        val selected = karaoke.enabled &&
                            kotlin.math.abs(karaoke.vocalCut - preset.vocalCut) < 0.02f &&
                            karaoke.bassCutoffHz == preset.bassCutoffHz &&
                            kotlin.math.abs(karaoke.instrumentalBoost - preset.instrumentalBoost) < 0.03f
                        FilterChip(
                            selected = selected,
                            onClick = {
                                AudioDspSettings.applyKaraokePreset(
                                    vocalCut = preset.vocalCut,
                                    bassCutoffHz = preset.bassCutoffHz,
                                    instrumentalBoost = preset.instrumentalBoost,
                                    vocalAirTrim = preset.vocalAirTrim,
                                )
                            },
                            shape = CircleShape,
                            label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Vocal reduction",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "$vocalCutPct%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = karaoke.vocalCut,
                    onValueChange = AudioDspSettings::setKaraokeVocalCut,
                    valueRange = 0f..1f,
                    enabled = karaoke.enabled,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Instrumental boost",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "$instBoostPct%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = karaoke.instrumentalBoost,
                    onValueChange = AudioDspSettings::setKaraokeInstrumentalBoost,
                    valueRange = 1f..3f,
                    enabled = karaoke.enabled,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Vocal reverb / sibilance trim",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "$airTrimPct%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Slider(
                    value = karaoke.vocalAirTrim,
                    onValueChange = AudioDspSettings::setKaraokeAirTrim,
                    valueRange = 0f..1f,
                    enabled = karaoke.enabled,
                )
                Text(
                    text = "Bass preservation cutoff",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                ) {
                    KARAOKE_BASS_CUTOFFS.forEach { hz ->
                        FilterChip(
                            selected = karaoke.bassCutoffHz == hz,
                            onClick = { AudioDspSettings.setKaraokeBassCutoffHz(hz) },
                            enabled = karaoke.enabled,
                            shape = CircleShape,
                            label = {
                                Text(
                                    text = "$hz Hz",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(SonoraSpacing.xxs))
    }
}
