package com.kyawzinlinn.sonora.data.preferences

import com.kyawzinlinn.sonora.common.runCatchingCancellable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

interface SearchHistoryRepository {
    val history: Flow<List<String>>
    suspend fun addQuery(query: String)
    suspend fun removeQuery(query: String)
    suspend fun clear()
}

class DataStoreSearchHistoryRepository(
    private val dataStore: DataStore<Preferences>,
    private val json: Json,
) : SearchHistoryRepository {

    private val historyKey = stringPreferencesKey("queries_json")

    override val history: Flow<List<String>> = dataStore.data.map { prefs ->
        val raw = prefs[historyKey] ?: return@map emptyList()
        runCatchingCancellable { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    override suspend fun addQuery(query: String) {
        val normalized = query.trim()
        if (normalized.isEmpty()) return
        dataStore.edit { prefs ->
            val current = prefs[historyKey]
                ?.let { runCatchingCancellable { json.decodeFromString<List<String>>(it) }.getOrNull() }
                .orEmpty()
            val updated = listOf(normalized) + current.filterNot { it.equals(normalized, ignoreCase = true) }
            prefs[historyKey] = json.encodeToString(updated.take(MAX_HISTORY_ITEMS))
        }
    }

    override suspend fun removeQuery(query: String) {
        dataStore.edit { prefs ->
            val current = prefs[historyKey]
                ?.let { runCatchingCancellable { json.decodeFromString<List<String>>(it) }.getOrNull() }
                .orEmpty()
            val updated = current.filterNot { it == query }
            prefs[historyKey] = json.encodeToString(updated)
        }
    }

    override suspend fun clear() {
        dataStore.edit { it.remove(historyKey) }
    }

    private companion object {
        const val MAX_HISTORY_ITEMS = 30
    }
}
