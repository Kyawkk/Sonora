package com.kyawzinlinn.sonora.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.kyawzinlinn.sonora.common.FileTextStore
import com.kyawzinlinn.sonora.common.NetworkStatus
import com.kyawzinlinn.sonora.common.TextFileStore
import com.kyawzinlinn.sonora.data.local.SonoraDatabase
import com.kyawzinlinn.sonora.data.local.buildSonoraDatabase
import com.kyawzinlinn.sonora.data.local.sonoraDatabaseBuilder
import com.kyawzinlinn.sonora.data.network.HttpTransport
import com.kyawzinlinn.sonora.data.network.KtorHttpTransport
import com.kyawzinlinn.sonora.data.preferences.PreferencesFiles
import com.kyawzinlinn.sonora.data.preferences.createPreferencesDataStore
import com.kyawzinlinn.sonora.data.preferences.iosDocumentsDirectory
import com.kyawzinlinn.sonora.data.preferences.iosPreferencesPath
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module

/** iOS's storage and network. Playback and downloads are added in the playback stage. */
fun iosPlatformModule(): Module = module {
    single<HttpTransport> { KtorHttpTransport() }
    single<SonoraDatabase> { buildSonoraDatabase(sonoraDatabaseBuilder(), androidx.sqlite.driver.bundled.BundledSQLiteDriver()) }
    single<DataStore<Preferences>>(StorageNames.SETTINGS_STORE) {
        createPreferencesDataStore(iosPreferencesPath(PreferencesFiles.SETTINGS))
    }
    single<DataStore<Preferences>>(StorageNames.SEARCH_HISTORY_STORE) {
        createPreferencesDataStore(iosPreferencesPath(PreferencesFiles.SEARCH_HISTORY))
    }
    single<DataStore<Preferences>>(StorageNames.RADIO_STORE) {
        createPreferencesDataStore(iosPreferencesPath(PreferencesFiles.RADIO))
    }
    single<TextFileStore>(StorageNames.HOME_CACHE_FILES) { FileTextStore(iosDocumentsDirectory() + "/home_cache") }
    single<TextFileStore>(StorageNames.APP_FILES) { FileTextStore(iosDocumentsDirectory()) }
    single<NetworkStatus> { NetworkStatus { false } }
}

/** Called from Swift at launch; [extra] modules add playback and anything platform-specific. */
fun startSonoraKoinIos(vararg extra: Module): Koin = startKoin {
    modules(sharedDataModule, iosPlatformModule(), iosPlaybackModule(), sharedViewModelModule, *extra)
}.koin
