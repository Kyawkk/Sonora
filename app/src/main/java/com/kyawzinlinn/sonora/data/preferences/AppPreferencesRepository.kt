package com.kyawzinlinn.sonora.data.preferences

import com.kyawzinlinn.sonora.common.runCatchingCancellable
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kyawzinlinn.sonora.core.designsystem.theme.ThemeModeConfig
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "sonora_settings")

data class AppPreferences(
    val themeMode: ThemeModeConfig = ThemeModeConfig.DARK,
    val useDynamicColor: Boolean = false,
    val usePureBlack: Boolean = false,
    val offlineMode: Boolean = false,
    val sponsorBlockEnabled: Boolean = false,
    val crossfadeSeconds: Int = 0,
    val normalizeVolume: Boolean = false,
    val audioQuality: AudioQualityConfig = AudioQualityConfig.HIGH,
    val showAudioQualityBadge: Boolean = false,
    /** Download every liked song automatically. */
    val autoDownloadLiked: Boolean = false,
    /** Only auto-download on Wi-Fi / unmetered networks. */
    val autoDownloadWifiOnly: Boolean = true,
    /** Streaming quality on mobile data; [audioQuality] is used on Wi-Fi. */
    val mobileAudioQuality: AudioQualityConfig = AudioQualityConfig.MEDIUM,
    /** Quality used for downloaded songs. */
    val downloadQuality: AudioQualityConfig = AudioQualityConfig.HIGH,
    /** YouTube Music region (ISO country, e.g. "KR"); null = detect automatically. */
    val contentRegion: String? = null,
    /** YouTube Music language (e.g. "ko", "en"); null = follow the device. */
    val contentLanguage: String? = null,
    /** Don't add songs to listening history while true. */
    val pauseHistory: Boolean = false,
    /** Keep playing similar songs when the queue runs out. */
    val autoplayRadio: Boolean = true,
    /** Restore the last queue and position when the app opens. */
    val resumeLastSession: Boolean = true,
    /** Lyrics text size in percent (85–150). */
    val lyricsTextPercent: Int = 100,
    /** Floating lyrics bar over other apps (needs the overlay permission). */
    val lyricsOverlayEnabled: Boolean = false,
    /** Last-resort plain lyrics read from Genius (unofficial). */
    val geniusLyricsEnabled: Boolean = true,
    /** Look for a newer Sonora release on GitHub once a day. */
    val autoCheckUpdates: Boolean = true,
    /** Epoch millis of the last successful update check (0 = never). */
    val lastUpdateCheckMs: Long = 0L,
    /** Version the user chose not to be reminded about. */
    val skippedUpdateVersion: String? = null,
)

interface UserPreferencesRepository {
    val preferences: Flow<AppPreferences>
    suspend fun setThemeMode(mode: ThemeModeConfig)
    suspend fun setUseDynamicColor(enabled: Boolean)
    suspend fun setUsePureBlack(enabled: Boolean)
    suspend fun setOfflineMode(enabled: Boolean)
    suspend fun setSponsorBlockEnabled(enabled: Boolean)
    suspend fun setCrossfadeSeconds(seconds: Int)
    suspend fun setNormalizeVolume(enabled: Boolean)
    suspend fun setAudioQuality(quality: AudioQualityConfig)
    suspend fun setShowAudioQualityBadge(enabled: Boolean)
    suspend fun setAutoDownloadLiked(enabled: Boolean) {}
    suspend fun setAutoDownloadWifiOnly(enabled: Boolean) {}
    suspend fun setMobileAudioQuality(quality: AudioQualityConfig) {}
    suspend fun setDownloadQuality(quality: AudioQualityConfig) {}
    suspend fun setContentRegion(region: String?) {}
    suspend fun setContentLanguage(language: String?) {}
    suspend fun setPauseHistory(enabled: Boolean) {}
    suspend fun setAutoplayRadio(enabled: Boolean) {}
    suspend fun setResumeLastSession(enabled: Boolean) {}
    suspend fun setLyricsTextPercent(percent: Int) {}
    suspend fun setLyricsOverlayEnabled(enabled: Boolean) {}
    suspend fun setGeniusLyricsEnabled(enabled: Boolean) {}
    suspend fun setAutoCheckUpdates(enabled: Boolean) {}
    suspend fun setLastUpdateCheckMs(timeMs: Long) {}
    suspend fun setSkippedUpdateVersion(version: String?) {}
}

@Singleton
class AppPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : UserPreferencesRepository {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val USE_PURE_BLACK = booleanPreferencesKey("use_pure_black")
        val OFFLINE_MODE = booleanPreferencesKey("offline_mode")
        val SPONSOR_BLOCK = booleanPreferencesKey("sponsor_block_enabled")
        val CROSSFADE_SECONDS = intPreferencesKey("crossfade_seconds")
        val NORMALIZE_VOLUME = booleanPreferencesKey("normalize_volume")
        val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val SHOW_AUDIO_QUALITY_BADGE = booleanPreferencesKey("show_audio_quality_badge")
        val AUTO_DOWNLOAD_LIKED = booleanPreferencesKey("auto_download_liked")
        val AUTO_DOWNLOAD_WIFI_ONLY = booleanPreferencesKey("auto_download_wifi_only")
        val MOBILE_AUDIO_QUALITY = stringPreferencesKey("mobile_audio_quality")
        val DOWNLOAD_QUALITY = stringPreferencesKey("download_quality")
        val CONTENT_REGION = stringPreferencesKey("content_region")
        val CONTENT_LANGUAGE = stringPreferencesKey("content_language")
        val PAUSE_HISTORY = booleanPreferencesKey("pause_history")
        val AUTOPLAY_RADIO = booleanPreferencesKey("autoplay_radio")
        val LYRICS_TEXT_PERCENT = intPreferencesKey("lyrics_text_percent")
        val RESUME_LAST_SESSION = booleanPreferencesKey("resume_last_session")
        val LYRICS_OVERLAY = booleanPreferencesKey("lyrics_overlay")
        val GENIUS_LYRICS = booleanPreferencesKey("genius_lyrics")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val LAST_UPDATE_CHECK = longPreferencesKey("last_update_check_ms")
        val SKIPPED_UPDATE = stringPreferencesKey("skipped_update_version")
    }

    override val preferences: Flow<AppPreferences> = context.settingsDataStore.data.map { prefs ->
        val mode = prefs[Keys.THEME_MODE]?.let { raw ->
            runCatchingCancellable { ThemeModeConfig.valueOf(raw) }.getOrNull()
        } ?: ThemeModeConfig.SYSTEM
        val quality = prefs[Keys.AUDIO_QUALITY]?.let { raw ->
            runCatchingCancellable { AudioQualityConfig.valueOf(raw) }.getOrNull()
        } ?: AudioQualityConfig.HIGH

        AppPreferences(
            themeMode = mode,
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false,
            usePureBlack = prefs[Keys.USE_PURE_BLACK] ?: false,
            offlineMode = prefs[Keys.OFFLINE_MODE] ?: false,
            sponsorBlockEnabled = prefs[Keys.SPONSOR_BLOCK] ?: false,
            crossfadeSeconds = (prefs[Keys.CROSSFADE_SECONDS] ?: 0).coerceIn(0, 12),
            normalizeVolume = prefs[Keys.NORMALIZE_VOLUME] ?: false,
            audioQuality = quality,
            showAudioQualityBadge = prefs[Keys.SHOW_AUDIO_QUALITY_BADGE] ?: false,
            autoDownloadLiked = prefs[Keys.AUTO_DOWNLOAD_LIKED] ?: false,
            autoDownloadWifiOnly = prefs[Keys.AUTO_DOWNLOAD_WIFI_ONLY] ?: true,
            mobileAudioQuality = prefs[Keys.MOBILE_AUDIO_QUALITY].toQuality() ?: AudioQualityConfig.MEDIUM,
            // Before this setting existed downloads used the streaming quality.
            downloadQuality = prefs[Keys.DOWNLOAD_QUALITY].toQuality() ?: AudioQualityConfig.HIGH,
            contentRegion = prefs[Keys.CONTENT_REGION]?.takeIf { it.isNotBlank() },
            contentLanguage = prefs[Keys.CONTENT_LANGUAGE]?.takeIf { it.isNotBlank() },
            pauseHistory = prefs[Keys.PAUSE_HISTORY] ?: false,
            autoplayRadio = prefs[Keys.AUTOPLAY_RADIO] ?: true,
            resumeLastSession = prefs[Keys.RESUME_LAST_SESSION] ?: true,
            lyricsTextPercent = (prefs[Keys.LYRICS_TEXT_PERCENT] ?: 100).coerceIn(85, 150),
            lyricsOverlayEnabled = prefs[Keys.LYRICS_OVERLAY] ?: false,
            geniusLyricsEnabled = prefs[Keys.GENIUS_LYRICS] ?: true,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            lastUpdateCheckMs = prefs[Keys.LAST_UPDATE_CHECK] ?: 0L,
            skippedUpdateVersion = prefs[Keys.SKIPPED_UPDATE]?.takeIf { it.isNotBlank() },
        )
    }

    override suspend fun setThemeMode(mode: ThemeModeConfig) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    override suspend fun setUseDynamicColor(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.USE_DYNAMIC_COLOR] = enabled }
    }

    override suspend fun setUsePureBlack(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.USE_PURE_BLACK] = enabled }
    }

    override suspend fun setOfflineMode(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.OFFLINE_MODE] = enabled }
    }

    override suspend fun setSponsorBlockEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SPONSOR_BLOCK] = enabled }
    }

    override suspend fun setCrossfadeSeconds(seconds: Int) {
        context.settingsDataStore.edit { it[Keys.CROSSFADE_SECONDS] = seconds.coerceIn(0, 12) }
    }

    override suspend fun setNormalizeVolume(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.NORMALIZE_VOLUME] = enabled }
    }

    override suspend fun setAudioQuality(quality: AudioQualityConfig) {
        context.settingsDataStore.edit { it[Keys.AUDIO_QUALITY] = quality.name }
    }

    override suspend fun setAutoDownloadLiked(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_DOWNLOAD_LIKED] = enabled }
    }

    override suspend fun setAutoDownloadWifiOnly(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_DOWNLOAD_WIFI_ONLY] = enabled }
    }

    override suspend fun setMobileAudioQuality(quality: AudioQualityConfig) {
        context.settingsDataStore.edit { it[Keys.MOBILE_AUDIO_QUALITY] = quality.name }
    }

    override suspend fun setDownloadQuality(quality: AudioQualityConfig) {
        context.settingsDataStore.edit { it[Keys.DOWNLOAD_QUALITY] = quality.name }
    }

    override suspend fun setContentRegion(region: String?) {
        context.settingsDataStore.edit {
            if (region.isNullOrBlank()) it.remove(Keys.CONTENT_REGION) else it[Keys.CONTENT_REGION] = region
        }
    }

    override suspend fun setContentLanguage(language: String?) {
        context.settingsDataStore.edit {
            if (language.isNullOrBlank()) it.remove(Keys.CONTENT_LANGUAGE) else it[Keys.CONTENT_LANGUAGE] = language
        }
    }

    override suspend fun setPauseHistory(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.PAUSE_HISTORY] = enabled }
    }

    override suspend fun setAutoplayRadio(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTOPLAY_RADIO] = enabled }
    }

    override suspend fun setLyricsTextPercent(percent: Int) {
        context.settingsDataStore.edit { it[Keys.LYRICS_TEXT_PERCENT] = percent.coerceIn(85, 150) }
    }

    override suspend fun setLyricsOverlayEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.LYRICS_OVERLAY] = enabled }
    }

    override suspend fun setGeniusLyricsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.GENIUS_LYRICS] = enabled }
    }

    override suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    override suspend fun setLastUpdateCheckMs(timeMs: Long) {
        context.settingsDataStore.edit { it[Keys.LAST_UPDATE_CHECK] = timeMs }
    }

    override suspend fun setSkippedUpdateVersion(version: String?) {
        context.settingsDataStore.edit {
            if (version.isNullOrBlank()) it.remove(Keys.SKIPPED_UPDATE) else it[Keys.SKIPPED_UPDATE] = version
        }
    }

    override suspend fun setResumeLastSession(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.RESUME_LAST_SESSION] = enabled }
    }

    private fun String?.toQuality(): AudioQualityConfig? =
        this?.let { raw -> runCatchingCancellable { AudioQualityConfig.valueOf(raw) }.getOrNull() }

    override suspend fun setShowAudioQualityBadge(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHOW_AUDIO_QUALITY_BADGE] = enabled }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class PreferencesModule {
    @Binds
    @Singleton
    abstract fun bindUserPreferencesRepository(impl: AppPreferencesRepository): UserPreferencesRepository
}
