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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.GraphicEq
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

private enum class OptionsPage { Options, Playlists }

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

        if (page == OptionsPage.Playlists && actions != null) {
            PlatformBackHandler { page = OptionsPage.Options }
            val playlists by actions.customPlaylists.collectAsStateWithLifecycle()
            PlaylistPickerPage(
                playlists = playlists,
                onBack = { page = OptionsPage.Options },
                onPlaylistSelected = { playlist -> closeThen { actions.addToPlaylist(playlist, song, onResult) } },
                onCreatePlaylist = { name -> closeThen { actions.createPlaylistWithSong(name, song, onResult) } },
            )
            return@SonoraGlassSheet
        }

        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            // ---- Quick actions ----
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = SonoraSpacing.sm, vertical = SonoraSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xxs),
            ) {
                if (platform.castSupported) {
                    OptionTile(Icons.Rounded.Cast, stringResource(Res.string.player_cast_output)) { closeThen(onCast) }
                }
                if (!song.id.startsWith("local:")) {
                    OptionTile(Icons.Rounded.Devices, "Play on device") { closeThen(onHandoff) }
                }
                if (canShare) {
                    OptionTile(Icons.Rounded.Share, stringResource(Res.string.action_share)) {
                        closeThen { platform.shareTrack(song.id, song.title, song.artist) }
                    }
                }
                if (!song.isLive) {
                    OptionTile(Icons.Rounded.AutoAwesome, "Story Card") {
                        showStoryCard = true
                    }
                }
                if (platform.equalizerSupported) {
                    OptionTile(Icons.Rounded.GraphicEq, stringResource(Res.string.equalizer_title)) { closeThen(onOpenEqualizer) }
                }
                if (!song.isLive && actions != null) {
                    OptionTile(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(Res.string.action_add_to_playlist)) {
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
                            busy -> stringResource(
                                Res.string.download_status_downloading,
                                (downloadItem?.progressPercent ?: 0).coerceIn(0, 100),
                            )
                            else -> stringResource(Res.string.action_download)
                        },
                        enabled = !busy && !done,
                    ) { closeThen(onDownload) }
                }
                if (!song.isLive && !isLocal && actions != null) {
                    OptionTile(Icons.Rounded.Radio, stringResource(Res.string.action_start_radio)) {
                        closeThen { actions.startRadio(song, onResult) }
                    }
                }
                if (onGoToArtist != null) {
                    OptionTile(Icons.Rounded.Person, stringResource(Res.string.action_go_to_artist)) { closeThen(onGoToArtist) }
                }
                if (canShare) {
                    OptionTile(Icons.Rounded.Link, stringResource(Res.string.action_copy_link)) {
                        closeThen {
                            copyToClipboard(platform.trackLink(song.id))
                            toast(msgLinkCopied)
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = SonoraSpacing.xs),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )

            // ---- Audio quality ----
            if (!song.isLive && !isLocal && availableAudioQualities.isNotEmpty()) {
                val activeQualityLabel = liveBitrateKbps?.let { "$it kbps" } ?: qualityLabel(audioQuality)
                SectionHeading(
                    icon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    title = "Audio quality",
                    value = activeQualityLabel,
                )
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SonoraSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                ) {
                    availableAudioQualities.forEach { option ->
                        val isSelected = if (liveBitrateKbps != null) {
                            option.bitrateKbps == liveBitrateKbps
                        } else {
                            audioQuality == option.quality
                        }
                        SonoraPillTab(
                            label = "${option.bitrateKbps} kbps",
                            selected = isSelected,
                            onClick = { onSetAudioQuality(option.quality) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(SonoraSpacing.sm))
            }

            // ---- Audio path & output ----
            run {
                val sourceLabel = when {
                    isLocal -> "Local audio file"
                    song.isLive -> "Live radio stream"
                    downloadItem?.status == DownloadStatus.COMPLETED -> "Offline downloaded track"
                    else -> "YouTube Music adaptive stream"
                }
                val bitrateLabel = when {
                    isLocal -> "Original file quality"
                    song.isLive -> "Live stream"
                    liveBitrateKbps != null -> "$liveBitrateKbps kbps (${qualityLabel(audioQuality)})"
                    else -> qualityLabel(audioQuality)
                }
                Surface(
                    shape = SonoraShapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Audio Path",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "Source: $sourceLabel",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Quality: $bitrateLabel • Speed: ${formatSpeed(playbackSpeed)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(SonoraSpacing.sm))
            }

            // ---- Speed ----
            if (!song.isLive) {
                SectionHeading(
                    icon = { Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    title = stringResource(Res.string.player_playback_speed),
                    value = formatSpeed(playbackSpeed),
                )
                var sliderValue by remember(playbackSpeed) { mutableFloatStateOf(playbackSpeed) }
                Slider(
                    value = sliderValue,
                    onValueChange = {
                        val snapped = (it * 20f).roundToInt() / 20f
                        sliderValue = snapped
                        if (abs(snapped - playbackSpeed) > 0.001f) onSetPlaybackSpeed(snapped)
                    },
                    valueRange = 0.5f..2f,
                    steps = 29,
                    modifier = Modifier.padding(horizontal = SonoraSpacing.md),
                )
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SonoraSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                ) {
                    SpeedPresets.forEach { speed ->
                        SonoraPillTab(
                            label = formatSpeed(speed),
                            selected = abs(playbackSpeed - speed) < 0.01f,
                            onClick = { onSetPlaybackSpeed(speed) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(SonoraSpacing.md))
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
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xxs),
                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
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
private fun OptionTile(icon: ImageVector, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(80.dp)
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
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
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
