package com.kyawzinlinn.sonora.data.download

import com.kyawzinlinn.sonora.common.runCatchingCancellable
import android.content.Context
import android.os.StatFs
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.kyawzinlinn.sonora.data.local.OfflineArtworkStore
import com.kyawzinlinn.sonora.data.local.dao.LibraryDao
import com.kyawzinlinn.sonora.data.local.entity.DownloadEntity
import com.kyawzinlinn.sonora.data.local.entity.DownloadStatus
import com.kyawzinlinn.sonora.data.lyrics.LyricsRepository
import com.kyawzinlinn.sonora.data.lyrics.OfflineLyricsStore
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import com.kyawzinlinn.sonora.playback.StreamHeadersHolder
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

@HiltWorker
class DownloadTrackWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val dao: LibraryDao,
    private val discoveryRepository: MusicDiscoveryRepository,
    private val okHttpClient: OkHttpClient,
    private val preferencesRepository: UserPreferencesRepository,
    private val streamHeadersHolder: StreamHeadersHolder,
    private val lyricsRepository: LyricsRepository,
    private val offlineLyricsStore: OfflineLyricsStore,
    private val offlineArtworkStore: OfflineArtworkStore,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val trackId = inputData.getString(KEY_TRACK_ID) ?: return@withContext Result.failure()
        val existing = dao.getDownload(trackId) ?: return@withContext Result.failure()

        val downloadsDir = File(applicationContext.filesDir, "downloads").apply { mkdirs() }
        if (!hasEnoughStorage(downloadsDir)) {
            updateStatus(existing, DownloadStatus.FAILED, 0, 0L, 0L, null)
            return@withContext Result.failure()
        }

        updateStatus(existing, DownloadStatus.DOWNLOADING, 0, 0L, 0L, null)

        val quality = runCatchingCancellable { preferencesRepository.preferences.first().downloadQuality }
            .getOrDefault(AudioQualityConfig.HIGH)

        val streamUrl = when (val res = discoveryRepository.resolveStreamUrl(trackId, quality)) {
            is AppResult.Success -> res.data
            is AppResult.Failure -> {
                updateStatus(existing, DownloadStatus.FAILED, 0, 0L, 0L, null)
                return@withContext Result.retry()
            }
        }

        val safeTrackId = trackId.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val targetFile = File(downloadsDir, "$safeTrackId.m4a")
        val partFile = File(downloadsDir, "$safeTrackId.m4a.part")

        try {
            val outcome = downloadStreamToFile(
                existing = existing,
                streamUrl = streamUrl,
                extraHeaders = streamHeadersHolder.getHeaders(streamUrl),
                partFile = partFile,
            )
            when (outcome) {
                is DownloadOutcome.Cancelled -> {
                    partFile.delete()
                    updateStatus(existing, DownloadStatus.CANCELLED, 0, 0L, outcome.totalBytes, null)
                    Result.failure()
                }
                is DownloadOutcome.Retry -> {
                    partFile.delete()
                    updateStatus(existing, DownloadStatus.FAILED, 0, 0L, 0L, null)
                    if (runAttemptCount >= 2) Result.failure() else Result.retry()
                }
                is DownloadOutcome.Failure -> {
                    partFile.delete()
                    updateStatus(existing, DownloadStatus.FAILED, 0, 0L, 0L, null)
                    Result.failure()
                }
                is DownloadOutcome.Success -> {
                    if (targetFile.exists()) targetFile.delete()
                    if (!partFile.renameTo(targetFile)) {
                        partFile.delete()
                        updateStatus(existing, DownloadStatus.FAILED, 0, 0L, outcome.totalBytes, null)
                        return@withContext Result.failure()
                    }
                    runCatching {
                        offlineLyricsStore.prefetchIfMissing(
                            trackId = trackId,
                            title = existing.title,
                            artist = existing.artist,
                            durationMs = existing.durationMs,
                            lyricsRepository = lyricsRepository,
                        )
                        offlineArtworkStore.prefetchIfMissing(trackId, existing.artworkUrl)
                    }
                    updateStatus(
                        existing = existing,
                        status = DownloadStatus.COMPLETED,
                        progress = 100,
                        bytesDownloaded = outcome.downloadedBytes,
                        totalBytes = if (outcome.totalBytes > 0L) outcome.totalBytes else outcome.downloadedBytes,
                        localPath = targetFile.absolutePath,
                    )
                    Result.success()
                }
            }
        } catch (ce: CancellationException) {
            partFile.delete()
            updateStatus(existing, DownloadStatus.CANCELLED, 0, 0L, 0L, null)
            throw ce
        } catch (_: Exception) {
            partFile.delete()
            updateStatus(existing, DownloadStatus.FAILED, 0, 0L, 0L, null)
            if (runAttemptCount >= 2) Result.failure() else Result.retry()
        }
    }

    private suspend fun downloadStreamToFile(
        existing: DownloadEntity,
        streamUrl: String,
        extraHeaders: Map<String, String>,
        partFile: File,
    ): DownloadOutcome {
        val isChunkedCdn = streamUrl.toHttpUrlOrNull()?.host?.lowercase()?.endsWith("googlevideo.com") == true
        var downloadedBytes = 0L
        var totalBytes = 0L
        var lastReportedProgress = -1
        val buffer = ByteArray(8192)

        FileOutputStream(partFile).use { output ->
            if (!isChunkedCdn) {
                val request = buildRequest(streamUrl, extraHeaders, rangeHeader = null)
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return DownloadOutcome.Retry
                    val body = response.body ?: return DownloadOutcome.Failure
                    totalBytes = body.contentLength().coerceAtLeast(0L)
                    body.byteStream().use { input ->
                        while (true) {
                            if (isStopped) return DownloadOutcome.Cancelled(totalBytes)
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            lastReportedProgress = maybeReportProgress(
                                existing = existing,
                                downloadedBytes = downloadedBytes,
                                totalBytes = totalBytes,
                                lastReportedProgress = lastReportedProgress,
                            )
                        }
                    }
                }
            } else {
                while (true) {
                    if (isStopped) return DownloadOutcome.Cancelled(totalBytes)
                    val rangeEnd = if (totalBytes > 0L) {
                        minOf(downloadedBytes + CHUNK_SIZE_BYTES - 1L, totalBytes - 1L)
                    } else {
                        downloadedBytes + CHUNK_SIZE_BYTES - 1L
                    }
                    if (totalBytes > 0L && downloadedBytes >= totalBytes) break

                    val request = buildRequest(
                        url = streamUrl,
                        extraHeaders = extraHeaders,
                        rangeHeader = "bytes=$downloadedBytes-$rangeEnd",
                    )
                    var chunkBytes = 0L
                    okHttpClient.newCall(request).execute().use { response ->
                        if (response.code == 416 && downloadedBytes > 0L) {
                            return@use
                        }
                        if (!response.isSuccessful) return DownloadOutcome.Retry
                        if (totalBytes == 0L) {
                            totalBytes = parseContentRangeTotal(response.header("Content-Range"))
                                ?: response.body?.contentLength()?.takeIf { it > 0L }?.let { downloadedBytes + it }
                                ?: 0L
                        }
                        val body = response.body ?: return DownloadOutcome.Failure
                        body.byteStream().use { input ->
                            while (true) {
                                if (isStopped) return DownloadOutcome.Cancelled(totalBytes)
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                chunkBytes += read
                                downloadedBytes += read
                                lastReportedProgress = maybeReportProgress(
                                    existing = existing,
                                    downloadedBytes = downloadedBytes,
                                    totalBytes = totalBytes,
                                    lastReportedProgress = lastReportedProgress,
                                )
                            }
                        }
                    }
                    if (chunkBytes == 0L) break
                    if (totalBytes > 0L && downloadedBytes >= totalBytes) break
                    if (totalBytes == 0L && chunkBytes < CHUNK_SIZE_BYTES) break
                }
            }
            output.fd.sync()
        }

        return if (downloadedBytes > 0L) {
            DownloadOutcome.Success(downloadedBytes, totalBytes)
        } else {
            DownloadOutcome.Retry
        }
    }

    private fun buildRequest(
        url: String,
        extraHeaders: Map<String, String>,
        rangeHeader: String?,
    ): Request = Request.Builder().apply {
        url(url)
        extraHeaders.forEach { (key, value) -> header(key, value) }
        if (rangeHeader != null) header("Range", rangeHeader)
        get()
    }.build()

    private fun parseContentRangeTotal(header: String?): Long? {
        val slash = header?.substringAfter('/', "") ?: return null
        return slash.trim().toLongOrNull()?.takeIf { it > 0L }
    }

    private suspend fun maybeReportProgress(
        existing: DownloadEntity,
        downloadedBytes: Long,
        totalBytes: Long,
        lastReportedProgress: Int,
    ): Int {
        if (totalBytes <= 0L) return lastReportedProgress
        val progress = ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
        if (progress - lastReportedProgress >= 5) {
            updateStatus(existing, DownloadStatus.DOWNLOADING, progress, downloadedBytes, totalBytes, null)
            return progress
        }
        return lastReportedProgress
    }

    private sealed interface DownloadOutcome {
        data class Success(val downloadedBytes: Long, val totalBytes: Long) : DownloadOutcome
        data class Cancelled(val totalBytes: Long) : DownloadOutcome
        data object Retry : DownloadOutcome
        data object Failure : DownloadOutcome
    }

    private suspend fun updateStatus(
        existing: DownloadEntity,
        status: DownloadStatus,
        progress: Int,
        bytesDownloaded: Long,
        totalBytes: Long,
        localPath: String?,
    ) {
        dao.upsertDownload(
            existing.copy(
                status = status.name,
                progressPercent = progress,
                bytesDownloaded = bytesDownloaded,
                totalBytes = totalBytes,
                localFilePath = localPath,
                updatedAt = System.currentTimeMillis(),
            ),
        )
    }

    private fun hasEnoughStorage(dir: File): Boolean {
        val stat = StatFs(dir.absolutePath)
        return stat.availableBytes >= MIN_REQUIRED_BYTES
    }

    companion object {
        const val KEY_TRACK_ID = "track_id"
        private const val MIN_REQUIRED_BYTES = 25L * 1024L * 1024L
        private const val CHUNK_SIZE_BYTES = 512L * 1024L
    }
}
