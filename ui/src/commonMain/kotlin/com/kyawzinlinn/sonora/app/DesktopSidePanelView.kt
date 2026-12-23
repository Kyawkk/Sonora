package com.kyawzinlinn.sonora.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraPillTab
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.lyrics_title
import com.kyawzinlinn.sonora.core.designsystem.resources.player_queue
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.feature.player.LyricsPane
import com.kyawzinlinn.sonora.feature.player.LyricsUiState
import com.kyawzinlinn.sonora.feature.player.QueuePane
import com.kyawzinlinn.sonora.playback.model.PlaybackPosition
import com.kyawzinlinn.sonora.playback.model.PlaybackSnapshot
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource

@Composable
fun DesktopSidePanelView(
    activeTab: DesktopSidePanel,
    snapshot: PlaybackSnapshot,
    positionFlow: Flow<PlaybackPosition>,
    lyricsState: LyricsUiState,
    upcomingSongs: List<SongItem>,
    onSelectTab: (DesktopSidePanel) -> Unit,
    onClose: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onRetryLyrics: () -> Unit,
    onQueueItemClick: (Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    onUpcomingClick: (Int) -> Unit,
    onRemoveUpcoming: (Int) -> Unit,
    onMoveUpcoming: (Int, Int) -> Unit,
    onClearUpNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.width(320.dp).fillMaxHeight()) {
        VerticalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SonoraSpacing.sm, vertical = SonoraSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                ) {
                    SonoraPillTab(
                        selected = activeTab == DesktopSidePanel.QUEUE,
                        onClick = { onSelectTab(DesktopSidePanel.QUEUE) },
                        label = stringResource(Res.string.player_queue),
                    )
                    SonoraPillTab(
                        selected = activeTab == DesktopSidePanel.LYRICS,
                        onClick = { onSelectTab(DesktopSidePanel.LYRICS) },
                        label = stringResource(Res.string.lyrics_title),
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(onClick = onClose, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close panel",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        fadeIn(tween(SonoraMotion.FAST_DURATION_MS)) togetherWith
                            fadeOut(tween(SonoraMotion.FAST_DURATION_MS))
                    },
                    label = "desktopSidePanel",
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) { tab ->
                    if (tab == DesktopSidePanel.QUEUE) {
                        QueuePane(
                            queue = snapshot.queue,
                            currentIndex = snapshot.currentIndex,
                            onQueueItemClick = onQueueItemClick,
                            onRemoveQueueItem = onRemoveQueueItem,
                            onMoveQueueItem = onMoveQueueItem,
                            upcoming = upcomingSongs,
                            onUpcomingClick = onUpcomingClick,
                            onRemoveUpcoming = onRemoveUpcoming,
                            onMoveUpcoming = onMoveUpcoming,
                            onClearUpNext = onClearUpNext,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        LyricsPane(
                            uiState = lyricsState,
                            positionFlow = positionFlow,
                            onSeekTo = onSeekTo,
                            onRetry = onRetryLyrics,
                            trackId = snapshot.currentTrack?.id,
                            searchQuery = snapshot.currentTrack?.let { "${it.title} ${it.artist}".trim() },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}
