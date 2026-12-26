package com.kyawzinlinn.sonora.data.local

import com.kyawzinlinn.sonora.common.NetworkStatus
import com.kyawzinlinn.sonora.common.SimpleLock
import com.kyawzinlinn.sonora.common.currentTimeMillis
import com.kyawzinlinn.sonora.common.logWarn
import com.kyawzinlinn.sonora.common.runCatchingCancellable
import com.kyawzinlinn.sonora.data.local.dao.LibraryDao
import com.kyawzinlinn.sonora.data.local.entity.DownloadEntity
import com.kyawzinlinn.sonora.data.local.entity.DownloadStatus
import com.kyawzinlinn.sonora.data.lyrics.LyricsRepository
import com.kyawzinlinn.sonora.data.lyrics.OfflineLyricsStore
import com.kyawzinlinn.sonora.data.network.createPlatformHttpClient
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.DownloadItem
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import com.kyawzinlinn.sonora.playback.StreamHeaderStore
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.url
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.HttpMethod
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okio.FileSystem
import okio.Path.Companion.toPath
import okio.buffer
import okio.use

/**
 * Offline downloads for Desktop and iOS (Android has its own, built on WorkManager). A song is saved
 * from its stream in 1 MB byte ranges (the CDN refuses open-ended requests) into [downloadsDir],
 * with progress kept in the database so the Library's Downloads list stays up to date.
 */
class SharedDownloadRepository(
    private val dao: LibraryDao,
    private val discovery: MusicDiscoveryRepository,
    private val preferences: UserPreferencesRepository,
    private val streamHeaders: StreamHeaderStore?,
    private val networkStatus: NetworkStatus?,
    private val downloadsDir: String,
    private val offlineLyricsStore: OfflineLyricsStore? = null,
    private val lyricsRepository: LyricsRepository? = null,
    private val offlineArtworkStore: OfflineArtworkStore? = null,
) : DownloadRepository {

    private val fs = FileSystem.SYSTEM
    private val client = createPlatformHttpClient()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val slots = Semaphore(2)
    private val lock = SimpleLock()
    private val jobs = mutableMapOf<String, Job>()

    init {
        // Pick up where the last run stopped, and backfill offline lyrics for existing downloads.
        scope.launch {
            runCatchingCancellable {
                dao.observeDownloads().first()
                    .filter { it.status == DownloadStatus.QUEUED.name || it.status == DownloadStatus.DOWNLOADING.name }
                    .forEach { start(it.toSong(), unmeteredOnly = false) }
            }
            if (offlineLyricsStore != null && lyricsRepository != null) {
                offlineLyricsStore.syncMissingForDownloads(dao, lyricsRepository)
            }
            offlineArtworkStore?.syncMissingForDownloads(dao)
        }
    }

    override fun observeDownloads(): Flow<List<DownloadItem>> =
        dao.observeDownloads().map { list -> list.map { it.toDomain() } }

    override fun observeCompletedDownloads(): Flow<List<DownloadItem>> =
        dao.observeCompletedDownloads().map { list -> list.map { it.toDomain() } }

    override suspend fun getCompletedLocalPath(trackId: String): String? {
        val entity = dao.getDownload(trackId) ?: return null
        if (entity.status != DownloadStatus.COMPLETED.name) return null
        val path = entity.localFilePath ?: return null
        val file = path.toPath()
        return if (fs.exists(file) && (fs.metadataOrNull(file)?.size ?: 0L) > 0L) path else null
    }

    override suspend fun getCompletedArtworkUri(trackId: String): String? =
        offlineArtworkStore?.localUri(trackId)

    override suspend fun enqueueDownload(song: SongItem) = enqueueDownload(song, unmeteredOnly = false)

    override suspend fun enqueueDownload(song: SongItem, unmeteredOnly: Boolean) {
        if (getCompletedLocalPath(song.id) != null) return
        dao.upsertDownload(song.toEntity(DownloadStatus.QUEUED, null, 0, 0L, 0L))
        start(song, unmeteredOnly)
    }

    override suspend fun cancelOrDeleteDownload(trackId: String) {
        lock.withLock { jobs.remove(trackId) }?.cancel()
        val existing = dao.getDownload(trackId)
        existing?.localFilePath?.let { runCatching { fs.delete(it.toPath()) } }
        runCatching { fs.delete(partFile(trackId)) }
        offlineLyricsStore?.delete(trackId)
        offlineArtworkStore?.delete(trackId)
        dao.deleteDownload(trackId)
    }

    override suspend fun retryFailed() {
        dao.observeDownloads().first()
            .filter { it.status == DownloadStatus.FAILED.name || it.status == DownloadStatus.CANCELLED.name }
            .forEach { enqueueDownload(it.toSong()) }
    }

    override suspend fun cancelPending() {
        dao.observeDownloads().first()
            .filter { it.status == DownloadStatus.QUEUED.name || it.status == DownloadStatus.DOWNLOADING.name }
            .forEach { cancelOrDeleteDownload(it.trackId) }
    }

    private fun start(song: SongItem, unmeteredOnly: Boolean) {
        var job: Job? = null
        job = scope.launch {
            try {
                slots.withPermit { download(song, unmeteredOnly) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                logWarn("Sonora.Download", "Download failed for ${song.id}", e)
                markFailed(song)
            } finally {
                lock.withLock {
                    if (jobs[song.id] === job) jobs.remove(song.id)
                }
            }
        }
        lock.withLock { jobs.put(song.id, job) }?.cancel()
    }

    private suspend fun download(song: SongItem, unmeteredOnly: Boolean) {
        // Wi-Fi only: wait for an unmetered network instead of failing.
        while (unmeteredOnly && networkStatus?.isMetered() == true) delay(10_000L)

        dao.upsertDownload(song.toEntity(DownloadStatus.DOWNLOADING, null, 0, 0L, 0L))
        val quality = preferences.preferences.first().downloadQuality
        val url = (discovery.resolveStreamUrl(song.id, quality) as? AppResult.Success)?.data
            ?: return markFailed(song)
        val headers = streamHeaders?.headersFor(url).orEmpty()

        // A 2-byte request tells the file's length (Content-Range) and type.
        val probe = client.request {
            url(url)
            method = HttpMethod.Get
            headers.forEach { (k, v) -> header(k, v) }
            header("Range", "bytes=0-1")
        }
        val probeStatus = probe.status.value
        check(probeStatus == 200 || probeStatus == 206) { "HTTP $probeStatus" }
        val total = probe.headers["Content-Range"]?.substringAfter('/', "")?.toLongOrNull()
            ?: probe.headers["Content-Length"]?.toLongOrNull()
            ?: error("Unknown stream length")
        val contentType = probe.headers["Content-Type"].orEmpty().lowercase()
        val extension = when {
            "webm" in contentType -> "webm"
            "mpeg" in contentType || "mp3" in contentType -> "mp3"
            else -> "m4a"
        }

        fs.createDirectories(downloadsDir.toPath())
        val part = partFile(song.id)
        val target = "$downloadsDir/${safeName(song.id)}.$extension".toPath()
        runCatching { fs.delete(part) }

        var done = 0L
        fs.sink(part).buffer().use { sink ->
            while (done < total) {
                val last = minOf(done + CHUNK_BYTES - 1, total - 1)
                val response = client.request {
                    url(url)
                    method = HttpMethod.Get
                    headers.forEach { (k, v) -> header(k, v) }
                    header("Range", "bytes=$done-$last")
                }
                val status = response.status.value
                if (status == 403 || status == 410) {
                    discovery.invalidateStream(song.id)
                }
                check(status == 200 || status == 206) { "HTTP $status" }
                val bytes = response.bodyAsBytes()
                check(bytes.isNotEmpty()) { "Empty chunk" }
                sink.write(bytes)
                done += bytes.size
                dao.upsertDownload(
                    song.toEntity(DownloadStatus.DOWNLOADING, null, (done * 100 / total).toInt().coerceIn(0, 99), done, total),
                )
            }
        }
        runCatching { fs.delete(target) }
        fs.atomicMove(part, target)
        dao.upsertDownload(song.toEntity(DownloadStatus.COMPLETED, target.toString(), 100, total, total))
        if (offlineLyricsStore != null && lyricsRepository != null) {
            scope.launch {
                offlineLyricsStore.prefetchIfMissing(
                    trackId = song.id,
                    title = song.title,
                    artist = song.artist,
                    durationMs = song.durationMs,
                    lyricsRepository = lyricsRepository,
                )
            }
        }
        if (offlineArtworkStore != null) {
            scope.launch {
                offlineArtworkStore.prefetchIfMissing(song.id, song.artworkUrl)
            }
        }
    }

    private suspend fun markFailed(song: SongItem) {
        runCatchingCancellable { fs.delete(partFile(song.id)) }
        dao.upsertDownload(song.toEntity(DownloadStatus.FAILED, null, 0, 0L, 0L))
    }

    private fun partFile(trackId: String) = "$downloadsDir/${safeName(trackId)}.part".toPath()

    private fun safeName(id: String) = id.replace(Regex("[^A-Za-z0-9_-]"), "_")

    private fun SongItem.toEntity(status: DownloadStatus, path: String?, percent: Int, bytes: Long, total: Long) =
        DownloadEntity(
            trackId = id,
            title = title,
            artist = artist,
            album = album,
            artistId = artistId,
            albumId = albumId,
            artworkUrl = artworkUrl,
            durationMs = durationMs,
            localFilePath = path,
            status = status.name,
            progressPercent = percent,
            bytesDownloaded = bytes,
            totalBytes = total,
            updatedAt = currentTimeMillis(),
        )

    private fun DownloadEntity.toSong() = SongItem(
        id = trackId,
        title = title,
        artist = artist,
        album = album,
        artistId = artistId,
        albumId = albumId,
        artworkUrl = offlineArtworkStore?.localUri(trackId) ?: artworkUrl,
        durationMs = durationMs,
    )

    private fun DownloadEntity.toDomain(): DownloadItem {
        val parsed = runCatching { DownloadStatus.valueOf(status) }.getOrDefault(DownloadStatus.FAILED)
        return DownloadItem(song = toSong(), status = parsed, progressPercent = progressPercent, localFilePath = localFilePath)
    }

    private companion object {
        const val CHUNK_BYTES = 1_048_576L
    }
}
