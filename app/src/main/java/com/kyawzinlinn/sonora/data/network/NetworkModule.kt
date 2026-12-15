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
import com.kyawzinlinn.sonora.data.lyrics.LrclibLyricsRepository
import com.kyawzinlinn.sonora.data.lyrics.LyricsRepository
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
    fun provideMusicDiscoveryRepository(
        transport: OkHttpTransport,
        json: Json,
        streamHeaders: StreamHeadersHolder,
        clientLocale: InnerTubeClientLocale,
    ): MusicDiscoveryRepository = com.kyawzinlinn.sonora.data.freemusic.FreeMusicDiscoveryRepository(
        delegate = InnerTubeMusicDiscoveryRepository(transport, json, streamHeaders, clientLocale),
        source = com.kyawzinlinn.sonora.data.freemusic.InternetArchiveSource(transport, json),
    )

    @Provides
    @Singleton
    fun provideLyricsRepository(
        transport: OkHttpTransport,
        json: Json,
        discovery: MusicDiscoveryRepository,
        preferences: UserPreferencesRepository,
    ): LyricsRepository = LrclibLyricsRepository(
        transport = transport,
        json = json,
        discovery = discovery,
        geniusEnabled = { preferences.preferences.first().geniusLyricsEnabled },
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
    ): TrackPlaybackLauncher = TrackPlaybackLauncher(
        discoveryRepository = discovery,
        playbackController = controller,
        downloadRepository = downloads,
        localAudioRepository = localAudio,
        libraryRepository = library,
        userPreferencesRepository = preferences,
        networkStatus = networkStatus,
    )

    @Provides
    @Singleton
    fun provideSponsorBlockRepository(
        transport: OkHttpTransport,
        json: Json,
    ): SponsorBlockRepository = SponsorBlockRepositoryImpl(transport, json)
}
