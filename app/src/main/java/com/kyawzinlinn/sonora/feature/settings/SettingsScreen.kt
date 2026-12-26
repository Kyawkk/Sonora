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

    val updateActions = remember(viewModel, context) {
        UpdateActions(
            onInstallUpdate = {
                viewModel.installUpdateIntent()?.let { runCatching { context.startActivity(it) } }
            },
        )
    }

    val actions = remember(viewModel, context, onEqualizerClick, onLocalSyncClick, onShowMessage) {
        SettingsActions(
            onThemeModeSelected = viewModel::onThemeModeSelected,
            onDynamicColorChanged = viewModel::onDynamicColorChanged,
            onPureBlackChanged = viewModel::onPureBlackChanged,
            onAnimatedAlbumArtChanged = viewModel::onAnimatedAlbumArtChanged,
            onFullBleedNowPlayingChanged = viewModel::onFullBleedNowPlayingChanged,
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
            onChannelBalanceChanged = viewModel::onChannelBalanceChanged,
            onMonoAudioChanged = viewModel::onMonoAudioChanged,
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
        )
    }

    val platform = SettingsPlatform(
        dynamicColorSupported = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S,
        equalizerSupported = true,
        backupSupported = true,
        localSyncSupported = true,
        playbackExtras = { s, a -> AndroidPlaybackExtras(s, a) },
        storageExtras = { a -> AndroidStorageExtras(a) },
        aboutExtras = { a -> AndroidAboutExtras(a) },
        updatesPage = { UpdatesPage(state, updateActions, updateState, apkState) },
    )
    val updatesSummary = if (updateState.updateAvailable) {
        stringResource(R.string.settings_summary_updates_available, updateState.latest?.version.orEmpty())
    } else {
        stringResource(R.string.settings_summary_updates_current, updateState.currentVersion)
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalSettingsPlatform provides platform) {
    SettingsContent(
        state = state,
        actions = actions,
        storageStats = storageStats,
        downloads = downloads,
        automaticRegion = viewModel.automaticRegion,
        versionName = updateState.currentVersion,
        updatesSummary = updatesSummary,
        modifier = modifier,
    )
    }
}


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
