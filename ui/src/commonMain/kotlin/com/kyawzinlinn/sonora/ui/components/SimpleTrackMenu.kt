package com.kyawzinlinn.sonora.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_add_to_queue_short
import com.kyawzinlinn.sonora.core.designsystem.resources.action_download
import com.kyawzinlinn.sonora.core.designsystem.resources.action_go_to_album
import com.kyawzinlinn.sonora.core.designsystem.resources.action_go_to_artist
import com.kyawzinlinn.sonora.core.designsystem.resources.action_like
import com.kyawzinlinn.sonora.core.designsystem.resources.action_liked_short
import com.kyawzinlinn.sonora.core.designsystem.resources.action_more
import com.kyawzinlinn.sonora.core.designsystem.resources.download_status_completed
import org.jetbrains.compose.resources.stringResource

/** A plain dropdown "more actions" menu, used on Desktop and iOS until they get a full sheet. */
@Composable
fun SimpleTrackMenu(params: TrackMenuParams) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) {
        Icon(
            imageVector = Icons.Rounded.MoreVert,
            contentDescription = stringResource(Res.string.action_more),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        DropdownMenuItem(
            text = { Text(stringResource(if (params.isLiked) Res.string.action_liked_short else Res.string.action_like)) },
            onClick = { open = false; params.onToggleLike() },
        )
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.action_add_to_queue_short)) },
            onClick = { open = false; params.onAddToQueueClick() },
        )
        if (!params.isDownloaded) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.action_download)) },
                onClick = { open = false; params.onDownloadClick() },
            )
        } else {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.download_status_completed)) },
                onClick = { open = false },
                enabled = false,
            )
        }
        val artistId = params.song.artistId
        val onArtist = params.onGoToArtist
        if (onArtist != null && artistId != null) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.action_go_to_artist)) },
                onClick = { open = false; onArtist(artistId) },
            )
        }
        val albumId = params.song.albumId
        val onAlbum = params.onGoToAlbum
        if (onAlbum != null && albumId != null) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.action_go_to_album)) },
                onClick = { open = false; onAlbum(albumId) },
            )
        }
    }
}
