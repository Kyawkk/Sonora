package com.kyawzinlinn.sonora.feature.equalizer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.core.designsystem.component.EmptyState
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraPillTab
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraSeekBar
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraTheme
import com.kyawzinlinn.sonora.core.designsystem.theme.tabularNums
import com.kyawzinlinn.sonora.playback.equalizer.EqualizerBandUi
import com.kyawzinlinn.sonora.playback.equalizer.EqualizerPreset
import com.kyawzinlinn.sonora.playback.equalizer.EqualizerState
import com.kyawzinlinn.sonora.playback.equalizer.SonoraEqualizerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class EqualizerViewModel @Inject constructor(
    private val equalizerManager: SonoraEqualizerManager,
) : ViewModel() {
    val uiState: StateFlow<EqualizerState> = equalizerManager.state

    fun setEnabled(enabled: Boolean) = equalizerManager.setEnabled(enabled)
    fun setBandLevel(index: Int, norm: Float) = equalizerManager.setBandLevel(index, norm)
    fun applyPreset(preset: EqualizerPreset) = equalizerManager.applyPreset(preset)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EqualizerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.equalizer_title)) },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
            },
        )
        EqualizerContent(
            state = state,
            onEnabledChange = viewModel::setEnabled,
            onPresetClick = viewModel::applyPreset,
            onBandChange = viewModel::setBandLevel,
        )
    }
}

@Composable
internal fun EqualizerContent(
    state: EqualizerState,
    onEnabledChange: (Boolean) -> Unit,
    onPresetClick: (EqualizerPreset) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (!state.isSupported) {
            EmptyState(
                title = stringResource(R.string.equalizer_title),
                subtitle = stringResource(R.string.equalizer_unsupported),
                icon = Icons.Rounded.GraphicEq,
                modifier = Modifier.widthIn(max = SonoraSpacing.contentMaxWidth),
            )
            return@Box
        }

        Column(
            modifier = Modifier
                .widthIn(max = SonoraSpacing.contentMaxWidth)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = SonoraSpacing.md),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SonoraSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.equalizer_enable),
                    style = MaterialTheme.typography.titleMedium,
                )
                Switch(
                    checked = state.isEnabled,
                    onCheckedChange = onEnabledChange,
                )
            }

            Spacer(modifier = Modifier.height(SonoraSpacing.md))

            LazyRow(
                contentPadding = PaddingValues(horizontal = SonoraSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
            ) {
                items(EqualizerPreset.entries, key = { it.id }) { preset ->
                    SonoraPillTab(
                        selected = state.activePreset == preset,
                        onClick = { onPresetClick(preset) },
                        label = stringResource(preset.labelRes()),
                    )
                }
            }

            Spacer(modifier = Modifier.height(SonoraSpacing.md))

            state.bands.forEach { band ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xxs),
                    shape = SonoraShapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = formatFreq(band.centerFreqHz),
                                style = MaterialTheme.typography.labelLarge.tabularNums(),
                            )
                            Text(
                                text = "${(band.levelNormalized * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium.tabularNums(),
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        Spacer(modifier = Modifier.height(SonoraSpacing.xxs))
                        SonoraSeekBar(
                            value = (band.levelNormalized + 1f) / 2f,
                            onValueChange = { fraction ->
                                onBandChange(band.index, fraction * 2f - 1f)
                            },
                            onValueChangeFinished = {},
                            enabled = state.isEnabled,
                        )
                    }
                }
            }
        }
    }
}

private fun formatFreq(hz: Int): String = if (hz >= 1_000) {
    "${hz / 1_000} kHz"
} else {
    "$hz Hz"
}

@Preview(showBackground = true)
@Composable
private fun EqualizerContentPreview() {
    SonoraTheme(useDynamicColor = false) {
        Surface {
            EqualizerContent(
                state = EqualizerState(
                    isSupported = true,
                    isEnabled = true,
                    activePreset = EqualizerPreset.BASS_BOOST,
                    bands = listOf(
                        EqualizerBandUi(0, 60, 0.7f),
                        EqualizerBandUi(1, 230, 0.4f),
                        EqualizerBandUi(2, 910, 0.0f),
                        EqualizerBandUi(3, 3600, -0.1f),
                        EqualizerBandUi(4, 14000, -0.1f),
                    ),
                ),
                onEnabledChange = {},
                onPresetClick = {},
                onBandChange = { _, _ -> },
            )
        }
    }
}

/** Preset names in the app language (the playback module only knows ids). */
@androidx.annotation.StringRes
private fun EqualizerPreset.labelRes(): Int = when (this) {
    EqualizerPreset.BALANCED -> R.string.eq_balanced
    EqualizerPreset.BASS_BOOST -> R.string.eq_bass_boost
    EqualizerPreset.TREBLE_BOOST -> R.string.eq_treble_boost
    EqualizerPreset.VOCAL -> R.string.eq_vocal
    EqualizerPreset.ROCK -> R.string.eq_rock
    EqualizerPreset.POP -> R.string.eq_pop
    EqualizerPreset.ELECTRONIC -> R.string.eq_electronic
}
