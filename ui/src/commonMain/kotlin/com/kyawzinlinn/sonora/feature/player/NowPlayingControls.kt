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
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.flow.StateFlow
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraSeekBar
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraSegment
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraSegmentedControl
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import com.kyawzinlinn.sonora.data.local.entity.DownloadStatus
import com.kyawzinlinn.sonora.domain.repository.DownloadItem
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.launch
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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.draw.drawWithCache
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
import com.kyawzinlinn.sonora.core.designsystem.component.PlayPauseMorphIcon
import com.kyawzinlinn.sonora.core.designsystem.component.PrefetchArtwork
import com.kyawzinlinn.sonora.core.designsystem.icon.SonoraIcons
import com.kyawzinlinn.sonora.core.designsystem.component.EmptyState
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
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
    onHandoffClick: () -> Unit = {},
    onOpenSignalPath: () -> Unit = onOpenPlaybackOptions,
    onOpenKaraoke: () -> Unit = {},
    showSidePaneReopen: Boolean = false,
) {
    val karaokeState by com.kyawzinlinn.sonora.playback.model.AudioDspSettings.karaokeState.collectAsState()
    val platform = LocalPlayerPlatformActions.current

    val iconBtnModifier = if (isCompactWidth) Modifier.size(38.dp) else Modifier
    Layout(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SonoraSpacing.xs, vertical = SonoraSpacing.xxs),
        content = {
            IconButton(onClick = onCollapse, modifier = iconBtnModifier) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(Res.string.player_collapse),
                )
            }
            Row(
                modifier = Modifier.padding(horizontal = SonoraSpacing.xxs),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (audioQualityBadge != null) {
                    Surface(
                        onClick = onOpenSignalPath,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.09f),
                        border = androidx.compose.foundation.BorderStroke(
                            width = 0.75.dp,
                            color = Color.White.copy(alpha = 0.16f),
                        ),
                    ) {
                        Text(
                            text = audioQualityBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showSidePaneReopen) {
                    IconButton(onClick = onToggleQueue, modifier = iconBtnModifier) {
                        Icon(
                            imageVector = SonoraIcons.QueueStack,
                            contentDescription = stringResource(Res.string.player_queue),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onOpenKaraoke, modifier = iconBtnModifier) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Karaoke mode",
                        tint = if (karaokeState.enabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                if (platform.castSupported) {
                    IconButton(onClick = onCastClick, modifier = iconBtnModifier) {
                        Icon(
                            imageVector = Icons.Rounded.Cast,
                            contentDescription = "Change audio output",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (!isCompactWidth) {
                    IconButton(onClick = onHandoffClick, modifier = iconBtnModifier) {
                        Icon(
                            imageVector = Icons.Rounded.Devices,
                            contentDescription = "Continue on another device",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                // ⋮ opens the song's options sheet (cast, share, equalizer, playlist, speed, timer…).
                IconButton(onClick = onOpenPlaybackOptions, modifier = iconBtnModifier) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(Res.string.action_more),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val left = measurables[0].measure(loose)
        val right = measurables[2].measure(loose)
        val maxCenterWidth = (constraints.maxWidth - left.width - right.width).coerceAtLeast(0)
        val center = measurables[1].measure(loose.copy(maxWidth = maxCenterWidth))
        val width = constraints.maxWidth
        val height = maxOf(left.height, center.height, right.height)
        val idealCenterX = (width - center.width) / 2
        val maxCenterX = (width - right.width - center.width).coerceAtLeast(left.width)
        val centerX = idealCenterX.coerceIn(left.width, maxCenterX)
        layout(width, height) {
            left.placeRelative(0, (height - left.height) / 2)
            center.placeRelative(centerX, (height - center.height) / 2)
            right.placeRelative(width - right.width, (height - right.height) / 2)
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
    showLyrics: Boolean = false,
    lyricsFullScreen: Boolean = false,
    hideExpandedArtwork: Boolean = false,
    animatedAlbumArt: Boolean = true,
    lyricsContent: (@Composable (Modifier) -> Unit)? = null,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val artworkScaleState = animateFloatAsState(
        targetValue = if (snapshot.isPlaying || showLyrics) 1.0f else 0.87f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = 260f,
        ),
        label = "artworkScale",
    )
    val isLivingArtActive = animatedAlbumArt && snapshot.isPlaying && !showLyrics
    val livingProgressState = animateFloatAsState(
        targetValue = if (isLivingArtActive) 1f else 0f,
        animationSpec = tween(durationMillis = 600),
        label = "livingProgress",
    )
    val audioEnergyState = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    LaunchedEffect(isLivingArtActive) {
        if (!isLivingArtActive) {
            audioEnergyState.floatValue = 0f
            return@LaunchedEffect
        }
        while (true) {
            val target = com.kyawzinlinn.sonora.playback.model.AudioDspSettings.audioEnergy
            val cur = audioEnergyState.floatValue
            audioEnergyState.floatValue = cur + 0.28f * (target - cur)
            kotlinx.coroutines.delay(40L)
        }
    }
    val zeroBreath = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val breathPhaseState: androidx.compose.runtime.State<Float>
    val ambientDriftState: androidx.compose.runtime.State<Float>
    val sheenPhaseState: androidx.compose.runtime.State<Float>
    if (isLivingArtActive || livingProgressState.value > 0.001f) {
        val livingTransition = rememberInfiniteTransition(label = "livingArtwork")
        breathPhaseState = livingTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "breathPhase",
        )
        ambientDriftState = livingTransition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "ambientDrift",
        )
        sheenPhaseState = livingTransition.animateFloat(
            initialValue = -0.35f,
            targetValue = 1.35f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 8200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "sheenPhase",
        )
    } else {
        breathPhaseState = zeroBreath
        ambientDriftState = zeroBreath
        sheenPhaseState = zeroBreath
    }
    val lyricsProgressState = animateFloatAsState(
        targetValue = if (showLyrics) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.88f,
            stiffness = 340f,
        ),
        label = "lyricsMotionProgress",
    )
    val fullScreenProgressState = animateFloatAsState(
        targetValue = if (showLyrics && lyricsFullScreen) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.88f,
            stiffness = 340f,
        ),
        label = "lyricsFullScreenProgress",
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
        val density = LocalDensity.current
        val artSwipeOffset = remember(track.id) { Animatable(0f) }
        val artSwipeScope = rememberCoroutineScope()
        val artHaptics = LocalHapticFeedback.current
        val swipeThresholdPx = with(density) { 84.dp.toPx() }

        // Pre-warm adjacent queue artwork so Next/Prev skips never pop in mid-animation.
        PrefetchArtwork(snapshot.queue.getOrNull(snapshot.currentIndex + 1)?.artworkUrl?.let { highResArtworkUrl(it) })
        PrefetchArtwork(snapshot.queue.getOrNull(snapshot.currentIndex - 1)?.artworkUrl?.let { highResArtworkUrl(it) })

        // Track skip direction (+1 = forward, -1 = backward) for directional 3D card choreography.
        var lastTrackId by remember { mutableStateOf(track.id) }
        var lastQueueIndex by remember { mutableIntStateOf(snapshot.currentIndex) }
        var trackDirection by remember { mutableIntStateOf(1) }
        if (track.id != lastTrackId) {
            trackDirection = when {
                snapshot.currentIndex > lastQueueIndex -> 1
                snapshot.currentIndex < lastQueueIndex -> -1
                else -> 1
            }
            lastTrackId = track.id
            lastQueueIndex = snapshot.currentIndex
        } else if (snapshot.currentIndex != lastQueueIndex) {
            lastQueueIndex = snapshot.currentIndex
        }

        val haloPulse = remember { Animatable(1f) }
        LaunchedEffect(track.id) {
            haloPulse.snapTo(1f)
            haloPulse.animateTo(
                targetValue = 1.16f,
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
            )
            haloPulse.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
            )
        }

        Layout(
            modifier = Modifier.fillMaxSize(),
            content = {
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
                val cornerRadius = if (showLyrics) 44.dp else 24.dp
                val artShape = androidx.compose.foundation.shape.RoundedCornerShape(cornerRadius)
                Box(
                    modifier = artworkSharedModifier
                        .layoutId("motion_art")
                        .then(
                            if (!showLyrics) {
                                Modifier.pointerInput(track.id, snapshot.hasNext, snapshot.hasPrevious) {
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            val dx = artSwipeOffset.value
                                            when {
                                                dx < -swipeThresholdPx && snapshot.hasNext -> {
                                                    artHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onNextClick()
                                                }
                                                dx > swipeThresholdPx && snapshot.hasPrevious -> {
                                                    artHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onPreviousClick()
                                                }
                                            }
                                            artSwipeScope.launch {
                                                artSwipeOffset.animateTo(
                                                    0f,
                                                    spring(
                                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                                        stiffness = Spring.StiffnessMedium,
                                                    ),
                                                )
                                            }
                                        },
                                        onDragCancel = {
                                            artSwipeScope.launch {
                                                artSwipeOffset.animateTo(0f, SonoraMotion.responsiveSpring())
                                            }
                                        },
                                    ) { change, dragAmount ->
                                        change.consume()
                                        val next = artSwipeOffset.value + dragAmount
                                        val canMove = (next < 0f && snapshot.hasNext) || (next > 0f && snapshot.hasPrevious)
                                        val damped = if (canMove) next else next * 0.25f
                                        artSwipeScope.launch {
                                            artSwipeOffset.snapTo(damped.coerceIn(-swipeThresholdPx * 2.2f, swipeThresholdPx * 2.2f))
                                        }
                                    }
                                }
                            } else {
                                Modifier
                            },
                        )
                        .graphicsLayer {
                            val dx = if (showLyrics) 0f else artSwipeOffset.value
                            val baseScale = artworkScaleState.value
                            val lw = livingProgressState.value
                            val breath = lw * breathPhaseState.value
                            val drift = lw * ambientDriftState.value
                            val s = baseScale * (1f + 0.024f * breath)
                            val visibilityAlpha = if (hideExpandedArtwork) lyricsProgressState.value else 1f
                            cameraDistance = 14f * density.density
                            translationX = dx + drift * 3.5.dp.toPx()
                            translationY = -breath * 4.dp.toPx()
                            rotationX = -1.8f * breath
                            rotationY = 2.6f * drift
                            rotationZ = (dx / 42f).coerceIn(-6f, 6f) + drift * 0.55f
                            alpha = visibilityAlpha * (1f - (kotlin.math.abs(dx) / (swipeThresholdPx * 4f))).coerceIn(0.6f, 1f)
                            scaleX = s
                            scaleY = s
                        },
                ) {
                    // Colored ambient halo radiating beneath the cover (fades out in compact lyrics mode).
                    if (!showLyrics) {
                        val haloPlayScale by animateFloatAsState(
                            targetValue = if (snapshot.isPlaying) 0.96f else 0.88f,
                            animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
                            label = "haloPlayScale",
                        )
                        val haloPlayAlpha by animateFloatAsState(
                            targetValue = if (snapshot.isPlaying) 0.34f else 0.14f,
                            animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing),
                            label = "haloPlayAlpha",
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    clip = false
                                    val lw = livingProgressState.value
                                    val breath = lw * breathPhaseState.value
                                    val drift = lw * ambientDriftState.value
                                    val energy = lw * audioEnergyState.floatValue
                                    translationX = drift * 6.dp.toPx()
                                    translationY = 4.dp.toPx() - breath * 3.dp.toPx()
                                    val pulse = haloPulse.value * (1f + 0.05f * breath + 0.07f * energy)
                                    scaleX = haloPlayScale * pulse * 1.28f
                                    scaleY = haloPlayScale * pulse * 1.28f
                                    alpha = (haloPlayAlpha + 0.10f * energy).coerceAtMost(0.45f) * (1f - lyricsProgressState.value)
                                }
                                .drawWithCache {
                                    val radius = size.minDimension * 0.5f
                                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                                    val glow = Brush.radialGradient(
                                        0.0f to accentColor.copy(alpha = 0.55f),
                                        0.55f to accentColor.copy(alpha = 0.18f),
                                        1.0f to Color.Transparent,
                                        center = center,
                                        radius = radius.coerceAtLeast(1f),
                                    )
                                    onDrawBehind {
                                        drawCircle(brush = glow, radius = radius, center = center)
                                    }
                                },
                        )
                    }
                    val playShadowElevation by animateDpAsState(
                        targetValue = if (snapshot.isPlaying) {
                            if (isFullScreenExpanded) 18.dp else 14.dp
                        } else {
                            6.dp
                        },
                        animationSpec = SonoraMotion.responsiveSpring(),
                        label = "artworkShadowElevation",
                    )
                    val premiumEase = remember { CubicBezierEasing(0.16f, 1f, 0.3f, 1f) }
                    AnimatedContent(
                        targetState = track.id to highResArtworkUrl,
                        transitionSpec = {
                            (fadeIn(tween(durationMillis = 520, easing = premiumEase))) togetherWith
                                fadeOut(tween(durationMillis = 380, easing = FastOutLinearInEasing)) using
                                SizeTransform(clip = false)
                        },
                        label = "artworkTrackTransition",
                    ) { (_, artUrl) ->
                        val cardTilt by transition.animateFloat(
                            transitionSpec = { tween(durationMillis = 540, easing = premiumEase) },
                            label = "cardTilt",
                        ) { state ->
                            when (state) {
                                EnterExitState.PreEnter -> trackDirection * -12f
                                EnterExitState.Visible -> 0f
                                EnterExitState.PostExit -> trackDirection * 10f
                            }
                        }
                        val cardScale by transition.animateFloat(
                            transitionSpec = { tween(durationMillis = 540, easing = premiumEase) },
                            label = "cardScale",
                        ) { state ->
                            when (state) {
                                EnterExitState.PreEnter -> 0.86f
                                EnterExitState.Visible -> 1f
                                EnterExitState.PostExit -> 0.86f
                            }
                        }
                        val cardShift by transition.animateFloat(
                            transitionSpec = { tween(durationMillis = 540, easing = premiumEase) },
                            label = "cardShift",
                        ) { state ->
                            when (state) {
                                EnterExitState.PreEnter -> trackDirection * 0.28f
                                EnterExitState.Visible -> 0f
                                EnterExitState.PostExit -> -trackDirection * 0.24f
                            }
                        }
                        ArtworkThumbnail(
                            imageUrl = artUrl,
                            contentDescription = track.title,
                            size = 400.dp,
                            shape = artShape,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    cameraDistance = 14f * density.density
                                    translationX = size.width * cardShift
                                    rotationY = cardTilt
                                    scaleX = cardScale
                                    scaleY = cardScale
                                }
                                .shadow(
                                    elevation = playShadowElevation,
                                    shape = artShape,
                                    ambientColor = Color.Black.copy(alpha = if (snapshot.isPlaying) 0.36f else 0.20f),
                                    spotColor = Color.Black.copy(alpha = if (snapshot.isPlaying) 0.36f else 0.20f),
                                )
                                .clip(artShape)
                                .border(
                                    width = 0.85.dp,
                                    brush = Brush.linearGradient(
                                        0f to Color.White.copy(alpha = 0.30f),
                                        0.5f to Color.White.copy(alpha = 0.10f),
                                        1f to Color.White.copy(alpha = 0.04f),
                                    ),
                                    shape = artShape,
                                )
                                .drawWithContent {
                                    drawContent()
                                    val lw = livingProgressState.value
                                    if (lw > 0.01f) {
                                        val sp = sheenPhaseState.value
                                        val bandStart = size.width * (sp - 0.35f)
                                        val bandEnd = size.width * (sp + 0.35f)
                                        drawRect(
                                            brush = Brush.linearGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.White.copy(alpha = 0.085f * lw),
                                                    Color.Transparent,
                                                ),
                                                start = Offset(bandStart, 0f),
                                                end = Offset(bandEnd, size.height),
                                            ),
                                        )
                                    }
                                },
                        )
                    }
                }

                Row(
                    modifier = Modifier.layoutId("motion_header"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val headerEase = remember { CubicBezierEasing(0.16f, 1f, 0.3f, 1f) }
                    AnimatedContent(
                        targetState = Triple(track.id, track.title, track.artist),
                        transitionSpec = {
                            (fadeIn(tween(durationMillis = 380, delayMillis = 70, easing = headerEase)) +
                                slideInHorizontally(tween(durationMillis = 420, delayMillis = 70, easing = headerEase)) {
                                    trackDirection * (it / 7).coerceIn(16, 48)
                                }) togetherWith (
                                fadeOut(tween(durationMillis = 220, easing = FastOutLinearInEasing)) +
                                    slideOutHorizontally(tween(durationMillis = 240, easing = FastOutLinearInEasing)) {
                                        -trackDirection * (it / 7).coerceIn(16, 48)
                                    }
                                ) using SizeTransform(clip = false)
                        },
                        label = "trackHeaderTransition",
                        modifier = Modifier.weight(1f),
                    ) { (itemId, titleText, artistText) ->
                        val itemTitleSharedModifier = if (itemId == track.id &&
                            sharedTransitionScope != null &&
                            animatedVisibilityScope != null
                        ) {
                            with(sharedTransitionScope) {
                                Modifier.sharedBounds(
                                    sharedContentState = rememberSharedContentState(key = "title_$itemId"),
                                    animatedVisibilityScope = animatedVisibilityScope,
                                )
                            }
                        } else {
                            Modifier
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                modifier = itemTitleSharedModifier.basicMarquee(initialDelayMillis = 2_000),
                            )
                            Spacer(modifier = Modifier.height(SonoraSpacing.xxs))
                            val canOpenArtist = !track.isLocal && !track.isLiveStream &&
                                artistText.isNotBlank() &&
                                !artistText.equals("TikTok", ignoreCase = true) &&
                                !artistText.equals("YouTube", ignoreCase = true)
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
                                    text = artistText,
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
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleLike()
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .border(0.5.dp, Color.White.copy(alpha = 0.18f), CircleShape),
                    ) {
                        Icon(
                            imageVector = if (isCurrentTrackLiked) {
                                SonoraIcons.HeartFilled
                            } else {
                                SonoraIcons.HeartOutlined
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

                val showLyricsLayer by remember(lyricsContent, showLyrics) {
                    androidx.compose.runtime.derivedStateOf {
                        lyricsContent != null && (showLyrics || lyricsProgressState.value > 0.01f)
                    }
                }
                if (showLyricsLayer && lyricsContent != null) {
                    lyricsContent(
                        Modifier.layoutId("motion_lyrics"),
                    )
                }

                Column(
                    modifier = Modifier.layoutId("motion_controls"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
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
                    val volumeController = LocalVolumeController.current
                    if (volumeController != null) {
                        val currentVolume by volumeController.volume.collectAsState()
                        VolumeSliderRow(
                            volume = currentVolume,
                            accentColor = accentColor,
                            onVolumeChange = volumeController.setVolume,
                            modifier = Modifier
                                .fillMaxWidth()
                                .layout { measurable, constraints ->
                                    val volumeExpand = (1f - lyricsProgressState.value / 0.35f).coerceIn(0f, 1f)
                                    val placeable = measurable.measure(constraints)
                                    val h = (placeable.height * volumeExpand).roundToInt()
                                    layout(placeable.width, h) {
                                        if (volumeExpand > 0.01f) {
                                            placeable.placeRelativeWithLayer(0, 0) {
                                                alpha = volumeExpand * volumeExpand
                                            }
                                        }
                                    }
                                }
                                .padding(top = SonoraSpacing.sm),
                        )
                    }
                }
            },
        ) { measurables, constraints ->
            val controlsWidthPx = minOf(constraints.maxWidth, with(density) { controlsMaxWidth.roundToPx() })
            val compactArtSizePx = with(density) { 52.dp.roundToPx() }
            val expandedArtSizePx = with(density) { clampedArtSize.roundToPx() }
            val gapPx = with(density) { 12.dp.roundToPx() }
            val artSpacerPx = with(density) { artSpacer.roundToPx() }
            val gapLgPx = with(density) { SonoraSpacing.lg.roundToPx() }
            val bottomPadPx = with(density) { SonoraSpacing.md.roundToPx() }

            // Measure each child at a stable target size so motion runs purely in the placement/GPU layer.
            val artPlaceable = measurables.first { it.layoutId == "motion_art" }
                .measure(Constraints.fixed(expandedArtSizePx, expandedArtSizePx))

            val targetHeaderWidthPx = if (showLyrics) {
                (controlsWidthPx - compactArtSizePx - gapPx).coerceAtLeast(1)
            } else {
                controlsWidthPx
            }
            val headerPlaceable = measurables.first { it.layoutId == "motion_header" }
                .measure(Constraints.fixedWidth(targetHeaderWidthPx))

            val controlsPlaceable = measurables.first { it.layoutId == "motion_controls" }
                .measure(Constraints.fixedWidth(controlsWidthPx))
            val fsProgress = fullScreenProgressState.value.coerceIn(0f, 1f)
            val effectiveControlsHeightPx = (controlsPlaceable.height * (1f - fsProgress)).roundToInt()

            val compactHeaderH = maxOf(compactArtSizePx, headerPlaceable.height)
            val lyricsTopY = compactHeaderH + gapPx
            val lyricsBottomY = (constraints.maxHeight - effectiveControlsHeightPx - bottomPadPx - gapPx).coerceAtLeast(lyricsTopY)
            val lyricsHeightPx = (lyricsBottomY - lyricsTopY).coerceAtLeast(0)
            val lyricsPlaceable = measurables.firstOrNull { it.layoutId == "motion_lyrics" }
                ?.measure(Constraints.fixed(constraints.maxWidth, lyricsHeightPx))

            val totalExpandedH = expandedArtSizePx + artSpacerPx + headerPlaceable.height + gapLgPx + controlsPlaceable.height
            val expandedTopY = ((constraints.maxHeight - totalExpandedH) / 2).coerceAtLeast(0)

            val artX0 = (constraints.maxWidth - expandedArtSizePx) / 2
            val artX1 = (constraints.maxWidth - controlsWidthPx) / 2
            val artY0 = expandedTopY
            val artY1 = 0
            val compactArtRatio = (compactArtSizePx.toFloat() / expandedArtSizePx.toFloat()).coerceIn(0.05f, 1f)

            val headerX0 = (constraints.maxWidth - controlsWidthPx) / 2
            val headerX1 = artX1 + compactArtSizePx + gapPx
            val headerY0 = expandedTopY + expandedArtSizePx + artSpacerPx
            val headerY1 = (compactArtSizePx - headerPlaceable.height) / 2

            val controlsX = (constraints.maxWidth - controlsWidthPx) / 2
            val controlsY0 = headerY0 + headerPlaceable.height + gapLgPx
            val controlsY1 = (constraints.maxHeight - controlsPlaceable.height - bottomPadPx).coerceAtLeast(lyricsTopY)

            layout(constraints.maxWidth, constraints.maxHeight) {
                val p = lyricsProgressState.value.coerceIn(0f, 1f)
                val fsP = fullScreenProgressState.value.coerceIn(0f, 1f)

                lyricsPlaceable?.placeRelativeWithLayer(0, lyricsTopY) {
                    alpha = ((p - 0.12f) / 0.88f).coerceIn(0f, 1f)
                    translationY = (1f - p) * 24.dp.toPx()
                }
                val artScale = lerp(1f, compactArtRatio, p)
                artPlaceable.placeRelativeWithLayer(
                    x = lerp(artX0.toFloat(), artX1.toFloat(), p).roundToInt(),
                    y = lerp(artY0.toFloat(), artY1.toFloat(), p).roundToInt(),
                ) {
                    scaleX = artScale
                    scaleY = artScale
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f)
                }
                val headerScale = lerp(1f, 0.80f, p)
                headerPlaceable.placeRelativeWithLayer(
                    x = lerp(headerX0.toFloat(), headerX1.toFloat(), p).roundToInt(),
                    y = lerp(headerY0.toFloat(), headerY1.toFloat(), p).roundToInt(),
                ) {
                    scaleX = headerScale
                    scaleY = headerScale
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                }
                if (fsP < 0.99f) {
                    controlsPlaceable.placeRelativeWithLayer(
                        x = controlsX,
                        y = lerp(controlsY0.toFloat(), controlsY1.toFloat(), p).roundToInt(),
                    ) {
                        alpha = (1f - fsP * 1.4f).coerceIn(0f, 1f)
                        translationY = fsP * 28.dp.toPx()
                    }
                }
            }
        }
    }
}

data class VolumeController(
    val volume: StateFlow<Float>,
    val setVolume: (Float) -> Unit,
)

val LocalVolumeController = androidx.compose.runtime.staticCompositionLocalOf<VolumeController?> { null }

@Composable
internal fun VolumeSliderRow(
    volume: Float,
    accentColor: Color,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
    ) {
        IconButton(
            onClick = { onVolumeChange(if (volume > 0.01f) 0f else 0.8f) },
            modifier = Modifier.size(28.dp),
        ) {
            Icon(
                imageVector = if (volume <= 0.01f) {
                    Icons.AutoMirrored.Rounded.VolumeOff
                } else {
                    Icons.AutoMirrored.Rounded.VolumeDown
                },
                contentDescription = "Mute",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        SonoraSeekBar(
            value = volume.coerceIn(0f, 1f),
            onValueChange = onVolumeChange,
            onValueChangeFinished = {},
            accentColor = accentColor,
            pillStyle = true,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = { onVolumeChange(1f) },
            modifier = Modifier.size(28.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = "Max volume",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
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
    var showRemaining by rememberSaveable { mutableStateOf(false) }
    val seekHaptics = LocalHapticFeedback.current
    var hitBoundaryDetent by remember(position.durationMs) { mutableStateOf(false) }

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
    val rightTimestamp = if (showRemaining && durationMs > 0L) {
        "-${formatDurationMs((durationMs - displayedPositionMs).coerceAtLeast(0L))}"
    } else {
        formatDurationMs(durationMs)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        SonoraSeekBar(
            value = sliderValue,
            bufferedFraction = bufferedFraction,
            onValueChange = { fraction ->
                if (!isLiveStream && durationMs > 0L) {
                    val atEdge = fraction <= 0.01f || fraction >= 0.99f
                    if (atEdge && !hitBoundaryDetent) {
                        seekHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    hitBoundaryDetent = atEdge
                    dragFraction = fraction
                }
            },
            onValueChangeFinished = {
                hitBoundaryDetent = false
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
        val isScrubbing = dragFraction != null
        val timestampScale by animateFloatAsState(
            targetValue = if (isScrubbing) 1.08f else 1f,
            animationSpec = SonoraMotion.responsiveSpring(),
            label = "timestampScale",
        )
        val timestampColor by animateColorAsState(
            targetValue = if (isScrubbing) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
            animationSpec = tween(SonoraMotion.FAST_DURATION_MS),
            label = "timestampColor",
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatDurationMs(displayedPositionMs),
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = timestampColor,
                modifier = Modifier.graphicsLayer {
                    scaleX = timestampScale
                    scaleY = timestampScale
                },
            )
            Text(
                text = rightTimestamp,
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = if (isScrubbing) timestampColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(enabled = durationMs > 0L) { showRemaining = !showRemaining }
                    .padding(horizontal = 4.dp),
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
    val haptics = LocalHapticFeedback.current
    val playInteraction = remember { MutableInteractionSource() }
    val prevInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }
    val shuffleInteraction = remember { MutableInteractionSource() }
    val repeatInteraction = remember { MutableInteractionSource() }

    val playPressed by playInteraction.collectIsPressedAsState()
    val prevPressed by prevInteraction.collectIsPressedAsState()
    val nextPressed by nextInteraction.collectIsPressedAsState()
    val shufflePressed by shuffleInteraction.collectIsPressedAsState()
    val repeatPressed by repeatInteraction.collectIsPressedAsState()

    val playScale by animateFloatAsState(
        targetValue = if (playPressed) 0.91f else 1f,
        animationSpec = SonoraMotion.responsiveSpring(),
        label = "playPressScale",
    )
    val prevScale by animateFloatAsState(
        targetValue = if (prevPressed) 0.86f else 1f,
        animationSpec = SonoraMotion.responsiveSpring(),
        label = "prevPressScale",
    )
    val nextScale by animateFloatAsState(
        targetValue = if (nextPressed) 0.86f else 1f,
        animationSpec = SonoraMotion.responsiveSpring(),
        label = "nextPressScale",
    )
    val shuffleScale by animateFloatAsState(
        targetValue = if (shufflePressed) 0.86f else 1f,
        animationSpec = SonoraMotion.responsiveSpring(),
        label = "shufflePressScale",
    )
    val repeatScale by animateFloatAsState(
        targetValue = if (repeatPressed) 0.86f else 1f,
        animationSpec = SonoraMotion.responsiveSpring(),
        label = "repeatPressScale",
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onShuffleClick()
            },
            interactionSource = shuffleInteraction,
            modifier = Modifier.graphicsLayer {
                scaleX = shuffleScale
                scaleY = shuffleScale
            },
        ) {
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
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPreviousClick()
            },
            enabled = hasPrevious,
            interactionSource = prevInteraction,
            modifier = Modifier.graphicsLayer {
                scaleX = prevScale
                scaleY = prevScale
            },
        ) {
            Icon(
                imageVector = SonoraIcons.SkipPrevious,
                contentDescription = stringResource(Res.string.player_previous),
                modifier = Modifier.size(36.dp),
            )
        }

        val buttonContentColor = contrastingContentColor(accentColor)
        val buttonShadow by animateDpAsState(
            targetValue = if (isPlaying) 20.dp else 10.dp,
            animationSpec = SonoraMotion.responsiveSpring(),
            label = "playButtonShadow",
        )
        FilledIconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPlayPauseClick()
            },
            interactionSource = playInteraction,
            shape = CircleShape,
            modifier = Modifier
                .size(76.dp)
                .graphicsLayer {
                    scaleX = playScale
                    scaleY = playScale
                }
                .shadow(
                    elevation = buttonShadow,
                    shape = CircleShape,
                    ambientColor = accentColor.copy(alpha = if (isPlaying) 0.62f else 0.36f),
                    spotColor = accentColor.copy(alpha = if (isPlaying) 0.62f else 0.36f),
                ),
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
                PlayPauseMorphIcon(
                    isPlaying = isPlaying,
                    contentDescription = stringResource(
                        if (isPlaying) Res.string.player_pause else Res.string.player_play,
                    ),
                    tint = buttonContentColor,
                    modifier = Modifier.size(34.dp),
                )
            }
        }

        IconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onNextClick()
            },
            enabled = hasNext,
            interactionSource = nextInteraction,
            modifier = Modifier.graphicsLayer {
                scaleX = nextScale
                scaleY = nextScale
            },
        ) {
            Icon(
                imageVector = SonoraIcons.SkipNext,
                contentDescription = stringResource(Res.string.player_next),
                modifier = Modifier.size(36.dp),
            )
        }

        IconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onRepeatClick()
            },
            interactionSource = repeatInteraction,
            modifier = Modifier.graphicsLayer {
                scaleX = repeatScale
                scaleY = repeatScale
            },
        ) {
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

@Composable
fun NowPlayingBottomBar(
    isLyricsActive: Boolean,
    isQueueActive: Boolean,
    accentColor: Color,
    onToggleLyrics: () -> Unit,
    onToggleQueue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lyricsLabel = stringResource(Res.string.lyrics_title)
    val queueLabel = stringResource(Res.string.player_queue)
    val segments = remember(lyricsLabel, queueLabel) {
        listOf(
            SonoraSegment(NowPlayingCompactPane.LYRICS, lyricsLabel, SonoraIcons.LyricsBubble),
            SonoraSegment(NowPlayingCompactPane.QUEUE, queueLabel, SonoraIcons.QueueStack),
        )
    }
    val selected = when {
        isLyricsActive -> NowPlayingCompactPane.LYRICS
        isQueueActive -> NowPlayingCompactPane.QUEUE
        else -> null
    }
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        SonoraSegmentedControl(
            segments = segments,
            selectedValue = selected,
            onSelect = { target ->
                if (target == NowPlayingCompactPane.LYRICS) onToggleLyrics() else onToggleQueue()
            },
            accentColor = accentColor,
            equalWidth = false,
            segmentHeight = 34.dp,
        )
    }
}

@Composable
fun NowPlayingSidePaneTabs(
    selectedPane: NowPlayingSidePane,
    accentColor: Color,
    onSelectPane: (NowPlayingSidePane) -> Unit,
    modifier: Modifier = Modifier,
) {
    val queueLabel = stringResource(Res.string.player_queue)
    val lyricsLabel = stringResource(Res.string.lyrics_title)
    val segments = remember(queueLabel, lyricsLabel) {
        listOf(
            SonoraSegment(NowPlayingSidePane.QUEUE, queueLabel),
            SonoraSegment(NowPlayingSidePane.LYRICS, lyricsLabel),
        )
    }
    SonoraSegmentedControl(
        segments = segments,
        selectedValue = selectedPane,
        onSelect = onSelectPane,
        accentColor = accentColor,
        equalWidth = true,
        segmentHeight = 36.dp,
        modifier = modifier,
    )
}
