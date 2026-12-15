package com.kyawzinlinn.sonora.di

import com.kyawzinlinn.sonora.common.NetworkStatus
import com.kyawzinlinn.sonora.data.local.SharedDownloadRepository
import com.kyawzinlinn.sonora.data.local.FileLocalAudioRepository
import com.kyawzinlinn.sonora.data.network.StreamHeaderSink
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.LocalAudioRepository
import com.kyawzinlinn.sonora.playback.AudioEngine
import com.kyawzinlinn.sonora.playback.EnginePlaybackController
import com.kyawzinlinn.sonora.playback.PlaybackController
import com.kyawzinlinn.sonora.playback.StreamHeaderStore
import com.kyawzinlinn.sonora.playback.FfmpegAudioEngine
import org.koin.core.module.Module
import org.koin.dsl.module

/** Desktop playback (built-in FFmpeg decoder) and the stand-ins for features not built there yet. */
fun desktopPlaybackModule(): Module = module {
    single { StreamHeaderStore() }
    single<StreamHeaderSink> { get<StreamHeaderStore>() }
    single<AudioEngine> { FfmpegAudioEngine() }
    single<PlaybackController> { EnginePlaybackController(get(), get()) }
    single<DownloadRepository> {
        SharedDownloadRepository(
            dao = get(),
            discovery = get(),
            preferences = get(),
            streamHeaders = getOrNull<StreamHeaderStore>(),
            networkStatus = getOrNull<NetworkStatus>(),
            downloadsDir = java.io.File(System.getProperty("user.home"), ".sonora/downloads").path,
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
