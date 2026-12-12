package com.kyawzinlinn.sonora.data.network

import com.kyawzinlinn.sonora.data.radio.RadioRepositoryImpl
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
}

@Module
@InstallIn(SingletonComponent::class)
abstract class DiscoveryBindsModule {

    @Binds
    @Singleton
    abstract fun bindMusicDiscoveryRepository(
        impl: InnerTubeMusicDiscoveryRepository,
    ): MusicDiscoveryRepository

    @Binds
    @Singleton
    abstract fun bindRadioRepository(
        impl: RadioRepositoryImpl,
    ): RadioRepository
}
