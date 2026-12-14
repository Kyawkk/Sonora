package com.kyawzinlinn.sonora.di

import com.kyawzinlinn.sonora.common.NetworkStatus
import com.kyawzinlinn.sonora.data.local.SharedDownloadRepository
import com.kyawzinlinn.sonora.data.preferences.iosDocumentsDirectory
import com.kyawzinlinn.sonora.data.local.UnsupportedLocalAudioRepository
import com.kyawzinlinn.sonora.data.network.StreamHeaderSink
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.LocalAudioRepository
import com.kyawzinlinn.sonora.playback.AudioEngine
import com.kyawzinlinn.sonora.playback.AvPlayerAudioEngine
import com.kyawzinlinn.sonora.playback.EnginePlaybackController
import com.kyawzinlinn.sonora.playback.IosNowPlayingBridge
import com.kyawzinlinn.sonora.playback.PlaybackController
import com.kyawzinlinn.sonora.playback.StreamHeaderStore
import org.koin.core.module.Module
import org.koin.dsl.module

/** iOS playback (AVPlayer) and the stand-ins for features not built there yet. */
fun iosPlaybackModule(): Module = module {
    single { StreamHeaderStore() }
    single<StreamHeaderSink> { get<StreamHeaderStore>() }
    single<AudioEngine> { AvPlayerAudioEngine() }
    single<PlaybackController> { EnginePlaybackController(get(), get()) }
    single(createdAtStart = true) { IosNowPlayingBridge(get()).also { it.start() } }
    single<DownloadRepository> {
        SharedDownloadRepository(
            dao = get(),
            discovery = get(),
            preferences = get(),
            streamHeaders = getOrNull<StreamHeaderStore>(),
            networkStatus = getOrNull<NetworkStatus>(),
            downloadsDir = iosDocumentsDirectory() + "/downloads",
        )
    }
    single<LocalAudioRepository> { UnsupportedLocalAudioRepository() }
}
