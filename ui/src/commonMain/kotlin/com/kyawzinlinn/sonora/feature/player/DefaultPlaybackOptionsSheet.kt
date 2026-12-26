@file:OptIn(ExperimentalMaterial3Api::class)

package com.kyawzinlinn.sonora.feature.player

import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.ui.graphics.graphicsLayer
import com.kyawzinlinn.sonora.data.local.entity.DownloadStatus
import com.kyawzinlinn.sonora.domain.repository.DownloadItem
import org.jetbrains.compose.resources.stringResource
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.track_action_link_copied
import com.kyawzinlinn.sonora.ui.components.LocalToaster
import com.kyawzinlinn.sonora.ui.components.PlatformBackHandler
import com.kyawzinlinn.sonora.ui.components.rememberCopyToClipboard
import com.kyawzinlinn.sonora.core.designsystem.resources.action_add_to_playlist
import com.kyawzinlinn.sonora.core.designsystem.resources.action_copy_link
import com.kyawzinlinn.sonora.core.designsystem.resources.action_download
import com.kyawzinlinn.sonora.core.designsystem.resources.action_go_to_artist
import com.kyawzinlinn.sonora.core.designsystem.resources.action_share
import com.kyawzinlinn.sonora.core.designsystem.resources.action_song_details
import com.kyawzinlinn.sonora.core.designsystem.resources.action_start_radio
import com.kyawzinlinn.sonora.core.designsystem.resources.download_status_completed
import com.kyawzinlinn.sonora.core.designsystem.resources.download_status_downloading
import com.kyawzinlinn.sonora.core.designsystem.resources.equalizer_title
import com.kyawzinlinn.sonora.core.designsystem.resources.player_cast_output
import com.kyawzinlinn.sonora.core.designsystem.resources.player_playback_speed
import com.kyawzinlinn.sonora.core.designsystem.resources.player_sleep_add_five
import com.kyawzinlinn.sonora.core.designsystem.resources.player_sleep_cancel
import com.kyawzinlinn.sonora.core.designsystem.resources.player_sleep_minutes
import com.kyawzinlinn.sonora.core.designsystem.resources.player_sleep_stops_after_song
import com.kyawzinlinn.sonora.core.designsystem.resources.player_sleep_stops_in
import com.kyawzinlinn.sonora.core.designsystem.resources.player_sleep_timer
import com.kyawzinlinn.sonora.core.designsystem.resources.player_sleep_timer_end_of_song
import com.kyawzinlinn.sonora.core.designsystem.resources.player_sleep_timer_off
import com.kyawzinlinn.sonora.core.designsystem.resources.track_action_added_to_playlist
import com.kyawzinlinn.sonora.core.designsystem.resources.track_action_playing_next
import com.kyawzinlinn.sonora.core.designsystem.resources.track_action_radio_started
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraSegment
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraSegmentedControl
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.ui.components.PlaylistPickerPage
import com.kyawzinlinn.sonora.ui.components.SongDetailsPage
import com.kyawzinlinn.sonora.ui.components.SongHeader
import com.kyawzinlinn.sonora.ui.components.TrackActionEvent
import com.kyawzinlinn.sonora.ui.components.TrackActionsViewModel
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import com.kyawzinlinn.sonora.core.designsystem.theme.sonoraClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraPillTab
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.data.network.AudioQualityOption
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import com.kyawzinlinn.sonora.feature.settings.qualityLabel
import com.kyawzinlinn.sonora.ui.components.SonoraGlassSheet
import kotlin.math.abs
import kotlin.math.roundToInt

private val SpeedPresets = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
private val SleepPresetMinutes = listOf(5, 15, 30, 45, 60)
private const val FIVE_MINUTES_MS = 5 * 60_000L

private enum class OptionsPage { Options, Playlists, Details }

/**
 * Everything for the current song in one frosted-glass sheet: the song, quick actions (cast,
 * share, equalizer, playlist, radio, artist), playback speed and the sleep timer. Opened from the
 * player's ⋮ button and from the speed/timer pill.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DefaultPlaybackOptionsSheet(
    song: SongItem,
    playbackSpeed: Float,
    sleepTimerRemainingMs: Long?,
    sleepTimerEndOfSong: Boolean,
    onSetPlaybackSpeed: (Float) -> Unit,
    onSetSleepTimer: (Long) -> Unit,
    onSetSleepTimerEndOfSong: () -> Unit,
    onCancelSleepTimer: () -> Unit,
    onCast: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onGoToArtist: (() -> Unit)?,
    onDismiss: () -> Unit,
    downloadItem: DownloadItem? = null,
    onDownload: () -> Unit = {},
    audioQuality: AudioQualityConfig = AudioQualityConfig.HIGH,
    liveBitrateKbps: Int? = null,
    availableAudioQualities: List<AudioQualityOption> = emptyList(),
    onSetAudioQuality: (AudioQualityConfig) -> Unit = {},
    onHandoff: () -> Unit = {},
) {
    val actions: TrackActionsViewModel? =
        if (LocalInspectionMode.current) null else koinViewModel<TrackActionsViewModel>()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf(OptionsPage.Options) }
    var showStoryCard by remember { mutableStateOf(false) }

    val isLocal = song.id.startsWith("local:")
    val canShare = !isLocal && !song.isLive

    val toast = LocalToaster.current
    val msgPlayingNext = stringResource(Res.string.track_action_playing_next)
    val msgRadioStarted = stringResource(Res.string.track_action_radio_started)
    val msgAddedTemplate = stringResource(Res.string.track_action_added_to_playlist)
    val msgLinkCopied = stringResource(Res.string.track_action_link_copied)
    val platform = LocalPlayerPlatformActions.current
    val copyToClipboard = rememberCopyToClipboard()
    val onResult: (TrackActionEvent) -> Unit = { event ->
        val message = when (event) {
            TrackActionEvent.PlayingNext -> msgPlayingNext
            TrackActionEvent.RadioStarted -> msgRadioStarted
            is TrackActionEvent.AddedToPlaylist ->
                msgAddedTemplate.replace(Regex("%(1\\$)?s"), event.playlistTitle)
            is TrackActionEvent.Error -> event.message
        }
        toast(message)
    }

    // Slide the sheet away first, then act (so navigation and system screens open after it).
    fun closeThen(action: () -> Unit) {
        scope.launch { sheetState.hide() }.invokeOnCompletion {
            onDismiss()
            action()
        }
    }

    SonoraGlassSheet(onDismiss = onDismiss, sheetState = sheetState) {
        SongHeader(song)

        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val forward = targetState != OptionsPage.Options
                val duration = SonoraMotion.MEDIUM_DURATION_MS
                val enter = slideInHorizontally(
                    tween(duration, easing = SonoraMotion.EmphasizedDecelerateEasing),
                ) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(duration))
                val exit = slideOutHorizontally(
                    tween(duration, easing = SonoraMotion.StandardEasing),
                ) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(SonoraMotion.FAST_DURATION_MS))
                (enter togetherWith exit) using SizeTransform(clip = false)
            },
            label = "playbackOptionsPage",
        ) { currentPage ->
            when (currentPage) {
                OptionsPage.Playlists -> if (actions != null) {
                    PlatformBackHandler { page = OptionsPage.Options }
                    val playlists by actions.customPlaylists.collectAsStateWithLifecycle()
                    PlaylistPickerPage(
                        playlists = playlists,
                        onBack = { page = OptionsPage.Options },
                        onPlaylistSelected = { playlist -> closeThen { actions.addToPlaylist(playlist, song, onResult) } },
                        onCreatePlaylist = { name -> closeThen { actions.createPlaylistWithSong(name, song, onResult) } },
                    )
                }
                OptionsPage.Details -> {
                    PlatformBackHandler { page = OptionsPage.Options }
                    SongDetailsPage(
                        song = song,
                        isLocal = isLocal,
                        isDownloaded = downloadItem?.status == DownloadStatus.COMPLETED,
                        onBack = { page = OptionsPage.Options },
                    )
                }
                OptionsPage.Options -> Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            // ---- Primary quick actions (clean 4-up row) ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
            ) {
                if (!song.isLive && actions != null) {
                    OptionTile(
                        Icons.AutoMirrored.Rounded.PlaylistAdd,
                        "Playlist",
                        modifier = Modifier.weight(1f),
                    ) {
                        page = OptionsPage.Playlists
                    }
                }
                if (!song.isLive && !isLocal) {
                    val busy = downloadItem?.status == DownloadStatus.QUEUED ||
                        downloadItem?.status == DownloadStatus.DOWNLOADING
                    val done = downloadItem?.status == DownloadStatus.COMPLETED
                    OptionTile(
                        icon = if (done) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                        label = when {
                            done -> stringResource(Res.string.download_status_completed)
                            busy -> "${(downloadItem?.progressPercent ?: 0).coerceIn(0, 100)}%"
                            else -> stringResource(Res.string.action_download)
                        },
                        enabled = !busy && !done,
                        modifier = Modifier.weight(1f),
                    ) { closeThen(onDownload) }
                }
                if (canShare) {
                    OptionTile(
                        Icons.Rounded.Share,
                        stringResource(Res.string.action_share),
                        modifier = Modifier.weight(1f),
                    ) {
                        closeThen { platform.shareTrack(song.id, song.title, song.artist) }
                    }
                }
                if (platform.equalizerSupported) {
                    OptionTile(
                        Icons.Rounded.GraphicEq,
                        stringResource(Res.string.equalizer_title),
                        modifier = Modifier.weight(1f),
                    ) { closeThen(onOpenEqualizer) }
                }
            }

            // ---- Grouped secondary actions ----
            val secondaryRows = buildList<Triple<ImageVector, String, () -> Unit>> {
                if (!song.isLive && !isLocal && actions != null) {
                    add(Triple(Icons.Rounded.Radio, stringResource(Res.string.action_start_radio)) {
                        closeThen { actions.startRadio(song, onResult) }
                    })
                }
                if (onGoToArtist != null) {
                    add(Triple(Icons.Rounded.Person, stringResource(Res.string.action_go_to_artist)) {
                        closeThen(onGoToArtist)
                    })
                }
                if (!song.isLive) {
                    add(Triple(Icons.Rounded.AutoAwesome, "Share Story Card") {
                        showStoryCard = true
                    })
                }
                add(Triple(Icons.Rounded.Info, stringResource(Res.string.action_song_details)) {
                    page = OptionsPage.Details
                })
                if (!song.id.startsWith("local:")) {
                    add(Triple(Icons.Rounded.Devices, "Play on another device") {
                        closeThen(onHandoff)
                    })
                }
                if (canShare) {
                    add(Triple(Icons.Rounded.Link, stringResource(Res.string.action_copy_link)) {
                        closeThen {
                            copyToClipboard(platform.trackLink(song.id))
                            toast(msgLinkCopied)
                        }
                    })
                }
            }
            if (secondaryRows.isNotEmpty()) {
                Surface(
                    shape = SonoraShapes.large,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
                ) {
                    Column {
                        secondaryRows.forEachIndexed { index, (icon, label, onClick) ->
                            SheetActionRow(icon = icon, label = label, onClick = onClick)
                            if (index < secondaryRows.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 48.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(SonoraSpacing.xs))

            // ---- Audio quality ----
            if (!song.isLive && !isLocal && availableAudioQualities.isNotEmpty()) {
                val activeQualityLabel = liveBitrateKbps?.let { "$it kbps" } ?: qualityLabel(audioQuality)
                SectionHeading(
                    icon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    title = "Audio quality",
                    value = activeQualityLabel,
                )
                val qualitySegments = remember(availableAudioQualities) {
                    availableAudioQualities.map { option ->
                        SonoraSegment(option.quality, "${option.bitrateKbps} kbps")
                    }
                }
                val selectedQuality = if (liveBitrateKbps != null) {
                    availableAudioQualities.firstOrNull { it.bitrateKbps == liveBitrateKbps }?.quality
                } else {
                    availableAudioQualities.firstOrNull { it.quality == audioQuality }?.quality
                }
                SonoraSegmentedControl(
                    segments = qualitySegments,
                    selectedValue = selectedQuality,
                    onSelect = onSetAudioQuality,
                    equalWidth = true,
                    segmentHeight = 34.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xxs),
                )
                Spacer(modifier = Modifier.height(SonoraSpacing.sm))
            }

            // ---- Speed ----
            if (!song.isLive) {
                SectionHeading(
                    icon = { Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    title = stringResource(Res.string.player_playback_speed),
                    value = formatSpeed(playbackSpeed),
                )
                val speedSegments = remember {
                    SpeedPresets.map { speed -> SonoraSegment(speed, formatSpeed(speed)) }
                }
                val selectedSpeed = SpeedPresets.firstOrNull { abs(playbackSpeed - it) < 0.01f }
                SonoraSegmentedControl(
                    segments = speedSegments,
                    selectedValue = selectedSpeed,
                    onSelect = onSetPlaybackSpeed,
                    equalWidth = true,
                    segmentHeight = 34.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xxs),
                )
                Spacer(modifier = Modifier.height(SonoraSpacing.sm))
            }

            // ---- Sleep timer ----
            val timerActive = sleepTimerRemainingMs != null || sleepTimerEndOfSong
            SectionHeading(
                icon = { Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(20.dp)) },
                title = stringResource(Res.string.player_sleep_timer),
                value = when {
                    sleepTimerRemainingMs != null -> formatDurationMs(sleepTimerRemainingMs)
                    sleepTimerEndOfSong -> stringResource(Res.string.player_sleep_timer_end_of_song)
                    else -> stringResource(Res.string.player_sleep_timer_off)
                },
            )
            AnimatedVisibility(visible = timerActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xxs),
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (sleepTimerRemainingMs != null) {
                            stringResource(Res.string.player_sleep_stops_in, formatDurationMs(sleepTimerRemainingMs))
                        } else {
                            stringResource(Res.string.player_sleep_stops_after_song)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    if (sleepTimerRemainingMs != null) {
                        FilledTonalButton(onClick = { onSetSleepTimer(sleepTimerRemainingMs + FIVE_MINUTES_MS) }) {
                            Text(stringResource(Res.string.player_sleep_add_five))
                        }
                    }
                    TextButton(onClick = onCancelSleepTimer) {
                        Text(stringResource(Res.string.player_sleep_cancel))
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xxs),
                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SleepPresetMinutes.forEach { minutes ->
                    SonoraPillTab(
                        label = stringResource(Res.string.player_sleep_minutes, minutes),
                        selected = false,
                        onClick = { onSetSleepTimer(minutes * 60_000L) },
                    )
                }
                SonoraPillTab(
                    label = stringResource(Res.string.player_sleep_timer_end_of_song),
                    selected = sleepTimerEndOfSong,
                    onClick = onSetSleepTimerEndOfSong,
                )
            }
            Spacer(modifier = Modifier.height(SonoraSpacing.sm))
                }
            }
        }
    }
    if (showStoryCard) {
        DefaultStoryCardSheet(
            params = ShareLyricCardParams(
                allLines = emptyList(),
                initialIndex = 0,
                trackTitle = song.title,
                trackArtist = song.artist,
                artworkUrl = song.artworkUrl,
                accentColor = MaterialTheme.colorScheme.primary,
                onDismiss = { showStoryCard = false },
            ),
        )
    }
}

/** Round icon tile with a two-line label, used for the sheet's quick actions. */
@Composable
private fun OptionTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
            .clip(SonoraShapes.medium)
            .sonoraClickable(enabled = enabled, pressedScale = 0.94f, onClick = onClick)
            .padding(vertical = SonoraSpacing.xs, horizontal = SonoraSpacing.xxs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.height(SonoraSpacing.xxs))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sonoraClickable(onClick = onClick)
            .padding(horizontal = SonoraSpacing.md, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun SectionHeading(
    icon: @Composable () -> Unit,
    title: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
    ) {
        icon()
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
