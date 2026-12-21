package com.kyawzinlinn.sonora.data.network

import android.content.Context
import android.net.ConnectivityManager
import com.kyawzinlinn.sonora.common.NetworkStatus
import com.kyawzinlinn.sonora.common.runCatchingCancellable
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.domain.repository.LocalAudioRepository
import com.kyawzinlinn.sonora.playback.PlaybackController
import dagger.hilt.android.qualifiers.ApplicationContext
import com.kyawzinlinn.sonora.data.local.OfflineArtworkStore
import com.kyawzinlinn.sonora.data.lyrics.LrclibLyricsRepository
import com.kyawzinlinn.sonora.data.lyrics.LyricsRepository
import com.kyawzinlinn.sonora.data.lyrics.OfflineLyricsStore
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.data.sponsorblock.SponsorBlockRepository
import com.kyawzinlinn.sonora.data.sponsorblock.SponsorBlockRepositoryImpl
import com.kyawzinlinn.sonora.playback.StreamHeadersHolder
import kotlinx.coroutines.flow.first
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkProvidesModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .callTimeout(25, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun provideYouTubeAuthManager(
        @ApplicationContext context: Context,
    ): com.kyawzinlinn.sonora.data.auth.YouTubeAuthManager =
        com.kyawzinlinn.sonora.data.auth.YouTubeAuthManager(
            com.kyawzinlinn.sonora.common.FileTextStore(context.filesDir.absolutePath),
        )

    @Provides
    @Singleton
    fun provideAccountLibraryRepository(
        authManager: com.kyawzinlinn.sonora.data.auth.YouTubeAuthManager,
        discovery: MusicDiscoveryRepository,
        json: Json,
        @ApplicationContext context: Context,
    ): com.kyawzinlinn.sonora.data.auth.AccountLibraryRepository =
        com.kyawzinlinn.sonora.data.auth.AccountLibraryRepository(
            authManager = authManager,
            discoveryRepository = discovery,
            store = com.kyawzinlinn.sonora.common.FileTextStore(context.filesDir.absolutePath),
            json = json,
        )

    @Provides
    @Singleton
    fun provideMusicDiscoveryRepository(
        transport: OkHttpTransport,
        json: Json,
        streamHeaders: StreamHeadersHolder,
        clientLocale: InnerTubeClientLocale,
        authManager: com.kyawzinlinn.sonora.data.auth.YouTubeAuthManager,
    ): MusicDiscoveryRepository = com.kyawzinlinn.sonora.data.freemusic.FreeMusicDiscoveryRepository(
        delegate = InnerTubeMusicDiscoveryRepository(transport, json, streamHeaders, clientLocale, authManager),
        source = com.kyawzinlinn.sonora.data.freemusic.InternetArchiveSource(transport, json),
    )

    @Provides
    @Singleton
    fun provideOfflineArtworkStore(
        @ApplicationContext context: Context,
    ): OfflineArtworkStore = OfflineArtworkStore(
        artworkDir = java.io.File(context.filesDir, "artwork").absolutePath,
    )

    @Provides
    @Singleton
    fun provideOfflineLyricsStore(
        @ApplicationContext context: Context,
        json: Json,
    ): OfflineLyricsStore = OfflineLyricsStore(
        lyricsDir = java.io.File(context.filesDir, "lyrics").absolutePath,
        json = json,
    )

    @Provides
    @Singleton
    fun provideLyricsRepository(
        transport: OkHttpTransport,
        json: Json,
        discovery: MusicDiscoveryRepository,
        preferences: UserPreferencesRepository,
        offlineStore: OfflineLyricsStore,
    ): LyricsRepository = LrclibLyricsRepository(
        transport = transport,
        json = json,
        discovery = discovery,
        geniusEnabled = { preferences.preferences.first().geniusLyricsEnabled },
        offlineStore = offlineStore,
    )

    @Provides
    @Singleton
    fun provideNetworkStatus(@ApplicationContext context: Context): NetworkStatus = NetworkStatus {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        runCatchingCancellable { cm?.isActiveNetworkMetered }.getOrNull() ?: false
    }

    @Provides
    @Singleton
    fun provideTrackPlaybackLauncher(
        discovery: MusicDiscoveryRepository,
        controller: PlaybackController,
        downloads: DownloadRepository,
        localAudio: LocalAudioRepository,
        library: LibraryRepository,
        preferences: UserPreferencesRepository,
        networkStatus: NetworkStatus,
        authManager: com.kyawzinlinn.sonora.data.auth.YouTubeAuthManager,
    ): TrackPlaybackLauncher = TrackPlaybackLauncher(
        discoveryRepository = discovery,
        playbackController = controller,
        downloadRepository = downloads,
        localAudioRepository = localAudio,
        libraryRepository = library,
        userPreferencesRepository = preferences,
        networkStatus = networkStatus,
        authManager = authManager,
    )

    @Provides
    @Singleton
    fun provideSponsorBlockRepository(
        transport: OkHttpTransport,
        json: Json,
    ): SponsorBlockRepository = SponsorBlockRepositoryImpl(transport, json)
}
