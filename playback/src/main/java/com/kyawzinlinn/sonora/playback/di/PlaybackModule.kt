package com.kyawzinlinn.sonora.playback.di

import com.kyawzinlinn.sonora.playback.Media3PlaybackController
import com.kyawzinlinn.sonora.playback.PlaybackController
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class PlaybackModule {
    @Binds
    @Singleton
    abstract fun bindPlaybackController(impl: Media3PlaybackController): PlaybackController
}
