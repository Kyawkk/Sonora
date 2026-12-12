package com.kyawzinlinn.sonora.data.radio

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kyawzinlinn.sonora.domain.model.RadioStation
import com.kyawzinlinn.sonora.domain.repository.RadioRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.radioDataStore: DataStore<Preferences> by preferencesDataStore(name = "sonora_radio")

@Singleton
class RadioRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : RadioRepository {

    private val likedIdsKey = stringSetPreferencesKey("liked_radio_ids")

    override fun observeStations(): Flow<List<RadioStation>> = context.radioDataStore.data
        .map { prefs -> prefs[likedIdsKey].orEmpty() }
        .distinctUntilChanged()
        .map { likedIds ->
            curatedRadioStations
                .map { it.copy(isLiked = it.id in likedIds) }
                .sortedByDescending { it.isLiked }
        }
        .flowOn(Dispatchers.Default)

    override suspend fun toggleLike(stationId: String) {
        context.radioDataStore.edit { prefs ->
            val current = prefs[likedIdsKey].orEmpty().toMutableSet()
            if (!current.add(stationId)) {
                current.remove(stationId)
            }
            prefs[likedIdsKey] = current
        }
    }
}
