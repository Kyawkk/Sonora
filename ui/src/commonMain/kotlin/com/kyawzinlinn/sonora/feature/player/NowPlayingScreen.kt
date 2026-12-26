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
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.requiredSize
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
import com.kyawzinlinn.sonora.ui.components.platformUsesSheetWindowBlur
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.util.lerp
import kotlin.math.roundToInt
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
    val fullBleedNowPlaying = prefsState?.value?.fullBleedNowPlaying ?: false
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
    val platformActions = LocalPlayerPlatformActions.current
    var compactPane by rememberSaveable { mutableStateOf(NowPlayingCompactPane.PLAYER) }
    var sidePane by rememberSaveable { mutableStateOf(NowPlayingSidePane.QUEUE) }
    var isSidePaneVisible by rememberSaveable { mutableStateOf(true) }
    var shareLyricRequest by remember { mutableStateOf<Pair<List<String>, Int>?>(null) }
    var showPlaybackOptions by remember { mutableStateOf(false) }
    var showSignalPath by remember { mutableStateOf(false) }
    var showKaraokeSettings by remember { mutableStateOf(false) }
    var showAudioOutput by remember { mutableStateOf(false) }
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
    val fullBleedSwipeX = remember(track.id) { Animatable(0f) }
    val fullBleedHaptics = LocalHapticFeedback.current
    val swipeThresholdPx = with(LocalDensity.current) { 84.dp.toPx() }
    val dismissThresholdPx = with(LocalDensity.current) { 140.dp.toPx() }
    val dragShape = remember { RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp) }

    LaunchedEffect(Unit) {
        dragOffsetY.snapTo(0f)
    }

    PlatformBackHandler(enabled = !lyricsFullScreen) {
        onCollapse()
    }
    PlatformBackHandler(enabled = lyricsFullScreen) {
        lyricsFullScreen = false
    }

    // White status / navigation bar icons while the dark player is showing.
    LightSystemBarIconsWhile()

    // Now Playing is always dark and immersive (whatever the app theme), tinted by the artwork.
    ImmersiveArtworkTheme(accent = accentColor) {
        Surface(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer {
                    val dy = dragOffsetY.value
                    val progress = (dy / (dismissThresholdPx * 2.5f)).coerceIn(0f, 1f)
                    translationY = dy
                    alpha = 1f - progress * 0.2f
                    if (dy > 1f) {
                        shape = dragShape
                        clip = true
                    } else {
                        clip = false
                    }
                }
                .pointerInput(
                    fullBleedNowPlaying,
                    isExpandedWidth,
                    compactPane,
                    track.id,
                    snapshot.hasNext,
                    snapshot.hasPrevious,
                ) {
                    if (fullBleedNowPlaying && !isExpandedWidth && compactPane == NowPlayingCompactPane.PLAYER) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                val dx = fullBleedSwipeX.value
                                when {
                                    dx < -swipeThresholdPx && snapshot.hasNext -> {
                                        fullBleedHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onNextClick()
                                    }
                                    dx > swipeThresholdPx && snapshot.hasPrevious -> {
                                        fullBleedHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onPreviousClick()
                                    }
                                }
                                coroutineScope.launch {
                                    fullBleedSwipeX.animateTo(
                                        0f,
                                        spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMedium,
                                        ),
                                    )
                                }
                            },
                            onDragCancel = {
                                coroutineScope.launch {
                                    fullBleedSwipeX.animateTo(0f, SonoraMotion.responsiveSpring())
                                }
                            },
                        ) { change, dragAmount ->
                            change.consume()
                            val next = fullBleedSwipeX.value + dragAmount
                            val canMove = (next < 0f && snapshot.hasNext) || (next > 0f && snapshot.hasPrevious)
                            val damped = if (canMove) next else next * 0.25f
                            coroutineScope.launch {
                                fullBleedSwipeX.snapTo(damped.coerceIn(-swipeThresholdPx * 2.2f, swipeThresholdPx * 2.2f))
                            }
                        }
                    }
                }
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
            CompositionLocalProvider(LocalHazeState provides nowPlayingHazeState) {
            Box(modifier = Modifier.fillMaxSize()) {
                val needSheetHaze = !platformUsesSheetWindowBlur() &&
                    (showPlaybackOptions || showHandoffSheet || shareLyricRequest != null)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (needSheetHaze) Modifier.hazeSource(state = nowPlayingHazeState) else Modifier),
                ) {
                // Immersive album-art background:
                // 1) the cover, heavily blurred and nearly opaque (cheap: tiny image scaled up)
                BlurredArtworkBackdrop(
                    imageUrl = track.artworkUrl ?: highResArt,
                    alpha = 0.9f,
                    animated = animatedAlbumArt && snapshot.isPlaying,
                )
                // 2) living multi-tone radial glow sampled from the artwork accent
                LivingArtworkMeshOverlay(
                    accentColor = accentColor,
                    animated = animatedAlbumArt && snapshot.isPlaying,
                )
                if (fullBleedNowPlaying && !isExpandedWidth) {
                    val fullBleedAlpha by animateFloatAsState(
                        targetValue = if (compactPane == NowPlayingCompactPane.PLAYER) 1f else 0f,
                        animationSpec = tween(SonoraMotion.MEDIUM_DURATION_MS),
                        label = "fullBleedArtAlpha",
                    )
                    if (fullBleedAlpha > 0.01f) {
                        val fullBleedPlayScale by animateFloatAsState(
                            targetValue = if (snapshot.isPlaying) 1.04f else 0.98f,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 240f),
                            label = "fullBleedPlayScale",
                        )
                        val kbActive = animatedAlbumArt && snapshot.isPlaying
                        val kbWeight by animateFloatAsState(
                            targetValue = if (kbActive) 1f else 0f,
                            animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
                            label = "fullBleedKbWeight",
                        )
                        val zeroKb = remember { mutableFloatStateOf(0f) }
                        val kbBreathState: androidx.compose.runtime.State<Float>
                        val kbDriftState: androidx.compose.runtime.State<Float>
                        if (kbActive || kbWeight > 0.001f) {
                            val kbTransition = rememberInfiniteTransition(label = "fullBleedKenBurns")
                            kbBreathState = kbTransition.animateFloat(
                                initialValue = 0f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 9500, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse,
                                ),
                                label = "kbBreath",
                            )
                            kbDriftState = kbTransition.animateFloat(
                                initialValue = -1f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 13500, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse,
                                ),
                                label = "kbDrift",
                            )
                        } else {
                            kbBreathState = zeroKb
                            kbDriftState = zeroKb
                        }
                        val parallaxEase = remember { CubicBezierEasing(0.16f, 1f, 0.3f, 1f) }
                        AnimatedContent(
                            targetState = track.id to highResArt,
                            transitionSpec = {
                                fadeIn(tween(durationMillis = 520, easing = parallaxEase)) togetherWith
                                    fadeOut(tween(durationMillis = 420, easing = FastOutLinearInEasing)) using
                                    SizeTransform(clip = true)
                            },
                            label = "fullBleedArtParallax",
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(0.62f)
                                .align(Alignment.TopCenter)
                                .graphicsLayer {
                                    alpha = fullBleedAlpha
                                    translationY = -(1f - fullBleedAlpha) * 28.dp.toPx()
                                    val paneScale = 0.96f + 0.04f * fullBleedAlpha
                                    scaleX = paneScale
                                    scaleY = paneScale
                                    compositingStrategy = CompositingStrategy.Offscreen
                                }
                                .drawWithCache {
                                    val fade = Brush.verticalGradient(
                                        0.0f to Color.Black,
                                        0.42f to Color.Black,
                                        0.72f to Color.Black.copy(alpha = 0.42f),
                                        0.94f to Color.Transparent,
                                        1.0f to Color.Transparent,
                                    )
                                    onDrawWithContent {
                                        drawContent()
                                        drawRect(brush = fade, blendMode = BlendMode.DstIn)
                                    }
                                },
                        ) { (_, artUrl) ->
                            val parallaxShift by transition.animateFloat(
                                transitionSpec = { tween(durationMillis = 560, easing = parallaxEase) },
                                label = "fullBleedShift",
                            ) { state ->
                                when (state) {
                                    EnterExitState.PreEnter -> trackDirection * 0.32f
                                    EnterExitState.Visible -> 0f
                                    EnterExitState.PostExit -> -trackDirection * 0.20f
                                }
                            }
                            val parallaxScale by transition.animateFloat(
                                transitionSpec = { tween(durationMillis = 560, easing = parallaxEase) },
                                label = "fullBleedScale",
                            ) { state ->
                                when (state) {
                                    EnterExitState.PreEnter -> 1.12f
                                    EnterExitState.Visible -> 1.02f
                                    EnterExitState.PostExit -> 1.08f
                                }
                            }
                            ArtworkThumbnail(
                                imageUrl = artUrl,
                                contentDescription = null,
                                size = 560.dp,
                                shape = RectangleShape,
                                alignment = androidx.compose.ui.BiasAlignment(0f, -0.25f),
                                fillContainer = true,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val kw = kbWeight
                                        val kbScale = 1f + 0.055f * kbBreathState.value * kw
                                        val kbX = 10.dp.toPx() * kbDriftState.value * kw
                                        val kbY = -6.dp.toPx() * kbBreathState.value * kw
                                        val swipeDx = fullBleedSwipeX.value
                                        translationX = size.width * parallaxShift + kbX + swipeDx * 0.45f
                                        translationY = kbY
                                        val combinedScale = parallaxScale * fullBleedPlayScale * kbScale
                                        scaleX = combinedScale
                                        scaleY = combinedScale
                                        alpha = (1f - (kotlin.math.abs(swipeDx) / (swipeThresholdPx * 4.5f))).coerceIn(0.65f, 1f)
                                    },
                            )
                        }
                    }
                }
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
                }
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
                val outputDevices by com.kyawzinlinn.sonora.playback.model.AudioOutputHolder.devices.collectAsState()
                val selectedOutputId by com.kyawzinlinn.sonora.playback.model.AudioOutputHolder.selectedDeviceId.collectAsState()
                val activeDac = outputDevices.firstOrNull {
                    (it.id == selectedOutputId || selectedOutputId == null) &&
                        it.kind == com.kyawzinlinn.sonora.playback.model.AudioOutputKind.USB_DAC
                }
                val dacSuffix = activeDac?.let { dev ->
                    val maxKhz = dev.sampleRatesHz.maxOrNull()?.takeIf { it > 0 }?.let { hz ->
                        val khz = (hz / 100f).let { kotlin.math.round(it) } / 10f
                        if (khz % 1f == 0f) "${khz.toInt()} kHz" else "$khz kHz"
                    }
                    if (maxKhz != null) " · $maxKhz DAC" else " · DAC"
                }.orEmpty()
                val baseBadge = if (audioQualityLabel != null) {
                    if (track.isLocal) "LOCAL" else audioQualityLabel
                } else {
                    null
                }
                NowPlayingTopBar(
                    isCompactWidth = !isExpandedWidth,
                    audioQualityBadge = baseBadge?.let { it + dacSuffix },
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
                    onCastClick = { showAudioOutput = true },
                    onShareTrack = {
                        platformActions.shareTrack(track.id, track.title, track.artist)
                    },
                    onOpenPlaybackOptions = { showPlaybackOptions = true },
                    onOpenSignalPath = { showSignalPath = true },
                    onOpenKaraoke = { showKaraokeSettings = true },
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
                    showSidePaneReopen = isExpandedWidth && !isSidePaneVisible,
                )

                if (isExpandedWidth) {
                    val sidePaneFraction by animateFloatAsState(
                        targetValue = if (isSidePaneVisible || lyricsFullScreen) 1f else 0f,
                        animationSpec = spring(
                            dampingRatio = 0.88f,
                            stiffness = 340f,
                        ),
                        label = "sidePaneFraction",
                    )
                    val fullScreenLyricsProgress by animateFloatAsState(
                        targetValue = if (lyricsFullScreen) 1f else 0f,
                        animationSpec = spring(
                            dampingRatio = 0.88f,
                            stiffness = 340f,
                        ),
                        label = "tabletFullScreenLyrics",
                    )
                    Layout(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = SonoraSpacing.lg, vertical = SonoraSpacing.sm),
                        content = {
                            val leftAlpha = (1f - fullScreenLyricsProgress * 1.4f).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    alpha = leftAlpha
                                    val s = 1f - 0.05f * fullScreenLyricsProgress
                                    scaleX = s
                                    scaleY = s
                                    translationX = -fullScreenLyricsProgress * 48.dp.toPx()
                                },
                            ) {
                                if (leftAlpha > 0.01f) {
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
                                        isFullScreenExpanded = !isSidePaneVisible && !lyricsFullScreen,
                                        animatedAlbumArt = animatedAlbumArt,
                                        sharedTransitionScope = sharedTransitionScope,
                                        animatedVisibilityScope = animatedVisibilityScope,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    alpha = sidePaneFraction
                                    translationX = (1f - sidePaneFraction) * 48.dp.toPx()
                                },
                            ) {
                                if (sidePaneFraction > 0.01f) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(vertical = SonoraSpacing.sm),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        val tabsExpand = (1f - fullScreenLyricsProgress * 1.6f).coerceIn(0f, 1f)
                                        if (tabsExpand > 0.01f) {
                                            NowPlayingSidePaneTabs(
                                                selectedPane = sidePane,
                                                accentColor = accentColor,
                                                onSelectPane = { sidePane = it },
                                                modifier = Modifier
                                                    .widthIn(max = 460.dp)
                                                    .layout { measurable, constraints ->
                                                        val p = measurable.measure(constraints)
                                                        val h = (p.height * tabsExpand).roundToInt()
                                                        layout(p.width, h) {
                                                            p.placeRelativeWithLayer(0, 0) {
                                                                alpha = tabsExpand
                                                            }
                                                        }
                                                    }
                                                    .padding(
                                                        horizontal = SonoraSpacing.md,
                                                        vertical = SonoraSpacing.xs,
                                                    ),
                                            )
                                        }
                                        val targetPane = if (lyricsFullScreen) NowPlayingSidePane.LYRICS else sidePane
                                        val paneProgress by animateFloatAsState(
                                            targetValue = if (targetPane == NowPlayingSidePane.LYRICS) 1f else 0f,
                                            animationSpec = spring(
                                                dampingRatio = 0.9f,
                                                stiffness = 420f,
                                            ),
                                            label = "sidePaneProgress",
                                        )
                                        var hasOpenedQueue by remember { mutableStateOf(targetPane == NowPlayingSidePane.QUEUE) }
                                        var hasOpenedLyrics by remember { mutableStateOf(targetPane == NowPlayingSidePane.LYRICS) }
                                        if (targetPane == NowPlayingSidePane.QUEUE) hasOpenedQueue = true
                                        if (targetPane == NowPlayingSidePane.LYRICS) hasOpenedLyrics = true

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f)
                                                .clipToBounds(),
                                        ) {
                                            if (hasOpenedQueue) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .zIndex(if (targetPane == NowPlayingSidePane.QUEUE) 1f else 0f)
                                                        .graphicsLayer {
                                                            alpha = (1f - paneProgress * 1.25f).coerceIn(0f, 1f)
                                                            translationX = -paneProgress * 32.dp.toPx()
                                                            val s = 1f - 0.025f * paneProgress
                                                            scaleX = s
                                                            scaleY = s
                                                        },
                                                ) {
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
                                                        showCurrentTrack = false,
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                }
                                            }
                                            if (hasOpenedLyrics) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .zIndex(if (targetPane == NowPlayingSidePane.LYRICS) 1f else 0f)
                                                        .graphicsLayer {
                                                            alpha = ((paneProgress - 0.1f) / 0.9f).coerceIn(0f, 1f)
                                                            translationX = (1f - paneProgress) * 32.dp.toPx()
                                                            val s = 0.975f + 0.025f * paneProgress
                                                            scaleX = s
                                                            scaleY = s
                                                        },
                                                ) {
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
                                                        fullScreen = lyricsFullScreen,
                                                        onExpand = { lyricsFullScreen = !lyricsFullScreen },
                                                        accentColor = accentColor,
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        },
                    ) { measurables, constraints ->
                        val gapPx = 24.dp.roundToPx()
                        val splitRightW = ((constraints.maxWidth - gapPx) / 2).coerceAtLeast(1)
                        val splitLeftW = (constraints.maxWidth - gapPx - splitRightW).coerceAtLeast(1)
                        val expandedPaneW = minOf(constraints.maxWidth, 680.dp.roundToPx()).coerceAtLeast(splitRightW)

                        val leftW = if (fullScreenLyricsProgress > 0.001f && isSidePaneVisible) {
                            splitLeftW
                        } else {
                            lerp(constraints.maxWidth.toFloat(), splitLeftW.toFloat(), sidePaneFraction)
                                .roundToInt()
                                .coerceAtLeast(1)
                        }
                        val leftPlaceable = measurables[0].measure(Constraints.fixed(leftW, constraints.maxHeight))

                        val rightPaneW = lerp(splitRightW.toFloat(), expandedPaneW.toFloat(), fullScreenLyricsProgress)
                            .roundToInt()
                            .coerceAtLeast(1)
                        val rightPlaceable = measurables[1].measure(Constraints.fixed(rightPaneW, constraints.maxHeight))

                        val rightSplitX = leftW + gapPx
                        val rightExpandedX = (constraints.maxWidth - rightPaneW) / 2
                        val rightX = lerp(rightSplitX.toFloat(), rightExpandedX.toFloat(), fullScreenLyricsProgress)
                            .roundToInt()

                        layout(constraints.maxWidth, constraints.maxHeight) {
                            leftPlaceable.placeRelative(0, 0)
                            rightPlaceable.placeRelative(rightX, 0)
                        }
                    }
                } else {
                    val isQueueActive = compactPane == NowPlayingCompactPane.QUEUE
                    val compactQueueProgress by animateFloatAsState(
                        targetValue = if (isQueueActive) 1f else 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "compactQueueProgress",
                    )
                    var hasOpenedCompactQueue by remember { mutableStateOf(isQueueActive) }
                    if (isQueueActive) hasOpenedCompactQueue = true

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clipToBounds(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(if (!isQueueActive) 1f else 0f)
                                .graphicsLayer {
                                    alpha = (1f - compactQueueProgress * 1.25f).coerceIn(0f, 1f)
                                    val s = 1f - 0.02f * compactQueueProgress
                                    scaleX = s
                                    scaleY = s
                                },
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
                                showLyrics = compactPane == NowPlayingCompactPane.LYRICS,
                                lyricsFullScreen = lyricsFullScreen,
                                hideExpandedArtwork = fullBleedNowPlaying,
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
                                        fullScreen = lyricsFullScreen,
                                        onExpand = { lyricsFullScreen = !lyricsFullScreen },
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
                        if (hasOpenedCompactQueue) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(if (isQueueActive) 1f else 0f)
                                    .graphicsLayer {
                                        alpha = ((compactQueueProgress - 0.1f) / 0.9f).coerceIn(0f, 1f)
                                        val s = 0.98f + 0.02f * compactQueueProgress
                                        scaleX = s
                                        scaleY = s
                                    },
                            ) {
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
                            }
                        }
                    }
                }
                if (!isExpandedWidth) {
                    val bottomBarExpand by animateFloatAsState(
                        targetValue = if (compactPane == NowPlayingCompactPane.LYRICS && lyricsFullScreen) 0f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        label = "bottomBarExpand",
                    )
                    if (bottomBarExpand > 0.01f) {
                        NowPlayingBottomBar(
                            isLyricsActive = compactPane == NowPlayingCompactPane.LYRICS,
                            isQueueActive = compactPane == NowPlayingCompactPane.QUEUE,
                            accentColor = accentColor,
                            onToggleLyrics = {
                                lyricsFullScreen = false
                                compactPane = if (compactPane == NowPlayingCompactPane.LYRICS) {
                                    NowPlayingCompactPane.PLAYER
                                } else {
                                    NowPlayingCompactPane.LYRICS
                                }
                            },
                            onToggleQueue = {
                                lyricsFullScreen = false
                                compactPane = if (compactPane == NowPlayingCompactPane.QUEUE) {
                                    NowPlayingCompactPane.PLAYER
                                } else {
                                    NowPlayingCompactPane.QUEUE
                                }
                            },
                            modifier = Modifier
                                .layout { measurable, constraints ->
                                    val p = measurable.measure(constraints)
                                    val h = (p.height * bottomBarExpand).roundToInt()
                                    layout(p.width, h) {
                                        p.placeRelativeWithLayer(0, 0) {
                                            alpha = bottomBarExpand
                                        }
                                    }
                                }
                                .padding(
                                    horizontal = SonoraSpacing.lg,
                                    vertical = SonoraSpacing.xs,
                                ),
                        )
                    }
                }
            }
        }

        if (showHandoffSheet) {
            PlaybackHandoffSheet(
                offerProvider = onBuildHandoffOffer,
                onHandoffAccepted = onHandoffAccepted,
                onShowMessage = onShowMessage,
                onDismiss = { showHandoffSheet = false },
            )
        }

        if (showAudioOutput) {
            AudioOutputSheet(
                onOpenSystemCast = { platformActions.openCastSettings() },
                onDismiss = { showAudioOutput = false },
            )
        }

        if (showKaraokeSettings) {
            KaraokeSettingsSheet(
                onDismiss = { showKaraokeSettings = false },
            )
        }

        if (showSignalPath) {
            AudioSignalPathSheet(
                audioQuality = audioQuality,
                liveBitrateKbps = liveBitrateKbps,
                isLocalTrack = track.isLocal,
                onOpenPlaybackOptions = { showPlaybackOptions = true },
                onOpenEqualizer = onOpenEqualizer,
                onSwitchOutputDevice = { showAudioOutput = true },
                onDismiss = { showSignalPath = false },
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
                onCast = { showAudioOutput = true },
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

@Composable
private fun LivingArtworkMeshOverlay(
    accentColor: Color,
    animated: Boolean,
) {
    val motionWeightState = animateFloatAsState(
        targetValue = if (animated) 1f else 0f,
        animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing),
        label = "meshMotionWeight",
    )
    val zeroPhase = remember { mutableFloatStateOf(0f) }
    val phaseState: androidx.compose.runtime.State<Float>
    val phaseBState: androidx.compose.runtime.State<Float>
    if (animated || motionWeightState.value > 0.001f) {
        val transition = rememberInfiniteTransition(label = "livingMesh")
        phaseState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "meshPhase",
        )
        phaseBState = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 10400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "meshPhaseB",
        )
    } else {
        phaseState = zeroPhase
        phaseBState = zeroPhase
    }
    val secondaryColor = remember(accentColor) {
        lerp(accentColor, Color(0xFF6E56CF), 0.34f)
    }
    val tertiaryColor = remember(accentColor) {
        lerp(accentColor, Color(0xFFFF9F43), 0.20f)
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val maxDim = maxOf(w, h).coerceAtLeast(1f)
                val r1 = maxDim * 0.72f
                val r2 = maxDim * 0.62f
                val r3 = maxDim * 0.52f
                val brush1 = Brush.radialGradient(
                    colors = listOf(
                        accentColor,
                        accentColor.copy(alpha = 0.28f),
                        Color.Transparent,
                    ),
                    center = Offset.Zero,
                    radius = r1,
                )
                val brush2 = Brush.radialGradient(
                    colors = listOf(
                        secondaryColor,
                        secondaryColor.copy(alpha = 0.24f),
                        Color.Transparent,
                    ),
                    center = Offset.Zero,
                    radius = r2,
                )
                val brush3 = Brush.radialGradient(
                    colors = listOf(
                        tertiaryColor,
                        tertiaryColor.copy(alpha = 0.20f),
                        Color.Transparent,
                    ),
                    center = Offset.Zero,
                    radius = r3,
                )
                onDrawBehind {
                    val wMotion = motionWeightState.value
                    val p1 = phaseState.value * wMotion
                    val p2 = phaseBState.value * wMotion
                    val c1x = w * (0.22f + 0.36f * p1)
                    val c1y = h * (0.18f + 0.22f * p2)
                    val c2x = w * (0.82f - 0.34f * p2)
                    val c2y = h * (0.58f - 0.24f * p1)
                    val c3x = w * (0.48f + 0.26f * (1f - p1))
                    val c3y = h * (0.80f - 0.20f * p2)

                    withTransform({
                        translate(left = c1x, top = c1y)
                    }) {
                        drawCircle(
                            brush = brush1,
                            radius = r1,
                            center = Offset.Zero,
                            alpha = 0.24f + 0.20f * wMotion,
                        )
                    }
                    withTransform({
                        translate(left = c2x, top = c2y)
                    }) {
                        drawCircle(
                            brush = brush2,
                            radius = r2,
                            center = Offset.Zero,
                            alpha = 0.14f + 0.14f * wMotion,
                        )
                    }
                    if (wMotion > 0.01f) {
                        withTransform({
                            translate(left = c3x, top = c3y)
                        }) {
                            drawCircle(
                                brush = brush3,
                                radius = r3,
                                center = Offset.Zero,
                                alpha = 0.08f + 0.12f * wMotion,
                            )
                        }
                    }
                }
            },
    )
}




