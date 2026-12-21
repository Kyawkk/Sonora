package com.kyawzinlinn.sonora.data.lyrics

import com.kyawzinlinn.sonora.common.logWarn
import com.kyawzinlinn.sonora.common.runCatchingCancellable
import com.kyawzinlinn.sonora.data.local.dao.LibraryDao
import com.kyawzinlinn.sonora.domain.model.AppResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okio.FileSystem
import okio.Path.Companion.toPath

/**
 * Persists [TrackLyrics] as JSON files on disk (one per downloaded track id) so lyrics are
 * available offline across Android, Desktop, and iOS without requiring a DB migration.
 */
class OfflineLyricsStore(
    private val lyricsDir: String,
    private val json: Json,
) {
    private val fs = FileSystem.SYSTEM

    fun exists(trackId: String): Boolean =
        trackId.isNotBlank() && fs.exists(fileFor(trackId))

    fun load(trackId: String): TrackLyrics? {
        if (trackId.isBlank()) return null
        val path = fileFor(trackId)
        if (!fs.exists(path)) return null
        return runCatching {
            val raw = fs.read(path) { readUtf8() }
            json.decodeFromString<TrackLyrics>(raw)
        }.getOrNull()
    }

    fun save(trackId: String, lyrics: TrackLyrics) {
        if (trackId.isBlank()) return
        runCatching {
            fs.createDirectories(lyricsDir.toPath())
            val tmp = "$lyricsDir/${safeName(trackId)}.json.tmp".toPath()
            val target = fileFor(trackId)
            fs.write(tmp) { writeUtf8(json.encodeToString(lyrics)) }
            runCatching { fs.delete(target) }
            fs.atomicMove(tmp, target)
        }.onFailure {
            logWarn("Sonora.Lyrics", "Failed to save offline lyrics for $trackId", it)
        }
    }

    fun delete(trackId: String) {
        if (trackId.isBlank()) return
        runCatching { fs.delete(fileFor(trackId)) }
    }

    suspend fun prefetchIfMissing(
        trackId: String,
        title: String,
        artist: String,
        durationMs: Long,
        lyricsRepository: LyricsRepository,
    ) {
        if (trackId.isBlank() || exists(trackId)) return
        runCatchingCancellable {
            val result = lyricsRepository.fetchLyrics(
                title = title,
                artist = artist,
                durationMs = durationMs,
                videoId = trackId,
            )
            val lyrics = (result as? AppResult.Success)?.data
            if (lyrics != null) {
                withContext(Dispatchers.Default) {
                    save(trackId, lyrics)
                }
            }
        }
    }

    suspend fun syncMissingForDownloads(
        dao: LibraryDao,
        lyricsRepository: LyricsRepository,
    ) {
        runCatchingCancellable {
            val completed = dao.observeCompletedDownloads().first()
            completed.forEach { entity ->
                if (!exists(entity.trackId)) {
                    prefetchIfMissing(
                        trackId = entity.trackId,
                        title = entity.title,
                        artist = entity.artist,
                        durationMs = entity.durationMs,
                        lyricsRepository = lyricsRepository,
                    )
                }
            }
        }
    }

    private fun fileFor(trackId: String) = "$lyricsDir/${safeName(trackId)}.json".toPath()

    private fun safeName(id: String) = id.replace(Regex("[^A-Za-z0-9_-]"), "_")
}
