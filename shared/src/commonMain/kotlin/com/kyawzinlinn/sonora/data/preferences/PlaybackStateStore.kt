package com.kyawzinlinn.sonora.data.preferences

import com.kyawzinlinn.sonora.common.runCatchingCancellable
import com.kyawzinlinn.sonora.common.TextFileStore
import com.kyawzinlinn.sonora.playback.model.PlaybackTrack
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class PersistedPlaybackTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    val mediaUri: String,
    val isLocal: Boolean = false,
    val isLiveStream: Boolean = false,
    val artistId: String? = null,
) {
    fun toPlaybackTrack(): PlaybackTrack = PlaybackTrack(
        id = id,
        title = title,
        artist = artist,
        album = album,
        artworkUrl = artworkUrl,
        durationMs = durationMs,
        mediaUri = mediaUri,
        isLocal = isLocal,
        isLiveStream = isLiveStream,
        artistId = artistId,
    )

    companion object {
        fun from(track: PlaybackTrack): PersistedPlaybackTrack = PersistedPlaybackTrack(
            id = track.id,
            title = track.title,
            artist = track.artist,
            album = track.album,
            artworkUrl = track.artworkUrl,
            durationMs = track.durationMs,
            mediaUri = track.mediaUri,
            isLocal = track.isLocal,
            isLiveStream = track.isLiveStream,
            artistId = track.artistId,
        )
    }
}

@Serializable
data class PersistedPlaybackState(
    val queue: List<PersistedPlaybackTrack> = emptyList(),
    val currentIndex: Int = -1,
    val positionMs: Long = 0L,
)

/** The last queue and position, kept so the app can resume where the listener left off. */
class PlaybackStateStore(private val store: TextFileStore) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun save(
        queue: List<PlaybackTrack>,
        currentIndex: Int,
        positionMs: Long,
    ) {
        if (queue.isEmpty()) return
        val state = PersistedPlaybackState(
            queue = queue.take(100).map { PersistedPlaybackTrack.from(it) },
            currentIndex = currentIndex.coerceIn(0, (queue.size - 1).coerceAtLeast(0)),
            positionMs = positionMs.coerceAtLeast(0L),
        )
        runCatchingCancellable { store.write(FILE_NAME, json.encodeToString(state)) }
    }

    suspend fun load(): PersistedPlaybackState? = runCatchingCancellable {
        store.read(FILE_NAME)?.let { json.decodeFromString<PersistedPlaybackState>(it) }
            ?.takeIf { it.queue.isNotEmpty() }
    }.getOrNull()

    private companion object {
        const val FILE_NAME = "playback_state.json"
    }
}
