package com.kyawzinlinn.sonora.data.preferences

import com.kyawzinlinn.sonora.common.runCatchingCancellable
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.searchHistoryDataStore: DataStore<Preferences> by preferencesDataStore(name = "sonora_search_history")

interface SearchHistoryRepository {
    val history: Flow<List<String>>
    suspend fun addQuery(query: String)
    suspend fun removeQuery(query: String)
    suspend fun clear()
}

@Singleton
class DataStoreSearchHistoryRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json,
) : SearchHistoryRepository {

    private val historyKey = stringPreferencesKey("queries_json")

    override val history: Flow<List<String>> = context.searchHistoryDataStore.data.map { prefs ->
        val raw = prefs[historyKey] ?: return@map emptyList()
        runCatchingCancellable { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    override suspend fun addQuery(query: String) {
        val normalized = query.trim()
        if (normalized.isEmpty()) return
        context.searchHistoryDataStore.edit { prefs ->
            val current = prefs[historyKey]
                ?.let { runCatchingCancellable { json.decodeFromString<List<String>>(it) }.getOrNull() }
                .orEmpty()
            val updated = listOf(normalized) + current.filterNot { it.equals(normalized, ignoreCase = true) }
            prefs[historyKey] = json.encodeToString(updated.take(MAX_HISTORY_ITEMS))
        }
    }

    override suspend fun removeQuery(query: String) {
        context.searchHistoryDataStore.edit { prefs ->
            val current = prefs[historyKey]
                ?.let { runCatchingCancellable { json.decodeFromString<List<String>>(it) }.getOrNull() }
                .orEmpty()
            val updated = current.filterNot { it == query }
            prefs[historyKey] = json.encodeToString(updated)
        }
    }

    override suspend fun clear() {
        context.searchHistoryDataStore.edit { it.remove(historyKey) }
    }

    private companion object {
        const val MAX_HISTORY_ITEMS = 30
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SearchHistoryModule {
    @Binds
    @Singleton
    abstract fun bindSearchHistoryRepository(impl: DataStoreSearchHistoryRepository): SearchHistoryRepository
}
