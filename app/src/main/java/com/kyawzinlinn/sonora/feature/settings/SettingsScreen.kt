package com.kyawzinlinn.sonora.feature.settings

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.common.AppLocale
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraAnimatedListItem
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraPillTab
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraTheme
import com.kyawzinlinn.sonora.core.designsystem.theme.ThemeModeConfig
import com.kyawzinlinn.sonora.data.local.entity.DownloadStatus
import com.kyawzinlinn.sonora.data.preferences.AppPreferences
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import com.kyawzinlinn.sonora.domain.repository.DownloadItem
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

/** The Settings home and the pages it opens. */
internal enum class SettingsPage { ROOT, APPEARANCE, PLAYBACK, QUALITY, STORAGE, REGION, PRIVACY, DATA, ABOUT }

/** Everything the settings pages can do, so the pages stay plain composables. */
internal class SettingsActions(
    val onThemeModeSelected: (ThemeModeConfig) -> Unit = {},
    val onDynamicColorChanged: (Boolean) -> Unit = {},
    val onPureBlackChanged: (Boolean) -> Unit = {},
    val onOfflineModeChanged: (Boolean) -> Unit = {},
    val onSponsorBlockChanged: (Boolean) -> Unit = {},
    val onCrossfadeSecondsSelected: (Int) -> Unit = {},
    val onNormalizeVolumeChanged: (Boolean) -> Unit = {},
    val onAutoplayRadioChanged: (Boolean) -> Unit = {},
    val onResumeLastSessionChanged: (Boolean) -> Unit = {},
    val onAutoDownloadLikedChanged: (Boolean) -> Unit = {},
    val onAutoDownloadWifiOnlyChanged: (Boolean) -> Unit = {},
    val onAudioQualitySelected: (AudioQualityConfig) -> Unit = {},
    val onMobileAudioQualitySelected: (AudioQualityConfig) -> Unit = {},
    val onDownloadQualitySelected: (AudioQualityConfig) -> Unit = {},
    val onShowAudioQualityBadgeChanged: (Boolean) -> Unit = {},
    val onContentRegionSelected: (String?) -> Unit = {},
    val onContentLanguageSelected: (String?) -> Unit = {},
    val onPauseHistoryChanged: (Boolean) -> Unit = {},
    val onClearListeningHistory: () -> Unit = {},
    val onClearSearchHistory: () -> Unit = {},
    val onRemoveDownload: (String) -> Unit = {},
    val onClearCache: () -> Unit = {},
    val onClearDownloads: () -> Unit = {},
    val onShowMessage: (String) -> Unit = {},
    val onEqualizerClick: () -> Unit = {},
    val onBackupClick: () -> Unit = {},
    val onRestoreClick: () -> Unit = {},
    val onLocalSyncClick: () -> Unit = {},
)

@Composable
fun SettingsScreen(
    onEqualizerClick: () -> Unit,
    onLocalSyncClick: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(message) {
        val msg = message
        if (msg != null) {
            onShowMessage(msg)
            viewModel.clearMessage()
        }
    }

    val backupSaved = stringResource(R.string.settings_backup_saved)
    val backupFailed = stringResource(R.string.settings_backup_failed)
    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val jsonText = viewModel.generateBackupJson() ?: return@launch
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                        it.write(jsonText)
                    }
                    onShowMessage(backupSaved)
                }.onFailure {
                    onShowMessage(backupFailed)
                }
            }
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let(viewModel::restoreFromJson)
        }
    }

    val actions = remember(viewModel, context, onEqualizerClick, onLocalSyncClick, onShowMessage) {
        SettingsActions(
            onThemeModeSelected = viewModel::onThemeModeSelected,
            onDynamicColorChanged = viewModel::onDynamicColorChanged,
            onPureBlackChanged = viewModel::onPureBlackChanged,
            onOfflineModeChanged = viewModel::onOfflineModeChanged,
            onSponsorBlockChanged = viewModel::onSponsorBlockChanged,
            onCrossfadeSecondsSelected = viewModel::onCrossfadeSecondsSelected,
            onNormalizeVolumeChanged = viewModel::onNormalizeVolumeChanged,
            onAutoplayRadioChanged = viewModel::onAutoplayRadioChanged,
            onResumeLastSessionChanged = viewModel::onResumeLastSessionChanged,
            onAutoDownloadLikedChanged = viewModel::onAutoDownloadLikedChanged,
            onAutoDownloadWifiOnlyChanged = viewModel::onAutoDownloadWifiOnlyChanged,
            onAudioQualitySelected = viewModel::onAudioQualitySelected,
            onMobileAudioQualitySelected = viewModel::onMobileAudioQualitySelected,
            onDownloadQualitySelected = viewModel::onDownloadQualitySelected,
            onShowAudioQualityBadgeChanged = viewModel::onShowAudioQualityBadgeChanged,
            onContentRegionSelected = viewModel::onContentRegionSelected,
            onContentLanguageSelected = { tag ->
                // One setting for both: YouTube Music content and the app's own language.
                viewModel.onContentLanguageSelected(tag)
                if (AppLocale.apply(context, tag)) context.findActivity()?.recreate()
            },
            onPauseHistoryChanged = viewModel::onPauseHistoryChanged,
            onClearListeningHistory = viewModel::clearListeningHistory,
            onClearSearchHistory = viewModel::clearSearchHistory,
            onRemoveDownload = viewModel::removeDownload,
            onClearCache = viewModel::clearCache,
            onClearDownloads = viewModel::clearAllDownloads,
            onShowMessage = onShowMessage,
            onEqualizerClick = onEqualizerClick,
            onBackupClick = { backupLauncher.launch("sonora_backup.json") },
            onRestoreClick = { restoreLauncher.launch(arrayOf("application/json")) },
            onLocalSyncClick = onLocalSyncClick,
        )
    }

    SettingsContent(
        state = state,
        actions = actions,
        storageStats = storageStats,
        downloads = downloads,
        automaticRegion = viewModel.automaticRegion,
        modifier = modifier,
    )
}

@Composable
internal fun SettingsContent(
    state: AppPreferences,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
    storageStats: StorageStats = StorageStats(),
    downloads: List<DownloadItem> = emptyList(),
    automaticRegion: String = "US",
) {
    var page by rememberSaveable { mutableStateOf(SettingsPage.ROOT) }
    BackHandler(enabled = page != SettingsPage.ROOT) { page = SettingsPage.ROOT }

    AnimatedContent(
        targetState = page,
        transitionSpec = {
            val forward = targetState != SettingsPage.ROOT
            val duration = SonoraMotion.MEDIUM_DURATION_MS
            val enter = slideInHorizontally(tween(duration, easing = SonoraMotion.StandardEasing)) { w ->
                if (forward) w / 4 else -w / 4
            } + fadeIn(tween(duration / 2, delayMillis = duration / 4))
            val exit = slideOutHorizontally(tween(duration, easing = SonoraMotion.StandardEasing)) { w ->
                if (forward) -w / 4 else w / 4
            } + fadeOut(tween(duration / 3))
            enter togetherWith exit
        },
        label = "settingsPage",
        modifier = modifier.fillMaxSize(),
    ) { current ->
        when (current) {
            SettingsPage.ROOT -> SettingsRoot(
                state = state,
                storageStats = storageStats,
                downloadCount = downloads.size,
                automaticRegion = automaticRegion,
                onOpen = { page = it },
            )
            else -> SettingsSubPage(
                title = stringResource(current.titleRes()),
                onBack = { page = SettingsPage.ROOT },
            ) {
                when (current) {
                    SettingsPage.APPEARANCE -> AppearancePage(state, actions)
                    SettingsPage.PLAYBACK -> PlaybackPage(state, actions)
                    SettingsPage.QUALITY -> QualityPage(state, actions)
                    SettingsPage.STORAGE -> StoragePage(state, actions, storageStats, downloads)
                    SettingsPage.REGION -> RegionPage(state, actions, automaticRegion)
                    SettingsPage.PRIVACY -> PrivacyPage(state, actions)
                    SettingsPage.DATA -> DataPage(actions)
                    SettingsPage.ABOUT -> AboutPage(actions)
                    SettingsPage.ROOT -> Unit
                }
            }
        }
    }
}

private fun SettingsPage.titleRes(): Int = when (this) {
    SettingsPage.ROOT -> R.string.settings_title
    SettingsPage.APPEARANCE -> R.string.settings_appearance_section
    SettingsPage.PLAYBACK -> R.string.settings_group_playback
    SettingsPage.QUALITY -> R.string.settings_audio_quality
    SettingsPage.STORAGE -> R.string.settings_group_storage
    SettingsPage.REGION -> R.string.settings_group_region
    SettingsPage.PRIVACY -> R.string.settings_group_privacy
    SettingsPage.DATA -> R.string.settings_data_sync_section
    SettingsPage.ABOUT -> R.string.artist_about
}

// ---------------------------------------------------------------------------------------------
// Settings home: one row per group, each with a live summary of its current values.
// ---------------------------------------------------------------------------------------------

@Composable
private fun SettingsRoot(
    state: AppPreferences,
    storageStats: StorageStats,
    downloadCount: Int,
    automaticRegion: String,
    onOpen: (SettingsPage) -> Unit,
) {
    val context = LocalContext.current
    SettingsScrollColumn {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
        )

        val themeLabel = stringResource(
            when (state.themeMode) {
                ThemeModeConfig.SYSTEM -> R.string.settings_theme_system
                ThemeModeConfig.LIGHT -> R.string.settings_theme_light
                ThemeModeConfig.DARK -> R.string.settings_theme_dark
            },
        )
        val on = stringResource(R.string.settings_on)
        val off = stringResource(R.string.settings_off)

        SettingsGroupCard {
            SettingsGroupRow(
                icon = Icons.Rounded.Palette,
                title = stringResource(R.string.settings_appearance_section),
                summary = listOfNotNull(
                    themeLabel,
                    stringResource(R.string.settings_pure_black).takeIf { state.usePureBlack },
                ).joinToString(" · "),
                onClick = { onOpen(SettingsPage.APPEARANCE) },
            )
            SettingsGroupRow(
                icon = Icons.Rounded.PlayCircle,
                title = stringResource(R.string.settings_group_playback),
                summary = listOf(
                    stringResource(R.string.settings_summary_autoplay, if (state.autoplayRadio) on else off),
                    if (state.crossfadeSeconds == 0) {
                        stringResource(R.string.settings_summary_gapless)
                    } else {
                        stringResource(R.string.settings_summary_crossfade, state.crossfadeSeconds)
                    },
                ).joinToString(" · "),
                onClick = { onOpen(SettingsPage.PLAYBACK) },
            )
            SettingsGroupRow(
                icon = Icons.Rounded.HighQuality,
                title = stringResource(R.string.settings_audio_quality),
                summary = stringResource(
                    R.string.settings_summary_quality,
                    qualityLabel(state.audioQuality),
                    qualityLabel(state.mobileAudioQuality),
                    qualityLabel(state.downloadQuality),
                ),
                onClick = { onOpen(SettingsPage.QUALITY) },
            )
            SettingsGroupRow(
                icon = Icons.Rounded.Download,
                title = stringResource(R.string.settings_group_storage),
                summary = stringResource(
                    R.string.settings_summary_storage,
                    downloadCount.coerceAtLeast(storageStats.downloadCount),
                    storageStats.formattedDownloads(context),
                ),
                onClick = { onOpen(SettingsPage.STORAGE) },
            )
        }

        SettingsGroupCard {
            SettingsGroupRow(
                icon = Icons.Rounded.Language,
                title = stringResource(R.string.settings_group_region),
                summary = listOf(
                    regionLabel(state.contentRegion, automaticRegion),
                    languageLabel(state.contentLanguage),
                ).joinToString(" · "),
                onClick = { onOpen(SettingsPage.REGION) },
            )
            SettingsGroupRow(
                icon = Icons.Rounded.PrivacyTip,
                title = stringResource(R.string.settings_group_privacy),
                summary = stringResource(
                    if (state.pauseHistory) R.string.settings_summary_history_paused else R.string.settings_summary_history_on,
                ),
                onClick = { onOpen(SettingsPage.PRIVACY) },
            )
            SettingsGroupRow(
                icon = Icons.Rounded.Sync,
                title = stringResource(R.string.settings_data_sync_section),
                summary = stringResource(R.string.settings_summary_data),
                onClick = { onOpen(SettingsPage.DATA) },
            )
            SettingsGroupRow(
                icon = Icons.Rounded.Info,
                title = stringResource(R.string.artist_about),
                summary = stringResource(R.string.settings_summary_about),
                onClick = { onOpen(SettingsPage.ABOUT) },
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Pages
// ---------------------------------------------------------------------------------------------

@Composable
private fun ColumnScope.AppearancePage(state: AppPreferences, actions: SettingsActions) {
    ChoiceRow(
        title = stringResource(R.string.settings_theme_mode),
        options = listOf(
            ThemeModeConfig.SYSTEM to stringResource(R.string.settings_theme_system),
            ThemeModeConfig.LIGHT to stringResource(R.string.settings_theme_light),
            ThemeModeConfig.DARK to stringResource(R.string.settings_theme_dark),
        ),
        selected = state.themeMode,
        onSelect = actions.onThemeModeSelected,
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_dynamic_color),
            subtitle = stringResource(R.string.settings_dynamic_color_desc),
            checked = state.useDynamicColor,
            onCheckedChange = actions.onDynamicColorChanged,
        )
    }
    SettingsSwitchRow(
        title = stringResource(R.string.settings_pure_black),
        subtitle = stringResource(R.string.settings_pure_black_desc),
        checked = state.usePureBlack,
        onCheckedChange = actions.onPureBlackChanged,
    )
}

@Composable
private fun ColumnScope.PlaybackPage(state: AppPreferences, actions: SettingsActions) {
    SettingsSwitchRow(
        title = stringResource(R.string.settings_autoplay_radio),
        subtitle = stringResource(R.string.settings_autoplay_radio_desc),
        checked = state.autoplayRadio,
        onCheckedChange = actions.onAutoplayRadioChanged,
    )
    SettingsSwitchRow(
        title = stringResource(R.string.settings_resume_session),
        subtitle = stringResource(R.string.settings_resume_session_desc),
        checked = state.resumeLastSession,
        onCheckedChange = actions.onResumeLastSessionChanged,
    )
    ChoiceRow(
        title = stringResource(R.string.settings_crossfade),
        options = listOf(0, 3, 5, 8).map { seconds ->
            seconds to if (seconds == 0) stringResource(R.string.settings_crossfade_off) else "${seconds}s"
        },
        selected = state.crossfadeSeconds,
        onSelect = actions.onCrossfadeSecondsSelected,
    )
    SettingsSwitchRow(
        title = stringResource(R.string.settings_normalize_volume),
        subtitle = stringResource(R.string.settings_normalize_volume_desc),
        checked = state.normalizeVolume,
        onCheckedChange = actions.onNormalizeVolumeChanged,
    )
    SettingsSwitchRow(
        title = stringResource(R.string.settings_sponsorblock),
        subtitle = stringResource(R.string.settings_sponsorblock_desc),
        checked = state.sponsorBlockEnabled,
        onCheckedChange = actions.onSponsorBlockChanged,
    )
    SettingsSwitchRow(
        title = stringResource(R.string.settings_offline_mode),
        subtitle = stringResource(R.string.settings_offline_mode_desc),
        checked = state.offlineMode,
        onCheckedChange = actions.onOfflineModeChanged,
    )
    SettingsNavRow(
        title = stringResource(R.string.equalizer_title),
        onClick = actions.onEqualizerClick,
    )
}

@Composable
private fun ColumnScope.QualityPage(state: AppPreferences, actions: SettingsActions) {
    val qualities = AudioQualityConfig.entries.map { it to qualityLabel(it) }
    ChoiceRow(
        title = stringResource(R.string.settings_quality_wifi),
        options = qualities,
        selected = state.audioQuality,
        onSelect = actions.onAudioQualitySelected,
    )
    ChoiceRow(
        title = stringResource(R.string.settings_quality_mobile),
        subtitle = stringResource(R.string.settings_quality_mobile_desc),
        options = qualities,
        selected = state.mobileAudioQuality,
        onSelect = actions.onMobileAudioQualitySelected,
    )
    ChoiceRow(
        title = stringResource(R.string.settings_quality_download),
        subtitle = stringResource(R.string.settings_quality_download_desc),
        options = qualities,
        selected = state.downloadQuality,
        onSelect = actions.onDownloadQualitySelected,
    )
    SettingsSwitchRow(
        title = stringResource(R.string.settings_show_audio_quality_badge),
        checked = state.showAudioQualityBadge,
        onCheckedChange = actions.onShowAudioQualityBadgeChanged,
    )
    FooterNote(stringResource(R.string.settings_quality_note))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColumnScope.StoragePage(
    state: AppPreferences,
    actions: SettingsActions,
    storageStats: StorageStats,
    downloads: List<DownloadItem>,
) {
    val context = LocalContext.current
    var showDownloadsSheet by remember { mutableStateOf(false) }
    var showClearDownloadsConfirm by remember { mutableStateOf(false) }

    SettingsSwitchRow(
        title = stringResource(R.string.settings_auto_download_liked),
        subtitle = stringResource(R.string.settings_auto_download_liked_desc),
        checked = state.autoDownloadLiked,
        onCheckedChange = actions.onAutoDownloadLikedChanged,
    )
    AnimatedVisibility(visible = state.autoDownloadLiked) {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_auto_download_wifi_only),
            checked = state.autoDownloadWifiOnly,
            onCheckedChange = actions.onAutoDownloadWifiOnlyChanged,
        )
    }
    SettingsNavRow(
        title = stringResource(R.string.settings_downloaded_tracks_title),
        subtitle = stringResource(
            R.string.settings_summary_storage,
            downloads.size.coerceAtLeast(storageStats.downloadCount),
            storageStats.formattedDownloads(context),
        ),
        onClick = { showDownloadsSheet = true },
    )
    SettingsNavRow(
        title = stringResource(R.string.settings_clear_cache_title),
        subtitle = stringResource(R.string.settings_clear_cache_desc, storageStats.formattedCache(context)),
        onClick = actions.onClearCache,
        showChevron = false,
    )

    if (showDownloadsSheet) {
        DownloadsSheet(
            downloads = downloads,
            storageStats = storageStats,
            onRemoveDownload = actions.onRemoveDownload,
            onClearAll = { showClearDownloadsConfirm = true },
            onDismiss = { showDownloadsSheet = false },
        )
    }

    if (showClearDownloadsConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.settings_remove_all_downloads_title),
            text = stringResource(R.string.settings_remove_all_downloads_body, downloads.size),
            confirmLabel = stringResource(R.string.action_clear_all),
            onConfirm = {
                showClearDownloadsConfirm = false
                showDownloadsSheet = false
                actions.onClearDownloads()
            },
            onDismiss = { showClearDownloadsConfirm = false },
        )
    }
}

@Composable
private fun ColumnScope.RegionPage(state: AppPreferences, actions: SettingsActions, automaticRegion: String) {
    var picker by remember { mutableStateOf<String?>(null) }

    SettingsNavRow(
        title = stringResource(R.string.settings_content_region),
        subtitle = regionLabel(state.contentRegion, automaticRegion),
        onClick = { picker = "region" },
    )
    SettingsNavRow(
        title = stringResource(R.string.settings_content_language),
        subtitle = languageLabel(state.contentLanguage),
        onClick = { picker = "language" },
    )
    FooterNote(stringResource(R.string.settings_region_note))

    when (picker) {
        "region" -> OptionPickerDialog(
            title = stringResource(R.string.settings_content_region),
            options = listOf<String?>(null) + CONTENT_REGIONS,
            selected = state.contentRegion,
            label = { regionLabel(it, automaticRegion) },
            onSelect = {
                actions.onContentRegionSelected(it)
                picker = null
            },
            onDismiss = { picker = null },
        )
        "language" -> OptionPickerDialog(
            title = stringResource(R.string.settings_content_language),
            options = listOf<String?>(null) + CONTENT_LANGUAGES,
            selected = state.contentLanguage,
            label = { languageLabel(it) },
            onSelect = {
                actions.onContentLanguageSelected(it)
                picker = null
            },
            onDismiss = { picker = null },
        )
    }
}

@Composable
private fun ColumnScope.PrivacyPage(state: AppPreferences, actions: SettingsActions) {
    var confirmClearHistory by remember { mutableStateOf(false) }

    SettingsSwitchRow(
        title = stringResource(R.string.settings_pause_history),
        subtitle = stringResource(R.string.settings_pause_history_desc),
        checked = state.pauseHistory,
        onCheckedChange = actions.onPauseHistoryChanged,
    )
    SettingsNavRow(
        title = stringResource(R.string.settings_clear_history),
        subtitle = stringResource(R.string.settings_clear_history_desc),
        onClick = { confirmClearHistory = true },
        showChevron = false,
    )
    SettingsNavRow(
        title = stringResource(R.string.settings_clear_search_history),
        onClick = actions.onClearSearchHistory,
        showChevron = false,
    )

    if (confirmClearHistory) {
        ConfirmDialog(
            title = stringResource(R.string.settings_clear_history_confirm_title),
            text = stringResource(R.string.settings_clear_history_confirm_body),
            confirmLabel = stringResource(R.string.settings_clear),
            onConfirm = {
                confirmClearHistory = false
                actions.onClearListeningHistory()
            },
            onDismiss = { confirmClearHistory = false },
        )
    }
}

@Composable
private fun ColumnScope.DataPage(actions: SettingsActions) {
    SettingsNavRow(title = stringResource(R.string.settings_backup_library), onClick = actions.onBackupClick)
    SettingsNavRow(title = stringResource(R.string.settings_restore_library), onClick = actions.onRestoreClick)
    SettingsNavRow(title = stringResource(R.string.settings_local_sync), onClick = actions.onLocalSyncClick)
}

@Composable
private fun ColumnScope.AboutPage(actions: SettingsActions) {
    val context = LocalContext.current
    var showLicensesDialog by remember { mutableStateOf(false) }
    val copied = stringResource(R.string.settings_diagnostics_copied)

    SettingsNavRow(
        title = stringResource(R.string.settings_licenses),
        onClick = { showLicensesDialog = true },
    )
    SettingsNavRow(
        title = stringResource(R.string.settings_copy_diagnostics),
        onClick = {
            val info = "Sonora v1.0 | Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) | ${Build.MANUFACTURER} ${Build.MODEL}"
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Sonora Diagnostics", info))
            actions.onShowMessage(copied)
        },
        showChevron = false,
    )

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = { Text(stringResource(R.string.settings_licenses_title)) },
            text = {
                Text(
                    text = stringResource(R.string.settings_licenses_intro) + "\n\n" +
                        "• Jetpack Compose & Material 3 (Apache 2.0)\n" +
                        "• AndroidX Media3 / ExoPlayer (Apache 2.0)\n" +
                        "• AndroidX Room, Hilt & WorkManager (Apache 2.0)\n" +
                        "• Coil Image Loading (Apache 2.0)\n" +
                        "• OkHttp & Kotlinx Serialization (Apache 2.0)\n" +
                        "• Haze Backdrop Blur (Apache 2.0)",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Building blocks
// ---------------------------------------------------------------------------------------------

/** Centred, width-limited scrolling column that clears the mini player. */
@Composable
private fun SettingsScrollColumn(content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = SonoraSpacing.contentMaxWidth)
                .fillMaxWidth()
                .padding(
                    top = SonoraSpacing.sm,
                    bottom = SonoraSpacing.lg + LocalMiniPlayerBottomPadding.current,
                ),
            content = content,
        )
    }
}

@Composable
private fun SettingsSubPage(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    SettingsScrollColumn {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.xs, vertical = SonoraSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                )
            }
            Spacer(modifier = Modifier.width(SonoraSpacing.xs))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(modifier = Modifier.height(SonoraSpacing.xs))
        content()
    }
}

/** Rounded container that groups a few rows on the Settings home. */
@Composable
private fun SettingsGroupCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = SonoraShapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
    ) {
        Column(modifier = Modifier.padding(vertical = SonoraSpacing.xxs), content = content)
    }
}

@Composable
private fun SettingsGroupRow(
    icon: ImageVector,
    title: String,
    summary: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(SonoraShapes.medium)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(SonoraSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (summary.isNotBlank()) {
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    showChevron: Boolean = true,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(modifier = Modifier.width(SonoraSpacing.sm))
        // The whole row toggles; the switch only mirrors the state.
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** A titled row of pill chips for picking one value. */
@Composable
private fun <T> ChoiceRow(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    subtitle: String? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(SonoraSpacing.xs))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
        ) {
            options.forEach { (value, label) ->
                SonoraPillTab(
                    label = label,
                    selected = value == selected,
                    onClick = { onSelect(value) },
                )
            }
        }
    }
}

@Composable
private fun FooterNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
    )
}

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/** A dialog with a scrollable list of radio options (region, language). */
@Composable
private fun OptionPickerDialog(
    title: String,
    options: List<String?>,
    selected: String?,
    label: @Composable (String?) -> String,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp)) {
                items(options, key = { it ?: "auto" }) { option ->
                    val isSelected = option == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(SonoraShapes.medium)
                            .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(option) })
                            .padding(vertical = SonoraSpacing.xxs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = isSelected, onClick = null)
                        Spacer(modifier = Modifier.width(SonoraSpacing.sm))
                        Text(
                            text = label(option),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(vertical = SonoraSpacing.xs),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DownloadsSheet(
    downloads: List<DownloadItem>,
    storageStats: StorageStats,
    onRemoveDownload: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.md)
                .padding(bottom = SonoraSpacing.lg),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_downloaded_tracks_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(
                            R.string.settings_summary_storage,
                            downloads.size,
                            storageStats.formattedDownloads(context),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (downloads.isNotEmpty()) {
                    TextButton(onClick = onClearAll) {
                        Text(stringResource(R.string.action_clear_all))
                    }
                }
            }
            Spacer(modifier = Modifier.height(SonoraSpacing.sm))
            if (downloads.isEmpty()) {
                Text(
                    text = stringResource(R.string.settings_no_downloads),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = SonoraSpacing.lg),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                ) {
                    itemsIndexed(downloads, key = { _, it -> it.song.id }) { index, item ->
                        SonoraAnimatedListItem(index = index, modifier = Modifier.animateItem()) {
                            DownloadRow(item = item, onRemove = { onRemoveDownload(item.song.id) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadRow(item: DownloadItem, onRemove: () -> Unit) {
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = SonoraSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArtworkThumbnail(
            imageUrl = item.song.artworkUrl,
            contentDescription = item.song.title,
            size = 48.dp,
        )
        Spacer(modifier = Modifier.width(SonoraSpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.song.title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val size = remember(item.localFilePath, item.status) {
                item.localFilePath?.let { File(it).takeIf(File::exists)?.length() } ?: 0L
            }
            val statusText = when (item.status) {
                DownloadStatus.QUEUED -> stringResource(R.string.download_status_queued)
                DownloadStatus.DOWNLOADING -> stringResource(R.string.download_status_downloading, item.progressPercent)
                DownloadStatus.COMPLETED -> if (size > 0L) {
                    "${item.song.artist} • ${Formatter.formatShortFileSize(context, size)}"
                } else {
                    "${item.song.artist} • ${stringResource(R.string.download_status_completed)}"
                }
                DownloadStatus.FAILED -> "${item.song.artist} • ${stringResource(R.string.download_status_failed)}"
                DownloadStatus.CANCELLED -> "${item.song.artist} • ${stringResource(R.string.download_status_cancelled)}"
            }
            Text(
                text = statusText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.status == DownloadStatus.DOWNLOADING) {
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { (item.progressPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        IconButton(onClick = onRemove) {
            Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.settings_remove_download),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Labels
// ---------------------------------------------------------------------------------------------

@Composable
private fun qualityLabel(quality: AudioQualityConfig): String = stringResource(
    when (quality) {
        AudioQualityConfig.LOW -> R.string.settings_audio_quality_low
        AudioQualityConfig.MEDIUM -> R.string.settings_audio_quality_medium
        AudioQualityConfig.HIGH -> R.string.settings_audio_quality_high
    },
)

/** "Automatic (Vietnam)" or the country's name in the device language. */
@Composable
private fun regionLabel(region: String?, automaticRegion: String): String =
    if (region == null) {
        stringResource(R.string.settings_automatic_value, countryName(automaticRegion))
    } else {
        countryName(region)
    }

/** "Device language" or the language's own name ("한국어", "Tiếng Việt"). */
@Composable
private fun languageLabel(language: String?): String =
    if (language == null) {
        stringResource(R.string.settings_device_language)
    } else {
        val locale = Locale.forLanguageTag(language)
        locale.getDisplayName(locale).replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }

private fun countryName(code: String): String =
    runCatching { Locale.Builder().setRegion(code).build().displayCountry }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }
        ?: code

/** Regions offered in Settings (YouTube Music "gl" codes). */
private val CONTENT_REGIONS = listOf(
    "US", "GB", "CA", "AU", "IN", "KR", "JP", "VN", "TH", "MM", "ID", "PH", "MY", "SG",
    "TW", "HK", "BR", "MX", "ES", "FR", "DE", "IT", "NL", "TR", "SA", "AE", "NG", "ZA",
)

/** Languages offered in Settings (YouTube Music "hl" codes). */
private val CONTENT_LANGUAGES = listOf(
    "en", "en-GB", "ko", "ja", "vi", "th", "my", "hi", "id", "ms", "fil",
    "zh-CN", "zh-TW", "es", "pt-BR", "fr", "de", "it", "tr", "ar",
)

@Preview(showBackground = true)
@Composable
private fun SettingsContentPreview() {
    SonoraTheme(useDynamicColor = false) {
        Surface {
            SettingsContent(
                state = AppPreferences(themeMode = ThemeModeConfig.DARK, usePureBlack = true),
                actions = SettingsActions(),
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
