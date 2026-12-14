package com.kyawzinlinn.sonora.feature.player

import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_like
import com.kyawzinlinn.sonora.core.designsystem.resources.action_more
import com.kyawzinlinn.sonora.core.designsystem.resources.action_unlike
import com.kyawzinlinn.sonora.core.designsystem.resources.lyrics_title
import com.kyawzinlinn.sonora.core.designsystem.resources.player_collapse
import com.kyawzinlinn.sonora.core.designsystem.resources.player_next
import com.kyawzinlinn.sonora.core.designsystem.resources.player_now_playing
import com.kyawzinlinn.sonora.core.designsystem.resources.player_pause
import com.kyawzinlinn.sonora.core.designsystem.resources.player_play
import com.kyawzinlinn.sonora.core.designsystem.resources.player_previous
import com.kyawzinlinn.sonora.core.designsystem.resources.player_queue
import com.kyawzinlinn.sonora.core.designsystem.resources.player_repeat
import com.kyawzinlinn.sonora.core.designsystem.resources.player_shuffle
import androidx.compose.animation.Crossfade
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.ui.semantics.contentDescription
import com.kyawzinlinn.sonora.data.local.entity.DownloadStatus
import com.kyawzinlinn.sonora.domain.repository.DownloadItem
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.kyawzinlinn.sonora.ui.components.LocalHazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.HazeMaterials
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.gestures.scrollBy
import kotlinx.coroutines.isActive
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.component.EmptyState
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraSeekBar
import com.kyawzinlinn.sonora.core.designsystem.component.TrackRow
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraTheme
import com.kyawzinlinn.sonora.core.designsystem.theme.tabularNums
import com.kyawzinlinn.sonora.playback.model.PlaybackPosition
import com.kyawzinlinn.sonora.playback.model.PlaybackSnapshot
import com.kyawzinlinn.sonora.playback.model.PlaybackStatus
import com.kyawzinlinn.sonora.playback.model.PlaybackTrack
import com.kyawzinlinn.sonora.playback.model.RepeatModeConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.TextButton
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.ui.components.BlurredArtworkBackdrop
import com.kyawzinlinn.sonora.ui.components.LightSystemBarIconsWhile
import com.kyawzinlinn.sonora.ui.components.PlatformBackHandler
import com.kyawzinlinn.sonora.ui.components.ImmersiveArtworkTheme
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import com.kyawzinlinn.sonora.ui.components.ImmersiveArtworkBackground

@Composable
fun NowPlayingTopBar(
    isCompactWidth: Boolean,
    audioQualityBadge: String?,
    isQueueActive: Boolean,
    isLyricsActive: Boolean,
    hasSleepTimer: Boolean,
    playbackSpeed: Float,
    onCollapse: () -> Unit,
    onCastClick: () -> Unit,
    onShareTrack: () -> Unit,
    onOpenPlaybackOptions: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onToggleQueue: () -> Unit,
    onToggleLyrics: () -> Unit,
) {

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SonoraSpacing.xs, vertical = SonoraSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onCollapse) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(Res.string.player_collapse),
            )
        }
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.player_now_playing),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (audioQualityBadge != null) {
                Spacer(modifier = Modifier.width(SonoraSpacing.xs))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                ) {
                    Text(
                        text = audioQualityBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
        // One compact set on every width: Lyrics, Queue and a More menu (cast, share, speed &
        // timer, equalizer). Speed and timer also show as a pill under the controls when active.
        run {
            IconButton(onClick = onToggleLyrics) {
                Icon(
                    imageVector = Icons.Rounded.Lyrics,
                    contentDescription = stringResource(Res.string.lyrics_title),
                    tint = if (isLyricsActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            IconButton(onClick = onToggleQueue) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = stringResource(Res.string.player_queue),
                    tint = if (isQueueActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            // ⋮ opens the song's options sheet (cast, share, equalizer, playlist, speed, timer…).
            IconButton(onClick = onOpenPlaybackOptions) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(Res.string.action_more),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun PlayerMainPane(
    track: PlaybackTrack,
    highResArtworkUrl: String?,
    accentColor: Color,
    snapshot: PlaybackSnapshot,
    positionFlow: Flow<PlaybackPosition>,
    isCurrentTrackLiked: Boolean,
    onToggleLike: () -> Unit,
    onArtistClick: (PlaybackTrack) -> Unit,
    onPlayPauseClick: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNextClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onRepeatClick: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenPlaybackOptions: () -> Unit = {},
    isFullScreenExpanded: Boolean = false,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val artworkScale by animateFloatAsState(
        targetValue = if (snapshot.isPlaying) 1.0f else 0.94f,
        animationSpec = SonoraMotion.responsiveSpring(),
        label = "artworkScale",
    )
    val artworkSize by animateDpAsState(
        targetValue = if (isFullScreenExpanded) 400.dp else 360.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "artworkSize",
    )
    val controlsMaxWidth by animateDpAsState(
        targetValue = if (isFullScreenExpanded) 560.dp else 420.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "controlsMaxWidth",
    )

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val maxArtByHeight = (maxHeight - 250.dp).coerceAtLeast(132.dp)
        val maxArtByWidth = (maxWidth * 0.88f).coerceAtLeast(132.dp)
        val clampedArtSize = minOf(artworkSize, maxArtByHeight, maxArtByWidth)
        val artSpacer = when {
            maxHeight < 460.dp -> SonoraSpacing.sm
            isFullScreenExpanded -> SonoraSpacing.xxl
            else -> SonoraSpacing.xl
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val artworkSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                with(sharedTransitionScope) {
                    Modifier.sharedElement(
                        sharedContentState = rememberSharedContentState(key = "artwork_${track.id}"),
                        animatedVisibilityScope = animatedVisibilityScope,
                    )
                }
            } else {
                Modifier
            }
            ArtworkThumbnail(
                imageUrl = highResArtworkUrl,
                contentDescription = track.title,
                size = 400.dp,
                shape = SonoraShapes.extraLarge,
                modifier = artworkSharedModifier
                    .size(clampedArtSize)
                    .graphicsLayer {
                        scaleX = artworkScale
                        scaleY = artworkScale
                    }
                    // Glow in the artwork's own colour.
                    .shadow(
                        elevation = if (isFullScreenExpanded) 32.dp else 28.dp,
                        shape = SonoraShapes.extraLarge,
                        ambientColor = accentColor,
                        spotColor = accentColor,
                    ),
            )
            Spacer(modifier = Modifier.height(artSpacer))

        Column(
            modifier = Modifier
                .widthIn(max = controlsMaxWidth)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.Start,
        ) {
            val titleSharedModifier = if (sharedTransitionScope != null && animatedVisibilityScope != null) {
                with(sharedTransitionScope) {
                    Modifier.sharedBounds(
                        sharedContentState = rememberSharedContentState(key = "title_${track.id}"),
                        animatedVisibilityScope = animatedVisibilityScope,
                    )
                }
            } else {
                Modifier
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        // Long titles scroll instead of being cut off.
                        modifier = titleSharedModifier.basicMarquee(initialDelayMillis = 2_000),
                    )
                    Spacer(modifier = Modifier.height(SonoraSpacing.xxs))
                    val canOpenArtist = !track.isLocal && !track.isLiveStream && track.artist.isNotBlank()
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = if (canOpenArtist) {
                            Modifier
                                .clip(SonoraShapes.small)
                                .clickable { onArtistClick(track) }
                                .padding(vertical = 2.dp)
                        } else {
                            Modifier
                        },
                    ) {
                        Text(
                            text = track.artist,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (canOpenArtist) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                val haptics = LocalHapticFeedback.current
                val heartScale by animateFloatAsState(
                    targetValue = if (isCurrentTrackLiked) 1.15f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                    label = "likeHeartScale",
                )
                val hazeState = LocalHazeState.current
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleLike()
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .then(
                            if (hazeState != null) {
                                Modifier.hazeEffect(
                                    state = hazeState,
                                    style = HazeMaterials.thin(),
                                )
                            } else {
                                Modifier
                            },
                        )
                        .background(
                            if (hazeState != null) {
                                Color.White.copy(alpha = 0.12f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.40f)
                            },
                        ),
                ) {
                    Icon(
                        imageVector = if (isCurrentTrackLiked) {
                            Icons.Rounded.Favorite
                        } else {
                            Icons.Rounded.FavoriteBorder
                        },
                        contentDescription = stringResource(
                            if (isCurrentTrackLiked) Res.string.action_unlike else Res.string.action_like,
                        ),
                        tint = if (isCurrentTrackLiked) {
                            accentColor
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(24.dp).graphicsLayer {
                            scaleX = heartScale
                            scaleY = heartScale
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(SonoraSpacing.lg))

            PlaybackSeekBar(
                positionFlow = positionFlow,
                isLiveStream = track.isLiveStream,
                accentColor = accentColor,
                onSeekTo = onSeekTo,
            )

            Spacer(modifier = Modifier.height(SonoraSpacing.lg))

            TransportControls(
                isPlaying = snapshot.isPlaying,
                isBuffering = snapshot.status == PlaybackStatus.BUFFERING,
                hasNext = snapshot.hasNext,
                hasPrevious = snapshot.hasPrevious,
                shuffleEnabled = snapshot.shuffleEnabled,
                repeatMode = snapshot.repeatMode,
                accentColor = accentColor,
                onPlayPauseClick = onPlayPauseClick,
                onNextClick = onNextClick,
                onPreviousClick = onPreviousClick,
                onShuffleClick = onShuffleClick,
                onRepeatClick = onRepeatClick,
            )

            PlaybackOptionsPill(
                playbackSpeed = snapshot.playbackSpeed,
                sleepTimerRemainingMs = snapshot.sleepTimerRemainingMs,
                sleepTimerEndOfSong = snapshot.sleepTimerEndOfSong,
                onClick = onOpenPlaybackOptions,
                modifier = Modifier.padding(top = SonoraSpacing.sm),
            )
        }
        }
    }
}

@Composable
fun PlaybackSeekBar(
    positionFlow: Flow<PlaybackPosition>,
    isLiveStream: Boolean,
    accentColor: Color,
    onSeekTo: (Long) -> Unit,
) {
    val position by positionFlow.collectAsStateWithLifecycle(initialValue = PlaybackPosition())
    var dragFraction by remember(position.durationMs) { mutableStateOf<Float?>(null) }

    val durationMs = position.durationMs.coerceAtLeast(0L)
    val sliderValue = dragFraction ?: if (durationMs > 0L) {
        (position.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val bufferedFraction = if (durationMs > 0L) {
        (position.bufferedPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val displayedPositionMs = dragFraction?.let { (it * durationMs).toLong() } ?: position.positionMs

    Column(modifier = Modifier.fillMaxWidth()) {
        SonoraSeekBar(
            value = sliderValue,
            bufferedFraction = bufferedFraction,
            onValueChange = { fraction ->
                if (!isLiveStream && durationMs > 0L) {
                    dragFraction = fraction
                }
            },
            onValueChangeFinished = {
                val targetFraction = dragFraction
                dragFraction = null
                if (targetFraction != null && durationMs > 0L) {
                    onSeekTo((targetFraction * durationMs).toLong())
                }
            },
            enabled = !isLiveStream && durationMs > 0L,
            accentColor = accentColor,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatDurationMs(displayedPositionMs),
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatDurationMs(durationMs),
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun TransportControls(
    isPlaying: Boolean,
    isBuffering: Boolean,
    hasNext: Boolean,
    hasPrevious: Boolean,
    shuffleEnabled: Boolean,
    repeatMode: RepeatModeConfig,
    accentColor: Color,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onRepeatClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onShuffleClick) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = stringResource(Res.string.player_shuffle),
                tint = if (shuffleEnabled) {
                    accentColor
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }

        IconButton(
            onClick = onPreviousClick,
            enabled = hasPrevious,
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = stringResource(Res.string.player_previous),
                modifier = Modifier.size(40.dp),
            )
        }

        val haptics = LocalHapticFeedback.current
        val buttonContentColor = contrastingContentColor(accentColor)
        FilledIconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPlayPauseClick()
            },
            shape = CircleShape,
            modifier = Modifier.size(76.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = accentColor,
                contentColor = buttonContentColor,
            ),
        ) {
            if (isBuffering) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    color = buttonContentColor,
                    strokeWidth = 2.5.dp,
                )
            } else {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(
                        if (isPlaying) Res.string.player_pause else Res.string.player_play,
                    ),
                    modifier = Modifier.size(38.dp),
                )
            }
        }

        IconButton(
            onClick = onNextClick,
            enabled = hasNext,
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = stringResource(Res.string.player_next),
                modifier = Modifier.size(40.dp),
            )
        }

        IconButton(onClick = onRepeatClick) {
            Icon(
                imageVector = if (repeatMode == RepeatModeConfig.ONE) {
                    Icons.Rounded.RepeatOne
                } else {
                    Icons.Rounded.Repeat
                },
                contentDescription = stringResource(Res.string.player_repeat),
                tint = if (repeatMode != RepeatModeConfig.OFF) {
                    accentColor
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}
