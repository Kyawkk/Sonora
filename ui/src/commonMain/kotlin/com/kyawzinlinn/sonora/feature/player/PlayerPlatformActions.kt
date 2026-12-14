package com.kyawzinlinn.sonora.feature.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.DownloadItem

/** Things the player does through the operating system. Each app provides its own. */
class PlayerPlatformActions(
    val openCastSettings: () -> Unit = {},
    val castSupported: Boolean = false,
    val equalizerSupported: Boolean = false,
    val shareTrack: (id: String, title: String, artist: String) -> Unit = { _, _, _ -> },
    /** The link shown/copied for a song. */
    val trackLink: (id: String) -> String = { "https://music.youtube.com/watch?v=$it" },
)

val LocalPlayerPlatformActions = compositionLocalOf { PlayerPlatformActions() }

class PlaybackOptionsParams(
    val song: SongItem,
    val playbackSpeed: Float,
    val sleepTimerRemainingMs: Long?,
    val sleepTimerEndOfSong: Boolean,
    val onSetPlaybackSpeed: (Float) -> Unit,
    val onSetSleepTimer: (Long) -> Unit,
    val onSetSleepTimerEndOfSong: () -> Unit,
    val onCancelSleepTimer: () -> Unit,
    val onCast: () -> Unit,
    val onOpenEqualizer: () -> Unit,
    val onGoToArtist: (() -> Unit)?,
    val onDismiss: () -> Unit,
    val downloadItem: DownloadItem?,
    val onDownload: () -> Unit,
)

class ShareLyricCardParams(
    val allLines: List<String>,
    val initialIndex: Int,
    val trackTitle: String,
    val trackArtist: String,
    val artworkUrl: String?,
    val accentColor: Color,
    val onDismiss: () -> Unit,
)

/** The playback options sheet and lyric share card are Android-specific for now. */
val LocalPlaybackOptionsSheet = compositionLocalOf<@Composable (PlaybackOptionsParams) -> Unit> {
    { p ->
        DefaultPlaybackOptionsSheet(
            song = p.song,
            playbackSpeed = p.playbackSpeed,
            sleepTimerRemainingMs = p.sleepTimerRemainingMs,
            sleepTimerEndOfSong = p.sleepTimerEndOfSong,
            onSetPlaybackSpeed = p.onSetPlaybackSpeed,
            onSetSleepTimer = p.onSetSleepTimer,
            onSetSleepTimerEndOfSong = p.onSetSleepTimerEndOfSong,
            onCancelSleepTimer = p.onCancelSleepTimer,
            onCast = p.onCast,
            onOpenEqualizer = p.onOpenEqualizer,
            onGoToArtist = p.onGoToArtist,
            onDismiss = p.onDismiss,
            downloadItem = p.downloadItem,
            onDownload = p.onDownload,
        )
    }
}
val LocalShareLyricCardSheet = compositionLocalOf<@Composable (ShareLyricCardParams) -> Unit> { {} }

@Composable
fun PlaybackOptionsSheet(
    song: SongItem,
    playbackSpeed: Float,
    sleepTimerRemainingMs: Long?,
    sleepTimerEndOfSong: Boolean,
    onSetPlaybackSpeed: (Float) -> Unit,
    onSetSleepTimer: (Long) -> Unit,
    onSetSleepTimerEndOfSong: () -> Unit,
    onCancelSleepTimer: () -> Unit,
    onCast: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onGoToArtist: (() -> Unit)?,
    onDismiss: () -> Unit,
    downloadItem: DownloadItem? = null,
    onDownload: () -> Unit = {},
) {
    LocalPlaybackOptionsSheet.current(
        PlaybackOptionsParams(
            song, playbackSpeed, sleepTimerRemainingMs, sleepTimerEndOfSong, onSetPlaybackSpeed,
            onSetSleepTimer, onSetSleepTimerEndOfSong, onCancelSleepTimer, onCast, onOpenEqualizer,
            onGoToArtist, onDismiss, downloadItem, onDownload,
        ),
    )
}

@Composable
fun ShareLyricCardSheet(
    allLines: List<String>,
    initialIndex: Int,
    trackTitle: String,
    trackArtist: String,
    artworkUrl: String?,
    accentColor: Color,
    onDismiss: () -> Unit,
) {
    LocalShareLyricCardSheet.current(
        ShareLyricCardParams(allLines, initialIndex, trackTitle, trackArtist, artworkUrl, accentColor, onDismiss),
    )
}
