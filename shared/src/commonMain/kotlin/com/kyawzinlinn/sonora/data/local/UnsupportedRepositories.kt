package com.kyawzinlinn.sonora.data.local

import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.DownloadItem
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.LocalAudioRepository
import com.kyawzinlinn.sonora.domain.repository.LocalTrack
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Stands in where offline downloads aren't built yet: the list is empty and nothing is saved. */
class UnsupportedDownloadRepository : DownloadRepository {
    override fun observeDownloads(): Flow<List<DownloadItem>> = flowOf(emptyList())
    override fun observeCompletedDownloads(): Flow<List<DownloadItem>> = flowOf(emptyList())
    override suspend fun getCompletedLocalPath(trackId: String): String? = null
    override suspend fun enqueueDownload(song: SongItem) = Unit
    override suspend fun cancelOrDeleteDownload(trackId: String) = Unit
}

/** Stands in where importing local audio files isn't built yet. */
class UnsupportedLocalAudioRepository : LocalAudioRepository {
    override fun observeLocalTracks(): Flow<List<LocalTrack>> = flowOf(emptyList())
    override suspend fun getLocalContentUri(trackId: String): String? = null
    override suspend fun importFromUris(uris: List<String>): Int = 0
    override suspend fun scanDeviceAudio(): Int = 0
    override suspend fun removeLocalTrack(trackId: String) = Unit
}
