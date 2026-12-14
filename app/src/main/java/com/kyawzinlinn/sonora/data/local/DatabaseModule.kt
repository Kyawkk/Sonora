package com.kyawzinlinn.sonora.data.local

import android.content.Context
import androidx.work.WorkManager
import com.kyawzinlinn.sonora.data.local.dao.LibraryDao
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideSonoraDatabase(
        @ApplicationContext context: Context,
    ): SonoraDatabase = buildSonoraDatabase(sonoraDatabaseBuilder(context))

    @Provides
    @Singleton
    fun provideLibraryRepository(dao: LibraryDao): LibraryRepository = LibraryRepositoryImpl(dao)

    @Provides
    fun provideLibraryDao(database: SonoraDatabase): LibraryDao = database.libraryDao()

    @Provides
    @Singleton
    fun provideWorkManager(
        @ApplicationContext context: Context,
    ): WorkManager = WorkManager.getInstance(context)
}
