package com.kyawzinlinn.sonora.di

import android.app.Application
import com.kyawzinlinn.sonora.common.FileTextStore
import com.kyawzinlinn.sonora.data.local.HomeFeedCache
import com.kyawzinlinn.sonora.data.lyrics.LyricsRepository
import com.kyawzinlinn.sonora.data.network.HttpTransport
import com.kyawzinlinn.sonora.data.network.OkHttpTransport
import com.kyawzinlinn.sonora.data.preferences.PlaybackStateStore
import com.kyawzinlinn.sonora.playback.NowPlayingWidgetSync
import com.kyawzinlinn.sonora.playback.VolumeNormalizer
import com.kyawzinlinn.sonora.playback.equalizer.SonoraEqualizerManager
import com.kyawzinlinn.sonora.widget.SonoraWidgetStateStore
import com.kyawzinlinn.sonora.data.preferences.SearchHistoryRepository
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.domain.repository.LocalAudioRepository
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import com.kyawzinlinn.sonora.domain.repository.RadioRepository
import com.kyawzinlinn.sonora.playback.PlaybackController
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.scope.Scope
import org.koin.dsl.module

/**
 * Hilt still builds the Android objects (services, workers, the player), so Koin hands out the
 * very same instances: ViewModels that now live in shared code get what Hilt already made, and
 * there is only ever one of each.
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface KoinBridgeEntryPoint {
    fun musicDiscoveryRepository(): MusicDiscoveryRepository
    fun radioRepository(): RadioRepository
    fun searchHistoryRepository(): SearchHistoryRepository
    fun trackPlaybackLauncher(): TrackPlaybackLauncher
    fun playbackController(): PlaybackController
    fun libraryRepository(): LibraryRepository
    fun downloadRepository(): DownloadRepository
    fun localAudioRepository(): LocalAudioRepository
    fun homeFeedCache(): HomeFeedCache
    fun lyricsRepository(): LyricsRepository
    fun equalizerManager(): SonoraEqualizerManager
    fun userPreferencesRepository(): UserPreferencesRepository
    fun okHttpTransport(): OkHttpTransport
    fun youTubeAuthManager(): com.kyawzinlinn.sonora.data.auth.YouTubeAuthManager
    fun accountLibraryRepository(): com.kyawzinlinn.sonora.data.auth.AccountLibraryRepository
    fun sponsorBlockRepository(): com.kyawzinlinn.sonora.data.sponsorblock.SponsorBlockRepository
}

private fun Scope.hilt(): KoinBridgeEntryPoint =
    EntryPointAccessors.fromApplication(androidContext(), KoinBridgeEntryPoint::class.java)

private val hiltBridgeModule = module {
    single<MusicDiscoveryRepository> { hilt().musicDiscoveryRepository() }
    single<RadioRepository> { hilt().radioRepository() }
    single<SearchHistoryRepository> { hilt().searchHistoryRepository() }
    single<TrackPlaybackLauncher> { hilt().trackPlaybackLauncher() }
    single<PlaybackController> { hilt().playbackController() }
    single<LibraryRepository> { hilt().libraryRepository() }
    single<DownloadRepository> { hilt().downloadRepository() }
    single { hilt().youTubeAuthManager() }
    single { hilt().accountLibraryRepository() }
    single<com.kyawzinlinn.sonora.data.sponsorblock.SponsorBlockRepository> { hilt().sponsorBlockRepository() }
    single<LocalAudioRepository> { hilt().localAudioRepository() }
    single<HomeFeedCache> { hilt().homeFeedCache() }
    single<LyricsRepository> { hilt().lyricsRepository() }
    single<VolumeNormalizer> { VolumeNormalizer { enabled -> hilt().equalizerManager().setNormalizeVolume(enabled) } }
    single<NowPlayingWidgetSync> {
        val context = androidContext()
        NowPlayingWidgetSync { snapshot, liked -> SonoraWidgetStateStore.sync(context, snapshot, liked) }
    }
    single { PlaybackStateStore(FileTextStore(androidContext().filesDir.absolutePath)) }
    single<UserPreferencesRepository> { hilt().userPreferencesRepository() }
    single<HttpTransport> { hilt().okHttpTransport() }
}

/** Starts Koin; call from `Application.onCreate` after Hilt has been set up. */
fun Application.startSonoraKoin() {
    startKoin {
        androidContext(this@startSonoraKoin)
        modules(hiltBridgeModule, sharedViewModelModule)
    }
}
