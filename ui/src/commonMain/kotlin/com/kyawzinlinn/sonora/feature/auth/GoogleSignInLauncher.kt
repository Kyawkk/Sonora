package com.kyawzinlinn.sonora.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.data.auth.YouTubeAuthManager
import com.kyawzinlinn.sonora.data.auth.YouTubeAuthSession
import com.kyawzinlinn.sonora.data.importexport.NearbyAuthOffer
import com.kyawzinlinn.sonora.data.importexport.PushOfferStatus
import com.kyawzinlinn.sonora.data.importexport.WifiDeviceScanner
import com.kyawzinlinn.sonora.data.importexport.WifiNearbyHub
import com.kyawzinlinn.sonora.ui.components.InteractiveNearbyRadar
import com.kyawzinlinn.sonora.ui.components.SonoraGlassSheet
import com.kyawzinlinn.sonora.ui.components.SonoraSheetActionRow
import com.kyawzinlinn.sonora.ui.components.SonoraSheetHeader
import kotlinx.coroutines.launch

internal const val YOUTUBE_MUSIC_LOGIN_URL =
    "https://accounts.google.com/ServiceLogin?service=youtube&uilel=3&passive=true&continue=https%3A%2F%2Fmusic.youtube.com%2F"

@Composable
expect fun rememberGoogleSignInLauncher(
    onCookieCaptured: (String) -> Unit,
    onError: (String) -> Unit = {},
): () -> Unit

/**
 * Unified Wi-Fi radar sheet to push the signed-in Google / YouTube Music session
 * from mobile (Android/iOS) to Desktop or another Sonora device.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoogleAuthSyncSheet(
    session: YouTubeAuthSession,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val deviceScanner = remember { WifiDeviceScanner() }
    val nearbyDevices by deviceScanner.devices.collectAsState()
    var deviceStatuses by remember { mutableStateOf<Map<String, PushOfferStatus>>(emptyMap()) }
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        deviceScanner.startScanning()
        onDispose { deviceScanner.stopScanning() }
    }

    SonoraGlassSheet(onDismiss = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.lg)
                .padding(top = SonoraSpacing.xs, bottom = SonoraSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
        ) {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Sync Google Account",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Tap a nearby Sonora device to sign it in as ${session.accountName.ifBlank { "your Google account" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            InteractiveNearbyRadar(
                devices = nearbyDevices,
                deviceStatuses = deviceStatuses,
                onDeviceClick = { device ->
                    deviceStatuses = deviceStatuses + (device.ip to PushOfferStatus.SENDING)
                    scope.launch {
                        val result = WifiNearbyHub.sendAuthOfferToDevice(
                            ip = device.ip,
                            offer = NearbyAuthOffer(
                                cookie = session.cookie,
                                accountName = session.accountName,
                                accountHandle = session.accountHandle,
                                avatarUrl = session.avatarUrl,
                                deviceName = "Sonora",
                                senderId = WifiNearbyHub.instanceId,
                            ),
                        )
                        deviceStatuses = deviceStatuses + (device.ip to result)
                        when (result) {
                            PushOfferStatus.ACCEPTED -> {
                                onShowMessage("Synced account to ${device.deviceName}")
                                onDismiss()
                            }
                            PushOfferStatus.DECLINED -> onShowMessage("${device.deviceName} declined")
                            PushOfferStatus.FAILED -> onShowMessage("Could not reach ${device.deviceName}")
                            PushOfferStatus.SENDING -> Unit
                        }
                    }
                },
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

/** Unified bottom-sheet prompt shown on the receiving device (e.g. Desktop) for Google account sync. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun IncomingAuthSyncHandler(
    authManager: YouTubeAuthManager,
    onSignedIn: () -> Unit = {},
) {
    LaunchedEffect(Unit) {
        WifiNearbyHub.ensureStarted()
    }
    val incoming by WifiNearbyHub.incomingAuthOffer.collectAsState()
    val offer = incoming ?: return
    val sender = offer.deviceName.ifBlank { "A nearby device" }
    val accountLabel = offer.accountName.ifBlank { "Google Account" }

    SonoraGlassSheet(onDismiss = { WifiNearbyHub.declineIncomingAuthOffer() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.lg, vertical = SonoraSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
        ) {
            SonoraSheetHeader(
                icon = Icons.Rounded.AccountCircle,
                title = "Sync Google Account",
                subtitle = "$sender wants to sign you in as $accountLabel",
            )
            SonoraSheetActionRow(
                confirmLabel = "Sign In",
                cancelLabel = "Decline",
                onCancel = { WifiNearbyHub.declineIncomingAuthOffer() },
                onConfirm = {
                    val saved = authManager.saveSession(
                        YouTubeAuthSession(
                            cookie = offer.cookie,
                            accountName = offer.accountName,
                            accountHandle = offer.accountHandle,
                            avatarUrl = offer.avatarUrl,
                        ),
                    )
                    WifiNearbyHub.acceptIncomingAuthOffer()
                    if (saved) onSignedIn()
                },
            )
            Spacer(modifier = Modifier.height(SonoraSpacing.xs))
        }
    }
}
