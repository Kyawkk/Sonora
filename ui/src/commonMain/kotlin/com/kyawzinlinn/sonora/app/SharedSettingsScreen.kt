package com.kyawzinlinn.sonora.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_history_cleared
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_search_history_cleared
import com.kyawzinlinn.sonora.data.preferences.AppPreferences
import com.kyawzinlinn.sonora.data.preferences.SearchHistoryRepository
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.feature.settings.LocalSettingsPlatform
import com.kyawzinlinn.sonora.feature.settings.SettingsActions
import com.kyawzinlinn.sonora.feature.settings.SettingsContent
import com.kyawzinlinn.sonora.feature.settings.SettingsPlatform
import com.kyawzinlinn.sonora.feature.settings.SettingsSwitchRow
import com.kyawzinlinn.sonora.feature.settings.platformSupportsFloatingLyrics
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_lyrics_overlay
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_lyrics_overlay_desc
import com.kyawzinlinn.sonora.feature.settings.SharedUpdatesPage
import com.kyawzinlinn.sonora.feature.settings.sharedUpdatesSummary
import com.kyawzinlinn.sonora.data.update.SharedUpdateState
import com.kyawzinlinn.sonora.data.update.SharedUpdateTracker
import com.kyawzinlinn.sonora.feature.settings.platformDefaultRegion
import com.kyawzinlinn.sonora.ui.components.LocalToaster
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.mp.KoinPlatform

/** App version shown on Desktop and iOS. */
private const val SONORA_VERSION = com.kyawzinlinn.sonora.di.APP_VERSION

/**
 * Settings for Desktop and iOS: the same pages as Android. Rows that need Android-only features
 * (overlay lyrics, APK updates, equalizer, device sync, backup files) are left out here.
 */
@Composable
fun SharedSettingsScreen(repository: UserPreferencesRepository, modifier: Modifier = Modifier) {
    val state by remember { repository.preferences }.collectAsState(AppPreferences())
    val scope = rememberCoroutineScope()
    val koin = remember { KoinPlatform.getKoin() }
    val library = remember { koin.getOrNull<LibraryRepository>() }
    val searchHistory = remember { koin.getOrNull<SearchHistoryRepository>() }
    val toast = LocalToaster.current
    val historyCleared = stringResource(Res.string.settings_history_cleared)
    val searchCleared = stringResource(Res.string.settings_search_history_cleared)

    val actions = remember(repository, library, searchHistory, toast, historyCleared, searchCleared) {
        SettingsActions(
            onThemeModeSelected = { scope.launch { repository.setThemeMode(it) } },
            onDynamicColorChanged = { scope.launch { repository.setUseDynamicColor(it) } },
            onPureBlackChanged = { scope.launch { repository.setUsePureBlack(it) } },
            onOfflineModeChanged = { scope.launch { repository.setOfflineMode(it) } },
            onSponsorBlockChanged = { scope.launch { repository.setSponsorBlockEnabled(it) } },
            onCrossfadeSecondsSelected = { scope.launch { repository.setCrossfadeSeconds(it) } },
            onLyricsTextPercentSelected = { scope.launch { repository.setLyricsTextPercent(it) } },
            onLyricsOverlayChanged = { scope.launch { repository.setLyricsOverlayEnabled(it) } },
            onGeniusLyricsChanged = { scope.launch { repository.setGeniusLyricsEnabled(it) } },
            onNormalizeVolumeChanged = { scope.launch { repository.setNormalizeVolume(it) } },
            onAutoplayRadioChanged = { scope.launch { repository.setAutoplayRadio(it) } },
            onResumeLastSessionChanged = { scope.launch { repository.setResumeLastSession(it) } },
            onAutoDownloadLikedChanged = { scope.launch { repository.setAutoDownloadLiked(it) } },
            onAutoDownloadWifiOnlyChanged = { scope.launch { repository.setAutoDownloadWifiOnly(it) } },
            onAudioQualitySelected = { scope.launch { repository.setAudioQuality(it) } },
            onMobileAudioQualitySelected = { scope.launch { repository.setMobileAudioQuality(it) } },
            onDownloadQualitySelected = { scope.launch { repository.setDownloadQuality(it) } },
            onShowAudioQualityBadgeChanged = { scope.launch { repository.setShowAudioQualityBadge(it) } },
            onContentRegionSelected = { scope.launch { repository.setContentRegion(it) } },
            onContentLanguageSelected = { scope.launch { repository.setContentLanguage(it) } },
            onPauseHistoryChanged = { scope.launch { repository.setPauseHistory(it) } },
            onClearListeningHistory = {
                scope.launch {
                    library?.clearListeningHistory()
                    toast(historyCleared)
                }
            },
            onClearSearchHistory = {
                scope.launch {
                    searchHistory?.clear()
                    toast(searchCleared)
                }
            },
            onShowMessage = toast,
        )
    }
    val tracker = remember { koin.getOrNull<SharedUpdateTracker>() }
    val update by (tracker?.state ?: remember { kotlinx.coroutines.flow.MutableStateFlow(SharedUpdateState(currentVersion = SONORA_VERSION)) }).collectAsState()
    val floatingLyrics = platformSupportsFloatingLyrics()
    val platform = if (tracker == null) {
        SettingsPlatform(playbackExtras = floatingLyricsExtras(floatingLyrics))
    } else {
        SettingsPlatform(
            playbackExtras = floatingLyricsExtras(floatingLyrics),
            updatesPage = {
                SharedUpdatesPage(
                    update = update,
                    tracker = tracker,
                    autoCheck = state.autoCheckUpdates,
                    onAutoCheckChanged = { scope.launch { repository.setAutoCheckUpdates(it) } },
                )
            },
        )
    }
    CompositionLocalProvider(LocalSettingsPlatform provides platform) {
        SettingsContent(
            state = state,
            actions = actions,
            automaticRegion = platformDefaultRegion(),
            versionName = SONORA_VERSION,
            updatesSummary = if (tracker != null) sharedUpdatesSummary(update) else null,
            modifier = modifier,
        )
    }
}

/** Desktop only: the switch for the floating lyrics window. */
private fun floatingLyricsExtras(supported: Boolean): @Composable androidx.compose.foundation.layout.ColumnScope.(AppPreferences, SettingsActions) -> Unit =
    { state, actions ->
        if (supported) {
            SettingsSwitchRow(
                title = stringResource(Res.string.settings_lyrics_overlay),
                subtitle = stringResource(Res.string.settings_lyrics_overlay_desc),
                checked = state.lyricsOverlayEnabled,
                onCheckedChange = actions.onLyricsOverlayChanged,
            )
        }
    }
