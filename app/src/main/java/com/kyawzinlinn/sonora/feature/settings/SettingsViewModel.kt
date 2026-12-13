package com.kyawzinlinn.sonora.feature.settings

import com.kyawzinlinn.sonora.common.AppText
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.data.network.InnerTubeClientLocale
import com.kyawzinlinn.sonora.data.preferences.SearchHistoryRepository
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import android.content.Context
import android.text.format.Formatter
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kyawzinlinn.sonora.core.designsystem.theme.ThemeModeConfig
import com.kyawzinlinn.sonora.data.importexport.LibraryBackupManager
import com.kyawzinlinn.sonora.data.preferences.AppPreferences
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.data.update.ApkDownloadState
import com.kyawzinlinn.sonora.data.update.ReleaseInfo
import com.kyawzinlinn.sonora.data.update.UpdateRepository
import com.kyawzinlinn.sonora.data.update.UpdateState
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import com.kyawzinlinn.sonora.domain.repository.DownloadItem
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class StorageStats(
    val downloadedBytes: Long = 0L,
    val cacheBytes: Long = 0L,
    val downloadCount: Int = 0,
) {
    fun formattedDownloads(context: Context): String = Formatter.formatShortFileSize(context, downloadedBytes)
    fun formattedCache(context: Context): String = Formatter.formatShortFileSize(context, cacheBytes)
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val backupManager: LibraryBackupManager? = null,
    private val downloadRepository: DownloadRepository? = null,
    @ApplicationContext private val appContext: Context? = null,
    private val libraryRepository: LibraryRepository? = null,
    private val searchHistoryRepository: SearchHistoryRepository? = null,
    private val clientLocale: InnerTubeClientLocale? = null,
    private val updateRepository: UpdateRepository? = null,
    private val session: com.kyawzinlinn.sonora.data.account.YouTubeMusicSession? = null,
    private val discoveryRepository: com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository? = null,
) : ViewModel() {

    /** Who is signed in to YouTube Music (nobody unless the user chose to). */
    val accountState: StateFlow<com.kyawzinlinn.sonora.data.account.AccountState> =
        (session?.state ?: flowOf(com.kyawzinlinn.sonora.data.account.AccountState()))
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = session?.state?.value ?: com.kyawzinlinn.sonora.data.account.AccountState(),
            )

    /** Called with the cookies from the sign-in page; true when they hold a usable session. */
    fun onYouTubeSignedIn(cookies: String): Boolean {
        val account = session ?: return false
        if (!account.signIn(cookies)) return false
        viewModelScope.launch {
            val profile = (discoveryRepository?.getAccountProfile() as? com.kyawzinlinn.sonora.domain.model.AppResult.Success)?.data
            if (profile != null) account.setProfile(profile.name, profile.handle, profile.avatarUrl)
        }
        return true
    }

    fun onYouTubeSignOut() {
        session?.signOut()
    }


    /** Installed version, available releases and the result of the last check. */
    val updateState: StateFlow<UpdateState> = (updateRepository?.state ?: flowOf(UpdateState()))
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = updateRepository?.state?.value ?: UpdateState(),
        )

    val apkState: StateFlow<ApkDownloadState> = (updateRepository?.apkState ?: flowOf(ApkDownloadState.Idle))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ApkDownloadState.Idle)

    fun onDownloadUpdate(release: ReleaseInfo) { updateRepository?.downloadApk(release) }

    fun onCancelUpdateDownload() { updateRepository?.cancelDownload() }

    fun installUpdateIntent(): android.content.Intent? =
        (apkState.value as? ApkDownloadState.Ready)?.let { updateRepository?.installIntent(it.file) }

    fun onCheckForUpdates() {
        val repo = updateRepository ?: return
        viewModelScope.launch { repo.check() }
    }

    fun onAutoCheckUpdatesChanged(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoCheckUpdates(enabled) }
    }

    /** Region YouTube Music gets when the setting is "Automatic", e.g. "VN". */
    val automaticRegion: String = clientLocale?.automaticRegion ?: InnerTubeClientLocale.defaultGl()

    val uiState: StateFlow<AppPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppPreferences(),
        )

    private val _storageStats = MutableStateFlow(StorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val downloads: StateFlow<List<DownloadItem>> = (downloadRepository?.observeDownloads() ?: flowOf(emptyList()))
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    init {
        updateRepository?.let { repo -> viewModelScope.launch { repo.maybeAutoCheck() } }
        refreshStorageStats()
        downloadRepository?.let { repo ->
            viewModelScope.launch {
                repo.observeDownloads().collect {
                    refreshStorageStats()
                }
            }
        }
    }

    fun refreshStorageStats() {
        val ctx = appContext ?: return
        viewModelScope.launch {
            val stats = withContext(Dispatchers.IO) {
                val downloadsDir = File(ctx.filesDir, "downloads")
                val downloadedBytes = folderSize(downloadsDir)
                val cacheBytes = folderSize(ctx.cacheDir)
                val count = downloadsDir.listFiles()?.count { it.isFile } ?: 0
                StorageStats(
                    downloadedBytes = downloadedBytes,
                    cacheBytes = cacheBytes,
                    downloadCount = count,
                )
            }
            _storageStats.value = stats
        }
    }

    private fun folderSize(dir: File): Long {
        if (!dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.listFiles()?.sumOf { folderSize(it) } ?: 0L
    }

    fun onThemeModeSelected(mode: ThemeModeConfig) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun onDynamicColorChanged(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setUseDynamicColor(enabled)
        }
    }

    fun onPureBlackChanged(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setUsePureBlack(enabled)
        }
    }

    fun onOfflineModeChanged(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setOfflineMode(enabled)
        }
    }

    fun onSponsorBlockChanged(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setSponsorBlockEnabled(enabled)
        }
    }

    fun onCrossfadeSecondsSelected(seconds: Int) {
        viewModelScope.launch {
            preferencesRepository.setCrossfadeSeconds(seconds)
        }
    }

    fun onAutoDownloadLikedChanged(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoDownloadLiked(enabled) }
    }

    fun onAutoDownloadWifiOnlyChanged(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoDownloadWifiOnly(enabled) }
    }

    fun onNormalizeVolumeChanged(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNormalizeVolume(enabled)
        }
    }

    fun onAudioQualitySelected(quality: AudioQualityConfig) {
        viewModelScope.launch {
            preferencesRepository.setAudioQuality(quality)
        }
    }

    fun onShowAudioQualityBadgeChanged(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setShowAudioQualityBadge(enabled)
        }
    }

    fun onMobileAudioQualitySelected(quality: AudioQualityConfig) {
        viewModelScope.launch { preferencesRepository.setMobileAudioQuality(quality) }
    }

    fun onDownloadQualitySelected(quality: AudioQualityConfig) {
        viewModelScope.launch { preferencesRepository.setDownloadQuality(quality) }
    }

    /** null = automatic. */
    fun onContentRegionSelected(region: String?) {
        viewModelScope.launch { preferencesRepository.setContentRegion(region) }
    }

    /** null = follow the device language. */
    fun onContentLanguageSelected(language: String?) {
        viewModelScope.launch { preferencesRepository.setContentLanguage(language) }
    }

    fun onPauseHistoryChanged(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setPauseHistory(enabled) }
    }

    fun onGeniusLyricsChanged(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setGeniusLyricsEnabled(enabled) }
    }

    fun onLyricsOverlayChanged(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setLyricsOverlayEnabled(enabled) }
    }

    fun onLyricsTextPercentSelected(percent: Int) {
        viewModelScope.launch { preferencesRepository.setLyricsTextPercent(percent) }
    }

    fun onAutoplayRadioChanged(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoplayRadio(enabled) }
    }

    fun onResumeLastSessionChanged(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setResumeLastSession(enabled) }
    }

    fun clearListeningHistory() {
        val repo = libraryRepository ?: return
        viewModelScope.launch {
            repo.clearListeningHistory()
            _message.value = AppText.get(R.string.settings_history_cleared)
        }
    }

    fun clearSearchHistory() {
        val repo = searchHistoryRepository ?: return
        viewModelScope.launch {
            repo.clear()
            _message.value = AppText.get(R.string.settings_search_history_cleared)
        }
    }

    fun clearCache() {
        val ctx = appContext ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                ctx.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
                com.kyawzinlinn.sonora.playback.StreamCache.clear(ctx)
            }
            refreshStorageStats()
            _message.value = AppText.get(R.string.msg_cache_cleared)
        }
    }

    fun removeDownload(trackId: String) {
        val repo = downloadRepository ?: return
        viewModelScope.launch {
            repo.cancelOrDeleteDownload(trackId)
            refreshStorageStats()
            _message.value = AppText.get(R.string.msg_download_removed)
        }
    }

    fun clearAllDownloads() {
        val repo = downloadRepository ?: return
        viewModelScope.launch {
            val items = repo.observeDownloads().first()
            items.forEach { repo.cancelOrDeleteDownload(it.song.id) }
            refreshStorageStats()
            _message.value = AppText.get(R.string.msg_all_downloads_removed)
        }
    }

    suspend fun generateBackupJson(): String? {
        val manager = backupManager ?: return null
        return when (val res = manager.exportJson()) {
            is AppResult.Success -> res.data
            is AppResult.Failure -> {
                _message.value = res.error.userMessage
                null
            }
        }
    }

    fun restoreFromJson(rawJson: String) {
        val manager = backupManager ?: return
        viewModelScope.launch {
            when (val res = manager.importJson(rawJson)) {
                is AppResult.Success -> _message.value = AppText.get(R.string.msg_restored_items, res.data)
                is AppResult.Failure -> _message.value = res.error.userMessage
            }
        }
    }

    fun clearMessage() {
        _message.value = null
    }
}
