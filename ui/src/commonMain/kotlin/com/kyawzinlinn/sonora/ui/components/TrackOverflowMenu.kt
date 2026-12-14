package com.kyawzinlinn.sonora.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.kyawzinlinn.sonora.domain.model.SongItem

/** Everything a platform's "more actions" menu needs for one song. */
class TrackMenuParams(
    val song: SongItem,
    val isLiked: Boolean,
    val isDownloaded: Boolean,
    val onToggleLike: () -> Unit,
    val onDownloadClick: () -> Unit,
    val onAddToQueueClick: () -> Unit,
    val onGoToArtist: ((String) -> Unit)?,
    val onGoToAlbum: ((String) -> Unit)?,
)

/** Each app can provide its own menu (Android: bottom sheet with share, playlists, details). The default is a simple dropdown. */
val LocalTrackOverflowMenu = compositionLocalOf<@Composable (TrackMenuParams) -> Unit> {
    { p ->
        PlatformTrackOverflowMenuButton(
            song = p.song, isLiked = p.isLiked, isDownloaded = p.isDownloaded,
            onToggleLike = p.onToggleLike, onDownloadClick = p.onDownloadClick,
            onAddToQueueClick = p.onAddToQueueClick, onGoToArtist = p.onGoToArtist, onGoToAlbum = p.onGoToAlbum,
        )
    }
}

@Composable
fun TrackOverflowMenuButton(
    song: SongItem,
    isLiked: Boolean,
    isDownloaded: Boolean,
    onToggleLike: () -> Unit,
    onDownloadClick: () -> Unit,
    onAddToQueueClick: () -> Unit,
    onGoToArtist: ((String) -> Unit)? = null,
    onGoToAlbum: ((String) -> Unit)? = null,
) {
    LocalTrackOverflowMenu.current(
        TrackMenuParams(
            song, isLiked, isDownloaded, onToggleLike, onDownloadClick, onAddToQueueClick,
            onGoToArtist, onGoToAlbum,
        ),
    )
}
