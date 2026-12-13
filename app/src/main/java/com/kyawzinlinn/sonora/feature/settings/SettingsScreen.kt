@file:OptIn(ExperimentalMaterial3Api::class)

package com.kyawzinlinn.sonora.feature.settings

import com.kyawzinlinn.sonora.ui.components.UpdateDownloadAction
import com.kyawzinlinn.sonora.data.update.ApkDownloadState
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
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
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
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
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.kyawzinlinn.sonora.ui.components.sonoraFrostedGlass
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.kyawzinlinn.sonora.ui.components.SonoraGlassSheet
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
import com.kyawzinlinn.sonora.data.update.ReleaseInfo
import com.kyawzinlinn.sonora.data.update.ReleaseNotesFormatter
import com.kyawzinlinn.sonora.data.update.Semver
import com.kyawzinlinn.sonora.data.update.UpdateState
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import com.kyawzinlinn.sonora.domain.repository.DownloadItem
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

/** The Settings home and the pages it opens. */
internal enum class SettingsPage { ROOT, APPEARANCE, PLAYBACK, QUALITY, STORAGE, REGION, PRIVACY, DATA, ACCOUNT, UPDATES, ABOUT }

/** Everything the settings pages can do, so the pages stay plain composables. */
internal class SettingsActions(
    val onThemeModeSelected: (ThemeModeConfig) -> Unit = {},
    val onDynamicColorChanged: (Boolean) -> Unit = {},
    val onPureBlackChanged: (Boolean) -> Unit = {},
    val onOfflineModeChanged: (Boolean) -> Unit = {},
    val onSponsorBlockChanged: (Boolean) -> Unit = {},
    val onCrossfadeSecondsSelected: (Int) -> Unit = {},
    val onLyricsTextPercentSelected: (Int) -> Unit = {},
    val onLyricsOverlayChanged: (Boolean) -> Unit = {},
    val onGeniusLyricsChanged: (Boolean) -> Unit = {},
    val onYouTubeSignedIn: (String) -> Boolean = { false },
    val onYouTubeSignOut: () -> Unit = {},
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
    val onCheckForUpdates: () -> Unit = {},
    val onAutoCheckUpdatesChanged: (Boolean) -> Unit = {},
    val onDownloadUpdate: (ReleaseInfo) -> Unit = {},
    val onCancelUpdateDownload: () -> Unit = {},
    val onInstallUpdate: () -> Unit = {},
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
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val apkState by viewModel.apkState.collectAsStateWithLifecycle()
    val accountState by viewModel.accountState.collectAsStateWithLifecycle()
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
            onLyricsTextPercentSelected = viewModel::onLyricsTextPercentSelected,
            onLyricsOverlayChanged = { enabled ->
                if (enabled && !android.provider.Settings.canDrawOverlays(context)) openOverlayPermission(context)
                viewModel.onLyricsOverlayChanged(enabled)
            },
            onGeniusLyricsChanged = viewModel::onGeniusLyricsChanged,
            onYouTubeSignedIn = viewModel::onYouTubeSignedIn,
            onYouTubeSignOut = viewModel::onYouTubeSignOut,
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
                if (AppLocale.apply(context, tag)) {
                    context.findActivity()?.let { activity ->
                        activity.recreate()
                        @Suppress("DEPRECATION")
                        activity.overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
                    }
                }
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
            onCheckForUpdates = viewModel::onCheckForUpdates,
            onAutoCheckUpdatesChanged = viewModel::onAutoCheckUpdatesChanged,
            onDownloadUpdate = viewModel::onDownloadUpdate,
            onCancelUpdateDownload = viewModel::onCancelUpdateDownload,
            onInstallUpdate = {
                viewModel.installUpdateIntent()?.let { runCatching { context.startActivity(it) } }
            },
        )
    }

    SettingsContent(
        state = state,
        actions = actions,
        storageStats = storageStats,
        downloads = downloads,
        automaticRegion = viewModel.automaticRegion,
        updateState = updateState,
        apkState = apkState,
        accountState = accountState,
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
    updateState: UpdateState = UpdateState(),
    apkState: ApkDownloadState = ApkDownloadState.Idle,
    accountState: com.kyawzinlinn.sonora.data.account.AccountState = com.kyawzinlinn.sonora.data.account.AccountState(),
) {
    var page by rememberSaveable { mutableStateOf(SettingsPage.ROOT) }
    var showSignIn by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = page != SettingsPage.ROOT) { page = SettingsPage.ROOT }

    val washColor = MaterialTheme.colorScheme.primary
    val washStrength = when {
        !washColor.isChromatic() -> 0f
        MaterialTheme.colorScheme.background == Color.Black -> 0.10f
        else -> 0.14f
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                if (washStrength == 0f) return@drawBehind
                val height = 360.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to washColor.copy(alpha = washStrength),
                        1f to Color.Transparent,
                        endY = height,
                    ),
                    size = size.copy(height = height.coerceAtMost(size.height)),
                )
            },
    ) {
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
        modifier = Modifier.fillMaxSize(),
    ) { current ->
        when (current) {
            SettingsPage.ROOT -> SettingsRoot(
                state = state,
                storageStats = storageStats,
                downloadCount = downloads.size,
                automaticRegion = automaticRegion,
                updateState = updateState,
                accountState = accountState,
                onOpen = { page = it },
            )
            else -> SettingsSubPage(
                title = stringResource(current.titleRes()),
                onBack = { page = SettingsPage.ROOT },
                grouped = current != SettingsPage.UPDATES && current != SettingsPage.ACCOUNT,
            ) {
                when (current) {
                    SettingsPage.APPEARANCE -> AppearancePage(state, actions)
                    SettingsPage.PLAYBACK -> PlaybackPage(state, actions)
                    SettingsPage.QUALITY -> QualityPage(state, actions)
                    SettingsPage.STORAGE -> StoragePage(state, actions, storageStats, downloads)
                    SettingsPage.REGION -> RegionPage(state, actions, automaticRegion)
                    SettingsPage.PRIVACY -> PrivacyPage(state, actions)
                    SettingsPage.DATA -> DataPage(actions)
                    SettingsPage.ACCOUNT -> AccountPage(
                        account = accountState,
                        onSignIn = { showSignIn = true },
                        onSignOut = actions.onYouTubeSignOut,
                    )
                    SettingsPage.UPDATES -> UpdatesPage(state, actions, updateState, apkState)
                    SettingsPage.ABOUT -> AboutPage(actions, updateState.currentVersion)
                    SettingsPage.ROOT -> Unit
                }
            }
        }
    }
        if (showSignIn) {
            YouTubeSignInScreen(
                onClose = { showSignIn = false },
                onCookies = actions.onYouTubeSignedIn,
            )
        }
    }
}

/** True for a real hue; greys and near-black theme colours would only tint the page dirty grey. */
private fun Color.isChromatic(): Boolean {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(toArgb(), hsv)
    return hsv[1] > 0.25f && hsv[2] > 0.2f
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
    SettingsPage.ACCOUNT -> R.string.settings_group_account
    SettingsPage.UPDATES -> R.string.settings_group_updates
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
    updateState: UpdateState,
    accountState: com.kyawzinlinn.sonora.data.account.AccountState,
    onOpen: (SettingsPage) -> Unit,
) {
    val context = LocalContext.current
    SettingsScrollColumn {
        Text(
            text = stringResource(R.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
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
                icon = Icons.Rounded.AccountCircle,
                title = stringResource(R.string.settings_group_account),
                summary = if (accountState.signedIn) {
                    stringResource(R.string.settings_summary_account_in, accountState.name ?: accountState.handle.orEmpty())
                } else {
                    stringResource(R.string.settings_summary_account_out)
                },
                onClick = { onOpen(SettingsPage.ACCOUNT) },
            )
            SettingsGroupRow(
                icon = Icons.Rounded.SystemUpdate,
                title = stringResource(R.string.settings_group_updates),
                summary = if (updateState.updateAvailable) {
                    stringResource(R.string.settings_summary_updates_available, updateState.latest?.version.orEmpty())
                } else {
                    stringResource(R.string.settings_summary_updates_current, updateState.currentVersion)
                },
                onClick = { onOpen(SettingsPage.UPDATES) },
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
    val context = LocalContext.current
    var overlayGranted by remember { mutableStateOf(android.provider.Settings.canDrawOverlays(context)) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                overlayGranted = android.provider.Settings.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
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
    ChoiceRow(
        title = stringResource(R.string.settings_lyrics_size),
        options = listOf(
            85 to stringResource(R.string.settings_lyrics_size_small),
            100 to stringResource(R.string.settings_lyrics_size_medium),
            120 to stringResource(R.string.settings_lyrics_size_large),
            140 to stringResource(R.string.settings_lyrics_size_xlarge),
        ),
        selected = state.lyricsTextPercent,
        onSelect = actions.onLyricsTextPercentSelected,
    )
    SettingsSwitchRow(
        title = stringResource(R.string.settings_genius_lyrics),
        subtitle = stringResource(R.string.settings_genius_lyrics_desc),
        checked = state.geniusLyricsEnabled,
        onCheckedChange = actions.onGeniusLyricsChanged,
    )
    SettingsSwitchRow(
        title = stringResource(R.string.settings_lyrics_overlay),
        subtitle = stringResource(R.string.settings_lyrics_overlay_desc),
        checked = state.lyricsOverlayEnabled,
        onCheckedChange = actions.onLyricsOverlayChanged,
    )
    if (state.lyricsOverlayEnabled && !overlayGranted) {
        SettingsNavRow(
            title = stringResource(R.string.settings_lyrics_overlay_grant),
            subtitle = stringResource(R.string.settings_lyrics_overlay_grant_desc),
            onClick = { openOverlayPermission(context) },
        )
    }
    if (state.lyricsOverlayEnabled && isXiaomiFamily()) {
        SettingsNavRow(
            title = stringResource(R.string.settings_lyrics_overlay_popup),
            subtitle = stringResource(R.string.settings_lyrics_overlay_popup_desc),
            onClick = { openBackgroundPopupPermission(context) },
        )
    }
    if (isXiaomiFamily()) {
        SettingsNavRow(
            title = stringResource(R.string.settings_keep_alive_autostart),
            subtitle = stringResource(R.string.settings_keep_alive_autostart_desc),
            onClick = { openXiaomiAutostart(context) },
        )
        SettingsNavRow(
            title = stringResource(R.string.settings_keep_alive_battery),
            subtitle = stringResource(R.string.settings_keep_alive_battery_desc),
            onClick = { openXiaomiBattery(context) },
        )
    }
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
    var streamCacheMb by remember { mutableStateOf(com.kyawzinlinn.sonora.playback.StreamCache.maxMb(context)) }
    ChoiceRow(
        title = stringResource(R.string.settings_stream_cache),
        options = listOf(
            0 to stringResource(R.string.settings_stream_cache_off),
            250 to "250 MB",
            1000 to "1 GB",
            2000 to "2 GB",
        ),
        selected = streamCacheMb,
        onSelect = { mb ->
            streamCacheMb = mb
            com.kyawzinlinn.sonora.playback.StreamCache.setMaxMb(context, mb)
            if (mb == 0) com.kyawzinlinn.sonora.playback.StreamCache.clear(context)
            actions.onShowMessage(context.getString(R.string.settings_stream_cache_restart))
        },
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

private enum class UpdateStatus { IDLE, CHECKING, FAILED, AVAILABLE, CURRENT }

private fun UpdateState.status(): UpdateStatus = when {
    checking -> UpdateStatus.CHECKING
    failed -> UpdateStatus.FAILED
    updateAvailable -> UpdateStatus.AVAILABLE
    checkedAtMs > 0L || releases.isNotEmpty() -> UpdateStatus.CURRENT
    else -> UpdateStatus.IDLE
}

@Composable
private fun ColumnScope.UpdatesPage(
    state: AppPreferences,
    actions: SettingsActions,
    update: UpdateState,
    apkState: ApkDownloadState,
) {
    val context = LocalContext.current
    val latest = update.latest
    val openUrl: (String) -> Unit = { url ->
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    SettingsGroupCard {
        UpdateHero(
            update = update,
            apkState = apkState,
            onCheck = actions.onCheckForUpdates,
            onDownload = {
                // No APK attached to the release: fall back to its page.
                latest?.let { if (it.apkUrl != null) actions.onDownloadUpdate(it) else openUrl(it.pageUrl) }
            },
            onCancel = actions.onCancelUpdateDownload,
            onInstall = actions.onInstallUpdate,
        )
    }
    SettingsGroupCard {
        SettingsSwitchRow(
            title = stringResource(R.string.settings_updates_auto),
            subtitle = stringResource(R.string.settings_updates_auto_desc),
            checked = state.autoCheckUpdates,
            onCheckedChange = actions.onAutoCheckUpdatesChanged,
        )
    }

    AnimatedVisibility(
        visible = update.releases.isNotEmpty(),
        enter = fadeIn(tween(SonoraMotion.MEDIUM_DURATION_MS)) + expandVertically(tween(SonoraMotion.MEDIUM_DURATION_MS)),
    ) {
        Column {
            Text(
                text = stringResource(R.string.settings_updates_notes_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(
                    start = SonoraSpacing.lg,
                    end = SonoraSpacing.md,
                    top = SonoraSpacing.md,
                    bottom = SonoraSpacing.xxs,
                ),
            )
            update.releases.forEach { release ->
                val installed = Semver.compare(release.version, update.currentVersion) == 0
                ReleaseNotesCard(
                    release = release,
                    installed = installed,
                    isLatest = release == latest,
                    initiallyExpanded = release == latest || installed,
                )
            }
        }
    }
}

@Composable
private fun UpdateHero(
    update: UpdateState,
    apkState: ApkDownloadState,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onInstall: () -> Unit,
) {
    val status = update.status()
    val latest = update.latest
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val tint = if (status == UpdateStatus.FAILED) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(targetState = status, animationSpec = tween(SonoraMotion.MEDIUM_DURATION_MS), label = "updateIcon") { st ->
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(72.dp)) {
                    if (st == UpdateStatus.CHECKING) {
                        CircularProgressIndicator(modifier = Modifier.size(30.dp), strokeWidth = 3.dp, color = tint)
                    } else {
                        Icon(
                            imageVector = when (st) {
                                UpdateStatus.AVAILABLE -> Icons.Rounded.SystemUpdate
                                UpdateStatus.FAILED -> Icons.Rounded.ErrorOutline
                                else -> Icons.Rounded.CheckCircle
                            },
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(SonoraSpacing.md))
        AnimatedContent(
            targetState = status,
            transitionSpec = { fadeIn(tween(220, delayMillis = 90)) togetherWith fadeOut(tween(90)) },
            label = "updateTitle",
        ) { st ->
            Text(
                text = when (st) {
                    UpdateStatus.CHECKING -> stringResource(R.string.settings_updates_checking)
                    UpdateStatus.FAILED -> stringResource(R.string.settings_updates_failed)
                    UpdateStatus.AVAILABLE -> stringResource(R.string.settings_updates_available, latest?.version.orEmpty())
                    UpdateStatus.CURRENT -> stringResource(R.string.settings_updates_up_to_date)
                    UpdateStatus.IDLE -> stringResource(R.string.settings_updates_check)
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(modifier = Modifier.height(SonoraSpacing.xxs))
        Text(
            text = stringResource(R.string.settings_updates_current) + " · v" + update.currentVersion +
                if (status == UpdateStatus.AVAILABLE && latest != null && latest.apkSizeBytes > 0L) {
                    " · " + Formatter.formatShortFileSize(context, latest.apkSizeBytes)
                } else {
                    ""
                },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(SonoraSpacing.md))
        if (status == UpdateStatus.AVAILABLE) {
            UpdateDownloadAction(
                version = latest?.version.orEmpty(),
                state = apkState,
                onDownload = onDownload,
                onCancel = onCancel,
                onInstall = onInstall,
                modifier = Modifier.widthIn(max = 360.dp),
            )
            if (apkState !is ApkDownloadState.Downloading) {
                Spacer(modifier = Modifier.height(SonoraSpacing.xs))
                TextButton(onClick = onCheck) { Text(stringResource(R.string.settings_updates_check)) }
            }
        } else {
            FilledTonalButton(
                onClick = onCheck,
                enabled = status != UpdateStatus.CHECKING,
                modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp),
            ) {
                Text(stringResource(R.string.settings_updates_check))
            }
        }
    }
}

@Composable
private fun ReleaseNotesCard(
    release: ReleaseInfo,
    installed: Boolean,
    isLatest: Boolean,
    initiallyExpanded: Boolean,
) {
    var expanded by rememberSaveable(release.tag) { mutableStateOf(initiallyExpanded) }
    val arrow by animateFloatAsState(if (expanded) 180f else 0f, tween(SonoraMotion.MEDIUM_DURATION_MS), label = "arrow")
    val notes = remember(release.notes, release.tag) {
        if (ReleaseNotesFormatter.hasRealNotes(release.notes, release.tag)) {
            ReleaseNotesFormatter.toPlainText(release.notes)
        } else {
            null
        }
    }
    Surface(
        shape = SonoraShapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
    ) {
        Column(modifier = Modifier.clickable { expanded = !expanded }.padding(SonoraSpacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "v${release.version}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (isLatest) ReleasePill(stringResource(R.string.settings_updates_latest_badge), MaterialTheme.colorScheme.primary)
                        if (installed) ReleasePill(stringResource(R.string.settings_updates_installed_badge), MaterialTheme.colorScheme.tertiary)
                    }
                    release.publishedAt.take(10).takeIf { it.isNotBlank() }?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(arrow),
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(SonoraMotion.MEDIUM_DURATION_MS, easing = SonoraMotion.StandardEasing)) +
                    fadeIn(tween(SonoraMotion.MEDIUM_DURATION_MS)),
                exit = shrinkVertically(tween(SonoraMotion.MEDIUM_DURATION_MS, easing = SonoraMotion.StandardEasing)) +
                    fadeOut(tween(SonoraMotion.MEDIUM_DURATION_MS / 2)),
            ) {
                Text(
                    text = notes ?: stringResource(R.string.settings_updates_no_notes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = SonoraSpacing.sm),
                )
            }
        }
    }
}

@Composable
private fun ReleasePill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
    }
}

@Composable
private fun ColumnScope.AboutPage(actions: SettingsActions, versionName: String) {
    val context = LocalContext.current
    var showLicensesDialog by remember { mutableStateOf(false) }
    val copied = stringResource(R.string.settings_diagnostics_copied)
    val openUrl: (String) -> Unit = { url ->
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    SettingsNavRow(
        title = stringResource(R.string.settings_about_developer),
        subtitle = stringResource(R.string.settings_developer_name) + " · " +
            stringResource(R.string.settings_developer_subtitle),
        onClick = { openUrl("https://github.com/Kyawkk") },
    )
    SettingsNavRow(
        title = stringResource(R.string.settings_github_repo),
        subtitle = stringResource(R.string.settings_github_repo_subtitle),
        onClick = { openUrl("https://github.com/Kyawkk/Sonora") },
    )
    SettingsNavRow(
        title = stringResource(R.string.settings_github_issues),
        subtitle = stringResource(R.string.settings_github_issues_subtitle),
        onClick = { openUrl("https://github.com/Kyawkk/Sonora/issues") },
    )
    SettingsNavRow(
        title = stringResource(R.string.settings_github_website),
        subtitle = stringResource(R.string.settings_github_website_subtitle),
        onClick = { openUrl("https://github.com/Kyawkk/sonora-landing") },
    )
    SettingsNavRow(
        title = stringResource(R.string.settings_licenses),
        onClick = { showLicensesDialog = true },
    )
    SettingsNavRow(
        title = stringResource(R.string.settings_copy_diagnostics),
        onClick = {
            val info = "Sonora v$versionName | Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) | ${Build.MANUFACTURER} ${Build.MODEL}"
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText("Sonora Diagnostics", info))
            actions.onShowMessage(copied)
        },
        showChevron = false,
    )

    val crashReport = remember { com.kyawzinlinn.sonora.common.CrashLog.read(context) }
    if (crashReport != null) {
        SettingsNavRow(
            title = stringResource(R.string.settings_share_crash),
            subtitle = stringResource(R.string.settings_share_crash_desc),
            onClick = {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Sonora crash report")
                    putExtra(Intent.EXTRA_TEXT, crashReport)
                }
                runCatching {
                    context.startActivity(
                        Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            },
            showChevron = false,
        )
    }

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
private fun SettingsScrollColumn(
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    topPadding: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = SonoraSpacing.contentMaxWidth)
                .fillMaxWidth()
                .padding(
                    top = SonoraSpacing.sm + topPadding,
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
    grouped: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val haze = rememberHazeState()
    val scroll = rememberScrollState()
    val density = LocalDensity.current
    val glassAfterPx = with(density) { 40.dp.toPx() }
    var headerHeight by remember { mutableStateOf(64.dp) }
    val hairline = MaterialTheme.colorScheme.outlineVariant

    Box(modifier = Modifier.fillMaxSize()) {
        SettingsScrollColumn(
            modifier = Modifier.hazeSource(haze),
            scrollState = scroll,
            topPadding = headerHeight,
        ) {
            if (grouped) SettingsGroupCard(content = content) else content()
        }
        // Stays put; turns into frosted glass once content scrolls under it.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .sonoraFrostedGlass(hazeState = haze) {
                    alpha = (scroll.value / glassAfterPx).coerceIn(0f, 1f)
                }
                .drawBehind {
                    val p = (scroll.value / glassAfterPx).coerceIn(0f, 1f)
                    if (p > 0f) {
                        drawLine(
                            color = hairline.copy(alpha = 0.7f * p),
                            start = Offset(0f, size.height - 0.5f),
                            end = Offset(size.width, size.height - 0.5f),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                }
                .onSizeChanged { headerHeight = with(density) { it.height.toDp() } }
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
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Rounded container that groups a few rows on the Settings home. */
@Composable
private fun SettingsGroupCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        shape = SonoraShapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.72f),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)),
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
                .clip(CircleShape)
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

/** Region / language picker in the app's frosted sheet; tapping an option picks it. */
@Composable
private fun OptionPickerDialog(
    title: String,
    options: List<String?>,
    selected: String?,
    label: @Composable (String?) -> String,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    SonoraGlassSheet(onDismiss = onDismiss) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
        )
        val listState = rememberLazyListState(
            initialFirstVisibleItemIndex = options.indexOf(selected).coerceAtLeast(0).let { (it - 2).coerceAtLeast(0) },
        )
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 480.dp),
        ) {
            items(options, key = { it ?: "auto" }) { option ->
                val isSelected = option == selected
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(option) })
                        .padding(horizontal = SonoraSpacing.lg, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label(option),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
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
    SonoraGlassSheet(onDismiss = onDismiss) {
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

/** Opens the Display over other apps page for Sonora. */
private fun openOverlayPermission(context: android.content.Context) {
    runCatching {
        context.startActivity(
            android.content.Intent(
                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                android.net.Uri.parse("package:${context.packageName}"),
            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

private fun isXiaomiFamily(): Boolean {
    val maker = android.os.Build.MANUFACTURER.lowercase()
    return maker.contains("xiaomi") || maker.contains("redmi") || maker.contains("poco")
}

/**
 * Xiaomi / HyperOS hides floating windows of background apps unless the pop-up permission is
 * allowed. Opens that page, falling back to the app details screen.
 */
private fun openBackgroundPopupPermission(context: android.content.Context) {
    val editor = android.content.Intent("miui.intent.action.APP_PERM_EDITOR").apply {
        setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
        putExtra("extra_pkgname", context.packageName)
        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val opened = runCatching { context.startActivity(editor) }.isSuccess
    if (!opened) {
        runCatching {
            context.startActivity(
                android.content.Intent(
                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:${context.packageName}"),
                ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}

private fun openAppDetails(context: android.content.Context) {
    runCatching {
        context.startActivity(
            android.content.Intent(
                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.parse("package:${context.packageName}"),
            ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

/** Xiaomi Autostart page, so the system keeps Sonora's music service alive in the background. */
private fun openXiaomiAutostart(context: android.content.Context) {
    val intent = android.content.Intent().apply {
        setClassName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")
        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(intent) }.isFailure) openAppDetails(context)
}

/** Xiaomi battery saver page for this app (choose No restrictions). */
private fun openXiaomiBattery(context: android.content.Context) {
    val intent = android.content.Intent("miui.intent.action.POWER_HIDE_MODE_APP_LIST").apply {
        setClassName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity")
        putExtra("package_name", context.packageName)
        putExtra("package_label", "Sonora")
        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(intent) }.isFailure) openAppDetails(context)
}
