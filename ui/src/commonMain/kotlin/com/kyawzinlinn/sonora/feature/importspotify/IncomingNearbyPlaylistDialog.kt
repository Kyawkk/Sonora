package com.kyawzinlinn.sonora.feature.importspotify

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.data.importexport.PlaylistImportManager
import com.kyawzinlinn.sonora.data.importexport.WifiNearbyHub
import com.kyawzinlinn.sonora.ui.components.SonoraGlassSheet
import com.kyawzinlinn.sonora.ui.components.SonoraSheetActionRow
import com.kyawzinlinn.sonora.ui.components.SonoraSheetHeader
import org.koin.mp.KoinPlatform

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncomingNearbyPlaylistHandler(
    onShowMessage: (String) -> Unit,
    onImported: (playlistId: String) -> Unit = {},
) {
    LaunchedEffect(Unit) {
        WifiNearbyHub.ensureStarted()
    }

    val incoming by WifiNearbyHub.incomingOffer.collectAsState()
    val offer = incoming ?: return

    val sender = offer.deviceName.ifBlank { "A nearby device" }
    val countText = if (offer.trackCount > 0) "${offer.trackCount} tracks" else "Playlist"

    SonoraGlassSheet(
        onDismiss = { WifiNearbyHub.declineIncomingOffer() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.lg, vertical = SonoraSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
        ) {
            SonoraSheetHeader(
                icon = Icons.Rounded.Wifi,
                title = "Receive Playlist",
                subtitle = "$sender wants to share over Wi-Fi",
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f))
                    .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm + 2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = offer.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = countText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SonoraSheetActionRow(
                confirmLabel = "Import",
                cancelLabel = "Decline",
                onCancel = { WifiNearbyHub.declineIncomingOffer() },
                onConfirm = {
                    val manager = KoinPlatform.getKoin().getOrNull<PlaylistImportManager>()
                    val inline = offer.inlineJson
                    if (!inline.isNullOrBlank()) {
                        manager?.importInlineJson(inline) { id, msg ->
                            onShowMessage(msg)
                            if (id != null) onImported(id)
                        }
                    } else {
                        manager?.importExternalWifiUrl(offer.url) { id, msg ->
                            onShowMessage(msg)
                            if (id != null) onImported(id)
                        }
                    }
                    WifiNearbyHub.acceptIncomingOffer()
                },
            )
            Spacer(modifier = Modifier.height(SonoraSpacing.xs))
        }
    }
}
