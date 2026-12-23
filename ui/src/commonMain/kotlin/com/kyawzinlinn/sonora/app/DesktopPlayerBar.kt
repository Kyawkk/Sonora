package com.kyawzinlinn.sonora.app

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_like
import com.kyawzinlinn.sonora.core.designsystem.resources.lyrics_title
import com.kyawzinlinn.sonora.core.designsystem.resources.player_next
import com.kyawzinlinn.sonora.core.designsystem.resources.player_pause
import com.kyawzinlinn.sonora.core.designsystem.resources.player_play
import com.kyawzinlinn.sonora.core.designsystem.resources.player_previous
import com.kyawzinlinn.sonora.core.designsystem.resources.player_queue
import com.kyawzinlinn.sonora.core.designsystem.resources.player_repeat
import com.kyawzinlinn.sonora.core.designsystem.resources.player_shuffle
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.core.designsystem.theme.tabularNums
import com.kyawzinlinn.sonora.feature.player.formatDurationMs
import com.kyawzinlinn.sonora.playback.model.PlaybackPosition
import com.kyawzinlinn.sonora.playback.model.PlaybackSnapshot
import com.kyawzinlinn.sonora.playback.model.PlaybackStatus
import com.kyawzinlinn.sonora.playback.model.PlaybackTrack
import com.kyawzinlinn.sonora.playback.model.RepeatModeConfig
import com.kyawzinlinn.sonora.ui.components.sonoraFrostedGlass
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.flow.Flow
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun DesktopPlayerBar(
    snapshot: PlaybackSnapshot,
    positionFlow: Flow<PlaybackPosition>,
    isLiked: Boolean,
    activeSidePanel: DesktopSidePanel?,
    hazeState: HazeState?,
    onArtistClick: (PlaybackTrack) -> Unit,
    onToggleLike: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onRepeatClick: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleSidePanel: (DesktopSidePanel) -> Unit,
    onExpandNowPlaying: () -> Unit,
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val track = snapshot.currentTrack ?: return
    val position by positionFlow.collectAsStateWithLifecycle(initialValue = PlaybackPosition())
    val durationMs = position.durationMs.takeIf { it > 0L } ?: track.durationMs
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    val progress = if (isScrubbing) {
        scrubFraction
    } else if (durationMs > 0L) {
        (position.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .height(88.dp)
            .sonoraFrostedGlass(hazeState = hazeState),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = SonoraSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val morphBoundsTransform = remember {
                    BoundsTransform { _, _ ->
                        spring(
                            dampingRatio = 0.86f,
                            stiffness = Spring.StiffnessMediumLow,
                        )
                    }
                }
                // Left: Artwork + Title + Artist + Like
                Row(
                    modifier = Modifier.weight(0.28f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val artworkSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                        with(sharedTransitionScope) {
                            Modifier.sharedElement(
                                sharedContentState = rememberSharedContentState(key = "artwork_${track.id}"),
                                animatedVisibilityScope = animatedVisibilityScope,
                                boundsTransform = morphBoundsTransform,
                            )
                        }
                    } else {
                        Modifier
                    }
                    ArtworkThumbnail(
                        imageUrl = track.artworkUrl,
                        contentDescription = track.title,
                        size = 54.dp,
                        shape = SonoraShapes.small,
                        modifier = artworkSharedModifier
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                                shape = SonoraShapes.small,
                            )
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable(onClick = onExpandNowPlaying),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f, fill = false)) {
                        val titleSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                            with(sharedTransitionScope) {
                                Modifier.sharedBounds(
                                    sharedContentState = rememberSharedContentState(key = "title_${track.id}"),
                                    animatedVisibilityScope = animatedVisibilityScope,
                                    boundsTransform = morphBoundsTransform,
                                )
                            }
                        } else {
                            Modifier
                        }
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = titleSharedModifier
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable(onClick = onExpandNowPlaying),
                        )
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable { onArtistClick(track) },
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = onToggleLike,
                        modifier = Modifier.size(32.dp).pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Icon(
                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(Res.string.action_like),
                            tint = if (isLiked) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // Center: Transport controls + Scrubbable seekbar
                Column(
                    modifier = Modifier.weight(0.44f).padding(horizontal = SonoraSpacing.md),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(onClick = onShuffleClick, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = stringResource(Res.string.player_shuffle),
                                tint = if (snapshot.shuffleEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = onPreviousClick, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = stringResource(Res.string.player_previous),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Surface(
                            onClick = onPlayPauseClick,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (snapshot.status == PlaybackStatus.BUFFERING) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = stringResource(
                                            if (snapshot.isPlaying) Res.string.player_pause else Res.string.player_play,
                                        ),
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = onNextClick,
                            enabled = snapshot.hasNext,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = stringResource(Res.string.player_next),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        IconButton(onClick = onRepeatClick, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = if (snapshot.repeatMode == RepeatModeConfig.ONE) {
                                    Icons.Rounded.RepeatOne
                                } else {
                                    Icons.Rounded.Repeat
                                },
                                contentDescription = stringResource(Res.string.player_repeat),
                                tint = if (snapshot.repeatMode != RepeatModeConfig.OFF) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val displayPos = if (isScrubbing) (scrubFraction * durationMs).toLong() else position.positionMs
                        Text(
                            text = formatDurationMs(displayPos),
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        DesktopSeekBar(
                            progress = progress,
                            onScrub = {
                                isScrubbing = true
                                scrubFraction = it
                            },
                            onScrubFinished = {
                                if (durationMs > 0L) {
                                    onSeekTo((scrubFraction * durationMs).toLong())
                                }
                                isScrubbing = false
                            },
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp),
                        )
                        Text(
                            text = if (durationMs > 0L) formatDurationMs(durationMs) else "--:--",
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Right: Volume, Lyrics, Queue, Fullscreen Now Playing
                Row(
                    modifier = Modifier.weight(0.28f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val volumeController = com.kyawzinlinn.sonora.feature.player.LocalVolumeController.current
                    if (volumeController != null) {
                        val vol by volumeController.volume.collectAsState()
                        IconButton(
                            onClick = { volumeController.setVolume(if (vol > 0.01f) 0f else 0.8f) },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                imageVector = when {
                                    vol <= 0.01f -> Icons.AutoMirrored.Rounded.VolumeOff
                                    vol < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
                                    else -> Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                contentDescription = "Volume",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        DesktopSeekBar(
                            progress = vol,
                            onScrub = volumeController.setVolume,
                            onScrubFinished = {},
                            pillStyle = true,
                            modifier = Modifier.width(88.dp).padding(end = 6.dp),
                        )
                    }
                    DesktopBarToggleIcon(
                        icon = Icons.Rounded.Lyrics,
                        contentDescription = stringResource(Res.string.lyrics_title),
                        active = activeSidePanel == DesktopSidePanel.LYRICS,
                        onClick = { onToggleSidePanel(DesktopSidePanel.LYRICS) },
                    )
                    DesktopBarToggleIcon(
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = stringResource(Res.string.player_queue),
                        active = activeSidePanel == DesktopSidePanel.QUEUE,
                        onClick = { onToggleSidePanel(DesktopSidePanel.QUEUE) },
                    )
                    DesktopBarToggleIcon(
                        icon = Icons.Rounded.OpenInFull,
                        contentDescription = "Expand player",
                        active = false,
                        onClick = onExpandNowPlaying,
                    )
                }
            }
        }
    }
}

@Composable
private fun DesktopSeekBar(
    progress: Float,
    onScrub: (Float) -> Unit,
    onScrubFinished: () -> Unit,
    modifier: Modifier = Modifier,
    pillStyle: Boolean = false,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    var dragging by remember { mutableStateOf(false) }
    val active = hovered || dragging
    val clamped = progress.coerceIn(0f, 1f)
    val thumbSize by animateDpAsState(
        targetValue = if (active) 12.dp else 8.dp,
        animationSpec = tween(120),
        label = "seekThumb",
    )

    BoxWithConstraints(
        modifier = modifier
            .height(20.dp)
            .hoverable(interactionSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    onScrub((offset.x / width).coerceIn(0f, 1f))
                    onScrubFinished()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        onScrub((offset.x / width).coerceIn(0f, 1f))
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        onScrub((change.position.x / width).coerceIn(0f, 1f))
                    },
                    onDragEnd = {
                        dragging = false
                        onScrubFinished()
                    },
                    onDragCancel = {
                        dragging = false
                        onScrubFinished()
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val trackHeight = when {
            pillStyle && active -> 8.dp
            pillStyle -> 6.dp
            active -> 5.dp
            else -> 4.dp
        }
        val activeColor = MaterialTheme.colorScheme.primary
        val inactiveColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (pillStyle) 0.14f else 0.16f)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .clip(CircleShape)
                .background(inactiveColor),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(activeColor),
            )
        }

        if (!pillStyle) {
            val thumbOffset = (maxWidth - thumbSize) * clamped
            Box(
                modifier = Modifier
                    .padding(start = thumbOffset.coerceAtLeast(0.dp))
                    .size(thumbSize)
                    .clip(CircleShape)
                    .background(activeColor),
            )
        }
    }
}

@Composable
private fun DesktopBarToggleIcon(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val bgColor by animateColorAsState(
        targetValue = when {
            active -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
            hovered -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
            else -> Color.Transparent
        },
        animationSpec = tween(140),
        label = "barToggleBg",
    )
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(bgColor)
            .hoverable(interactionSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            modifier = Modifier.size(19.dp),
        )
    }
}
