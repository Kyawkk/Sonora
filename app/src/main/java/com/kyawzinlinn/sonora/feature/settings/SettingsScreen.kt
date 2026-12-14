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
internal enum class SettingsPage { ROOT, APPEARANCE, PLAYBACK, QUALITY, STORAGE, REGION, PRIVACY, DATA, UPDATES, ABOUT }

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
) {
    var page by rememberSaveable { mutableStateOf(SettingsPage.ROOT) }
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
                onOpen = { page = it },
            )
            else -> SettingsSubPage(
                title = stringResource(current.titleRes()),
                onBack = { page = SettingsPage.ROOT },
                grouped = current != SettingsPage.UPDATES,
            ) {
                when (current) {
                    SettingsPage.APPEARANCE -> AppearancePage(state, actions)
                    SettingsPage.PLAYBACK -> PlaybackPage(state, actions)
                    SettingsPage.QUALITY -> QualityPage(state, actions)
                    SettingsPage.STORAGE -> StoragePage(state, actions, storageStats, downloads)
                    SettingsPage.REGION -> RegionPage(state, actions, automaticRegion)
                    SettingsPage.PRIVACY -> PrivacyPage(state, actions)
                    SettingsPage.DATA -> DataPage(actions)
                    SettingsPage.UPDATES -> UpdatesPage(state, actions, updateState, apkState)
                    SettingsPage.ABOUT -> AboutPage(actions, updateState.currentVersion)
                    SettingsPage.ROOT -> Unit
                }
            }
        }
    }
    }
}

/** True for a real hue; greys and near-black theme colours would only tint the page dirty grey. */
internal fun Color.isChromatic(): Boolean {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(toArgb(), hsv)
    return hsv[1] > 0.25f && hsv[2] > 0.2f
}

internal fun SettingsPage.titleRes(): Int = when (this) {
    SettingsPage.ROOT -> R.string.settings_title
    SettingsPage.APPEARANCE -> R.string.settings_appearance_section
    SettingsPage.PLAYBACK -> R.string.settings_group_playback
    SettingsPage.QUALITY -> R.string.settings_audio_quality
    SettingsPage.STORAGE -> R.string.settings_group_storage
    SettingsPage.REGION -> R.string.settings_group_region
    SettingsPage.PRIVACY -> R.string.settings_group_privacy
    SettingsPage.DATA -> R.string.settings_data_sync_section
    SettingsPage.UPDATES -> R.string.settings_group_updates
    SettingsPage.ABOUT -> R.string.artist_about
}

// ---------------------------------------------------------------------------------------------
// Settings home: one row per group, each with a live summary of its current values.
// ---------------------------------------------------------------------------------------------

@Composable
internal fun SettingsRoot(
    state: AppPreferences,
    storageStats: StorageStats,
    downloadCount: Int,
    automaticRegion: String,
    updateState: UpdateState,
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

@Preview(showBackground = true)
@Composable
internal fun SettingsContentPreview() {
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
