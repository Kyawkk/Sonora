package com.kyawzinlinn.sonora.data.radio

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.kyawzinlinn.sonora.domain.model.RadioStation
import com.kyawzinlinn.sonora.domain.repository.RadioRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class RadioRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : RadioRepository {

    private val likedIdsKey = stringSetPreferencesKey("liked_radio_ids")

    override fun observeStations(): Flow<List<RadioStation>> = dataStore.data
        .map { prefs -> prefs[likedIdsKey].orEmpty() }
        .distinctUntilChanged()
        .map { likedIds ->
            curatedRadioStations
                .map { it.copy(isLiked = it.id in likedIds) }
                .sortedByDescending { it.isLiked }
        }
        .flowOn(Dispatchers.Default)

    override suspend fun toggleLike(stationId: String) {
        dataStore.edit { prefs ->
            val current = prefs[likedIdsKey].orEmpty().toMutableSet()
            if (!current.add(stationId)) {
                current.remove(stationId)
            }
            prefs[likedIdsKey] = current
        }
    }
}
