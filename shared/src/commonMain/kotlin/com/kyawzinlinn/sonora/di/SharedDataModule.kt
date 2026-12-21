package com.kyawzinlinn.sonora.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.kyawzinlinn.sonora.common.TextFileStore
import com.kyawzinlinn.sonora.data.local.HomeFeedCache
import com.kyawzinlinn.sonora.data.local.LibraryRepositoryImpl
import com.kyawzinlinn.sonora.data.local.SonoraDatabase
import com.kyawzinlinn.sonora.data.lyrics.LrclibLyricsRepository
import com.kyawzinlinn.sonora.data.lyrics.OfflineLyricsStore
import com.kyawzinlinn.sonora.data.lyrics.LyricsRepository
import com.kyawzinlinn.sonora.data.network.ContentLocale
import com.kyawzinlinn.sonora.data.auth.YouTubeAuthManager
import com.kyawzinlinn.sonora.data.freemusic.FreeMusicDiscoveryRepository
import com.kyawzinlinn.sonora.data.freemusic.InternetArchiveSource
import com.kyawzinlinn.sonora.data.network.InnerTubeMusicDiscoveryRepository
import com.kyawzinlinn.sonora.data.network.StreamHeaderSink
import com.kyawzinlinn.sonora.data.preferences.AppPreferencesRepository
import com.kyawzinlinn.sonora.data.preferences.DataStoreSearchHistoryRepository
import com.kyawzinlinn.sonora.data.preferences.PlaybackStateStore
import com.kyawzinlinn.sonora.data.preferences.PreferencesFiles
import com.kyawzinlinn.sonora.data.preferences.SearchHistoryRepository
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.data.radio.RadioRepositoryImpl
import com.kyawzinlinn.sonora.data.sponsorblock.SponsorBlockRepository
import com.kyawzinlinn.sonora.data.sponsorblock.SponsorBlockRepositoryImpl
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import com.kyawzinlinn.sonora.domain.repository.RadioRepository
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import com.kyawzinlinn.sonora.data.update.SharedUpdateTracker
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Names a platform uses to hand over its storage (see the iOS and Desktop platform modules). */
object StorageNames {
    val SETTINGS_STORE = named(PreferencesFiles.SETTINGS)
    val SEARCH_HISTORY_STORE = named(PreferencesFiles.SEARCH_HISTORY)
    val RADIO_STORE = named(PreferencesFiles.RADIO)
    val HOME_CACHE_FILES = named("home_cache_files")
    val APP_FILES = named("app_files")
}

/**
 * The data layer as plain shared code, for the platforms that don't use Hilt (iOS, Desktop).
 * A platform module must provide: `HttpTransport`, `SonoraDatabase`, the three
 * `DataStore<Preferences>` and two `TextFileStore`s named in [StorageNames], `NetworkStatus`,
 * and (optionally) `PlaybackController`, `DownloadRepository`, `LocalAudioRepository`.
 */
/** Version shown and compared by the update check on Desktop and iOS. */
const val APP_VERSION = "1.0.4"

val sharedDataModule = module {
    single {
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }
    }
    single { YouTubeAuthManager(get<TextFileStore>(StorageNames.APP_FILES)) }
    single {
        com.kyawzinlinn.sonora.data.auth.AccountLibraryRepository(
            authManager = get(),
            discoveryRepository = get(),
            store = get<TextFileStore>(StorageNames.HOME_CACHE_FILES),
            json = get(),
        )
    }
    single<MusicDiscoveryRepository> {
        FreeMusicDiscoveryRepository(
            delegate = InnerTubeMusicDiscoveryRepository(get(), get(), getOrNull<StreamHeaderSink>(), getOrNull<ContentLocale>(), get()),
            source = InternetArchiveSource(get(), get()),
        )
    }
    single<LyricsRepository> {
        val preferences = get<UserPreferencesRepository>()
        LrclibLyricsRepository(
            transport = get(),
            json = get(),
            discovery = get<MusicDiscoveryRepository>(),
            geniusEnabled = { preferences.preferences.first().geniusLyricsEnabled },
            offlineStore = getOrNull<OfflineLyricsStore>(),
        )
    }
    single<SponsorBlockRepository> { SponsorBlockRepositoryImpl(get(), get()) }

    single { SharedUpdateTracker(get(), get(), get<UserPreferencesRepository>(), APP_VERSION) }
    single { get<SonoraDatabase>().libraryDao() }
    single<LibraryRepository> { LibraryRepositoryImpl(get()) }

    single<UserPreferencesRepository> {
        AppPreferencesRepository(get<DataStore<Preferences>>(StorageNames.SETTINGS_STORE))
    }
    single<SearchHistoryRepository> {
        DataStoreSearchHistoryRepository(get<DataStore<Preferences>>(StorageNames.SEARCH_HISTORY_STORE), get())
    }
    single<RadioRepository> { RadioRepositoryImpl(get<DataStore<Preferences>>(StorageNames.RADIO_STORE)) }

    single { HomeFeedCache(get<TextFileStore>(StorageNames.HOME_CACHE_FILES)) }
    single { PlaybackStateStore(get<TextFileStore>(StorageNames.APP_FILES)) }

    single {
        TrackPlaybackLauncher(
            discoveryRepository = get(),
            playbackController = get(),
            downloadRepository = getOrNull(),
            localAudioRepository = getOrNull(),
            libraryRepository = get(),
            userPreferencesRepository = get(),
            networkStatus = getOrNull(),
            authManager = getOrNull(),
        )
    }
}
