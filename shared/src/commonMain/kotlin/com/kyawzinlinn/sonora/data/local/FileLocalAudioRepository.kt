package com.kyawzinlinn.sonora.data.local

import com.kyawzinlinn.sonora.common.currentTimeMillis
import com.kyawzinlinn.sonora.common.localPathToFileUri
import com.kyawzinlinn.sonora.common.runCatchingCancellable
import com.kyawzinlinn.sonora.data.local.dao.LibraryDao
import com.kyawzinlinn.sonora.data.local.entity.LocalTrackEntity
import com.kyawzinlinn.sonora.domain.repository.LocalAudioRepository
import com.kyawzinlinn.sonora.domain.repository.LocalTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toPath

/**
 * Local music for Desktop and iOS: plain files on disk. Android has its own version built on
 * MediaStore. Titles come from file names ("Artist - Title.mp3") and the album from the folder.
 *
 * [scanRoots] are the folders "Scan device" looks through; [skipDirectories] are folder names to
 * ignore anywhere below them (the app's own downloads, for example).
 */
class FileLocalAudioRepository(
    private val dao: LibraryDao,
    private val scanRoots: () -> List<String>,
    private val skipDirectories: Set<String> = emptySet(),
) : LocalAudioRepository {

    private val fs = FileSystem.SYSTEM

    override fun observeLocalTracks(): Flow<List<LocalTrack>> =
        dao.observeLocalTracks().map { list ->
            list.map {
                LocalTrack(
                    id = it.id,
                    title = it.title,
                    artist = it.artist,
                    album = it.album,
                    contentUri = it.contentUri,
                    artworkUri = it.artworkUri,
                    durationMs = it.durationMs,
                )
            }
        }

    override suspend fun getLocalContentUri(trackId: String): String? =
        dao.getLocalTrack(trackId)?.contentUri

    /** [uris] are file paths (or `file://` URLs) of audio files. */
    override suspend fun importFromUris(uris: List<String>): Int = withContext(Dispatchers.Default) {
        val now = currentTimeMillis()
        val entities = uris.mapNotNull { raw ->
            val path = raw.removePrefix("file://").toPath()
            if (!isAudio(path) || !fs.exists(path)) null else entityFor(path, now)
        }
        if (entities.isNotEmpty()) dao.upsertLocalTracks(entities)
        entities.size
    }

    override suspend fun scanDeviceAudio(): Int = withContext(Dispatchers.Default) {
        val now = currentTimeMillis()
        val found = mutableListOf<LocalTrackEntity>()
        for (root in scanRoots()) {
            runCatchingCancellable { walk(root.toPath(), depth = 0, found = found, now = now) }
        }
        if (found.isNotEmpty()) dao.upsertLocalTracks(found)
        found.size
    }

    override suspend fun removeLocalTrack(trackId: String) {
        dao.deleteLocalTrack(trackId)
    }

    private fun walk(dir: Path, depth: Int, found: MutableList<LocalTrackEntity>, now: Long) {
        if (depth > MAX_DEPTH || found.size >= MAX_TRACKS) return
        val children = fs.listOrNull(dir) ?: return
        for (child in children) {
            if (found.size >= MAX_TRACKS) return
            val name = child.name
            if (name.startsWith(".")) continue
            val meta = fs.metadataOrNull(child) ?: continue
            when {
                meta.isDirectory -> if (name !in skipDirectories) walk(child, depth + 1, found, now)
                isAudio(child) -> found += entityFor(child, now)
            }
        }
    }

    private fun isAudio(path: Path): Boolean = path.name.substringAfterLast('.', "").lowercase() in AUDIO_EXTENSIONS

    private fun entityFor(path: Path, now: Long): LocalTrackEntity {
        val base = path.name.substringBeforeLast('.')
        val dash = base.indexOf(" - ")
        val artist = if (dash > 0) base.substring(0, dash).trim() else ""
        val title = (if (dash > 0) base.substring(dash + 3) else base).trim().ifEmpty { base }
        val folder = path.parent?.name?.takeIf { it.isNotBlank() && it != "Music" && it != "local" }
        return LocalTrackEntity(
            id = "local:" + path.toString().hashCode().toUInt().toString(16) + "_" + path.toString().length,
            title = title,
            artist = artist.ifEmpty { UNKNOWN_ARTIST },
            album = folder,
            contentUri = localPathToFileUri(path.toString()),
            artworkUri = null,
            durationMs = 0L,
            addedAt = now,
        )
    }

    private companion object {
        const val MAX_DEPTH = 8
        const val MAX_TRACKS = 20_000
        const val UNKNOWN_ARTIST = "Unknown artist"
        val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "aac", "flac", "wav", "ogg", "opus", "aiff", "aif", "caf")
    }
}
