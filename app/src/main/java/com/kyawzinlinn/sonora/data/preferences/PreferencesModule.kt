package com.kyawzinlinn.sonora.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.kyawzinlinn.sonora.data.radio.RadioRepositoryImpl
import com.kyawzinlinn.sonora.domain.repository.RadioRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Singleton

/**
 * Builds the shared preference repositories. The files live where Android's old
 * `preferencesDataStore` delegate kept them (`files/datastore/<name>.preferences_pb`), so
 * existing settings, search history and liked radio stations carry over.
 */
@Module
@InstallIn(SingletonComponent::class)
object PreferencesModule {

    private fun store(context: Context, name: String): DataStore<Preferences> {
        val file = File(context.applicationContext.filesDir, "datastore/$name.preferences_pb")
        return createPreferencesDataStore(file.absolutePath)
    }

    @Provides
    @Singleton
    fun provideUserPreferencesRepository(
        @ApplicationContext context: Context,
    ): UserPreferencesRepository = AppPreferencesRepository(store(context, PreferencesFiles.SETTINGS))

    @Provides
    @Singleton
    fun provideSearchHistoryRepository(
        @ApplicationContext context: Context,
        json: Json,
    ): SearchHistoryRepository =
        DataStoreSearchHistoryRepository(store(context, PreferencesFiles.SEARCH_HISTORY), json)

    @Provides
    @Singleton
    fun provideRadioRepository(
        @ApplicationContext context: Context,
    ): RadioRepository = RadioRepositoryImpl(store(context, PreferencesFiles.RADIO))
}
