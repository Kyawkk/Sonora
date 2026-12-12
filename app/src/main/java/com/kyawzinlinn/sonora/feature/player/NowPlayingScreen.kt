package com.kyawzinlinn.sonora.feature.player

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.component.EmptyState
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraPillTab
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
import com.kyawzinlinn.sonora.ui.components.ImmersiveArtworkTheme
import androidx.activity.compose.BackHandler
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import com.kyawzinlinn.sonora.ui.components.ImmersiveArtworkBackground

private enum class NowPlayingCompactPane {
    PLAYER,
    QUEUE,
    LYRICS,
}

private enum class NowPlayingSidePane {
    QUEUE,
    LYRICS,
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun NowPlayingScreen(
    snapshot: PlaybackSnapshot,
    positionFlow: Flow<PlaybackPosition>,
    lyricsState: LyricsUiState,
    isCurrentTrackLiked: Boolean,
    audioQualityLabel: String? = null,
    isExpandedWidth: Boolean,
    onCollapse: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onRetryLyrics: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNextClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onRepeatClick: () -> Unit,
    onQueueItemClick: (Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit = { _, _ -> },
    upcomingSongs: List<SongItem> = emptyList(),
    onUpcomingClick: (Int) -> Unit = {},
    onRemoveUpcoming: (Int) -> Unit = {},
    onMoveUpcoming: (Int, Int) -> Unit = { _, _ -> },
    onClearUpNext: (() -> Unit)? = null,
    onSetSleepTimer: (Long) -> Unit,
    onSetSleepTimerEndOfSong: () -> Unit,
    onCancelSleepTimer: () -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit = {},
    onArtistClick: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val track = snapshot.currentTrack ?: return
    val context = LocalContext.current
    var compactPane by rememberSaveable { mutableStateOf(NowPlayingCompactPane.PLAYER) }
    var sidePane by rememberSaveable { mutableStateOf(NowPlayingSidePane.QUEUE) }
    var isSidePaneVisible by rememberSaveable { mutableStateOf(true) }
    var shareLyricRequest by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }
    var lyricsFullScreen by rememberSaveable { mutableStateOf(false) }
    val highResArt = remember(track.artworkUrl) { highResArtworkUrl(track.artworkUrl) }
    val targetAccentColor = rememberArtworkAccentColor(
        imageUrl = highResArt,
        fallbackColor = MaterialTheme.colorScheme.primary,
    )
    val accentColor by animateColorAsState(
        targetValue = targetAccentColor,
        animationSpec = tween(durationMillis = 650),
        label = "nowPlayingAccentColor",
    )
    val coroutineScope = rememberCoroutineScope()
    val dragOffsetY = remember { Animatable(0f) }
    val dismissThresholdPx = with(LocalDensity.current) { 140.dp.toPx() }
    val dragProgress = (dragOffsetY.value / (dismissThresholdPx * 2.5f)).coerceIn(0f, 1f)
    val topCornerRadius = (28f * dragProgress).dp

    LaunchedEffect(Unit) {
        dragOffsetY.snapTo(0f)
    }

    BackHandler(enabled = !lyricsFullScreen) {
        onCollapse()
    }

    // White status / navigation bar icons while the dark player is showing.
    LightSystemBarIconsWhile()

    // Now Playing is always dark and immersive (whatever the app theme), tinted by the artwork.
    ImmersiveArtworkTheme(accent = accentColor) {
        Surface(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = dragOffsetY.value
                    alpha = 1f - dragProgress * 0.2f
                }
                .clip(RoundedCornerShape(topStart = topCornerRadius, topEnd = topCornerRadius))
                .pointerInput(onCollapse) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            coroutineScope.launch {
                                if (dragOffsetY.value >= dismissThresholdPx) {
                                    onCollapse()
                                } else {
                                    dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                                }
                            }
                        },
                        onDragCancel = {
                            coroutineScope.launch {
                                dragOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                            }
                        },
                        onVerticalDrag = { _, dragAmount ->
                            coroutineScope.launch {
                                val next = (dragOffsetY.value + dragAmount).coerceAtLeast(0f)
                                dragOffsetY.snapTo(next)
                            }
                        },
                    )
                },
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Immersive album-art background:
                // 1) the cover, heavily blurred and nearly opaque (cheap: tiny image scaled up)
                BlurredArtworkBackdrop(imageUrl = track.artworkUrl ?: highResArt, alpha = 0.9f)
                // 2) a soft glow in the artwork colour (also the look on Android 11 and older)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to accentColor.copy(alpha = 0.42f),
                                0.45f to accentColor.copy(alpha = 0.14f),
                                0.85f to Color.Transparent,
                            ),
                        ),
                )
                // 3) a transparent dark gradient: light at the top, clear through the middle so the
                //    colours glow, deeper behind the title and controls for contrast.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.28f),
                                0.32f to Color.Black.copy(alpha = 0.04f),
                                0.6f to Color.Black.copy(alpha = 0.22f),
                                1f to Color.Black.copy(alpha = 0.68f),
                            ),
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                    ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = SonoraSpacing.xs),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)),
                        )
                    }
                NowPlayingTopBar(
                    isCompactWidth = !isExpandedWidth,
                    audioQualityBadge = if (audioQualityLabel != null) {
                        if (track.isLocal) "LOCAL" else audioQualityLabel
                    } else {
                        null
                    },
                    isQueueActive = if (isExpandedWidth) {
                        isSidePaneVisible && sidePane == NowPlayingSidePane.QUEUE
                    } else {
                        compactPane == NowPlayingCompactPane.QUEUE
                    },
                    isLyricsActive = if (isExpandedWidth) {
                        isSidePaneVisible && sidePane == NowPlayingSidePane.LYRICS
                    } else {
                        compactPane == NowPlayingCompactPane.LYRICS
                    },
                    hasSleepTimer = snapshot.sleepTimerRemainingMs != null || snapshot.sleepTimerEndOfSong,
                    playbackSpeed = snapshot.playbackSpeed,
                    onCollapse = onCollapse,
                    onCastClick = {
                        val castIntent = Intent(Settings.ACTION_CAST_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(castIntent) }
                    },
                    onShareTrack = {
                        ShareUtils.shareTrack(context, track.id, track.title, track.artist)
                    },
                    onSetPlaybackSpeed = onSetPlaybackSpeed,
                    onOpenEqualizer = onOpenEqualizer,
                    onToggleQueue = {
                        if (isExpandedWidth) {
                            if (isSidePaneVisible && sidePane == NowPlayingSidePane.QUEUE) {
                                isSidePaneVisible = false
                            } else {
                                sidePane = NowPlayingSidePane.QUEUE
                                isSidePaneVisible = true
                            }
                        } else {
                            compactPane = if (compactPane == NowPlayingCompactPane.QUEUE) {
                                NowPlayingCompactPane.PLAYER
                            } else {
                                NowPlayingCompactPane.QUEUE
                            }
                        }
                    },
                    onToggleLyrics = {
                        if (isExpandedWidth) {
                            if (isSidePaneVisible && sidePane == NowPlayingSidePane.LYRICS) {
                                isSidePaneVisible = false
                            } else {
                                sidePane = NowPlayingSidePane.LYRICS
                                isSidePaneVisible = true
                            }
                        } else {
                            compactPane = if (compactPane == NowPlayingCompactPane.LYRICS) {
                                NowPlayingCompactPane.PLAYER
                            } else {
                                NowPlayingCompactPane.LYRICS
                            }
                        }
                    },
                    onSetSleepTimer = onSetSleepTimer,
                    onSetSleepTimerEndOfSong = onSetSleepTimerEndOfSong,
                    onCancelSleepTimer = onCancelSleepTimer,
                )

                if (isExpandedWidth) {
                    val sidePaneFraction by animateFloatAsState(
                        targetValue = if (isSidePaneVisible) 1f else 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        label = "sidePaneFraction",
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = SonoraSpacing.lg, vertical = SonoraSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PlayerMainPane(
                            track = track,
                            highResArtworkUrl = highResArt,
                            accentColor = accentColor,
                            snapshot = snapshot,
                            positionFlow = positionFlow,
                            isCurrentTrackLiked = isCurrentTrackLiked,
                            onToggleLike = onToggleLike,
                            onArtistClick = onArtistClick,
                            onPlayPauseClick = onPlayPauseClick,
                            onSeekTo = onSeekTo,
                            onNextClick = onNextClick,
                            onPreviousClick = onPreviousClick,
                            onShuffleClick = onShuffleClick,
                            onRepeatClick = onRepeatClick,
                            isFullScreenExpanded = !isSidePaneVisible,
                            sharedTransitionScope = sharedTransitionScope,
                            animatedVisibilityScope = animatedVisibilityScope,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        if (sidePaneFraction > 0.01f) {
                            Spacer(modifier = Modifier.width((24f * sidePaneFraction).dp))
                            Box(
                                modifier = Modifier
                                    .weight(sidePaneFraction.coerceAtLeast(0.01f))
                                    .fillMaxHeight()
                                    .graphicsLayer {
                                        alpha = sidePaneFraction
                                        translationX = (1f - sidePaneFraction) * 64f
                                    },
                            ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(vertical = SonoraSpacing.lg),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Row(
                                modifier = Modifier
                                    .widthIn(max = 460.dp)
                                    .fillMaxWidth()
                                    .padding(bottom = SonoraSpacing.sm),
                                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SonoraPillTab(
                                    selected = sidePane == NowPlayingSidePane.QUEUE,
                                    onClick = { sidePane = NowPlayingSidePane.QUEUE },
                                    label = stringResource(R.string.player_queue),
                                )
                                SonoraPillTab(
                                    selected = sidePane == NowPlayingSidePane.LYRICS,
                                    onClick = { sidePane = NowPlayingSidePane.LYRICS },
                                    label = stringResource(R.string.lyrics_title),
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = { isSidePaneVisible = false },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.player_hide_panel),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            AnimatedContent(
                                targetState = sidePane,
                                transitionSpec = {
                                    fadeIn(tween(SonoraMotion.FAST_DURATION_MS)) togetherWith
                                        fadeOut(tween(SonoraMotion.FAST_DURATION_MS))
                                },
                                label = "sidePaneTransition",
                                modifier = Modifier
                                    .widthIn(max = 460.dp)
                                    .weight(1f),
                            ) { targetPane ->
                                if (targetPane == NowPlayingSidePane.QUEUE) {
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
                                        onShareLyric = { lines, index ->
                                            shareLyricRequest = lines to index
                                        },
                                        onExpand = { lyricsFullScreen = true },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                        }
                        }
                    }
                } else {
                    AnimatedContent(
                        targetState = compactPane,
                        transitionSpec = {
                            fadeIn(tween(SonoraMotion.MEDIUM_DURATION_MS)) togetherWith
                                fadeOut(tween(SonoraMotion.FAST_DURATION_MS))
                        },
                        label = "compactPaneTransition",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) { targetPane ->
                        when (targetPane) {
                            NowPlayingCompactPane.QUEUE -> QueuePane(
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
                            NowPlayingCompactPane.LYRICS -> LyricsPane(
                                uiState = lyricsState,
                                positionFlow = positionFlow,
                                onSeekTo = onSeekTo,
                                onRetry = onRetryLyrics,
                                onShareLyric = { lines, index ->
                                    shareLyricRequest = lines to index
                                },
                                onExpand = { lyricsFullScreen = true },
                                modifier = Modifier.fillMaxSize(),
                            )
                            NowPlayingCompactPane.PLAYER -> PlayerMainPane(
                                track = track,
                                highResArtworkUrl = highResArt,
                                accentColor = accentColor,
                                snapshot = snapshot,
                                positionFlow = positionFlow,
                                isCurrentTrackLiked = isCurrentTrackLiked,
                                onToggleLike = onToggleLike,
                                onArtistClick = onArtistClick,
                                onPlayPauseClick = onPlayPauseClick,
                                onSeekTo = onSeekTo,
                                onNextClick = onNextClick,
                                onPreviousClick = onPreviousClick,
                                onShuffleClick = onShuffleClick,
                                onRepeatClick = onRepeatClick,
                                sharedTransitionScope = sharedTransitionScope,
                                animatedVisibilityScope = animatedVisibilityScope,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = SonoraSpacing.lg),
                            )
                        }
                    }
                }
            }
            }

            // Full-screen lyrics over the immersive album-art background.
        AnimatedVisibility(
            visible = lyricsFullScreen,
            enter = fadeIn(tween(SonoraMotion.MEDIUM_DURATION_MS)) +
                scaleIn(tween(SonoraMotion.MEDIUM_DURATION_MS), initialScale = 0.96f),
            exit = fadeOut(tween(SonoraMotion.FAST_DURATION_MS)) +
                scaleOut(tween(SonoraMotion.FAST_DURATION_MS), targetScale = 0.96f),
        ) {
            BackHandler { lyricsFullScreen = false }
            Box(modifier = Modifier.fillMaxSize()) {
                ImmersiveArtworkBackground(
                    artworkUrl = track.artworkUrl ?: highResArt,
                    accent = accentColor,
                    bottomShade = 0.5f,
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = SonoraSpacing.xs, vertical = SonoraSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { lyricsFullScreen = false }) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.lyrics_close_full_screen),
                            )
                        }
                        ArtworkThumbnail(
                            imageUrl = track.artworkUrl,
                            contentDescription = null,
                            size = 40.dp,
                            shape = SonoraShapes.small,
                        )
                        Spacer(modifier = Modifier.width(SonoraSpacing.sm))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = track.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = onPlayPauseClick) {
                            Icon(
                                imageVector = if (snapshot.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(
                                    if (snapshot.isPlaying) R.string.player_pause else R.string.player_play,
                                ),
                            )
                        }
                    }
                    LyricsPane(
                        uiState = lyricsState,
                        positionFlow = positionFlow,
                        onSeekTo = onSeekTo,
                        onRetry = onRetryLyrics,
                        onShareLyric = { lines, index -> shareLyricRequest = lines to index },
                        fullScreen = true,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                            .align(Alignment.CenterHorizontally),
                    )
                }
            }
        }

        shareLyricRequest?.let { (lines, index) ->
                ShareLyricCardSheet(
                    allLines = lines,
                    initialIndex = index,
                    trackTitle = track.title,
                    trackArtist = track.artist,
                    artworkUrl = highResArt ?: track.artworkUrl,
                    accentColor = accentColor,
                    onDismiss = { shareLyricRequest = null },
                )
            }
        }
    }
}

@Composable
private fun NowPlayingTopBar(
    isCompactWidth: Boolean,
    audioQualityBadge: String?,
    isQueueActive: Boolean,
    isLyricsActive: Boolean,
    hasSleepTimer: Boolean,
    playbackSpeed: Float,
    onCollapse: () -> Unit,
    onCastClick: () -> Unit,
    onShareTrack: () -> Unit,
    onSetPlaybackSpeed: (Float) -> Unit,
    onOpenEqualizer: () -> Unit,
    onToggleQueue: () -> Unit,
    onToggleLyrics: () -> Unit,
    onSetSleepTimer: (Long) -> Unit,
    onSetSleepTimerEndOfSong: () -> Unit,
    onCancelSleepTimer: () -> Unit,
) {
    var sleepMenuExpanded by remember { mutableStateOf(false) }
    var speedMenuExpanded by remember { mutableStateOf(false) }
    var moreMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SonoraSpacing.xs, vertical = SonoraSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onCollapse) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(R.string.player_collapse),
            )
        }
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.player_now_playing),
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
        if (isCompactWidth) {
            IconButton(onClick = onToggleLyrics) {
                Icon(
                    imageVector = Icons.Rounded.Lyrics,
                    contentDescription = stringResource(R.string.lyrics_title),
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
                    contentDescription = stringResource(R.string.player_queue),
                    tint = if (isQueueActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Box {
                IconButton(onClick = { moreMenuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.action_more),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                DropdownMenu(
                    expanded = moreMenuExpanded,
                    onDismissRequest = { moreMenuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.player_cast_output)) },
                        leadingIcon = { Icon(Icons.Rounded.Cast, contentDescription = null) },
                        onClick = {
                            moreMenuExpanded = false
                            onCastClick()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.player_share_track)) },
                        leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                        onClick = {
                            moreMenuExpanded = false
                            onShareTrack()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.player_speed_value, playbackSpeed.toString())) },
                        leadingIcon = { Icon(Icons.Rounded.Speed, contentDescription = null) },
                        onClick = {
                            moreMenuExpanded = false
                            speedMenuExpanded = true
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.player_sleep_timer)) },
                        leadingIcon = { Icon(Icons.Rounded.Timer, contentDescription = null) },
                        onClick = {
                            moreMenuExpanded = false
                            sleepMenuExpanded = true
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.equalizer_title)) },
                        leadingIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null) },
                        onClick = {
                            moreMenuExpanded = false
                            onOpenEqualizer()
                        },
                    )
                }
                DropdownMenu(
                    expanded = speedMenuExpanded,
                    onDismissRequest = { speedMenuExpanded = false },
                ) {
                    listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "${speed}x",
                                    fontWeight = if (kotlin.math.abs(playbackSpeed - speed) < 0.01f) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Normal
                                    },
                                )
                            },
                            onClick = {
                                speedMenuExpanded = false
                                onSetPlaybackSpeed(speed)
                            },
                        )
                    }
                }
                DropdownMenu(
                    expanded = sleepMenuExpanded,
                    onDismissRequest = { sleepMenuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.player_sleep_timer_off)) },
                        onClick = {
                            sleepMenuExpanded = false
                            onCancelSleepTimer()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.player_sleep_timer_15m)) },
                        onClick = {
                            sleepMenuExpanded = false
                            onSetSleepTimer(15 * 60_000L)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.player_sleep_timer_30m)) },
                        onClick = {
                            sleepMenuExpanded = false
                            onSetSleepTimer(30 * 60_000L)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.player_sleep_timer_60m)) },
                        onClick = {
                            sleepMenuExpanded = false
                            onSetSleepTimer(60 * 60_000L)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.player_sleep_timer_end_of_song)) },
                        onClick = {
                            sleepMenuExpanded = false
                            onSetSleepTimerEndOfSong()
                        },
                    )
                }
            }
        } else {
        IconButton(onClick = onCastClick) {
            Icon(
                imageVector = Icons.Rounded.Cast,
                contentDescription = stringResource(R.string.player_cast_output_desc),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onShareTrack) {
            Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = stringResource(R.string.action_share),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box {
            IconButton(onClick = { speedMenuExpanded = true }) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = stringResource(R.string.player_playback_speed),
                    tint = if (kotlin.math.abs(playbackSpeed - 1.0f) > 0.01f) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            DropdownMenu(
                expanded = speedMenuExpanded,
                onDismissRequest = { speedMenuExpanded = false },
            ) {
                listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "${speed}x",
                                fontWeight = if (kotlin.math.abs(playbackSpeed - speed) < 0.01f) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Normal
                                },
                            )
                        },
                        onClick = {
                            speedMenuExpanded = false
                            onSetPlaybackSpeed(speed)
                        },
                    )
                }
            }
        }
        Box {
            IconButton(onClick = { sleepMenuExpanded = true }) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = stringResource(R.string.player_sleep_timer),
                    tint = if (hasSleepTimer) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            DropdownMenu(
                expanded = sleepMenuExpanded,
                onDismissRequest = { sleepMenuExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.player_sleep_timer_off)) },
                    onClick = {
                        sleepMenuExpanded = false
                        onCancelSleepTimer()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.player_sleep_timer_15m)) },
                    onClick = {
                        sleepMenuExpanded = false
                        onSetSleepTimer(15 * 60_000L)
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.player_sleep_timer_30m)) },
                    onClick = {
                        sleepMenuExpanded = false
                        onSetSleepTimer(30 * 60_000L)
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.player_sleep_timer_60m)) },
                    onClick = {
                        sleepMenuExpanded = false
                        onSetSleepTimer(60 * 60_000L)
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.player_sleep_timer_end_of_song)) },
                    onClick = {
                        sleepMenuExpanded = false
                        onSetSleepTimerEndOfSong()
                    },
                )
            }
        }
        IconButton(onClick = onOpenEqualizer) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = stringResource(R.string.equalizer_title),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onToggleLyrics) {
            Icon(
                imageVector = Icons.Rounded.Lyrics,
                contentDescription = stringResource(R.string.lyrics_title),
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
                contentDescription = stringResource(R.string.player_queue),
                tint = if (isQueueActive) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun PlayerMainPane(
    track: PlaybackTrack,
    highResArtworkUrl: String?,
    accentColor: Color,
    snapshot: PlaybackSnapshot,
    positionFlow: Flow<PlaybackPosition>,
    isCurrentTrackLiked: Boolean,
    onToggleLike: () -> Unit,
    onArtistClick: (String) -> Unit,
    onPlayPauseClick: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNextClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onRepeatClick: () -> Unit,
    modifier: Modifier = Modifier,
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
                                .clickable { onArtistClick(track.artist) }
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
                            if (isCurrentTrackLiked) R.string.action_unlike else R.string.action_like,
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
        }
        }
    }
}

@Composable
private fun PlaybackSeekBar(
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
private fun TransportControls(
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
                contentDescription = stringResource(R.string.player_shuffle),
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
                contentDescription = stringResource(R.string.player_previous),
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
                        if (isPlaying) R.string.player_pause else R.string.player_play,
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
                contentDescription = stringResource(R.string.player_next),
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
                contentDescription = stringResource(R.string.player_repeat),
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
private fun QueuePane(
    queue: List<PlaybackTrack>,
    currentIndex: Int,
    onQueueItemClick: (Int) -> Unit,
    onRemoveQueueItem: (Int) -> Unit,
    onMoveQueueItem: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    upcoming: List<SongItem> = emptyList(),
    onUpcomingClick: (Int) -> Unit = {},
    onRemoveUpcoming: (Int) -> Unit = {},
    onMoveUpcoming: (Int, Int) -> Unit = { _, _ -> },
    onClearUpNext: (() -> Unit)? = null,
) {
    if (queue.isEmpty() && upcoming.isEmpty()) {
        EmptyState(
            title = stringResource(R.string.player_queue),
            subtitle = stringResource(R.string.player_queue_empty),
            icon = Icons.AutoMirrored.Rounded.QueueMusic,
            modifier = modifier,
        )
        return
    }

    // Stable keys (song id + occurrence) so moves and removals animate instead of every row
    // below being treated as a brand-new item.
    val entries = remember(queue) {
        val seen = HashMap<String, Int>()
        queue.map { track ->
            val n = (seen[track.id] ?: 0) + 1
            seen[track.id] = n
            QueueEntry(key = "q:${track.id}#$n", track = track)
        }
    }
    // Playlist songs not loaded into the player yet; they continue "Up next".
    val waitingKeys = remember(upcoming) {
        val seen = HashMap<String, Int>()
        upcoming.map { song ->
            val n = (seen[song.id] ?: 0) + 1
            seen[song.id] = n
            "w:${song.id}#$n"
        }
    }
    val safeCurrent = currentIndex.coerceIn(0, (queue.size - 1).coerceAtLeast(0))
    val loadedUpNext = (queue.lastIndex - safeCurrent).coerceAtLeast(0)
    val upNextCount = loadedUpNext + upcoming.size
    val upNextMinutes = remember(queue, safeCurrent, upcoming) {
        (queue.drop(safeCurrent + 1).sumOf { it.durationMs } + upcoming.sumOf { it.durationMs }) / 60_000
    }

    val listState = rememberLazyListState()
    // Open on the song that's playing (history above it is one scroll away).
    LaunchedEffect(Unit) {
        listState.scrollToItem(index = (safeCurrent + if (safeCurrent > 0) 1 else 0).coerceAtLeast(0))
    }

    val rowHeightPx = with(LocalDensity.current) { 64.dp.toPx() }
    val haptics = LocalHapticFeedback.current
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragDeltaY by remember { mutableFloatStateOf(0f) }

    /** Drag-handle gesture: moves the row one slot each time the finger passes ~60 % of a row. */
    fun dragHandle(
        key: String,
        position: () -> Int,
        minPosition: () -> Int,
        maxPosition: () -> Int,
        move: (Int, Int) -> Unit,
    ): Modifier = Modifier.pointerInput(key) {
        detectVerticalDragGestures(
            onDragStart = {
                draggingKey = key
                dragDeltaY = 0f
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            },
            onDragEnd = {
                draggingKey = null
                dragDeltaY = 0f
            },
            onDragCancel = {
                draggingKey = null
                dragDeltaY = 0f
            },
            onVerticalDrag = { change, dragAmount ->
                change.consume()
                dragDeltaY += dragAmount
                val from = position()
                if (dragDeltaY > rowHeightPx * 0.6f && from < maxPosition()) {
                    move(from, from + 1)
                    dragDeltaY -= rowHeightPx
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else if (dragDeltaY < -rowHeightPx * 0.6f && from > minPosition()) {
                    move(from, from - 1)
                    dragDeltaY += rowHeightPx
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            },
        )
    }

    val upNextHeader: LazyListScope.() -> Unit = {
        if (upNextCount > 0) {
            item(key = "hdr_next", contentType = "queue_header") {
                QueueHeader(
                    title = stringResource(R.string.player_up_next),
                    detail = buildString {
                        append(if (upNextCount == 1) "1 song" else "$upNextCount songs")
                        if (upNextMinutes > 0) append(" · $upNextMinutes min")
                    },
                    actionLabel = stringResource(R.string.player_clear_up_next),
                    onAction = onClearUpNext ?: {
                        // Remove from the end so indices stay valid.
                        for (i in queue.lastIndex downTo safeCurrent + 1) onRemoveQueueItem(i)
                    },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }

    LazyColumn(state = listState, modifier = modifier) {
        if (queue.isEmpty()) upNextHeader()
        if (safeCurrent > 0) {
            item(key = "hdr_history", contentType = "queue_header") {
                QueueHeader(title = stringResource(R.string.player_history), modifier = Modifier.animateItem())
            }
        }
        entries.forEachIndexed { index, entry ->
            if (index == safeCurrent) {
                item(key = "hdr_now", contentType = "queue_header") {
                    QueueHeader(title = stringResource(R.string.player_now_playing), modifier = Modifier.animateItem())
                }
            }
            item(key = entry.key, contentType = "queue_track_row") {
                val position by rememberUpdatedState(index)
                // Read inside the drag gesture, which outlives individual recompositions.
                val lastPosition by rememberUpdatedState(queue.lastIndex)
                val firstMovablePosition by rememberUpdatedState(safeCurrent + 1)
                val isUpNext = index > safeCurrent
                QueueRow(
                    title = entry.track.title,
                    artist = entry.track.artist,
                    artworkUrl = entry.track.artworkUrl,
                    durationMs = entry.track.durationMs,
                    isCurrent = index == safeCurrent,
                    isHistory = index < safeCurrent,
                    isDragging = draggingKey == entry.key,
                    dragOffsetY = { dragDeltaY },
                    onClick = { onQueueItemClick(position) },
                    onRemove = if (index == safeCurrent) null else ({ onRemoveQueueItem(position) }),
                    dragHandle = if (isUpNext) {
                        dragHandle(
                            key = entry.key,
                            position = { position },
                            minPosition = { firstMovablePosition },
                            maxPosition = { lastPosition },
                            move = onMoveQueueItem,
                        )
                    } else {
                        null
                    },
                )
            }
            if (index == safeCurrent) upNextHeader()
        }
        // The rest of the playlist, loaded into the player a few songs at a time as it plays.
        upcoming.forEachIndexed { pos, song ->
            val key = waitingKeys[pos]
            item(key = key, contentType = "queue_track_row") {
                val position by rememberUpdatedState(pos)
                val lastPosition by rememberUpdatedState(upcoming.lastIndex)
                QueueRow(
                    title = song.title,
                    artist = song.artist,
                    artworkUrl = song.artworkUrl,
                    durationMs = song.durationMs,
                    isCurrent = false,
                    isHistory = false,
                    isDragging = draggingKey == key,
                    dragOffsetY = { dragDeltaY },
                    onClick = { onUpcomingClick(position) },
                    onRemove = { onRemoveUpcoming(position) },
                    dragHandle = dragHandle(
                        key = key,
                        position = { position },
                        minPosition = { 0 },
                        maxPosition = { lastPosition },
                        move = onMoveUpcoming,
                    ),
                )
            }
        }
    }
}

/** One queue row: swipe left to remove, optional drag handle, lifted while dragged. */
@Composable
private fun LazyItemScope.QueueRow(
    title: String,
    artist: String,
    artworkUrl: String?,
    durationMs: Long,
    isCurrent: Boolean,
    isHistory: Boolean,
    isDragging: Boolean,
    dragOffsetY: () -> Float,
    onClick: () -> Unit,
    onRemove: (() -> Unit)?,
    dragHandle: Modifier?,
) {
    val elevation by animateDpAsState(if (isDragging) 10.dp else 0.dp, label = "queueDragElevation")
    val removeLabel = stringResource(R.string.player_remove_from_queue)
    QueueSwipeToRemove(
        enabled = onRemove != null && !isDragging,
        onRemove = { onRemove?.invoke() },
        // While dragging, the row follows the finger instead of animating into place.
        modifier = if (isDragging) Modifier.zIndex(1f) else Modifier.animateItem(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    if (isDragging) {
                        translationY = dragOffsetY()
                        scaleX = 1.02f
                        scaleY = 1.02f
                    }
                    alpha = if (isHistory) 0.55f else 1f
                }
                .shadow(elevation, SonoraShapes.medium)
                .clip(SonoraShapes.medium)
                .background(
                    when {
                        isDragging -> MaterialTheme.colorScheme.surfaceContainerHighest
                        isCurrent -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        else -> Color.Transparent
                    },
                )
                .semantics {
                    if (onRemove != null) {
                        customActions = listOf(
                            CustomAccessibilityAction(removeLabel) {
                                onRemove()
                                true
                            },
                        )
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackRow(
                title = title,
                artist = artist,
                artworkUrl = artworkUrl,
                durationText = durationMs.takeIf { it > 0L }?.let(::formatDurationMs),
                isPlaying = isCurrent,
                onClick = onClick,
                modifier = Modifier.weight(1f),
            )
            if (dragHandle != null) {
                Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(end = SonoraSpacing.sm)
                        .size(40.dp)
                        .padding(10.dp)
                        .then(dragHandle),
                )
            }
        }
    }
}

private data class QueueEntry(val key: String, val track: PlaybackTrack)

@Composable
private fun QueueHeader(
    title: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = SonoraSpacing.md, end = SonoraSpacing.xs, top = SonoraSpacing.md, bottom = SonoraSpacing.xxs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

/** Swipe left to remove, with a red "remove" background that fades in as you swipe. */
@Composable
private fun QueueSwipeToRemove(
    enabled: Boolean,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState()
    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) onRemove()
    }
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = enabled,
        modifier = modifier,
        backgroundContent = swipeBackground@{
            // Rows are transparent (the blurred backdrop shows through), so only draw the red
            // "remove" layer while the user is actually swiping left — never at rest.
            if (dismissState.dismissDirection != SwipeToDismissBoxValue.EndToStart) return@swipeBackground
            val active = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
            val bg by animateColorAsState(
                if (active) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.errorContainer,
                label = "queueSwipeBg",
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(SonoraShapes.medium)
                    .background(bg)
                    .padding(horizontal = SonoraSpacing.lg),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = null,
                    tint = if (active) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        },
    ) {
        content()
    }
}

@Preview(showBackground = true, name = "NowPlaying Compact")
@Preview(showBackground = true, widthDp = 900, heightDp = 600, name = "NowPlaying Tablet")
@Composable
private fun NowPlayingScreenPreview() {
    val sampleTrack = PlaybackTrack(
        id = "1",
        title = "Midnight City",
        artist = "M83",
        durationMs = 243_000L,
        mediaUri = "",
    )
    SonoraTheme(useDynamicColor = false) {
        NowPlayingScreen(
            snapshot = PlaybackSnapshot(
                currentTrack = sampleTrack,
                queue = listOf(sampleTrack, sampleTrack.copy(id = "2", title = "Wait")),
                currentIndex = 0,
                isPlaying = true,
                shuffleEnabled = true,
                repeatMode = RepeatModeConfig.ALL,
            ),
            positionFlow = flowOf(PlaybackPosition(positionMs = 95_000L, durationMs = 243_000L)),
            lyricsState = LyricsUiState.Empty,
            isCurrentTrackLiked = true,
            isExpandedWidth = false,
            onCollapse = {},
            onToggleLike = {},
            onOpenEqualizer = {},
            onRetryLyrics = {},
            onPlayPauseClick = {},
            onSeekTo = {},
            onNextClick = {},
            onPreviousClick = {},
            onShuffleClick = {},
            onRepeatClick = {},
            onQueueItemClick = {},
            onRemoveQueueItem = {},
            onSetSleepTimer = {},
            onSetSleepTimerEndOfSong = {},
            onCancelSleepTimer = {},
        )
    }
}

