package com.kyawzinlinn.sonora.data.preferences

import com.kyawzinlinn.sonora.common.runCatchingCancellable
import android.content.Context
import com.kyawzinlinn.sonora.playback.model.PlaybackTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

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

object PlaybackStateStore {
    private const val FILE_NAME = "playback_state.json"
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun save(
        context: Context,
        queue: List<PlaybackTrack>,
        currentIndex: Int,
        positionMs: Long,
    ) = withContext(Dispatchers.IO) {
        if (queue.isEmpty()) return@withContext
        val state = PersistedPlaybackState(
            queue = queue.take(100).map { PersistedPlaybackTrack.from(it) },
            currentIndex = currentIndex.coerceIn(0, (queue.size - 1).coerceAtLeast(0)),
            positionMs = positionMs.coerceAtLeast(0L),
        )
        runCatchingCancellable {
            val file = File(context.filesDir, FILE_NAME)
            val tmp = File(context.filesDir, "$FILE_NAME.tmp")
            tmp.writeText(json.encodeToString(state))
            if (!tmp.renameTo(file)) {
                file.writeText(json.encodeToString(state))
                tmp.delete()
            }
        }
    }

    suspend fun load(context: Context): PersistedPlaybackState? = withContext(Dispatchers.IO) {
        runCatchingCancellable {
            val file = File(context.filesDir, FILE_NAME)
            if (!file.exists()) return@withContext null
            json.decodeFromString<PersistedPlaybackState>(file.readText())
                .takeIf { it.queue.isNotEmpty() }
        }.getOrNull()
    }
}
