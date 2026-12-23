package com.kyawzinlinn.sonora.di

import com.kyawzinlinn.sonora.common.NetworkStatus
import com.kyawzinlinn.sonora.data.local.OfflineArtworkStore
import com.kyawzinlinn.sonora.data.local.SharedDownloadRepository
import com.kyawzinlinn.sonora.data.lyrics.OfflineLyricsStore
import com.kyawzinlinn.sonora.data.local.FileLocalAudioRepository
import com.kyawzinlinn.sonora.data.network.StreamHeaderSink
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.LocalAudioRepository
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import com.kyawzinlinn.sonora.playback.AudioEngine
import com.kyawzinlinn.sonora.playback.EnginePlaybackController
import com.kyawzinlinn.sonora.playback.PlaybackController
import com.kyawzinlinn.sonora.playback.StreamHeaderStore
import com.kyawzinlinn.sonora.playback.FfmpegAudioEngine
import kotlinx.coroutines.flow.first
import org.koin.core.module.Module
import org.koin.dsl.module

/** Desktop playback (built-in FFmpeg decoder) and the stand-ins for features not built there yet. */
fun desktopPlaybackModule(): Module = module {
    single { StreamHeaderStore() }
    single<StreamHeaderSink> { get<StreamHeaderStore>() }
    single<AudioEngine> { FfmpegAudioEngine() }
    single<PlaybackController> {
        val discovery = get<MusicDiscoveryRepository>()
        val prefs = get<UserPreferencesRepository>()
        EnginePlaybackController(
            engine = get(),
            headers = get(),
            secondaryEngine = FfmpegAudioEngine(),
            refreshTrackUri = { track ->
                discovery.invalidateStream(track.id)
                val quality = runCatching { prefs.preferences.first().audioQuality }.getOrNull()
                val res = if (quality != null) {
                    discovery.resolveStreamUrl(track.id, quality)
                } else {
                    discovery.resolveStreamUrl(track.id)
                }
                (res as? AppResult.Success)?.data
            },
        )
    }
    single {
        OfflineLyricsStore(
            lyricsDir = java.io.File(System.getProperty("user.home"), ".sonora/lyrics").path,
            json = get(),
        )
    }
    single {
        OfflineArtworkStore(
            artworkDir = java.io.File(System.getProperty("user.home"), ".sonora/artwork").path,
        )
    }
    single<DownloadRepository> {
        SharedDownloadRepository(
            dao = get(),
            discovery = get(),
            preferences = get(),
            streamHeaders = getOrNull<StreamHeaderStore>(),
            networkStatus = getOrNull<NetworkStatus>(),
            downloadsDir = java.io.File(System.getProperty("user.home"), ".sonora/downloads").path,
            offlineLyricsStore = get(),
            lyricsRepository = get(),
            offlineArtworkStore = get(),
        )
    }
    single<LocalAudioRepository> {
        FileLocalAudioRepository(
            dao = get(),
            scanRoots = { listOf(java.io.File(System.getProperty("user.home"), "Music").path) },
            skipDirectories = setOf(".sonora"),
        )
    }
}
