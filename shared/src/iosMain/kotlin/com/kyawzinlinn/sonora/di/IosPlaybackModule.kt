package com.kyawzinlinn.sonora.di

import com.kyawzinlinn.sonora.common.NetworkStatus
import com.kyawzinlinn.sonora.data.local.OfflineArtworkStore
import com.kyawzinlinn.sonora.data.local.SharedDownloadRepository
import com.kyawzinlinn.sonora.data.lyrics.OfflineLyricsStore
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.data.preferences.iosDocumentsDirectory
import com.kyawzinlinn.sonora.data.local.FileLocalAudioRepository
import com.kyawzinlinn.sonora.data.network.StreamHeaderSink
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.LocalAudioRepository
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import com.kyawzinlinn.sonora.playback.AudioEngine
import com.kyawzinlinn.sonora.playback.AvPlayerAudioEngine
import com.kyawzinlinn.sonora.playback.EnginePlaybackController
import com.kyawzinlinn.sonora.playback.IosNowPlayingBridge
import com.kyawzinlinn.sonora.playback.PlaybackController
import com.kyawzinlinn.sonora.playback.StreamHeaderStore
import kotlinx.coroutines.flow.first
import org.koin.core.module.Module
import org.koin.dsl.module

/** iOS playback (AVPlayer) and the stand-ins for features not built there yet. */
fun iosPlaybackModule(): Module = module {
    single { StreamHeaderStore() }
    single<StreamHeaderSink> { get<StreamHeaderStore>() }
    single<AudioEngine> { AvPlayerAudioEngine() }
    single<PlaybackController> {
        val discovery = get<MusicDiscoveryRepository>()
        val prefs = get<UserPreferencesRepository>()
        EnginePlaybackController(
            engine = get(),
            headers = get(),
            secondaryEngine = AvPlayerAudioEngine(isPrimary = false),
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
    single(createdAtStart = true) { IosNowPlayingBridge(get()).also { it.start() } }
    single {
        OfflineLyricsStore(
            lyricsDir = iosDocumentsDirectory() + "/lyrics",
            json = get(),
        )
    }
    single {
        OfflineArtworkStore(
            artworkDir = iosDocumentsDirectory() + "/artwork",
        )
    }
    single<DownloadRepository> {
        SharedDownloadRepository(
            dao = get(),
            discovery = get(),
            preferences = get(),
            streamHeaders = getOrNull<StreamHeaderStore>(),
            networkStatus = getOrNull<NetworkStatus>(),
            downloadsDir = iosDocumentsDirectory() + "/downloads",
            offlineLyricsStore = get(),
            lyricsRepository = get(),
            offlineArtworkStore = get(),
        )
    }
    single<LocalAudioRepository> {
        // "Scan" looks through the app's Documents folder (files added with the Files app);
        // picked files are copied into Documents/local first.
        FileLocalAudioRepository(
            dao = get(),
            scanRoots = { listOf(iosDocumentsDirectory()) },
            skipDirectories = setOf("downloads"),
        )
    }
}
