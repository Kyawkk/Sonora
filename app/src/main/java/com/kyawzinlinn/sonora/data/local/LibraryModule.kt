package com.kyawzinlinn.sonora.data.local

import com.kyawzinlinn.sonora.data.download.DownloadRepositoryImpl
import com.kyawzinlinn.sonora.data.localaudio.LocalAudioRepositoryImpl
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.domain.repository.LocalAudioRepository
import com.kyawzinlinn.sonora.playback.MediaLibraryBrowseProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class LibraryBindsModule {

    @Binds
    @Singleton
    abstract fun bindLibraryRepository(impl: LibraryRepositoryImpl): LibraryRepository

    @Binds
    @Singleton
    abstract fun bindDownloadRepository(impl: DownloadRepositoryImpl): DownloadRepository

    @Binds
    @Singleton
    abstract fun bindLocalAudioRepository(impl: LocalAudioRepositoryImpl): LocalAudioRepository

    @Binds
    @Singleton
    abstract fun bindMediaLibraryBrowseProvider(
        impl: SonoraMediaLibraryBrowseProvider,
    ): MediaLibraryBrowseProvider
}
