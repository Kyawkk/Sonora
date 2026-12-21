package com.kyawzinlinn.sonora.data.download

import com.kyawzinlinn.sonora.common.runCatchingCancellable
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.kyawzinlinn.sonora.data.local.OfflineArtworkStore
import com.kyawzinlinn.sonora.data.local.dao.LibraryDao
import com.kyawzinlinn.sonora.data.local.entity.DownloadEntity
import com.kyawzinlinn.sonora.data.local.entity.DownloadStatus
import com.kyawzinlinn.sonora.data.lyrics.LyricsRepository
import com.kyawzinlinn.sonora.data.lyrics.OfflineLyricsStore
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.DownloadItem
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import androidx.work.Constraints
import androidx.work.NetworkType

@Singleton
class DownloadRepositoryImpl @Inject constructor(
    private val dao: LibraryDao,
    private val workManager: WorkManager,
    private val offlineLyricsStore: OfflineLyricsStore,
    private val lyricsRepository: LyricsRepository,
    private val offlineArtworkStore: OfflineArtworkStore,
) : DownloadRepository {

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        syncScope.launch {
            offlineLyricsStore.syncMissingForDownloads(dao, lyricsRepository)
            offlineArtworkStore.syncMissingForDownloads(dao)
        }
    }

    override fun observeDownloads(): Flow<List<DownloadItem>> =
        dao.observeDownloads().map { list -> list.map { it.toDomain() } }

    override fun observeCompletedDownloads(): Flow<List<DownloadItem>> =
        dao.observeCompletedDownloads().map { list -> list.map { it.toDomain() } }

    override suspend fun getCompletedLocalPath(trackId: String): String? = withContext(Dispatchers.IO) {
        val entity = dao.getDownload(trackId) ?: return@withContext null
        if (entity.status != DownloadStatus.COMPLETED.name) return@withContext null
        val path = entity.localFilePath ?: return@withContext null
        val file = File(path)
        if (file.exists() && file.length() > 0L) path else null
    }

    override suspend fun getCompletedArtworkUri(trackId: String): String? =
        offlineArtworkStore.localUri(trackId)

    override suspend fun enqueueDownload(song: SongItem) = enqueueDownload(song, unmeteredOnly = false)

    override suspend fun enqueueDownload(song: SongItem, unmeteredOnly: Boolean) {
        val existing = dao.getDownload(song.id)
        if (existing?.status == DownloadStatus.COMPLETED.name &&
            existing.localFilePath?.let { File(it).exists() } == true
        ) {
            return
        }

        dao.upsertDownload(
            DownloadEntity(
                trackId = song.id,
                title = song.title,
                artist = song.artist,
                album = song.album,
                artistId = song.artistId,
                albumId = song.albumId,
                artworkUrl = song.artworkUrl,
                durationMs = song.durationMs,
                localFilePath = null,
                status = DownloadStatus.QUEUED.name,
                progressPercent = 0,
                bytesDownloaded = 0L,
                totalBytes = 0L,
                updatedAt = System.currentTimeMillis(),
            ),
        )

        val request = OneTimeWorkRequestBuilder<DownloadTrackWorker>()
            .setInputData(
                Data.Builder()
                    .putString(DownloadTrackWorker.KEY_TRACK_ID, song.id)
                    .build(),
            )
            .setConstraints(
                Constraints.Builder()
                    // Wi-Fi only: the download waits for an unmetered network instead of failing.
                    .setRequiredNetworkType(if (unmeteredOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                    .build(),
            )
            .build()

        workManager.enqueueUniqueWork(
            uniqueWorkName(song.id),
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    override suspend fun cancelOrDeleteDownload(trackId: String) {
        workManager.cancelUniqueWork(uniqueWorkName(trackId))
        val existing = dao.getDownload(trackId)
        withContext(Dispatchers.IO) {
            existing?.localFilePath?.let { File(it).delete() }
            offlineLyricsStore.delete(trackId)
            offlineArtworkStore.delete(trackId)
        }
        dao.deleteDownload(trackId)
    }

    override suspend fun retryFailed() {
        val failed = dao.observeDownloads().first().filter {
            it.status == DownloadStatus.FAILED.name || it.status == DownloadStatus.CANCELLED.name
        }
        failed.forEach { entity -> enqueueDownload(entity.toDomain().song) }
    }

    override suspend fun cancelPending() {
        val pending = dao.observeDownloads().first().filter {
            it.status == DownloadStatus.QUEUED.name || it.status == DownloadStatus.DOWNLOADING.name
        }
        pending.forEach { cancelOrDeleteDownload(it.trackId) }
    }

    private fun uniqueWorkName(trackId: String) = "download_track_$trackId"

    private fun DownloadEntity.toDomain(): DownloadItem {
        val parsedStatus = runCatchingCancellable { DownloadStatus.valueOf(status) }
            .getOrDefault(DownloadStatus.FAILED)
        return DownloadItem(
            song = SongItem(
                id = trackId,
                title = title,
                artist = artist,
                album = album,
                artistId = artistId,
                albumId = albumId,
                artworkUrl = offlineArtworkStore.localUri(trackId) ?: artworkUrl,
                durationMs = durationMs,
            ),
            status = parsedStatus,
            progressPercent = progressPercent,
            localFilePath = localFilePath,
        )
    }
}
