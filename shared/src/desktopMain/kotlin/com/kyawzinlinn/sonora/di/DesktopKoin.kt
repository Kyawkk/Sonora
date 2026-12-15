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
import com.kyawzinlinn.sonora.data.preferences.desktopPreferencesPath
import org.koin.core.Koin
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module
import java.io.File

private fun appFolder(): File = File(System.getProperty("user.home"), ".sonora").apply { mkdirs() }

/** Desktop's storage and network. Playback and downloads are added in the playback stage. */
fun desktopPlatformModule(): Module = module {
    single<HttpTransport> { KtorHttpTransport() }
    single<SonoraDatabase> { buildSonoraDatabase(sonoraDatabaseBuilder(), androidx.sqlite.driver.bundled.BundledSQLiteDriver()) }
    single<DataStore<Preferences>>(StorageNames.SETTINGS_STORE) {
        createPreferencesDataStore(desktopPreferencesPath(PreferencesFiles.SETTINGS))
    }
    single<DataStore<Preferences>>(StorageNames.SEARCH_HISTORY_STORE) {
        createPreferencesDataStore(desktopPreferencesPath(PreferencesFiles.SEARCH_HISTORY))
    }
    single<DataStore<Preferences>>(StorageNames.RADIO_STORE) {
        createPreferencesDataStore(desktopPreferencesPath(PreferencesFiles.RADIO))
    }
    single<TextFileStore>(StorageNames.HOME_CACHE_FILES) {
        FileTextStore(File(appFolder(), "home_cache").absolutePath)
    }
    single<TextFileStore>(StorageNames.APP_FILES) { FileTextStore(appFolder().absolutePath) }
    single<NetworkStatus> { NetworkStatus { false } }
}

/** Starts Koin for the desktop app; [extra] modules add playback and anything platform-specific. */
fun startSonoraKoinDesktop(vararg extra: Module): Koin = startKoin {
    modules(sharedDataModule, desktopPlatformModule(), desktopPlaybackModule(), sharedViewModelModule, *extra)
}.koin
