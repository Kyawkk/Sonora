package com.kyawzinlinn.sonora.playback.mapper

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import com.kyawzinlinn.sonora.playback.model.PlaybackTrack
import com.kyawzinlinn.sonora.playback.model.RepeatModeConfig

private const val EXTRA_DURATION_MS = "sonora.duration_ms"
private const val EXTRA_IS_LOCAL = "sonora.is_local"
private const val EXTRA_IS_LIVE = "sonora.is_live"
private const val EXTRA_MEDIA_URI = "sonora.media_uri"
private const val EXTRA_ARTIST_ID = "sonora.artist_id"

fun PlaybackTrack.toMediaItem(): MediaItem {
    val extras = Bundle().apply {
        putLong(EXTRA_DURATION_MS, durationMs)
        putBoolean(EXTRA_IS_LOCAL, isLocal)
        putBoolean(EXTRA_IS_LIVE, isLiveStream)
        putString(EXTRA_MEDIA_URI, mediaUri)
        artistId?.let { putString(EXTRA_ARTIST_ID, it) }
    }

    val metadata = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artist)
        .setAlbumTitle(album)
        .setArtworkUri(artworkUrl?.let(Uri::parse))
        .setIsPlayable(true)
        .setExtras(extras)
        .build()

    return MediaItem.Builder()
        .setMediaId(id)
        .setUri(mediaUri)
        .setMediaMetadata(metadata)
        .build()
}

fun MediaItem.toPlaybackTrack(): PlaybackTrack {
    val extras = mediaMetadata.extras
    val uriString = extras?.getString(EXTRA_MEDIA_URI)
        ?: localConfiguration?.uri?.toString()
        ?: ""
    return PlaybackTrack(
        id = mediaId,
        title = mediaMetadata.title?.toString().orEmpty(),
        artist = mediaMetadata.artist?.toString().orEmpty(),
        album = mediaMetadata.albumTitle?.toString(),
        artworkUrl = mediaMetadata.artworkUri?.toString(),
        durationMs = extras?.getLong(EXTRA_DURATION_MS, 0L) ?: 0L,
        mediaUri = uriString,
        isLocal = extras?.getBoolean(EXTRA_IS_LOCAL, false) ?: false,
        isLiveStream = extras?.getBoolean(EXTRA_IS_LIVE, false) ?: false,
        artistId = extras?.getString(EXTRA_ARTIST_ID),
    )
}

fun RepeatModeConfig.toMedia3RepeatMode(): Int = when (this) {
    RepeatModeConfig.OFF -> Player.REPEAT_MODE_OFF
    RepeatModeConfig.ONE -> Player.REPEAT_MODE_ONE
    RepeatModeConfig.ALL -> Player.REPEAT_MODE_ALL
}

fun Int.toRepeatModeConfig(): RepeatModeConfig = when (this) {
    Player.REPEAT_MODE_ONE -> RepeatModeConfig.ONE
    Player.REPEAT_MODE_ALL -> RepeatModeConfig.ALL
    else -> RepeatModeConfig.OFF
}
