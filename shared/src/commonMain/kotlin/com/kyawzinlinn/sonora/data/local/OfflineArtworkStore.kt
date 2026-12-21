package com.kyawzinlinn.sonora.data.local

import com.kyawzinlinn.sonora.common.logWarn
import com.kyawzinlinn.sonora.common.runCatchingCancellable
import com.kyawzinlinn.sonora.data.local.dao.LibraryDao
import com.kyawzinlinn.sonora.data.network.createPlatformHttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath

/**
 * Caches album artwork locally for downloaded songs so offline playback retains cover art even
 * if the image loader's HTTP cache is evicted.
 */
class OfflineArtworkStore(
    private val artworkDir: String,
) {
    private val fs = FileSystem.SYSTEM
    private val client by lazy { createPlatformHttpClient() }

    fun exists(trackId: String): Boolean {
        if (trackId.isBlank()) return false
        val path = fileFor(trackId)
        return fs.exists(path) && (fs.metadataOrNull(path)?.size ?: 0L) > 0L
    }

    fun localUri(trackId: String): String? {
        if (!exists(trackId)) return null
        val path = fileFor(trackId).toString()
        return if (path.startsWith("/")) "file://$path" else "file:///$path"
    }

    suspend fun prefetchIfMissing(trackId: String, artworkUrl: String?) {
        if (trackId.isBlank() || artworkUrl.isNullOrBlank() || exists(trackId)) return
        if (!artworkUrl.startsWith("http://") && !artworkUrl.startsWith("https://")) return
        runCatchingCancellable {
            val response = client.get(artworkUrl)
            if (!response.status.isSuccess()) return@runCatchingCancellable
            val bytes = response.bodyAsBytes()
            if (bytes.isEmpty()) return@runCatchingCancellable
            withContext(Dispatchers.Default) {
                fs.createDirectories(artworkDir.toPath())
                val tmp = "$artworkDir/${safeName(trackId)}.img.tmp".toPath()
                val target = fileFor(trackId)
                fs.write(tmp) { write(bytes) }
                runCatching { fs.delete(target) }
                fs.atomicMove(tmp, target)
            }
        }.onFailure {
            logWarn("Sonora.Artwork", "Failed to cache offline artwork for $trackId", it)
        }
    }

    suspend fun syncMissingForDownloads(dao: LibraryDao) {
        runCatchingCancellable {
            val completed = dao.observeCompletedDownloads().first()
            completed.forEach { entity ->
                if (!exists(entity.trackId)) {
                    prefetchIfMissing(entity.trackId, entity.artworkUrl)
                }
            }
        }
    }

    fun delete(trackId: String) {
        if (trackId.isBlank()) return
        runCatching { fs.delete(fileFor(trackId)) }
    }

    private fun fileFor(trackId: String) = "$artworkDir/${safeName(trackId)}.img".toPath()

    private fun safeName(id: String) = id.replace(Regex("[^A-Za-z0-9_-]"), "_")
}
