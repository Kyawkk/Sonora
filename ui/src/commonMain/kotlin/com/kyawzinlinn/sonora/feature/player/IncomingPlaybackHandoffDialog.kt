package com.kyawzinlinn.sonora.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.data.importexport.NearbyPlaybackOffer
import com.kyawzinlinn.sonora.data.importexport.WifiNearbyHub
import com.kyawzinlinn.sonora.ui.components.SonoraGlassSheet
import com.kyawzinlinn.sonora.ui.components.SonoraSheetActionRow
import com.kyawzinlinn.sonora.ui.components.SonoraSheetHeader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IncomingPlaybackHandoffHandler(
    onAcceptOffer: (NearbyPlaybackOffer) -> Unit,
) {
    LaunchedEffect(Unit) {
        WifiNearbyHub.ensureStarted()
    }

    val incoming by WifiNearbyHub.incomingPlaybackOffer.collectAsState()
    val offer = incoming ?: return
    val currentTrack = offer.tracks.getOrNull(offer.currentIndex.coerceIn(0, offer.tracks.lastIndex)) ?: return

    val sender = offer.deviceName.ifBlank { "A nearby device" }
    val queueLabel = if (offer.tracks.size > 1) "${offer.tracks.size} tracks in queue" else "Single track"
    val timeLabel = formatHandoffTimestamp(offer.positionMs)

    SonoraGlassSheet(
        onDismiss = { WifiNearbyHub.declineIncomingPlaybackOffer() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.lg, vertical = SonoraSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
        ) {
            SonoraSheetHeader(
                icon = Icons.Rounded.Devices,
                title = "Continue Playing",
                subtitle = "$sender wants to hand off playback",
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.55f))
                    .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm + 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
            ) {
                ArtworkThumbnail(
                    imageUrl = currentTrack.artworkUrl,
                    contentDescription = currentTrack.title,
                    size = 48.dp,
                    shape = SonoraShapes.medium,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = currentTrack.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${currentTrack.artist} • $queueLabel • $timeLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            SonoraSheetActionRow(
                confirmLabel = "Play Now",
                cancelLabel = "Decline",
                confirmIcon = Icons.Rounded.PlayArrow,
                onCancel = { WifiNearbyHub.declineIncomingPlaybackOffer() },
                onConfirm = {
                    WifiNearbyHub.acceptIncomingPlaybackOffer()
                    onAcceptOffer(offer)
                },
            )
            Spacer(modifier = Modifier.height(SonoraSpacing.xs))
        }
    }
}
