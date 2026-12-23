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
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.runtime.collectAsState
import kotlinx.coroutines.flow.StateFlow
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraSeekBar
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.layout.Layout
import com.kyawzinlinn.sonora.data.local.entity.DownloadStatus
import com.kyawzinlinn.sonora.domain.repository.DownloadItem
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import com.kyawzinlinn.sonora.core.designsystem.icon.SonoraIcons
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
    onHandoffClick: () -> Unit = {},
) {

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
                Text(
                    text = stringResource(Res.string.player_now_playing),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (audioQualityBadge != null) {
                    Spacer(modifier = Modifier.width(SonoraSpacing.xs))
                    Surface(
                        onClick = onOpenPlaybackOptions,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    ) {
                        Text(
                            text = audioQualityBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isCompactWidth) {
                    IconButton(onClick = onHandoffClick, modifier = iconBtnModifier) {
                        Icon(
                            imageVector = Icons.Rounded.Devices,
                            contentDescription = "Continue on another device",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onToggleLyrics, modifier = iconBtnModifier) {
                    Icon(
                        imageVector = SonoraIcons.LyricsBubble,
                        contentDescription = stringResource(Res.string.lyrics_title),
                        tint = if (isLyricsActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                IconButton(onClick = onToggleQueue, modifier = iconBtnModifier) {
                    Icon(
                        imageVector = SonoraIcons.QueueStack,
                        contentDescription = stringResource(Res.string.player_queue),
                        tint = if (isQueueActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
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
    animatedAlbumArt: Boolean = true,
    lyricsContent: (@Composable (Modifier) -> Unit)? = null,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val artworkScale by animateFloatAsState(
        targetValue = if (snapshot.isPlaying || showLyrics) 1.0f else 0.94f,
        animationSpec = SonoraMotion.responsiveSpring(),
        label = "artworkScale",
    )
    val isLivingArtActive = animatedAlbumArt && snapshot.isPlaying && !showLyrics
    val livingProgress by animateFloatAsState(
        targetValue = if (isLivingArtActive) 1f else 0f,
        animationSpec = tween(durationMillis = 600),
        label = "livingProgress",
    )
    var breathPhase = 0f
    var ambientDrift = 0f
    if (isLivingArtActive) {
        val livingTransition = rememberInfiniteTransition(label = "livingArtwork")
        breathPhase = livingTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "breathPhase",
        ).value
        ambientDrift = livingTransition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "ambientDrift",
        ).value
    }
    val lyricsProgress by animateFloatAsState(
        targetValue = if (showLyrics) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "lyricsMotionProgress",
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
                val cornerRadius = lerp(24.dp, 10.dp, lyricsProgress)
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
                            translationX = dx
                            rotationZ = (dx / 42f).coerceIn(-6f, 6f)
                            alpha = (1f - (kotlin.math.abs(dx) / (swipeThresholdPx * 4f))).coerceIn(0.6f, 1f)
                            scaleX = artworkScale
                            scaleY = artworkScale
                        }
                        .shadow(
                            elevation = lerp(if (isFullScreenExpanded) 32.dp else 28.dp, 8.dp, lyricsProgress),
                            shape = artShape,
                            ambientColor = accentColor.copy(alpha = 0.72f + 0.28f * livingProgress * breathPhase),
                            spotColor = accentColor.copy(alpha = 0.72f + 0.28f * livingProgress * breathPhase),
                        )
                        .clip(artShape),
                ) {
                    Crossfade(
                        targetState = highResArtworkUrl,
                        animationSpec = tween(durationMillis = 420),
                        label = "artworkCrossfade",
                    ) { artUrl ->
                        ArtworkThumbnail(
                            imageUrl = artUrl,
                            contentDescription = track.title,
                            size = 400.dp,
                            shape = artShape,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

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
                    modifier = Modifier.layoutId("motion_header"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = lerp(
                                    MaterialTheme.typography.headlineSmall.fontSize,
                                    MaterialTheme.typography.titleMedium.fontSize,
                                    lyricsProgress,
                                ),
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            modifier = titleSharedModifier.basicMarquee(initialDelayMillis = 2_000),
                        )
                        Spacer(modifier = Modifier.height(SonoraSpacing.xxs))
                        val canOpenArtist = !track.isLocal && !track.isLiveStream &&
                            track.artist.isNotBlank() &&
                            !track.artist.equals("TikTok", ignoreCase = true) &&
                            !track.artist.equals("YouTube", ignoreCase = true)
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
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = lerp(
                                        MaterialTheme.typography.bodyLarge.fontSize,
                                        MaterialTheme.typography.bodyMedium.fontSize,
                                        lyricsProgress,
                                    ),
                                ),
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

                if (lyricsContent != null && lyricsProgress > 0.01f) {
                    lyricsContent(
                        Modifier
                            .layoutId("motion_lyrics")
                            .graphicsLayer {
                                alpha = ((lyricsProgress - 0.15f) / 0.85f).coerceIn(0f, 1f)
                            },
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
                    if (volumeController != null && lyricsProgress < 0.15f) {
                        val currentVolume by volumeController.volume.collectAsState()
                        VolumeSliderRow(
                            volume = currentVolume,
                            accentColor = accentColor,
                            onVolumeChange = volumeController.setVolume,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = SonoraSpacing.sm)
                                .graphicsLayer { alpha = (1f - lyricsProgress / 0.15f).coerceIn(0f, 1f) },
                        )
                    }
                }
            },
        ) { measurables, constraints ->
            val p = lyricsProgress.coerceIn(0f, 1f)
            val controlsWidthPx = minOf(constraints.maxWidth, with(density) { controlsMaxWidth.roundToPx() })
            val compactArtSizePx = with(density) { 52.dp.roundToPx() }
            val expandedArtSizePx = with(density) { clampedArtSize.roundToPx() }
            val gapPx = with(density) { 12.dp.roundToPx() }
            val artSpacerPx = with(density) { artSpacer.roundToPx() }
            val gapLgPx = with(density) { SonoraSpacing.lg.roundToPx() }
            val bottomPadPx = with(density) { SonoraSpacing.md.roundToPx() }

            val currentArtSizePx = lerp(expandedArtSizePx.toFloat(), compactArtSizePx.toFloat(), p)
                .roundToInt()
                .coerceAtLeast(1)
            val artPlaceable = measurables.first { it.layoutId == "motion_art" }
                .measure(Constraints.fixed(currentArtSizePx, currentArtSizePx))

            val headerWidthPx = lerp(
                controlsWidthPx.toFloat(),
                (controlsWidthPx - compactArtSizePx - gapPx).coerceAtLeast(1).toFloat(),
                p,
            ).roundToInt().coerceAtLeast(1)
            val headerPlaceable = measurables.first { it.layoutId == "motion_header" }
                .measure(Constraints.fixedWidth(headerWidthPx))

            val controlsPlaceable = measurables.first { it.layoutId == "motion_controls" }
                .measure(Constraints.fixedWidth(controlsWidthPx))

            val compactHeaderH = maxOf(compactArtSizePx, headerPlaceable.height)
            val lyricsTopY = compactHeaderH + gapPx
            val lyricsBottomY = (constraints.maxHeight - controlsPlaceable.height - bottomPadPx - gapPx).coerceAtLeast(lyricsTopY)
            val lyricsHeightPx = (lyricsBottomY - lyricsTopY).coerceAtLeast(0)
            val lyricsPlaceable = measurables.firstOrNull { it.layoutId == "motion_lyrics" }
                ?.measure(Constraints.fixed(constraints.maxWidth, lyricsHeightPx))

            val totalExpandedH = expandedArtSizePx + artSpacerPx + headerPlaceable.height + gapLgPx + controlsPlaceable.height
            val expandedTopY = ((constraints.maxHeight - totalExpandedH) / 2).coerceAtLeast(0)

            val artX0 = (constraints.maxWidth - expandedArtSizePx) / 2
            val artX1 = (constraints.maxWidth - controlsWidthPx) / 2
            val artY0 = expandedTopY
            val artY1 = 0

            val headerX0 = (constraints.maxWidth - controlsWidthPx) / 2
            val headerX1 = artX1 + compactArtSizePx + gapPx
            val headerY0 = expandedTopY + expandedArtSizePx + artSpacerPx
            val headerY1 = (compactArtSizePx - headerPlaceable.height) / 2

            val controlsX = (constraints.maxWidth - controlsWidthPx) / 2
            val controlsY0 = headerY0 + headerPlaceable.height + gapLgPx
            val controlsY1 = (constraints.maxHeight - controlsPlaceable.height - bottomPadPx).coerceAtLeast(lyricsTopY)

            layout(constraints.maxWidth, constraints.maxHeight) {
                lyricsPlaceable?.placeRelative(0, lyricsTopY)
                artPlaceable.placeRelative(
                    x = lerp(artX0.toFloat(), artX1.toFloat(), p).roundToInt(),
                    y = lerp(artY0.toFloat(), artY1.toFloat(), p).roundToInt(),
                )
                headerPlaceable.placeRelative(
                    x = lerp(headerX0.toFloat(), headerX1.toFloat(), p).roundToInt(),
                    y = lerp(headerY0.toFloat(), headerY1.toFloat(), p).roundToInt(),
                )
                controlsPlaceable.placeRelative(
                    x = controlsX,
                    y = lerp(controlsY0.toFloat(), controlsY1.toFloat(), p).roundToInt(),
                )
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
                text = rightTimestamp,
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        ) {
            Icon(
                imageVector = SonoraIcons.SkipPrevious,
                contentDescription = stringResource(Res.string.player_previous),
                modifier = Modifier.size(36.dp),
            )
        }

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
                    imageVector = if (isPlaying) SonoraIcons.Pause else SonoraIcons.Play,
                    contentDescription = stringResource(
                        if (isPlaying) Res.string.player_pause else Res.string.player_play,
                    ),
                    modifier = Modifier.size(38.dp),
                )
            }
        }

        IconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onNextClick()
            },
            enabled = hasNext,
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
