package com.kyawzinlinn.sonora.data.network

import com.kyawzinlinn.sonora.data.lyrics.LrclibLyricsRepository
import com.kyawzinlinn.sonora.data.lyrics.LyricsRepository
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.data.radio.RadioRepositoryImpl
import com.kyawzinlinn.sonora.data.sponsorblock.SponsorBlockRepository
import com.kyawzinlinn.sonora.data.sponsorblock.SponsorBlockRepositoryImpl
import com.kyawzinlinn.sonora.playback.StreamHeadersHolder
import kotlinx.coroutines.flow.first
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import com.kyawzinlinn.sonora.domain.repository.RadioRepository
import dagger.Binds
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
    ): MusicDiscoveryRepository = InnerTubeMusicDiscoveryRepository(transport, json, streamHeaders, clientLocale)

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
    fun provideSponsorBlockRepository(
        transport: OkHttpTransport,
        json: Json,
    ): SponsorBlockRepository = SponsorBlockRepositoryImpl(transport, json)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DiscoveryBindsModule {

    @Binds
    @Singleton
    abstract fun bindRadioRepository(
        impl: RadioRepositoryImpl,
    ): RadioRepository
}
