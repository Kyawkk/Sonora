package com.kyawzinlinn.sonora.feature.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.material.icons.rounded.Favorite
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
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.VerticalDivider
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_sponsor
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_sponsor_desc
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
import androidx.compose.ui.draw.clipToBounds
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
import androidx.compose.ui.layout.onSizeChanged
import com.kyawzinlinn.sonora.core.designsystem.icon.SonoraIcons
import com.kyawzinlinn.sonora.ui.components.sonoraTopBarGlass
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.artist_about
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_appearance_section
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_audio_quality
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_data_sync_section
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_group_playback
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_group_privacy
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_group_region
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_group_storage
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_group_updates
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_off
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_on
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_pure_black
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_summary_about
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_summary_autoplay
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_summary_crossfade
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_summary_data
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_summary_gapless
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_summary_history_on
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_summary_history_paused
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_summary_quality
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_summary_storage
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_theme_dark
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_theme_light
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_theme_system
import com.kyawzinlinn.sonora.core.designsystem.resources.settings_title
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
import com.kyawzinlinn.sonora.ui.components.sonoraTopBarGlass
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The Settings home and the pages it opens. */
enum class SettingsPage { ROOT, APPEARANCE, PLAYBACK, QUALITY, STORAGE, REGION, PRIVACY, DATA, UPDATES, ABOUT }

/** Everything the settings pages can do, so the pages stay plain composables. */
class SettingsActions(
    val onThemeModeSelected: (ThemeModeConfig) -> Unit = {},
    val onDynamicColorChanged: (Boolean) -> Unit = {},
    val onPureBlackChanged: (Boolean) -> Unit = {},
    val onAnimatedAlbumArtChanged: (Boolean) -> Unit = {},
    val onFullBleedNowPlayingChanged: (Boolean) -> Unit = {},
    val onOfflineModeChanged: (Boolean) -> Unit = {},
    val onSponsorBlockChanged: (Boolean) -> Unit = {},
    val onCrossfadeSecondsSelected: (Int) -> Unit = {},
    val onLyricsTextPercentSelected: (Int) -> Unit = {},
    val onLyricsOverlayChanged: (Boolean) -> Unit = {},
    val onGeniusLyricsChanged: (Boolean) -> Unit = {},
    val onNormalizeVolumeChanged: (Boolean) -> Unit = {},
    val onChannelBalanceChanged: (Float) -> Unit = {},
    val onMonoAudioChanged: (Boolean) -> Unit = {},
    val onDesktopEqPresetSelected: (com.kyawzinlinn.sonora.playback.DesktopEqPreset) -> Unit = {},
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
fun SettingsContent(
    state: AppPreferences,
    actions: SettingsActions,
    modifier: Modifier = Modifier,
    storageStats: StorageStats = StorageStats(),
    downloads: List<DownloadItem> = emptyList(),
    automaticRegion: String = "US",
    versionName: String = "",
    updatesSummary: String? = null,
) {
    var page by rememberSaveable { mutableStateOf(SettingsPage.ROOT) }
    PlatformBackHandler(enabled = page != SettingsPage.ROOT) { page = SettingsPage.ROOT }

    val washColor = MaterialTheme.colorScheme.primary
    val washStrength = when {
        !washColor.isChromatic() -> 0f
        MaterialTheme.colorScheme.background == Color.Black -> 0.10f
        else -> 0.14f
    }
    BoxWithConstraints(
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
        val isTwoPane = maxWidth >= 720.dp
        if (isTwoPane) {
            val activeDetail = if (page == SettingsPage.ROOT) SettingsPage.APPEARANCE else page
            Row(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(0.42f).fillMaxHeight()) {
                    SettingsRoot(
                        state = state,
                        storageStats = storageStats,
                        downloadCount = downloads.size,
                        automaticRegion = automaticRegion,
                        updatesSummary = updatesSummary,
                        onShowMessage = actions.onShowMessage,
                        onOpen = { page = it },
                    )
                }
                VerticalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )
                Box(modifier = Modifier.weight(0.58f).fillMaxHeight().clipToBounds()) {
                    AnimatedContent(
                        targetState = activeDetail,
                        transitionSpec = {
                            val duration = SonoraMotion.MEDIUM_DURATION_MS
                            val enter = slideInHorizontally(
                                tween(duration, easing = SonoraMotion.EmphasizedDecelerateEasing),
                            ) { it / 10 } + fadeIn(tween(duration))
                            val exit = fadeOut(tween(SonoraMotion.FAST_DURATION_MS))
                            (enter togetherWith exit) using SizeTransform(clip = false)
                        },
                        label = "settingsDetailPane",
                        modifier = Modifier.fillMaxSize(),
                    ) { current ->
                        SettingsSubPage(
                            title = stringResource(current.titleRes()),
                            onBack = null,
                            grouped = current != SettingsPage.UPDATES,
                        ) {
                            SettingsPageBody(
                                page = current,
                                state = state,
                                actions = actions,
                                storageStats = storageStats,
                                downloads = downloads,
                                automaticRegion = automaticRegion,
                                versionName = versionName,
                            )
                        }
                    }
                }
            }
        } else {
            AnimatedContent(
                targetState = page,
                transitionSpec = {
                    val forward = targetState != SettingsPage.ROOT
                    val duration = SonoraMotion.MEDIUM_DURATION_MS
                    val enter = slideInHorizontally(
                        tween(duration, easing = SonoraMotion.EmphasizedDecelerateEasing),
                    ) { w -> if (forward) w / 4 else -w / 4 } + fadeIn(tween(duration))
                    val exit = slideOutHorizontally(
                        tween(duration, easing = SonoraMotion.StandardEasing),
                    ) { w -> if (forward) -w / 4 else w / 4 } + fadeOut(tween(SonoraMotion.FAST_DURATION_MS))
                    (enter togetherWith exit) using SizeTransform(clip = false)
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
                        updatesSummary = updatesSummary,
                        onShowMessage = actions.onShowMessage,
                        onOpen = { page = it },
                    )
                    else -> SettingsSubPage(
                        title = stringResource(current.titleRes()),
                        onBack = { page = SettingsPage.ROOT },
                        grouped = current != SettingsPage.UPDATES,
                    ) {
                        SettingsPageBody(
                            page = current,
                            state = state,
                            actions = actions,
                            storageStats = storageStats,
                            downloads = downloads,
                            automaticRegion = automaticRegion,
                            versionName = versionName,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.SettingsPageBody(
    page: SettingsPage,
    state: AppPreferences,
    actions: SettingsActions,
    storageStats: StorageStats,
    downloads: List<DownloadItem>,
    automaticRegion: String,
    versionName: String,
) {
    when (page) {
        SettingsPage.APPEARANCE -> AppearancePage(state, actions)
        SettingsPage.PLAYBACK -> PlaybackPage(state, actions)
        SettingsPage.QUALITY -> QualityPage(state, actions)
        SettingsPage.STORAGE -> StoragePage(state, actions, storageStats, downloads)
        SettingsPage.REGION -> RegionPage(state, actions, automaticRegion)
        SettingsPage.PRIVACY -> PrivacyPage(state, actions)
        SettingsPage.DATA -> DataPage(actions)
        SettingsPage.UPDATES -> LocalSettingsPlatform.current.updatesPage?.invoke(this)
        SettingsPage.ABOUT -> AboutPage(actions, versionName)
        SettingsPage.ROOT -> Unit
    }
}

/** True for a real hue; greys and near-black theme colours would only tint the page dirty grey. */
fun Color.isChromatic(): Boolean {
    val high = maxOf(red, green, blue)
    val low = minOf(red, green, blue)
    val saturation = if (high == 0f) 0f else (high - low) / high
    return saturation > 0.25f && high > 0.2f
}

fun SettingsPage.titleRes(): StringResource = when (this) {
    SettingsPage.ROOT -> Res.string.settings_title
    SettingsPage.APPEARANCE -> Res.string.settings_appearance_section
    SettingsPage.PLAYBACK -> Res.string.settings_group_playback
    SettingsPage.QUALITY -> Res.string.settings_audio_quality
    SettingsPage.STORAGE -> Res.string.settings_group_storage
    SettingsPage.REGION -> Res.string.settings_group_region
    SettingsPage.PRIVACY -> Res.string.settings_group_privacy
    SettingsPage.DATA -> Res.string.settings_data_sync_section
    SettingsPage.UPDATES -> Res.string.settings_group_updates
    SettingsPage.ABOUT -> Res.string.artist_about
}

// ---------------------------------------------------------------------------------------------
// Settings home: one row per group, each with a live summary of its current values.
// ---------------------------------------------------------------------------------------------

@Composable
fun SettingsRoot(
    state: AppPreferences,
    storageStats: StorageStats,
    downloadCount: Int,
    automaticRegion: String,
    updatesSummary: String?,
    onShowMessage: (String) -> Unit = {},
    onOpen: (SettingsPage) -> Unit,
) {
    val platform = LocalSettingsPlatform.current
    val haze = rememberHazeState()
    val scroll = rememberScrollState()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val glassAfterPx = with(density) { 28.dp.toPx() }
    var headerHeight by remember { mutableStateOf(64.dp) }
    Box(modifier = Modifier.fillMaxSize()) {
    SettingsScrollColumn(
        modifier = Modifier.hazeSource(haze),
        scrollState = scroll,
        topPadding = headerHeight,
    ) {

        SonoraAnimatedListItem(index = 0) {
            com.kyawzinlinn.sonora.feature.auth.GoogleAccountCard(
                onShowMessage = onShowMessage,
                modifier = Modifier.padding(horizontal = SonoraSpacing.md),
            )
        }

        val themeLabel = stringResource(
            when (state.themeMode) {
                ThemeModeConfig.SYSTEM -> Res.string.settings_theme_system
                ThemeModeConfig.LIGHT -> Res.string.settings_theme_light
                ThemeModeConfig.DARK -> Res.string.settings_theme_dark
            },
        )
        val on = stringResource(Res.string.settings_on)
        val off = stringResource(Res.string.settings_off)

        SettingsGroupCard {
            SonoraAnimatedListItem(index = 1) {
                SettingsGroupRow(
                    icon = SonoraIcons.Appearance,
                    title = stringResource(Res.string.settings_appearance_section),
                    summary = listOfNotNull(
                        themeLabel,
                        stringResource(Res.string.settings_pure_black).takeIf { state.usePureBlack },
                    ).joinToString(" · "),
                    onClick = { onOpen(SettingsPage.APPEARANCE) },
                )
            }
            SonoraAnimatedListItem(index = 2) {
                SettingsGroupRow(
                    icon = SonoraIcons.PlaybackCircle,
                    title = stringResource(Res.string.settings_group_playback),
                    summary = listOf(
                        stringResource(Res.string.settings_summary_autoplay, if (state.autoplayRadio) on else off),
                        if (state.crossfadeSeconds == 0) {
                            stringResource(Res.string.settings_summary_gapless)
                        } else {
                            stringResource(Res.string.settings_summary_crossfade, state.crossfadeSeconds)
                        },
                    ).joinToString(" · "),
                    onClick = { onOpen(SettingsPage.PLAYBACK) },
                )
            }
            SonoraAnimatedListItem(index = 3) {
                SettingsGroupRow(
                    icon = SonoraIcons.AudioSliders,
                    title = stringResource(Res.string.settings_audio_quality),
                    summary = stringResource(
                        Res.string.settings_summary_quality,
                        qualityLabel(state.audioQuality),
                        qualityLabel(state.mobileAudioQuality),
                        qualityLabel(state.downloadQuality),
                    ),
                    onClick = { onOpen(SettingsPage.QUALITY) },
                )
            }
            SonoraAnimatedListItem(index = 4) {
                SettingsGroupRow(
                    icon = SonoraIcons.DownloadTray,
                    title = stringResource(Res.string.settings_group_storage),
                    summary = stringResource(
                        Res.string.settings_summary_storage,
                        downloadCount.coerceAtLeast(storageStats.downloadCount),
                        storageStats.formattedDownloads(),
                    ),
                    onClick = { onOpen(SettingsPage.STORAGE) },
                )
            }
        }

        SettingsGroupCard {
            SonoraAnimatedListItem(index = 5) {
                SettingsGroupRow(
                    icon = SonoraIcons.Globe,
                    title = stringResource(Res.string.settings_group_region),
                    summary = listOf(
                        regionLabel(state.contentRegion, automaticRegion),
                        languageLabel(state.contentLanguage),
                    ).joinToString(" · "),
                    onClick = { onOpen(SettingsPage.REGION) },
                )
            }
            SonoraAnimatedListItem(index = 6) {
                SettingsGroupRow(
                    icon = SonoraIcons.Shield,
                    title = stringResource(Res.string.settings_group_privacy),
                    summary = stringResource(
                        if (state.pauseHistory) Res.string.settings_summary_history_paused else Res.string.settings_summary_history_on,
                    ),
                    onClick = { onOpen(SettingsPage.PRIVACY) },
                )
            }
            if (platform.backupSupported || platform.localSyncSupported) {
                SonoraAnimatedListItem(index = 7) {
                    SettingsGroupRow(
                        icon = SonoraIcons.SyncArrows,
                        title = stringResource(Res.string.settings_data_sync_section),
                        summary = stringResource(Res.string.settings_summary_data),
                        onClick = { onOpen(SettingsPage.DATA) },
                    )
                }
            }
            if (platform.updatesPage != null && updatesSummary != null) {
                SonoraAnimatedListItem(index = 8) {
                    SettingsGroupRow(
                        icon = SonoraIcons.UpdateCircle,
                        title = stringResource(Res.string.settings_group_updates),
                        summary = updatesSummary,
                        onClick = { onOpen(SettingsPage.UPDATES) },
                    )
                }
            }
            SonoraAnimatedListItem(index = 9) {
                SettingsGroupRow(
                    icon = SonoraIcons.InfoCircle,
                    title = stringResource(Res.string.artist_about),
                    summary = stringResource(Res.string.settings_summary_about),
                    onClick = { onOpen(SettingsPage.ABOUT) },
                )
            }
            val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
            SonoraAnimatedListItem(index = 10) {
                SettingsGroupRow(
                    icon = SonoraIcons.HeartOutlined,
                    title = stringResource(Res.string.settings_sponsor),
                    summary = stringResource(Res.string.settings_sponsor_desc),
                    onClick = { runCatching { uriHandler.openUri("https://ko-fi.com/kyawzinlinn") } },
                )
            }
        }
    }
    Box(
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .sonoraTopBarGlass(
                hazeState = haze,
                scrollProgressProvider = { scroll.value / glassAfterPx },
            )
            .onSizeChanged { headerHeight = with(density) { it.height.toDp() } }
            .statusBarsPadding()
            .padding(start = SonoraSpacing.md, end = SonoraSpacing.md, top = SonoraSpacing.sm, bottom = 12.dp),
    ) {
        Text(
            text = stringResource(Res.string.settings_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    }
}

// ---------------------------------------------------------------------------------------------
// Pages
// ---------------------------------------------------------------------------------------------

