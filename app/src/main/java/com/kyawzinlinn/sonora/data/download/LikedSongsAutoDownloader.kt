package com.kyawzinlinn.sonora.data.download

import com.kyawzinlinn.sonora.data.auth.AccountLibraryRepository
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * "Auto-download liked songs": while the setting is on, every liked song (local or synced from
 * YouTube Music) that isn't downloaded (or already queued) gets queued — including songs liked
 * from the media controls or any screen. With "Wi-Fi only", downloads wait for an unmetered network.
 */
@Singleton
class LikedSongsAutoDownloader @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val downloadRepository: DownloadRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val accountLibraryRepository: AccountLibraryRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch {
            val settings = preferencesRepository.preferences
                .map { it.autoDownloadLiked to it.autoDownloadWifiOnly }
                .distinctUntilChanged()
            val allLiked = combine(
                libraryRepository.observeLikedSongs(),
                accountLibraryRepository.accountLibrary.map { it?.likedSongs.orEmpty() },
            ) { localLiked, syncedLiked ->
                (localLiked + syncedLiked).distinctBy { it.id }
            }
            combine(
                settings,
                allLiked,
                // Anything with a download entry (queued, downloading, done or failed) is left alone.
                downloadRepository.observeDownloads().map { list -> list.map { it.song.id }.toSet() },
            ) { (enabled, wifiOnly), liked, known ->
                Triple(
                    enabled,
                    wifiOnly,
                    if (enabled) liked.filter { it.id !in known && !it.id.startsWith("local:") && !it.isLive } else emptyList(),
                )
            }.collectLatest { (enabled, wifiOnly, pending) ->
                if (!enabled) return@collectLatest
                pending.forEach { song -> downloadRepository.enqueueDownload(song, unmeteredOnly = wifiOnly) }
            }
        }
    }
}
