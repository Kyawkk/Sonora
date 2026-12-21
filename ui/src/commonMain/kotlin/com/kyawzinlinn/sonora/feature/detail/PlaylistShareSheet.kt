package com.kyawzinlinn.sonora.feature.detail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraPillTab
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.data.importexport.NearbyPlaylistOffer
import com.kyawzinlinn.sonora.data.importexport.PushOfferStatus
import com.kyawzinlinn.sonora.data.importexport.SonoraPlaylistCodec
import com.kyawzinlinn.sonora.data.importexport.WifiDeviceScanner
import com.kyawzinlinn.sonora.data.importexport.WifiNearbyHub
import com.kyawzinlinn.sonora.data.importexport.WifiPlaylistTransferServer
import kotlinx.coroutines.launch
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.PlaylistSource
import com.kyawzinlinn.sonora.ui.components.InteractiveNearbyRadar
import com.kyawzinlinn.sonora.ui.components.SonoraGlassSheet

private enum class PlaylistShareTab(val label: String) {
    WIFI_SHARE("Wi-Fi Share"),
    LINK("Share Link"),
    FILE(".sonora File"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistShareSheet(
    playlistTitle: String,
    source: PlaylistSource,
    songs: List<SongItem>,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val exportFile = rememberPlaylistExportAction(onResult = onShowMessage)

    val jsonPayload = remember(playlistTitle, source, songs) {
        SonoraPlaylistCodec.encode(playlistTitle, source, songs)
    }
    val shareLink = remember(playlistTitle, source, songs) {
        SonoraPlaylistCodec.encodeShareLink(playlistTitle, source, songs)
    }

    var wifiUrl by remember { mutableStateOf<String?>(null) }
    var serverRestartNonce by remember { mutableStateOf(0) }
    val transferServer = remember { WifiPlaylistTransferServer() }
    val deviceScanner = remember { WifiDeviceScanner() }
    val nearbyDevices by deviceScanner.devices.collectAsState()
    var deviceStatuses by remember { mutableStateOf<Map<String, PushOfferStatus>>(emptyMap()) }
    val scope = rememberCoroutineScope()
    DisposableEffect(jsonPayload, serverRestartNonce) {
        wifiUrl = transferServer.start(
            jsonContent = jsonPayload,
            title = playlistTitle,
            source = SonoraPlaylistCodec.sourceTag(source),
            trackCount = songs.size,
        )
        deviceScanner.startScanning()
        onDispose {
            deviceScanner.stopScanning()
            transferServer.stop()
        }
    }

    var selectedTab by remember { mutableStateOf(PlaylistShareTab.WIFI_SHARE) }

    SonoraGlassSheet(
        onDismiss = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.lg)
                .padding(top = SonoraSpacing.xs, bottom = SonoraSpacing.md),
            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Share \"$playlistTitle\"",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${songs.size} tracks • Instant transfer between Android, iOS & Desktop",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlaylistShareTab.entries.forEach { tab ->
                    SonoraPillTab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = tab.label,
                    )
                }
            }

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(tween(SonoraMotion.FAST_DURATION_MS)) togetherWith
                        fadeOut(tween(SonoraMotion.FAST_DURATION_MS))
                },
                label = "playlistShareTab",
            ) { tab ->
                when (tab) {
                    PlaylistShareTab.WIFI_SHARE -> {
                        val activeUrl = wifiUrl
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                        ) {
                            if (activeUrl != null) {
                                InteractiveNearbyRadar(
                                    devices = nearbyDevices,
                                    deviceStatuses = deviceStatuses,
                                    onDeviceClick = { device ->
                                        deviceStatuses = deviceStatuses + (device.ip to PushOfferStatus.SENDING)
                                        scope.launch {
                                            val result = WifiNearbyHub.sendOfferToDevice(
                                                ip = device.ip,
                                                offer = NearbyPlaylistOffer(
                                                    title = playlistTitle,
                                                    source = SonoraPlaylistCodec.sourceTag(source),
                                                    trackCount = songs.size,
                                                    deviceName = "Sonora",
                                                    url = activeUrl,
                                                    inlineJson = jsonPayload,
                                                    senderId = WifiNearbyHub.instanceId,
                                                    directPush = true,
                                                ),
                                            )
                                            deviceStatuses = deviceStatuses + (device.ip to result)
                                            when (result) {
                                                PushOfferStatus.ACCEPTED -> onShowMessage("${device.deviceName} accepted \"$playlistTitle\"")
                                                PushOfferStatus.DECLINED -> onShowMessage("${device.deviceName} declined")
                                                PushOfferStatus.FAILED -> onShowMessage("Could not reach ${device.deviceName}")
                                                PushOfferStatus.SENDING -> Unit
                                            }
                                        }
                                    },
                                )

                                Button(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(activeUrl))
                                        onShowMessage("Wi-Fi transfer link copied")
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(SonoraSpacing.xs))
                                    Text("Copy Wi-Fi Link")
                                }
                            } else {
                                Surface(
                                    shape = SonoraShapes.large,
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(SonoraSpacing.md),
                                        verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                                    ) {
                                        Text(
                                            text = "No Wi-Fi network detected",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = "Connect both devices to the same Wi-Fi, or use Share Link / .sonora File.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        FilledTonalButton(
                                            onClick = { serverRestartNonce++ },
                                            shape = CircleShape,
                                        ) {
                                            Icon(Icons.Rounded.Wifi, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(SonoraSpacing.xs))
                                            Text("Retry Wi-Fi")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    PlaylistShareTab.LINK -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                        ) {
                            if (shareLink != null) {
                                Text(
                                    text = if (songs.size > 50) {
                                        "Includes the first 50 tracks in a compact sonora:// link. Use Wi-Fi or .sonora File for full playlists."
                                    } else {
                                        "Anyone with Sonora on Android, iOS, or Desktop can open or paste this link to import instantly."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(shareLink))
                                        onShowMessage("Sonora playlist link copied")
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(SonoraSpacing.xs))
                                    Text("Copy Share Link")
                                }
                            }
                        }
                    }

                    PlaylistShareTab.FILE -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                        ) {
                            Surface(
                                shape = SonoraShapes.large,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(SonoraSpacing.md),
                                    verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FileDownload,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "Portable .sonora playlist file",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    Text(
                                        text = "Contains all ${songs.size} tracks with exact IDs. Send via AirDrop, Nearby Share, Telegram, or Files — imports in 0ms with no search needed.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Button(
                                onClick = { exportFile(playlistTitle, jsonPayload) },
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(SonoraSpacing.xs))
                                Text("Export .sonora File")
                            }
                            FilledTonalButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(jsonPayload))
                                    onShowMessage("Playlist JSON copied")
                                },
                                shape = CircleShape,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(SonoraSpacing.xs))
                                Text("Copy Playlist JSON")
                            }
                        }
                    }
                }
            }
        }
    }
}
