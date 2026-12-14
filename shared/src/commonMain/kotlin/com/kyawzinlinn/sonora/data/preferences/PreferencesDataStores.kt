package com.kyawzinlinn.sonora.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toPath

/** File names of the app's three preference stores (the same on every platform). */
object PreferencesFiles {
    const val SETTINGS = "sonora_settings"
    const val SEARCH_HISTORY = "sonora_search_history"
    const val RADIO = "sonora_radio"
}

/** Opens the preferences file at [path]. Create each store once; DataStore forbids two for one file. */
fun createPreferencesDataStore(path: String): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(produceFile = { path.toPath() })
