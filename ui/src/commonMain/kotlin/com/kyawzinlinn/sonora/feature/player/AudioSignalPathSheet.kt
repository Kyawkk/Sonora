package com.kyawzinlinn.sonora.feature.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import com.kyawzinlinn.sonora.playback.model.AudioOutputHolder
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraSegment
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraSegmentedControl
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import com.kyawzinlinn.sonora.playback.model.AudioDspSettings
import com.kyawzinlinn.sonora.playback.model.AudioSignalHolder
import com.kyawzinlinn.sonora.ui.components.SonoraGlassSheet
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class SignalStage { SOURCE, DSP, OUTPUT }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AudioSignalPathSheet(
    audioQuality: AudioQualityConfig,
    liveBitrateKbps: Int?,
    isLocalTrack: Boolean,
    onOpenPlaybackOptions: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onSwitchOutputDevice: () -> Unit = {},
    onDismiss: () -> Unit,
) {
    val signal by AudioSignalHolder.signalInfo.collectAsState()
    val karaoke by AudioDspSettings.karaokeState.collectAsState()
    val outputDevices by AudioOutputHolder.devices.collectAsState()
    val selectedOutputId by AudioOutputHolder.selectedDeviceId.collectAsState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val platform = LocalPlayerPlatformActions.current

    LaunchedEffect(Unit) {
        AudioOutputHolder.refresh()
    }

    val activeDevice = outputDevices.firstOrNull { it.id == selectedOutputId }
        ?: outputDevices.firstOrNull()
    val activeOutputName = activeDevice?.name
        ?: if (selectedOutputId == null) "System Default (Auto)" else "System Default"
    val supportedRatesText = activeDevice?.sampleRatesHz
        ?.filter { it > 0 }
        ?.distinct()
        ?.sorted()
        ?.takeIf { it.isNotEmpty() }
        ?.joinToString(" / ") { hz ->
            val khz = (hz / 100f).roundToInt() / 10f
            if (khz % 1f == 0f) "${khz.toInt()} kHz" else "$khz kHz"
        }
    val maxRateBadge = activeDevice?.sampleRatesHz
        ?.maxOrNull()
        ?.takeIf { it > 0 }
        ?.let { hz ->
            val khz = (hz / 100f).roundToInt() / 10f
            if (khz % 1f == 0f) "${khz.toInt()} kHz" else "$khz kHz"
        }

    val prefsRepo = remember {
        runCatching {
            org.koin.mp.KoinPlatform.getKoin().getOrNull<com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository>()
        }.getOrNull()
    }
    var expandedStage by remember { mutableStateOf<SignalStage?>(SignalStage.DSP) }
    var channelBalance by remember { mutableFloatStateOf(AudioDspSettings.channelBalance) }
    var monoAudio by remember { mutableStateOf(AudioDspSettings.monoAudio) }
    var crossfeedAmount by remember { mutableFloatStateOf(AudioDspSettings.crossfeedAmount) }
    var peakLimiter by remember { mutableStateOf(AudioDspSettings.peakLimiterEnabled) }

    fun closeThen(action: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onDismiss()
            action()
        }
    }

    val codec = signal?.codec ?: if (isLocalTrack) "Local Audio" else "Stream"
    val bitrate = (signal?.bitrateKbps ?: liveBitrateKbps)?.let { "$it kbps" }
    val sampleRate = signal?.sampleRateHz?.let { hz ->
        val khz = (hz / 100f).roundToInt() / 10f
        if (khz % 1f == 0f) "${khz.toInt()} kHz" else "$khz kHz"
    }
    val channels = when (signal?.channelCount) {
        1 -> "Mono"
        2 -> "Stereo"
        null -> null
        else -> "${signal?.channelCount} ch"
    }
    val sourceSummary = listOfNotNull(codec, bitrate, sampleRate, channels).joinToString(" · ")

    val balPct = (channelBalance * 100f).roundToInt()
    val balanceText = when {
        balPct == 0 -> "Center"
        balPct < 0 -> "L ${-balPct}%"
        else -> "R $balPct%"
    }
    val dspParts = buildList {
        add(if (AudioDspSettings.equalizerEnabled) "EQ On" else "EQ Bypassed")
        if (AudioDspSettings.preampDb > 0.05f) {
            add("Preamp +${((AudioDspSettings.preampDb * 10f).roundToInt() / 10f)} dB")
        }
        if (balPct != 0) add("Balance $balanceText")
        val crossfeedLabel = when {
            crossfeedAmount >= 0.35f -> "Wide"
            crossfeedAmount >= 0.23f -> "Natural"
            crossfeedAmount > 0.05f -> "Subtle"
            else -> null
        }
        if (crossfeedLabel != null && !monoAudio) add("Crossfeed $crossfeedLabel")
        if (peakLimiter) add("Peak Limiter")
        if (karaoke.enabled) {
            add("Karaoke ${(karaoke.vocalCut * 100f).roundToInt()}%")
        }
        if (monoAudio) add("Mono")
        if (AudioDspSettings.normalizeVolume) add("Normalize")
    }.joinToString(" · ")

    val outputFormat = signal?.outputFormat ?: "32-bit Float PCM"
    val qualityTier = when (audioQuality) {
        AudioQualityConfig.LOW -> "Low"
        AudioQualityConfig.MEDIUM -> "Medium"
        AudioQualityConfig.HIGH -> "High"
    }

    SonoraGlassSheet(
        onDismiss = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SonoraSpacing.lg)
                .padding(bottom = SonoraSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
        ) {
            Text(
                text = "Audio Signal Path",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Tap any stage to inspect or tune live ($qualityTier tier)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(SonoraSpacing.xxs))

            SignalStageCard(
                icon = Icons.Rounded.HighQuality,
                stage = "1. Source Stream",
                detail = sourceSummary.ifBlank { "Detecting stream format…" },
                expanded = expandedStage == SignalStage.SOURCE,
                onClick = {
                    expandedStage = if (expandedStage == SignalStage.SOURCE) null else SignalStage.SOURCE
                },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SignalSpecRow("Codec", codec)
                    SignalSpecRow("Bitrate", bitrate ?: "Adaptive")
                    SignalSpecRow("Sample rate", sampleRate ?: "Pending")
                    SignalSpecRow("Channels", channels ?: "Stereo")
                    SignalSpecRow("Quality tier", qualityTier)
                }
            }

            SignalStageCard(
                icon = Icons.Rounded.Tune,
                stage = "2. DSP Engine",
                detail = dspParts,
                expanded = expandedStage == SignalStage.DSP,
                onClick = {
                    expandedStage = if (expandedStage == SignalStage.DSP) null else SignalStage.DSP
                },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Channel balance", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = balanceText,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (balPct == 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(enabled = balPct != 0) {
                                    channelBalance = 0f
                                    AudioDspSettings.channelBalance = 0f
                                    scope.launch { prefsRepo?.setChannelBalance(0f) }
                                }
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    Slider(
                        value = channelBalance,
                        onValueChange = { raw ->
                            val snapped = if (abs(raw) < 0.04f) 0f else raw
                            channelBalance = snapped
                            AudioDspSettings.channelBalance = snapped
                        },
                        onValueChangeFinished = {
                            scope.launch { prefsRepo?.setChannelBalance(channelBalance) }
                        },
                        valueRange = -1f..1f,
                    )
                    Text("Headphone crossfeed", style = MaterialTheme.typography.labelLarge)
                    val crossfeedSegments = remember {
                        listOf(
                            SonoraSegment(0f, "Off"),
                            SonoraSegment(0.18f, "Subtle"),
                            SonoraSegment(0.28f, "Natural"),
                            SonoraSegment(0.40f, "Wide"),
                        )
                    }
                    val selectedCrossfeed = crossfeedSegments.minByOrNull { abs(it.value - crossfeedAmount) }?.value ?: 0f
                    SonoraSegmentedControl(
                        segments = crossfeedSegments,
                        selectedValue = selectedCrossfeed,
                        onSelect = { amount ->
                            crossfeedAmount = amount
                            AudioDspSettings.crossfeedAmount = amount
                            scope.launch { prefsRepo?.setCrossfeedAmount(amount) }
                        },
                        equalWidth = true,
                        segmentHeight = 34.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SonoraShapes.small)
                            .clickable {
                                val next = !peakLimiter
                                peakLimiter = next
                                AudioDspSettings.peakLimiterEnabled = next
                                scope.launch { prefsRepo?.setPeakLimiterEnabled(next) }
                            }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("True-peak limiter", style = MaterialTheme.typography.labelLarge)
                            Text(
                                text = "Transparent below -0.7 dBFS; prevents clipping",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = peakLimiter,
                            onCheckedChange = { next ->
                                peakLimiter = next
                                AudioDspSettings.peakLimiterEnabled = next
                                scope.launch { prefsRepo?.setPeakLimiterEnabled(next) }
                            },
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SonoraShapes.small)
                            .clickable {
                                val next = !monoAudio
                                monoAudio = next
                                AudioDspSettings.monoAudio = next
                                scope.launch { prefsRepo?.setMonoAudio(next) }
                            }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Mono downmix", style = MaterialTheme.typography.labelLarge)
                        Switch(
                            checked = monoAudio,
                            onCheckedChange = { next ->
                                monoAudio = next
                                AudioDspSettings.monoAudio = next
                                scope.launch { prefsRepo?.setMonoAudio(next) }
                            },
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SonoraShapes.small)
                            .clickable { AudioDspSettings.setKaraokeEnabled(!karaoke.enabled) }
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Karaoke vocal cut", style = MaterialTheme.typography.labelLarge)
                        Switch(
                            checked = karaoke.enabled,
                            onCheckedChange = AudioDspSettings::setKaraokeEnabled,
                        )
                    }
                }
            }

            SignalStageCard(
                icon = Icons.Rounded.Speaker,
                stage = "3. Audio Output",
                detail = listOfNotNull(outputFormat, maxRateBadge, activeOutputName).joinToString(" · "),
                expanded = expandedStage == SignalStage.OUTPUT,
                onClick = {
                    expandedStage = if (expandedStage == SignalStage.OUTPUT) null else SignalStage.OUTPUT
                },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SignalSpecRow("Output device", activeOutputName)
                    if (activeDevice != null) {
                        SignalSpecRow("Device type", activeDevice.typeLabel)
                    }
                    if (supportedRatesText != null) {
                        SignalSpecRow("Supported rates", supportedRatesText)
                    }
                    SignalSpecRow("Precision", outputFormat)
                    SignalSpecRow("DSP pipeline", "Zero-copy PCM float sink")
                    SignalSpecRow("Routing", if (monoAudio) "Mono sum" else "Stereo ($balanceText)")
                    if (outputDevices.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            FilterChip(
                                selected = selectedOutputId == null,
                                onClick = { AudioOutputHolder.selectDevice(null) },
                                label = { Text("Auto") },
                            )
                            outputDevices.forEach { device ->
                                FilterChip(
                                    selected = selectedOutputId == device.id,
                                    onClick = { AudioOutputHolder.selectDevice(device.id) },
                                    label = { Text(device.name) },
                                )
                            }
                        }
                    } else if (platform.castSupported) {
                        TextButton(
                            onClick = { closeThen(onSwitchOutputDevice) },
                        ) {
                            Text("System audio output")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(SonoraSpacing.xs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
            ) {
                OutlinedButton(
                    onClick = { closeThen(onOpenPlaybackOptions) },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Quality")
                }
                FilledTonalButton(
                    onClick = { closeThen(onOpenEqualizer) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Equalizer")
                }
            }
        }
    }
}

@Composable
private fun SignalSpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun SignalStageCard(
    icon: ImageVector,
    stage: String,
    detail: String,
    expanded: Boolean,
    onClick: () -> Unit,
    expandedContent: @Composable () -> Unit,
) {
    val borderWidth by animateDpAsState(
        targetValue = if (expanded) 1.dp else 0.5.dp,
        animationSpec = tween(durationMillis = 220),
        label = "signalCardBorderWidth",
    )
    val borderColor by animateColorAsState(
        targetValue = if (expanded) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        },
        animationSpec = tween(durationMillis = 220),
        label = "signalCardBorderColor",
    )
    val containerColor by animateColorAsState(
        targetValue = if (expanded) {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.82f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.62f)
        },
        animationSpec = tween(durationMillis = 220),
        label = "signalCardContainerColor",
    )
    val chevronRotationState = animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "signalCardChevron",
    )
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = SonoraShapes.medium,
        color = containerColor,
        border = BorderStroke(
            width = borderWidth,
            color = borderColor,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stage,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer { rotationZ = chevronRotationState.value },
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    expandFrom = Alignment.Top,
                ) + fadeIn(
                    animationSpec = tween(durationMillis = 200, delayMillis = 30),
                ),
                exit = shrinkVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    shrinkTowards = Alignment.Top,
                ) + fadeOut(
                    animationSpec = tween(durationMillis = 120),
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = SonoraSpacing.sm),
                ) {
                    expandedContent()
                }
            }
        }
    }
}
