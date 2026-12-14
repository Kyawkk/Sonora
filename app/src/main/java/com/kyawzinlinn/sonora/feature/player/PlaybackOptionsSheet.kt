@file:OptIn(ExperimentalMaterial3Api::class)

package com.kyawzinlinn.sonora.feature.player

import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.ui.graphics.graphicsLayer
import com.kyawzinlinn.sonora.data.local.entity.DownloadStatus
import com.kyawzinlinn.sonora.domain.repository.DownloadItem
import androidx.compose.animation.AnimatedVisibility
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Cast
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
import androidx.compose.ui.platform.LocalContext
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
import com.kyawzinlinn.sonora.ui.components.copyTrackLink
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraPillTab
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.ui.components.SonoraGlassSheet
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val SpeedPresets = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
private val SleepPresetMinutes = listOf(5, 15, 30, 45, 60)
private const val FIVE_MINUTES_MS = 5 * 60_000L

/** "1.25x", "1x", "0.5x" — locale-independent, trailing zeros trimmed. */
internal fun formatSpeed(speed: Float): String =
    String.format(Locale.US, "%.2f", speed).trimEnd('0').trimEnd('.') + "x"

private enum class OptionsPage { Options, Playlists }

/**
 * Everything for the current song in one frosted-glass sheet: the song, quick actions (cast,
 * share, equalizer, playlist, radio, artist), playback speed and the sleep timer. Opened from the
 * player's ⋮ button and from the speed/timer pill.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AndroidPlaybackOptionsSheet(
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
) {
    val context = LocalContext.current
    val actions: TrackActionsViewModel? =
        if (LocalInspectionMode.current) null else koinViewModel<TrackActionsViewModel>()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf(OptionsPage.Options) }

    val isLocal = song.id.startsWith("local:")
    val canShare = !isLocal && !song.isLive

    val onResult: (TrackActionEvent) -> Unit = { event ->
        val message = when (event) {
            TrackActionEvent.PlayingNext -> context.getString(R.string.track_action_playing_next)
            TrackActionEvent.RadioStarted -> context.getString(R.string.track_action_radio_started)
            is TrackActionEvent.AddedToPlaylist ->
                context.getString(R.string.track_action_added_to_playlist, event.playlistTitle)
            is TrackActionEvent.Error -> event.message
        }
        Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show()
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
            BackHandler { page = OptionsPage.Options }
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
                OptionTile(Icons.Rounded.Cast, stringResource(R.string.player_cast_output)) { closeThen(onCast) }
                if (canShare) {
                    OptionTile(Icons.Rounded.Share, stringResource(R.string.action_share)) {
                        closeThen { ShareUtils.shareTrack(context, song.id, song.title, song.artist) }
                    }
                }
                OptionTile(Icons.Rounded.GraphicEq, stringResource(R.string.equalizer_title)) { closeThen(onOpenEqualizer) }
                if (!song.isLive && actions != null) {
                    OptionTile(Icons.AutoMirrored.Rounded.PlaylistAdd, stringResource(R.string.action_add_to_playlist)) {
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
                            done -> stringResource(R.string.download_status_completed)
                            busy -> stringResource(
                                R.string.download_status_downloading,
                                (downloadItem?.progressPercent ?: 0).coerceIn(0, 100),
                            )
                            else -> stringResource(R.string.action_download)
                        },
                        enabled = !busy && !done,
                    ) { closeThen(onDownload) }
                }
                if (!song.isLive && !isLocal && actions != null) {
                    OptionTile(Icons.Rounded.Radio, stringResource(R.string.action_start_radio)) {
                        closeThen { actions.startRadio(song, onResult) }
                    }
                }
                if (onGoToArtist != null) {
                    OptionTile(Icons.Rounded.Person, stringResource(R.string.action_go_to_artist)) { closeThen(onGoToArtist) }
                }
                if (canShare) {
                    OptionTile(Icons.Rounded.Link, stringResource(R.string.action_copy_link)) {
                        closeThen { copyTrackLink(context, song) }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = SonoraSpacing.xs),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )

            // ---- Speed ----
            if (!song.isLive) {
                SectionHeading(
                    icon = { Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(20.dp)) },
                    title = stringResource(R.string.player_playback_speed),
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
                title = stringResource(R.string.player_sleep_timer),
                value = when {
                    sleepTimerRemainingMs != null -> formatDurationMs(sleepTimerRemainingMs)
                    sleepTimerEndOfSong -> stringResource(R.string.player_sleep_timer_end_of_song)
                    else -> stringResource(R.string.player_sleep_timer_off)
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
                            stringResource(R.string.player_sleep_stops_in, formatDurationMs(sleepTimerRemainingMs))
                        } else {
                            stringResource(R.string.player_sleep_stops_after_song)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    if (sleepTimerRemainingMs != null) {
                        FilledTonalButton(onClick = { onSetSleepTimer(sleepTimerRemainingMs + FIVE_MINUTES_MS) }) {
                            Text(stringResource(R.string.player_sleep_add_five))
                        }
                    }
                    TextButton(onClick = onCancelSleepTimer) {
                        Text(stringResource(R.string.player_sleep_cancel))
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
                        label = stringResource(R.string.player_sleep_minutes, minutes),
                        selected = false,
                        onClick = { onSetSleepTimer(minutes * 60_000L) },
                    )
                }
                SonoraPillTab(
                    label = stringResource(R.string.player_sleep_timer_end_of_song),
                    selected = sleepTimerEndOfSong,
                    onClick = onSetSleepTimerEndOfSong,
                )
            }
            Spacer(modifier = Modifier.height(SonoraSpacing.sm))
        }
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
            .clickable(enabled = enabled, onClick = onClick)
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

/**
 * Small pill under the transport controls showing the active speed and/or remaining sleep time.
 * Tapping it opens [PlaybackOptionsSheet]. Hidden when both are at their defaults.
 */
@Composable
fun PlaybackOptionsPill(
    playbackSpeed: Float,
    sleepTimerRemainingMs: Long?,
    sleepTimerEndOfSong: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val speedActive = abs(playbackSpeed - 1f) > 0.01f
    val timerActive = sleepTimerRemainingMs != null || sleepTimerEndOfSong
    AnimatedVisibility(visible = speedActive || timerActive, modifier = modifier) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
            modifier = Modifier.clickable(onClick = onClick),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = SonoraSpacing.sm, vertical = SonoraSpacing.xxs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
            ) {
                if (speedActive) {
                    Icon(
                        Icons.Rounded.Speed,
                        contentDescription = stringResource(R.string.player_playback_speed),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = formatSpeed(playbackSpeed),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                if (timerActive) {
                    Icon(
                        Icons.Rounded.Timer,
                        contentDescription = stringResource(R.string.player_sleep_timer),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = sleepTimerRemainingMs?.let(::formatDurationMs)
                            ?: stringResource(R.string.player_sleep_timer_end_of_song),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }
    }
}

/** Plugs the Android options sheet into the shared player through [LocalPlaybackOptionsSheet]. */
val AndroidPlaybackOptionsSheetSlot: @Composable (PlaybackOptionsParams) -> Unit = { p ->
    AndroidPlaybackOptionsSheet(
        song = p.song,
        playbackSpeed = p.playbackSpeed,
        sleepTimerRemainingMs = p.sleepTimerRemainingMs,
        sleepTimerEndOfSong = p.sleepTimerEndOfSong,
        onSetPlaybackSpeed = p.onSetPlaybackSpeed,
        onSetSleepTimer = p.onSetSleepTimer,
        onSetSleepTimerEndOfSong = p.onSetSleepTimerEndOfSong,
        onCancelSleepTimer = p.onCancelSleepTimer,
        onCast = p.onCast,
        onOpenEqualizer = p.onOpenEqualizer,
        onGoToArtist = p.onGoToArtist,
        onDismiss = p.onDismiss,
        downloadItem = p.downloadItem,
        onDownload = p.onDownload,
    )
}
