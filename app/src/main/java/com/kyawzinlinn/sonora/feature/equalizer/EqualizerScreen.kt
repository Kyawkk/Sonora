package com.kyawzinlinn.sonora.feature.equalizer

import android.app.Activity
import android.content.Intent
import android.media.audiofx.AudioEffect
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.roundToInt

@HiltViewModel
class EqualizerViewModel @Inject constructor(
    private val equalizerManager: SonoraEqualizerManager,
) : ViewModel() {
    val uiState: StateFlow<EqualizerState> = equalizerManager.state

    fun setEnabled(enabled: Boolean) = equalizerManager.setEnabled(enabled)
    fun setBandLevel(index: Int, norm: Float) = equalizerManager.setBandLevel(index, norm)
    fun setBassBoost(strength: Float) = equalizerManager.setBassBoostStrength(strength)
    fun setVirtualizer(strength: Float) = equalizerManager.setVirtualizerStrength(strength)
    fun setLoudnessGainDb(gainDb: Float) = equalizerManager.setLoudnessGainDb(gainDb)
    fun setSpatialModeEnabled(enabled: Boolean) = equalizerManager.setSpatialModeEnabled(enabled)
    fun refreshSystemSpatializer() = equalizerManager.refreshSystemSpatializerState()
    fun applyPreset(preset: EqualizerPreset) = equalizerManager.applyPreset(preset)
    fun reset() = equalizerManager.reset()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EqualizerViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemSpatializer()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openSystemAudioEffects: () -> Unit = {
        val panelIntent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
            if (state.audioSessionId > 0) {
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, state.audioSessionId)
            }
            putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
            putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
        }
        val launched = runCatching {
            val activity = context as? Activity
            if (activity != null) {
                @Suppress("DEPRECATION")
                activity.startActivityForResult(panelIntent, 0)
            } else {
                panelIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(panelIntent)
            }
            true
        }.getOrDefault(false)
        if (!launched) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }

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
            actions = {
                if (state.isSupported) {
                    IconButton(onClick = viewModel::reset) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Reset equalizer",
                        )
                    }
                    Switch(
                        checked = state.isEnabled,
                        onCheckedChange = viewModel::setEnabled,
                        modifier = Modifier.padding(end = SonoraSpacing.sm),
                    )
                }
            },
        )
        EqualizerContent(
            state = state,
            onPresetClick = viewModel::applyPreset,
            onBandChange = viewModel::setBandLevel,
            onBassBoostChange = viewModel::setBassBoost,
            onVirtualizerChange = viewModel::setVirtualizer,
            onLoudnessChange = viewModel::setLoudnessGainDb,
            onSpatialModeChange = viewModel::setSpatialModeEnabled,
            onOpenSystemAudioEffects = openSystemAudioEffects,
        )
    }
}

@Composable
internal fun EqualizerContent(
    state: EqualizerState,
    onPresetClick: (EqualizerPreset) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onBassBoostChange: (Float) -> Unit,
    onVirtualizerChange: (Float) -> Unit,
    onLoudnessChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onSpatialModeChange: (Boolean) -> Unit = {},
    onOpenSystemAudioEffects: () -> Unit = {},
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
                .navigationBarsPadding()
                .padding(top = SonoraSpacing.xs, bottom = SonoraSpacing.lg + LocalMiniPlayerBottomPadding.current),
        ) {
            // Spatial Surround & System Dolby Atmos card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SonoraSpacing.md),
                shape = SonoraShapes.large,
                color = if (state.isSpatialModeEnabled) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    width = if (state.isSpatialModeEnabled) 1.dp else 0.5.dp,
                    color = if (state.isSpatialModeEnabled) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    },
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SonoraSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SurroundSound,
                            contentDescription = null,
                            tint = if (state.isSpatialModeEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Spatial Surround & Dolby Atmos",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            val subtitleText = when {
                                state.isSystemSpatializerEnabled ->
                                    "Device Spatializer / Dolby Atmos active • 3D Virtualizer ready"
                                state.isSystemSpatializerAvailable ->
                                    "Device Spatializer available • Enable in-app 3D Surround or system Dolby Atmos"
                                else ->
                                    "Widens soundstage with 3D Virtualizer, warm Bass & Spatial EQ"
                            }
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.isSpatialModeEnabled,
                            onCheckedChange = onSpatialModeChange,
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenSystemAudioEffects,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open System Dolby / Audio Effects")
                    }
                }
            }

            Spacer(modifier = Modifier.height(SonoraSpacing.md))

            // Presets row
            LazyRow(
                contentPadding = PaddingValues(horizontal = SonoraSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
            ) {
                items(EqualizerPreset.entries, key = { it.id }) { preset ->
                    SonoraPillTab(
                        selected = state.activePreset == preset,
                        onClick = { onPresetClick(preset) },
                        label = preset.labelRes()?.let { stringResource(it) } ?: preset.label,
                    )
                }
            }

            Spacer(modifier = Modifier.height(SonoraSpacing.md))

            // Studio card: Frequency response curve + vertical graphic EQ faders
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SonoraSpacing.md),
                shape = SonoraShapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SonoraSpacing.md)
                        .alpha(if (state.isEnabled) 1f else 0.45f),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = state.activePreset?.let { it.labelRes()?.let { res -> stringResource(res) } ?: it.label }
                                ?: "Custom Curve",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${formatDb(state.minLevelDb)} .. ${formatDb(state.maxLevelDb)}",
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(SonoraSpacing.sm))

                    EqualizerResponseCurve(
                        bands = state.bands,
                        enabled = state.isEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp),
                    )

                    Spacer(modifier = Modifier.height(SonoraSpacing.md))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        state.bands.forEach { band ->
                            val dbValue = normalizedToDb(band.levelNormalized, state.minLevelDb, state.maxLevelDb)
                            VerticalBandFader(
                                band = band,
                                dbLabel = formatDb(dbValue),
                                enabled = state.isEnabled,
                                onLevelChange = { onBandChange(band.index, it) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(SonoraSpacing.md))

            // Effects & Spatial card: Loudness/Preamp + Bass Boost + Virtualizer
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SonoraSpacing.md),
                shape = SonoraShapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SonoraSpacing.md)
                        .alpha(if (state.isEnabled) 1f else 0.45f),
                    verticalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
                ) {
                    Text(
                        text = "Audio Effects & Spatial",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    EffectSliderRow(
                        icon = Icons.Rounded.VolumeUp,
                        title = "Preamp / Loudness Boost",
                        valueLabel = "+${((state.loudnessGainDb * 10f).roundToInt() / 10f)} dB",
                        value = (state.loudnessGainDb / 10f).coerceIn(0f, 1f),
                        enabled = state.isEnabled,
                        onValueChange = { onLoudnessChange(it * 10f) },
                    )

                    if (state.isBassBoostSupported) {
                        EffectSliderRow(
                            icon = Icons.Rounded.GraphicEq,
                            title = "Bass Boost",
                            valueLabel = "${(state.bassBoostStrength * 100f).roundToInt()}%",
                            value = state.bassBoostStrength,
                            enabled = state.isEnabled,
                            onValueChange = onBassBoostChange,
                        )
                    }

                    if (state.isVirtualizerSupported) {
                        EffectSliderRow(
                            icon = Icons.Rounded.SurroundSound,
                            title = "Surround Virtualizer",
                            valueLabel = "${(state.virtualizerStrength * 100f).roundToInt()}%",
                            value = state.virtualizerStrength,
                            enabled = state.isEnabled,
                            onValueChange = onVirtualizerChange,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EqualizerResponseCurve(
    bands: List<EqualizerBandUi>,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val accent = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val animatedLevels = bands.map { band ->
        animateFloatAsState(
            targetValue = band.levelNormalized,
            animationSpec = tween(140),
            label = "eqCurve_${band.index}",
        ).value
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padY = 12.dp.toPx()
        val usableH = (h - padY * 2f).coerceAtLeast(1f)
        val midY = h / 2f

        // Center 0 dB reference line + top/bottom guides
        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
        drawLine(gridColor, Offset(0f, padY), Offset(w, padY), strokeWidth = 1.dp.toPx(), pathEffect = dash)
        drawLine(gridColor.copy(alpha = 0.7f), Offset(0f, midY), Offset(w, midY), strokeWidth = 1.dp.toPx())
        drawLine(gridColor, Offset(0f, h - padY), Offset(w, h - padY), strokeWidth = 1.dp.toPx(), pathEffect = dash)

        if (animatedLevels.isEmpty()) return@Canvas

        val points = animatedLevels.mapIndexed { idx, norm ->
            val x = if (animatedLevels.size == 1) w / 2f else (idx.toFloat() / animatedLevels.lastIndex) * w
            val y = midY - (norm.coerceIn(-1f, 1f) * (usableH / 2f))
            Offset(x, y)
        }

        val strokePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(strokePath)
            lineTo(points.last().x, h)
            lineTo(points.first().x, h)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(accent.copy(alpha = 0.30f), Color.Transparent),
                startY = 0f,
                endY = h,
            ),
        )
        drawPath(
            path = strokePath,
            color = accent,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
        )
        points.forEach { pt ->
            drawCircle(color = accent, radius = 4.dp.toPx(), center = pt)
        }
    }
}

@Composable
private fun VerticalBandFader(
    band: EqualizerBandUi,
    dbLabel: String,
    enabled: Boolean,
    onLevelChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val accent = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val trackBg = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val norm = band.levelNormalized.coerceIn(-1f, 1f)

    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = dbLabel,
            style = MaterialTheme.typography.labelSmall.tabularNums(),
            color = if (abs(norm) > 0.05f && enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(156.dp)
                .pointerInput(enabled, band.index) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val next = (1f - 2f * (offset.y / h)).coerceIn(-1f, 1f)
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onLevelChange(next)
                    }
                }
                .pointerInput(enabled, band.index) {
                    if (!enabled) return@pointerInput
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val next = (1f - 2f * (change.position.y / h)).coerceIn(-1f, 1f)
                        onLevelChange(next)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val trackW = 6.dp.toPx()
                val pad = 10.dp.toPx()
                val top = pad
                val bottom = size.height - pad
                val midY = (top + bottom) / 2f
                val halfSpan = (bottom - top) / 2f

                // Track background
                drawLine(
                    color = trackBg,
                    start = Offset(cx, top),
                    end = Offset(cx, bottom),
                    strokeWidth = trackW,
                    cap = StrokeCap.Round,
                )

                // Center-zero active fill
                val thumbY = midY - norm * halfSpan
                drawLine(
                    color = accent,
                    start = Offset(cx, midY),
                    end = Offset(cx, thumbY),
                    strokeWidth = trackW,
                    cap = StrokeCap.Round,
                )

                // Thumb
                drawCircle(
                    color = accent,
                    radius = 8.dp.toPx(),
                    center = Offset(cx, thumbY),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = formatFreq(band.centerFreqHz),
            style = MaterialTheme.typography.labelMedium.tabularNums(),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun EffectSliderRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    valueLabel: String,
    value: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(SonoraSpacing.xs))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium.tabularNums(),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        SonoraSeekBar(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            onValueChangeFinished = {},
            enabled = enabled,
        )
    }
}

private fun normalizedToDb(norm: Float, minDb: Float, maxDb: Float): Float {
    val mid = (maxDb + minDb) / 2f
    val halfSpan = (maxDb - minDb) / 2f
    return mid + norm.coerceIn(-1f, 1f) * halfSpan
}

private fun formatDb(db: Float): String {
    val rounded = (db * 10f).roundToInt() / 10f
    return if (rounded > 0f) "+$rounded dB" else "$rounded dB"
}

private fun formatFreq(hz: Int): String = if (hz >= 1_000) {
    val k = (hz / 100f).roundToInt() / 10f
    if (k % 1f == 0f) "${k.toInt()}k" else "${k}k"
} else {
    "${hz}Hz"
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
                    isBassBoostSupported = true,
                    bassBoostStrength = 0.45f,
                    isVirtualizerSupported = true,
                    virtualizerStrength = 0.3f,
                    loudnessGainDb = 2.5f,
                    bands = listOf(
                        EqualizerBandUi(0, 60, 0.7f),
                        EqualizerBandUi(1, 230, 0.4f),
                        EqualizerBandUi(2, 910, 0.0f),
                        EqualizerBandUi(3, 3600, -0.1f),
                        EqualizerBandUi(4, 14000, 0.2f),
                    ),
                ),
                onPresetClick = {},
                onBandChange = { _, _ -> },
                onBassBoostChange = {},
                onVirtualizerChange = {},
                onLoudnessChange = {},
            )
        }
    }
}

/** Preset names in the app language when localized strings exist; falls back to [EqualizerPreset.label]. */
@androidx.annotation.StringRes
private fun EqualizerPreset.labelRes(): Int? = when (this) {
    EqualizerPreset.BALANCED -> R.string.eq_balanced
    EqualizerPreset.BASS_BOOST -> R.string.eq_bass_boost
    EqualizerPreset.TREBLE_BOOST -> R.string.eq_treble_boost
    EqualizerPreset.VOCAL -> R.string.eq_vocal
    EqualizerPreset.ROCK -> R.string.eq_rock
    EqualizerPreset.POP -> R.string.eq_pop
    EqualizerPreset.ELECTRONIC -> R.string.eq_electronic
    else -> null
}
