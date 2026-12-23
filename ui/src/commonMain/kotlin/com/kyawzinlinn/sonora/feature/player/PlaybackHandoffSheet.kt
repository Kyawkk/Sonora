package com.kyawzinlinn.sonora.feature.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraPillTab
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.data.importexport.NearbyDevice
import com.kyawzinlinn.sonora.data.importexport.NearbyPlaybackOffer
import com.kyawzinlinn.sonora.data.importexport.PushOfferStatus
import com.kyawzinlinn.sonora.data.importexport.RemotePlaybackCommand
import com.kyawzinlinn.sonora.data.importexport.RemotePlaybackState
import com.kyawzinlinn.sonora.data.importexport.WifiDeviceScanner
import com.kyawzinlinn.sonora.data.importexport.WifiNearbyHub
import com.kyawzinlinn.sonora.ui.components.InteractiveNearbyRadar
import com.kyawzinlinn.sonora.ui.components.SonoraGlassSheet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaybackHandoffSheet(
    offerProvider: () -> NearbyPlaybackOffer?,
    onHandoffAccepted: () -> Unit,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val deviceScanner = remember { WifiDeviceScanner() }
    val nearbyDevices by deviceScanner.devices.collectAsState()
    var deviceStatuses by remember { mutableStateOf<Map<String, PushOfferStatus>>(emptyMap()) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isErrorStatus by remember { mutableStateOf(false) }
    var isRemoteMode by remember { mutableStateOf(false) }
    var selectedRemoteDevice by remember { mutableStateOf<NearbyDevice?>(null) }
    var remoteState by remember { mutableStateOf<RemotePlaybackState?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(isRemoteMode, selectedRemoteDevice?.ip) {
        val target = selectedRemoteDevice
        if (!isRemoteMode || target == null) {
            remoteState = null
            return@LaunchedEffect
        }
        while (true) {
            WifiNearbyHub.fetchRemotePlaybackState(target.ip)?.let { remoteState = it }
            delay(900L)
        }
    }

    val previewOffer = remember { offerProvider() }
    val currentTrack = previewOffer?.tracks?.getOrNull(
        previewOffer.currentIndex.coerceIn(0, (previewOffer.tracks.lastIndex).coerceAtLeast(0)),
    )

    DisposableEffect(Unit) {
        deviceScanner.startScanning()
        onDispose {
            deviceScanner.stopScanning()
        }
    }

    SonoraGlassSheet(
        onDismiss = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.lg)
                .padding(top = SonoraSpacing.xs, bottom = SonoraSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = if (isRemoteMode) "Remote Control" else "Continue on Another Device",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.padding(top = SonoraSpacing.xs),
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                ) {
                    SonoraPillTab(
                        label = "Send Playback",
                        selected = !isRemoteMode,
                        onClick = {
                            isRemoteMode = false
                            statusMessage = null
                        },
                    )
                    SonoraPillTab(
                        label = "Remote Control",
                        selected = isRemoteMode,
                        onClick = {
                            isRemoteMode = true
                            statusMessage = selectedRemoteDevice?.let { "Controlling ${it.deviceName}" }
                                ?: "Tap a nearby device on the radar to control it"
                            isErrorStatus = false
                        },
                    )
                }
                if (!isRemoteMode && currentTrack != null && previewOffer != null) {
                    val queueCount = previewOffer.tracks.size
                    val queueText = if (queueCount > 1) "$queueCount tracks in queue" else "1 track"
                    Text(
                        text = "${currentTrack.title} • $queueText • ${formatHandoffTimestamp(previewOffer.positionMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (!isRemoteMode || selectedRemoteDevice == null) {
                InteractiveNearbyRadar(
                    devices = nearbyDevices,
                    deviceStatuses = deviceStatuses,
                    onDeviceClick = { device ->
                        if (isRemoteMode) {
                            selectedRemoteDevice = device
                            isErrorStatus = false
                            statusMessage = null
                            return@InteractiveNearbyRadar
                        }
                        val freshOffer = offerProvider()
                        if (freshOffer == null) {
                            isErrorStatus = true
                            statusMessage = "Nothing is currently playing"
                            return@InteractiveNearbyRadar
                        }
                        isErrorStatus = false
                        statusMessage = "Sending playback to ${device.deviceName}…"
                        deviceStatuses = deviceStatuses + (device.ip to PushOfferStatus.SENDING)
                        scope.launch {
                            val result = WifiNearbyHub.sendPlaybackOfferToDevice(
                                ip = device.ip,
                                offer = freshOffer,
                            )
                            deviceStatuses = deviceStatuses + (device.ip to result)
                            when (result) {
                                PushOfferStatus.ACCEPTED -> {
                                    isErrorStatus = false
                                    statusMessage = "Playing on ${device.deviceName}"
                                    onHandoffAccepted()
                                    onShowMessage("Playing on ${device.deviceName}")
                                    onDismiss()
                                }
                                PushOfferStatus.DECLINED -> {
                                    isErrorStatus = true
                                    statusMessage = "${device.deviceName} declined"
                                    onShowMessage("${device.deviceName} declined")
                                }
                                PushOfferStatus.FAILED -> {
                                    isErrorStatus = true
                                    statusMessage = "Could not reach ${device.deviceName}. Make sure Sonora is updated and open on both devices."
                                    onShowMessage("Could not reach ${device.deviceName}")
                                }
                                PushOfferStatus.SENDING -> Unit
                            }
                        }
                    },
                )
            }

            if (isRemoteMode && selectedRemoteDevice != null) {
                val target = selectedRemoteDevice!!
                fun sendCommand(action: String) {
                    scope.launch {
                        val res = WifiNearbyHub.sendRemoteCommandToDevice(
                            ip = target.ip,
                            command = RemotePlaybackCommand(
                                action = action,
                                senderId = WifiNearbyHub.instanceId,
                            ),
                        )
                        if (res == PushOfferStatus.FAILED) {
                            isErrorStatus = true
                            statusMessage = "Could not reach ${target.deviceName}"
                        } else {
                            isErrorStatus = false
                            statusMessage = null
                            delay(250L)
                            WifiNearbyHub.fetchRemotePlaybackState(target.ip)?.let { remoteState = it }
                        }
                    }
                }
                Surface(
                    shape = SonoraShapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.75f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(SonoraSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Controlling ${target.deviceName}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    selectedRemoteDevice = null
                                    remoteState = null
                                    statusMessage = "Tap a nearby device on the radar to control it"
                                },
                            ) {
                                Text("Change")
                            }
                        }

                        val live = remoteState
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                        ) {
                            ArtworkThumbnail(
                                imageUrl = live?.artworkUrl,
                                contentDescription = live?.trackTitle.orEmpty(),
                                size = 52.dp,
                                shape = SonoraShapes.small,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = live?.trackTitle?.takeIf { it.isNotBlank() } ?: "Nothing playing",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = live?.trackArtist?.takeIf { it.isNotBlank() } ?: target.platform,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (live != null && live.durationMs > 0L) {
                            val progress = (live.positionMs.toFloat() / live.durationMs.toFloat()).coerceIn(0f, 1f)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = formatHandoffTimestamp(live.positionMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = formatHandoffTimestamp(live.durationMs),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.85f),
                            tonalElevation = 2.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = SonoraSpacing.lg, vertical = SonoraSpacing.xs),
                                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(onClick = { sendCommand("PREVIOUS") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipPrevious,
                                        contentDescription = "Previous track",
                                    )
                                }
                                FilledIconButton(
                                    onClick = { sendCommand("PLAY_PAUSE") },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = if (live?.isPlaying == true) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (live?.isPlaying == true) "Pause" else "Play",
                                    )
                                }
                                IconButton(onClick = { sendCommand("NEXT") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.SkipNext,
                                        contentDescription = "Next track",
                                    )
                                }
                            }
                        }

                        val localVm = remember {
                            runCatching {
                                org.koin.mp.KoinPlatform.getKoin().getOrNull<PlaybackViewModel>()
                            }.getOrNull()
                        }
                        val localTrack = localVm?.snapshot?.collectAsState()?.value?.currentTrack
                        if (localVm != null && localTrack != null && !localTrack.isLocal) {
                            androidx.compose.material3.OutlinedButton(
                                onClick = {
                                    localVm.sendRemoteQueueTrack(target.ip, localTrack)
                                    statusMessage = "Added \"${localTrack.title}\" to ${target.deviceName}'s queue"
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Add \"${localTrack.title}\" to their queue", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            statusMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isErrorStatus) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isErrorStatus) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                        modifier = Modifier.padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

internal fun formatHandoffTimestamp(positionMs: Long): String {
    val totalSeconds = (positionMs / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val secPadded = if (seconds < 10L) "0$seconds" else "$seconds"
    return "$minutes:$secPadded"
}
