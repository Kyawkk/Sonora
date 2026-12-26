package com.kyawzinlinn.sonora.feature.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import com.kyawzinlinn.sonora.ui.components.SonoraConfirmSheet
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraAnimatedListItem
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraPillTab
import com.kyawzinlinn.sonora.data.importexport.SharedLibraryBackupManager
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.feature.detail.rememberPlaylistExportAction
import com.kyawzinlinn.sonora.feature.importspotify.rememberPlaylistFilePicker
import com.kyawzinlinn.sonora.ui.components.rememberCopyToClipboard
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_clear_all
import com.kyawzinlinn.sonora.core.designsystem.resources.action_close
import com.kyawzinlinn.sonora.core.designsystem.resources.equalizer_title
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_about_developer
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_animated_album_art
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_animated_album_art_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_sponsor
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_sponsor_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_auto_download_liked
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_auto_download_liked_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_auto_download_wifi_only
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_autoplay_radio
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_autoplay_radio_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_backup_library
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_clear
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_clear_cache_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_clear_cache_title
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_clear_history
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_clear_history_confirm_body
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_clear_history_confirm_title
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_clear_history_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_clear_search_history
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_content_language
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_content_region
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_copy_diagnostics
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_crossfade
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_crossfade_off
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_developer_name
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_developer_subtitle
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_diagnostics_copied
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_downloaded_tracks_title
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_dynamic_color
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_dynamic_color_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_genius_lyrics
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_genius_lyrics_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_github_issues
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_github_issues_subtitle
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_github_repo
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_github_repo_subtitle
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_github_website
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_github_website_subtitle
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_free_music_credits
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_free_music_credits_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_legal_notice
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_legal_notice_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_licenses
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_licenses_intro
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_licenses_title
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_local_sync
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_lyrics_size
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_lyrics_size_large
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_lyrics_size_medium
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_lyrics_size_small
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_lyrics_size_xlarge
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_normalize_volume
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_normalize_volume_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_offline_mode
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_offline_mode_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_pause_history
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_pause_history_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_pure_black
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_pure_black_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_quality_download
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_quality_download_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_quality_mobile
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_quality_mobile_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_quality_note
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_quality_wifi
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_region_note
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_remove_all_downloads_body
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_remove_all_downloads_title
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_restore_library
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_resume_session
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_resume_session_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_show_audio_quality_badge
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_sponsorblock
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_sponsorblock_desc
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_summary_storage
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_theme_dark
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_theme_light
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_theme_mode
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_theme_system
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraSegment
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraSegmentedControl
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
import com.kyawzinlinn.sonora.ui.components.PlatformBackHandler
import com.kyawzinlinn.sonora.ui.components.SonoraGlassSheet
import com.kyawzinlinn.sonora.ui.components.sonoraFrostedGlass
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun ColumnScope.AppearancePage(state: AppPreferences, actions: SettingsActions) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
    ) {
        Text(
            text = stringResource(Res.string.settings_theme_mode),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        val systemLabel = stringResource(Res.string.settings_theme_system)
        val lightLabel = stringResource(Res.string.settings_theme_light)
        val darkLabel = stringResource(Res.string.settings_theme_dark)
        val themeSegments = remember(systemLabel, lightLabel, darkLabel) {
            listOf(
                SonoraSegment(ThemeModeConfig.SYSTEM, systemLabel),
                SonoraSegment(ThemeModeConfig.LIGHT, lightLabel),
                SonoraSegment(ThemeModeConfig.DARK, darkLabel),
            )
        }
        SonoraSegmentedControl(
            segments = themeSegments,
            selectedValue = state.themeMode,
            onSelect = actions.onThemeModeSelected,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f),
            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
            selectedContentColor = MaterialTheme.colorScheme.onSurface,
            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            equalWidth = true,
            segmentHeight = 36.dp,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (LocalSettingsPlatform.current.dynamicColorSupported) {
        SettingsSwitchRow(
            title = stringResource(Res.string.settings_dynamic_color),
            subtitle = stringResource(Res.string.settings_dynamic_color_desc),
            checked = state.useDynamicColor,
            onCheckedChange = actions.onDynamicColorChanged,
        )
    }
    SettingsSwitchRow(
        title = stringResource(Res.string.settings_pure_black),
        subtitle = stringResource(Res.string.settings_pure_black_desc),
        checked = state.usePureBlack,
        onCheckedChange = actions.onPureBlackChanged,
    )
    SettingsSwitchRow(
        title = stringResource(Res.string.settings_animated_album_art),
        subtitle = stringResource(Res.string.settings_animated_album_art_desc),
        checked = state.animatedAlbumArt,
        onCheckedChange = actions.onAnimatedAlbumArtChanged,
    )
    SettingsSwitchRow(
        title = "Full-bleed Now Playing art",
        subtitle = "Edge-to-edge fading artwork on Now Playing instead of a framed card",
        checked = state.fullBleedNowPlaying,
        onCheckedChange = actions.onFullBleedNowPlayingChanged,
    )
}

@Composable
fun ColumnScope.PlaybackPage(state: AppPreferences, actions: SettingsActions) {
    val platform = LocalSettingsPlatform.current
    SettingsSwitchRow(
        title = stringResource(Res.string.settings_autoplay_radio),
        subtitle = stringResource(Res.string.settings_autoplay_radio_desc),
        checked = state.autoplayRadio,
        onCheckedChange = actions.onAutoplayRadioChanged,
    )
    SettingsSwitchRow(
        title = stringResource(Res.string.settings_resume_session),
        subtitle = stringResource(Res.string.settings_resume_session_desc),
        checked = state.resumeLastSession,
        onCheckedChange = actions.onResumeLastSessionChanged,
    )
    ChoiceRow(
        title = stringResource(Res.string.settings_crossfade),
        options = listOf(0, 3, 5, 8).map { seconds ->
            seconds to if (seconds == 0) stringResource(Res.string.settings_crossfade_off) else "${seconds}s"
        },
        selected = state.crossfadeSeconds,
        onSelect = actions.onCrossfadeSecondsSelected,
    )
    ChoiceRow(
        title = stringResource(Res.string.settings_lyrics_size),
        options = listOf(
            85 to stringResource(Res.string.settings_lyrics_size_small),
            100 to stringResource(Res.string.settings_lyrics_size_medium),
            120 to stringResource(Res.string.settings_lyrics_size_large),
            140 to stringResource(Res.string.settings_lyrics_size_xlarge),
        ),
        selected = state.lyricsTextPercent,
        onSelect = actions.onLyricsTextPercentSelected,
    )
    SettingsSwitchRow(
        title = stringResource(Res.string.settings_genius_lyrics),
        subtitle = stringResource(Res.string.settings_genius_lyrics_desc),
        checked = state.geniusLyricsEnabled,
        onCheckedChange = actions.onGeniusLyricsChanged,
    )
    platform.playbackExtras(this, state, actions)
    SettingsSwitchRow(
        title = stringResource(Res.string.settings_normalize_volume),
        subtitle = stringResource(Res.string.settings_normalize_volume_desc),
        checked = state.normalizeVolume,
        onCheckedChange = actions.onNormalizeVolumeChanged,
    )
    SettingsSwitchRow(
        title = stringResource(Res.string.settings_sponsorblock),
        subtitle = stringResource(Res.string.settings_sponsorblock_desc),
        checked = state.sponsorBlockEnabled,
        onCheckedChange = actions.onSponsorBlockChanged,
    )
    SettingsSwitchRow(
        title = stringResource(Res.string.settings_offline_mode),
        subtitle = stringResource(Res.string.settings_offline_mode_desc),
        checked = state.offlineMode,
        onCheckedChange = actions.onOfflineModeChanged,
    )
    if (platform.equalizerSupported) {
        SettingsNavRow(
            title = stringResource(Res.string.equalizer_title),
            onClick = actions.onEqualizerClick,
        )
    } else if (platform.desktopEqSupported) {
        ChoiceRow(
            title = stringResource(Res.string.equalizer_title),
            options = com.kyawzinlinn.sonora.playback.DesktopEqPreset.entries.map { it to it.label },
            selected = state.desktopEqPreset,
            onSelect = actions.onDesktopEqPresetSelected,
        )
    }
}

@Composable
fun ColumnScope.QualityPage(state: AppPreferences, actions: SettingsActions) {
    val qualities = AudioQualityConfig.entries.map { it to qualityLabel(it) }
    ChoiceRow(
        title = stringResource(Res.string.settings_quality_wifi),
        options = qualities,
        selected = state.audioQuality,
        onSelect = actions.onAudioQualitySelected,
    )
    ChoiceRow(
        title = stringResource(Res.string.settings_quality_mobile),
        subtitle = stringResource(Res.string.settings_quality_mobile_desc),
        options = qualities,
        selected = state.mobileAudioQuality,
        onSelect = actions.onMobileAudioQualitySelected,
    )
    ChoiceRow(
        title = stringResource(Res.string.settings_quality_download),
        subtitle = stringResource(Res.string.settings_quality_download_desc),
        options = qualities,
        selected = state.downloadQuality,
        onSelect = actions.onDownloadQualitySelected,
    )
    SettingsSwitchRow(
        title = stringResource(Res.string.settings_show_audio_quality_badge),
        checked = state.showAudioQualityBadge,
        onCheckedChange = actions.onShowAudioQualityBadgeChanged,
    )
    ChannelBalanceRow(
        balance = state.channelBalance,
        onBalanceChange = actions.onChannelBalanceChanged,
    )
    SettingsSwitchRow(
        title = "Mono audio",
        subtitle = "Combine left and right channels into a single mono signal",
        checked = state.monoAudio,
        onCheckedChange = actions.onMonoAudioChanged,
    )
    FooterNote(stringResource(Res.string.settings_quality_note))
}

@Composable
private fun ChannelBalanceRow(
    balance: Float,
    onBalanceChange: (Float) -> Unit,
) {
    val pct = kotlin.math.round(balance * 100f).toInt()
    val label = when {
        pct == 0 -> "Center"
        pct < 0 -> "L ${-pct}%"
        else -> "R $pct%"
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Channel balance",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Adjust left/right stereo balance",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (pct == 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(enabled = pct != 0) { onBalanceChange(0f) }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        androidx.compose.material3.Slider(
            value = balance.coerceIn(-1f, 1f),
            onValueChange = { raw ->
                val snapped = if (kotlin.math.abs(raw) < 0.04f) 0f else raw
                onBalanceChange(snapped)
            },
            valueRange = -1f..1f,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("L", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Center", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("R", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColumnScope.StoragePage(
    state: AppPreferences,
    actions: SettingsActions,
    storageStats: StorageStats,
    downloads: List<DownloadItem>,
) {
    val platform = LocalSettingsPlatform.current
    var showDownloadsSheet by remember { mutableStateOf(false) }
    var showClearDownloadsConfirm by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val backupManager = remember { KoinPlatform.getKoin().getOrNull<SharedLibraryBackupManager>() }
    val exportBackup = rememberPlaylistExportAction(onResult = actions.onShowMessage)
    val restoreBackupPicker = rememberPlaylistFilePicker { _, content ->
        scope.launch {
            val mgr = backupManager ?: return@launch
            when (val res = mgr.restoreBackupJson(content)) {
                is AppResult.Success -> actions.onShowMessage(
                    "Restored ${res.data.playlistsRestored} playlists & ${res.data.likedSongsRestored} liked songs",
                )
                is AppResult.Failure -> actions.onShowMessage(res.error.userMessage)
            }
        }
    }

    SettingsSwitchRow(
        title = stringResource(Res.string.settings_auto_download_liked),
        subtitle = stringResource(Res.string.settings_auto_download_liked_desc),
        checked = state.autoDownloadLiked,
        onCheckedChange = actions.onAutoDownloadLikedChanged,
    )
    AnimatedVisibility(visible = state.autoDownloadLiked) {
        SettingsSwitchRow(
            title = stringResource(Res.string.settings_auto_download_wifi_only),
            checked = state.autoDownloadWifiOnly,
            onCheckedChange = actions.onAutoDownloadWifiOnlyChanged,
        )
    }
    SettingsNavRow(
        title = stringResource(Res.string.settings_downloaded_tracks_title),
        subtitle = stringResource(
            Res.string.settings_summary_storage,
            downloads.size.coerceAtLeast(storageStats.downloadCount),
            storageStats.formattedDownloads(),
        ),
        onClick = { showDownloadsSheet = true },
    )
    platform.storageExtras(this, actions)
    if (platform.cacheSupported) {
        SettingsNavRow(
            title = stringResource(Res.string.settings_clear_cache_title),
            subtitle = stringResource(Res.string.settings_clear_cache_desc, storageStats.formattedCache()),
            onClick = actions.onClearCache,
            showChevron = false,
        )
    }
    SettingsNavRow(
        title = "Backup library",
        subtitle = "Export playlists and liked songs to a .sonora-backup file",
        onClick = {
            scope.launch {
                val mgr = backupManager ?: return@launch
                val payload = mgr.exportBackupJson()
                exportBackup("sonora-library.sonora-backup", payload)
            }
        },
        showChevron = false,
    )
    SettingsNavRow(
        title = "Restore backup",
        subtitle = "Import playlists and liked songs from a .sonora-backup file",
        onClick = restoreBackupPicker,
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
            title = stringResource(Res.string.settings_remove_all_downloads_title),
            text = stringResource(Res.string.settings_remove_all_downloads_body, downloads.size),
            confirmLabel = stringResource(Res.string.action_clear_all),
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
fun ColumnScope.RegionPage(state: AppPreferences, actions: SettingsActions, automaticRegion: String) {
    var picker by remember { mutableStateOf<String?>(null) }

    SettingsNavRow(
        title = stringResource(Res.string.settings_content_region),
        subtitle = regionLabel(state.contentRegion, automaticRegion),
        onClick = { picker = "region" },
    )
    SettingsNavRow(
        title = stringResource(Res.string.settings_content_language),
        subtitle = languageLabel(state.contentLanguage),
        onClick = { picker = "language" },
    )
    FooterNote(stringResource(Res.string.settings_region_note))

    when (picker) {
        "region" -> OptionPickerDialog(
            title = stringResource(Res.string.settings_content_region),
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
            title = stringResource(Res.string.settings_content_language),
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
fun ColumnScope.PrivacyPage(state: AppPreferences, actions: SettingsActions) {
    var confirmClearHistory by remember { mutableStateOf(false) }

    SettingsSwitchRow(
        title = stringResource(Res.string.settings_pause_history),
        subtitle = stringResource(Res.string.settings_pause_history_desc),
        checked = state.pauseHistory,
        onCheckedChange = actions.onPauseHistoryChanged,
    )
    SettingsNavRow(
        title = stringResource(Res.string.settings_clear_history),
        subtitle = stringResource(Res.string.settings_clear_history_desc),
        onClick = { confirmClearHistory = true },
        showChevron = false,
    )
    SettingsNavRow(
        title = stringResource(Res.string.settings_clear_search_history),
        onClick = actions.onClearSearchHistory,
        showChevron = false,
    )

    if (confirmClearHistory) {
        ConfirmDialog(
            title = stringResource(Res.string.settings_clear_history_confirm_title),
            text = stringResource(Res.string.settings_clear_history_confirm_body),
            confirmLabel = stringResource(Res.string.settings_clear),
            onConfirm = {
                confirmClearHistory = false
                actions.onClearListeningHistory()
            },
            onDismiss = { confirmClearHistory = false },
        )
    }
}

@Composable
fun ColumnScope.DataPage(actions: SettingsActions) {
    val platform = LocalSettingsPlatform.current
    if (platform.backupSupported) {
        SettingsNavRow(title = stringResource(Res.string.settings_backup_library), onClick = actions.onBackupClick)
        SettingsNavRow(title = stringResource(Res.string.settings_restore_library), onClick = actions.onRestoreClick)
    }
    if (platform.localSyncSupported) {
        SettingsNavRow(title = stringResource(Res.string.settings_local_sync), onClick = actions.onLocalSyncClick)
    }
}

@Composable
fun ColumnScope.AboutPage(actions: SettingsActions, versionName: String) {
    val platform = LocalSettingsPlatform.current
    val uriHandler = LocalUriHandler.current
    val copyToClipboard = rememberCopyToClipboard()
    var showLicensesDialog by remember { mutableStateOf(false) }
    var showLegalNotice by remember { mutableStateOf(false) }
    val copied = stringResource(Res.string.settings_diagnostics_copied)
    val openUrl: (String) -> Unit = { url -> runCatching { uriHandler.openUri(url) } }

    SettingsNavRow(
        title = stringResource(Res.string.settings_about_developer),
        subtitle = stringResource(Res.string.settings_developer_name) + " · " +
            stringResource(Res.string.settings_developer_subtitle),
        onClick = { openUrl("https://github.com/Kyawkk") },
    )
    SettingsNavRow(
        title = stringResource(Res.string.settings_sponsor),
        subtitle = stringResource(Res.string.settings_sponsor_desc),
        onClick = { openUrl("https://ko-fi.com/kyawzinlinn") },
    )
    SettingsNavRow(
        title = stringResource(Res.string.settings_github_repo),
        subtitle = stringResource(Res.string.settings_github_repo_subtitle),
        onClick = { openUrl("https://github.com/Kyawkk/Sonora") },
    )
    SettingsNavRow(
        title = stringResource(Res.string.settings_github_issues),
        subtitle = stringResource(Res.string.settings_github_issues_subtitle),
        onClick = { openUrl("https://github.com/Kyawkk/Sonora/issues") },
    )
    SettingsNavRow(
        title = stringResource(Res.string.settings_github_website),
        subtitle = stringResource(Res.string.settings_github_website_subtitle),
        onClick = { openUrl("https://github.com/Kyawkk/sonora-landing") },
    )
    SettingsNavRow(
        title = stringResource(Res.string.settings_free_music_credits),
        subtitle = stringResource(Res.string.settings_free_music_credits_desc),
        onClick = { openUrl("https://archive.org/details/netlabels") },
    )
    SettingsNavRow(
        title = stringResource(Res.string.settings_legal_notice),
        subtitle = stringResource(Res.string.settings_legal_notice_desc),
        onClick = { showLegalNotice = true },
    )
    SettingsNavRow(
        title = stringResource(Res.string.settings_licenses),
        onClick = { showLicensesDialog = true },
    )
    SettingsNavRow(
        title = stringResource(Res.string.settings_copy_diagnostics),
        onClick = {
            val report = buildString {
                append("Sonora v$versionName | ${platform.systemInfo}")
                val logs = com.kyawzinlinn.sonora.common.DiagnosticLog.dump()
                if (logs.isNotBlank()) {
                    appendLine()
                    appendLine()
                    appendLine("--- Recent logs ---")
                    append(logs)
                }
                val crash = com.kyawzinlinn.sonora.common.readPlatformCrashReport()
                if (!crash.isNullOrBlank()) {
                    appendLine()
                    appendLine()
                    appendLine("--- Last crash ---")
                    append(crash)
                }
            }
            copyToClipboard(report)
            actions.onShowMessage(copied)
        },
        showChevron = false,
    )

    platform.aboutExtras(this, actions)

    if (showLegalNotice) {
        com.kyawzinlinn.sonora.ui.components.DisclaimerDialog(
            onConfirm = { showLegalNotice = false },
            onDismiss = { showLegalNotice = false },
        )
    }

    if (showLicensesDialog) {
        SonoraConfirmSheet(
            title = stringResource(Res.string.settings_licenses_title),
            message = stringResource(Res.string.settings_licenses_intro) + "\n\n" +
                "• Jetpack Compose & Material 3 (Apache 2.0)\n" +
                "• AndroidX Media3 / ExoPlayer (Apache 2.0)\n" +
                "• AndroidX Room, Hilt & WorkManager (Apache 2.0)\n" +
                "• Coil Image Loading (Apache 2.0)\n" +
                "• OkHttp & Kotlinx Serialization (Apache 2.0)\n" +
                "• Haze Backdrop Blur (Apache 2.0)",
            confirmLabel = stringResource(Res.string.action_close),
            onConfirm = { showLicensesDialog = false },
            onDismiss = { showLicensesDialog = false },
        )
    }
}
