package com.kyawzinlinn.sonora.feature.player

import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.lyrics_close_full_screen
import com.kyawzinlinn.sonora.core.designsystem.resources.player_pause
import com.kyawzinlinn.sonora.core.designsystem.resources.player_play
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
import com.kyawzinlinn.sonora.ui.components.LocalHazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.gestures.scrollBy
import kotlinx.coroutines.isActive
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import com.kyawzinlinn.sonora.data.network.AudioQualityOption
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.ui.components.BlurredArtworkBackdrop
import com.kyawzinlinn.sonora.ui.components.LightSystemBarIconsWhile
import com.kyawzinlinn.sonora.ui.components.PlatformBackHandler
import com.kyawzinlinn.sonora.ui.components.ImmersiveArtworkTheme
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import com.kyawzinlinn.sonora.ui.components.ImmersiveArtworkBackground

enum class NowPlayingCompactPane {
    PLAYER,
    QUEUE,
    LYRICS,
}

enum class NowPlayingSidePane {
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
    audioQuality: AudioQualityConfig = AudioQualityConfig.HIGH,
    liveBitrateKbps: Int? = null,
    availableAudioQualities: List<AudioQualityOption> = emptyList(),
    onSetAudioQuality: (AudioQualityConfig) -> Unit = {},
    downloadItem: DownloadItem? = null,
    onDownload: () -> Unit = {},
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
    onArtistClick: (PlaybackTrack) -> Unit = {},
    enrichedArtworkUrl: String? = null,
    onBuildHandoffOffer: () -> com.kyawzinlinn.sonora.data.importexport.NearbyPlaybackOffer? = { null },
    onHandoffAccepted: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedVisibilityScope: AnimatedVisibilityScope? = null,
) {
    val track = snapshot.currentTrack ?: return
    val prefsRepo = remember {
        runCatching { org.koin.mp.KoinPlatform.getKoin().getOrNull<com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository>() }.getOrNull()
    }
    val prefsState = prefsRepo?.preferences?.collectAsState(initial = com.kyawzinlinn.sonora.data.preferences.AppPreferences())
    val animatedAlbumArt = prefsState?.value?.animatedAlbumArt ?: true
    val platformActions = LocalPlayerPlatformActions.current
    var compactPane by rememberSaveable { mutableStateOf(NowPlayingCompactPane.PLAYER) }
    var sidePane by rememberSaveable { mutableStateOf(NowPlayingSidePane.QUEUE) }
    var isSidePaneVisible by rememberSaveable { mutableStateOf(true) }
    var shareLyricRequest by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }
    var showPlaybackOptions by remember { mutableStateOf(false) }
    var showHandoffSheet by remember { mutableStateOf(false) }
    var lyricsFullScreen by rememberSaveable { mutableStateOf(false) }
    val effectiveArtworkUrl = enrichedArtworkUrl ?: track.artworkUrl
    val highResArt = remember(effectiveArtworkUrl) { highResArtworkUrl(effectiveArtworkUrl) }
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
    val nowPlayingHazeState = rememberHazeState()
    val dragOffsetY = remember { Animatable(0f) }
    val dismissThresholdPx = with(LocalDensity.current) { 140.dp.toPx() }
    val dragProgress = (dragOffsetY.value / (dismissThresholdPx * 2.5f)).coerceIn(0f, 1f)
    val topCornerRadius = (28f * dragProgress).dp

    LaunchedEffect(Unit) {
        dragOffsetY.snapTo(0f)
    }

    PlatformBackHandler(enabled = !lyricsFullScreen) {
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
                Box(modifier = Modifier.fillMaxSize().hazeSource(state = nowPlayingHazeState)) {
                // Immersive album-art background:
                // 1) the cover, heavily blurred and nearly opaque (cheap: tiny image scaled up)
                BlurredArtworkBackdrop(
                    imageUrl = track.artworkUrl ?: highResArt,
                    alpha = 0.9f,
                    animated = animatedAlbumArt && snapshot.isPlaying,
                )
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
                    if (!isExpandedWidth) {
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
                    } else {
                        Spacer(Modifier.height(SonoraSpacing.xs))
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
                        platformActions.openCastSettings()
                    },
                    onShareTrack = {
                        platformActions.shareTrack(track.id, track.title, track.artist)
                    },
                    onOpenPlaybackOptions = { showPlaybackOptions = true },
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
                    onHandoffClick = { showHandoffSheet = true },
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
                            onOpenPlaybackOptions = { showPlaybackOptions = true },
                            isFullScreenExpanded = !isSidePaneVisible,
                            animatedAlbumArt = animatedAlbumArt,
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
                        trackId = snapshot.currentTrack?.id,
                                searchQuery = snapshot.currentTrack?.takeIf { !it.isLiveStream }?.let { "${it.title} ${it.artist} lyrics" },
                                        onShareLyric = { lines, index ->
                                            shareLyricRequest = lines to index
                                        },
                                        onExpand = { lyricsFullScreen = true },
                                        accentColor = accentColor,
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
                        targetState = compactPane == NowPlayingCompactPane.QUEUE,
                        transitionSpec = {
                            fadeIn(tween(SonoraMotion.MEDIUM_DURATION_MS)) togetherWith
                                fadeOut(tween(SonoraMotion.FAST_DURATION_MS))
                        },
                        label = "compactPaneTransition",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) { isQueue ->
                        if (isQueue) {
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
                                onOpenPlaybackOptions = { showPlaybackOptions = true },
                                showLyrics = compactPane == NowPlayingCompactPane.LYRICS,
                                animatedAlbumArt = animatedAlbumArt,
                                lyricsContent = { lyricsMod ->
                                    LyricsPane(
                                        uiState = lyricsState,
                                        positionFlow = positionFlow,
                                        onSeekTo = onSeekTo,
                                        onRetry = onRetryLyrics,
                                        trackId = snapshot.currentTrack?.id,
                                        searchQuery = snapshot.currentTrack?.takeIf { !it.isLiveStream }?.let { "${it.title} ${it.artist} lyrics" },
                                        onShareLyric = { lines, index ->
                                            shareLyricRequest = lines to index
                                        },
                                        onExpand = { lyricsFullScreen = true },
                                        accentColor = accentColor,
                                        modifier = lyricsMod.fillMaxSize(),
                                    )
                                },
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
            PlatformBackHandler { lyricsFullScreen = false }
            Box(modifier = Modifier.fillMaxSize()) {
                ImmersiveArtworkBackground(
                    artworkUrl = track.artworkUrl ?: highResArt,
                    accent = accentColor,
                    bottomShade = 0.5f,
                    animated = animatedAlbumArt && snapshot.isPlaying,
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
                                contentDescription = stringResource(Res.string.lyrics_close_full_screen),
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
                                    if (snapshot.isPlaying) Res.string.player_pause else Res.string.player_play,
                                ),
                            )
                        }
                    }
                    LyricsPane(
                        uiState = lyricsState,
                        positionFlow = positionFlow,
                        onSeekTo = onSeekTo,
                        onRetry = onRetryLyrics,
                        trackId = snapshot.currentTrack?.id,
                                searchQuery = snapshot.currentTrack?.takeIf { !it.isLiveStream }?.let { "${it.title} ${it.artist} lyrics" },
                        onShareLyric = { lines, index -> shareLyricRequest = lines to index },
                        fullScreen = true,
                        accentColor = accentColor,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                            .align(Alignment.CenterHorizontally),
                    )
                }
            }
        }
        }

        CompositionLocalProvider(LocalHazeState provides nowPlayingHazeState) {
        if (showHandoffSheet) {
            PlaybackHandoffSheet(
                offerProvider = onBuildHandoffOffer,
                onHandoffAccepted = onHandoffAccepted,
                onShowMessage = onShowMessage,
                onDismiss = { showHandoffSheet = false },
            )
        }

        if (showPlaybackOptions) {
            val canOpenArtist = !track.isLocal && !track.isLiveStream &&
                track.artist.isNotBlank() &&
                !track.artist.equals("TikTok", ignoreCase = true) &&
                !track.artist.equals("YouTube", ignoreCase = true)
            PlaybackOptionsSheet(
                song = remember(track) {
                    SongItem(
                        id = track.id,
                        title = track.title,
                        artist = track.artist,
                        album = track.album,
                        artworkUrl = track.artworkUrl,
                        durationMs = track.durationMs,
                        isLive = track.isLiveStream,
                    )
                },
                onCast = {
                    platformActions.openCastSettings()
                },
                onOpenEqualizer = onOpenEqualizer,
                onGoToArtist = if (canOpenArtist) {
                    { onArtistClick(track) }
                } else {
                    null
                },
                playbackSpeed = snapshot.playbackSpeed,
                sleepTimerRemainingMs = snapshot.sleepTimerRemainingMs,
                sleepTimerEndOfSong = snapshot.sleepTimerEndOfSong,
                onSetPlaybackSpeed = onSetPlaybackSpeed,
                onSetSleepTimer = onSetSleepTimer,
                onSetSleepTimerEndOfSong = onSetSleepTimerEndOfSong,
                onCancelSleepTimer = onCancelSleepTimer,
                onDismiss = { showPlaybackOptions = false },
                downloadItem = downloadItem,
                onDownload = onDownload,
                audioQuality = audioQuality,
                liveBitrateKbps = liveBitrateKbps,
                availableAudioQualities = availableAudioQualities,
                onSetAudioQuality = onSetAudioQuality,
                onHandoff = { showHandoffSheet = true },
            )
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
}



