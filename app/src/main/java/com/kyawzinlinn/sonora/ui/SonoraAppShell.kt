package com.kyawzinlinn.sonora.ui

import com.kyawzinlinn.sonora.domain.repository.DownloadItem
import com.kyawzinlinn.sonora.common.AppText
import androidx.compose.animation.AnimatedVisibility
import kotlin.math.roundToInt
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import com.kyawzinlinn.sonora.ui.components.SonoraSnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.core.designsystem.component.OfflineBanner
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.feature.detail.ArtistDetailScreen
import com.kyawzinlinn.sonora.feature.detail.CategoryDetailScreen
import com.kyawzinlinn.sonora.feature.detail.PlaylistDetailScreen
import com.kyawzinlinn.sonora.feature.equalizer.EqualizerScreen
import com.kyawzinlinn.sonora.feature.home.HomeScreen
import com.kyawzinlinn.sonora.feature.importspotify.ImportSpotifyScreen
import com.kyawzinlinn.sonora.feature.library.LibraryScreen
import com.kyawzinlinn.sonora.feature.player.LyricsUiState
import com.kyawzinlinn.sonora.feature.player.MiniPlayerOverlay
import com.kyawzinlinn.sonora.feature.player.rememberMiniPlayerScrollState
import com.kyawzinlinn.sonora.feature.player.NowPlayingScreen
import com.kyawzinlinn.sonora.feature.radio.RadioScreen
import com.kyawzinlinn.sonora.feature.recap.RecapScreen
import com.kyawzinlinn.sonora.feature.search.SearchScreen
import com.kyawzinlinn.sonora.feature.settings.SettingsScreen
import com.kyawzinlinn.sonora.feature.sync.LocalSyncScreen
import com.kyawzinlinn.sonora.navigation.SonoraRoute
import com.kyawzinlinn.sonora.navigation.TopLevelDestination
import com.kyawzinlinn.sonora.playback.model.PlaybackPosition
import com.kyawzinlinn.sonora.playback.model.PlaybackSnapshot
import com.kyawzinlinn.sonora.playback.model.PlaybackStatus
import androidx.compose.runtime.CompositionLocalProvider
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import com.kyawzinlinn.sonora.ui.components.LocalNavRailStartPadding
import com.kyawzinlinn.sonora.ui.components.LocalHazeState
import com.kyawzinlinn.sonora.ui.components.sonoraFrostedGlass
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.materials.HazeMaterials
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import com.kyawzinlinn.sonora.data.network.AudioQualityOption
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import com.kyawzinlinn.sonora.domain.model.SongItem
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.navigation.NavDestination
import com.kyawzinlinn.sonora.ui.motion.SonoraTransitions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import com.kyawzinlinn.sonora.ui.motion.ArtworkHandoff
import com.kyawzinlinn.sonora.ui.motion.LocalArtworkHandoff
import com.kyawzinlinn.sonora.ui.motion.LocalSharedTransitionScope
import com.kyawzinlinn.sonora.ui.motion.ProvideNavAnimatedScope
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.statusBars

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun SonoraAppShell(
    windowSizeClass: WindowSizeClass,
    isOfflineMode: Boolean,
    audioQualityLabel: String? = null,
    audioQuality: AudioQualityConfig = AudioQualityConfig.HIGH,
    liveBitrateKbps: Int? = null,
    availableAudioQualities: List<AudioQualityOption> = emptyList(),
    onSetAudioQuality: (AudioQualityConfig) -> Unit = {},
    playbackSnapshot: PlaybackSnapshot,
    enrichedArtworkUrl: String? = null,
    positionFlow: Flow<PlaybackPosition>,
    lyricsState: LyricsUiState,
    isCurrentTrackLiked: Boolean,
    currentDownload: DownloadItem? = null,
    onDownloadCurrentTrack: () -> Unit = {},
    /** Drawn inside the shell so sheets can use the app-wide blur (LocalHazeState). */
    overlay: @Composable () -> Unit = {},
    pendingPlaylistId: String? = null,
    onPendingPlaylistConsumed: () -> Unit = {},
    pendingArtistId: String? = null,
    pendingCategoryTitle: String? = null,
    onPendingCategoryConsumed: () -> Unit = {},
    /** True when a shared song link started playing: open Now Playing. */
    openNowPlayingRequest: Boolean = false,
    onOpenNowPlayingConsumed: () -> Unit = {},
    onPendingArtistConsumed: () -> Unit = {},
    onOpenArtistForTrack: (trackId: String, artistName: String, artistId: String?, onUnavailable: () -> Unit) -> Unit =
        { _, _, _, _ -> },
    onRetryLyrics: () -> Unit,
    onToggleLikeCurrentTrack: () -> Unit,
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
    onBuildHandoffOffer: () -> com.kyawzinlinn.sonora.data.importexport.NearbyPlaybackOffer? = { null },
    onHandoffAccepted: () -> Unit = {},
    onClearPlaybackError: () -> Unit,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    val useNavRail = windowSizeClass.widthSizeClass != WindowWidthSizeClass.Compact
    val isExpandedWidth = windowSizeClass.widthSizeClass == WindowWidthSizeClass.Expanded
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val destinations = TopLevelDestination.entries
    val artworkHandoff = remember { ArtworkHandoff() }

    var isNowPlayingOpen by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = { msg ->
        coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
    }

    val playbackError = playbackSnapshot.error
    LaunchedEffect(playbackError) {
        if (playbackError != null) {
            snackbarHostState.showSnackbar(playbackError.message)
            onClearPlaybackError()
        }
    }

    LaunchedEffect(playbackSnapshot.currentTrack) {
        if (playbackSnapshot.currentTrack == null) {
            isNowPlayingOpen = false
        }
    }

    LaunchedEffect(pendingPlaylistId) {
        val targetId = pendingPlaylistId
        if (!targetId.isNullOrBlank()) {
            navController.navigate(SonoraRoute.PlaylistDetail(targetId))
            onPendingPlaylistConsumed()
        }
    }

    LaunchedEffect(openNowPlayingRequest) {
        if (openNowPlayingRequest) {
            isNowPlayingOpen = true
            onOpenNowPlayingConsumed()
        }
    }

    LaunchedEffect(pendingArtistId) {
        val targetArtistId = pendingArtistId
        if (!targetArtistId.isNullOrBlank()) {
            isNowPlayingOpen = false
            navController.navigate(SonoraRoute.ArtistDetail(targetArtistId))
            onPendingArtistConsumed()
        }
    }

    LaunchedEffect(pendingCategoryTitle) {
        val targetTitle = pendingCategoryTitle
        if (!targetTitle.isNullOrBlank()) {
            isNowPlayingOpen = false
            navController.navigate(SonoraRoute.CategoryDetail(title = targetTitle))
            onPendingCategoryConsumed()
        }
    }

    // Predictive back for Now Playing: follows the gesture, closes on release, springs back on cancel.
    val nowPlayingBackProgress = remember { Animatable(0f) }
    LaunchedEffect(isNowPlayingOpen) {
        // Reset once the close animation has finished, so it never reopens shrunken.
        if (!isNowPlayingOpen) delay(400)
        nowPlayingBackProgress.snapTo(0f)
    }
    PredictiveBackHandler(enabled = isNowPlayingOpen) { backEvents ->
        try {
            backEvents.collect { event -> nowPlayingBackProgress.snapTo(event.progress) }
            isNowPlayingOpen = false
        } catch (cancelled: CancellationException) {
            nowPlayingBackProgress.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
            throw cancelled
        }
    }

    val navigateToTopLevel: (TopLevelDestination) -> Unit = { destination ->
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val hazeState = rememberHazeState()

    SharedTransitionLayout(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                if (!isNowPlayingOpen) {
                    SonoraSnackbarHost(hostState = snackbarHostState, hazeState = hazeState)
                }
            },
        ) { innerPadding ->
            val isTopLevelDestination = currentDestination == null || destinations.any { destination ->
                currentDestination.hierarchy.any { it.hasRoute(destination.route::class) }
            }
            val showNavRail = useNavRail && isTopLevelDestination
            val showBottomBar = !useNavRail && isTopLevelDestination
            val miniScrollState = rememberMiniPlayerScrollState()
            LaunchedEffect(currentDestination?.route, playbackSnapshot.currentTrack?.id) {
                miniScrollState.expand()
            }
            val navBarInsetsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val bottomNavHeight by animateDpAsState(
                targetValue = if (showBottomBar) 64.dp + navBarInsetsBottom else navBarInsetsBottom,
                animationSpec = tween(
                    durationMillis = SonoraMotion.MEDIUM_DURATION_MS,
                    easing = SonoraMotion.EmphasizedDecelerateEasing,
                ),
                label = "bottomBarClearance",
            )
            val miniPlayerExtra = if (playbackSnapshot.currentTrack != null && !isNowPlayingOpen) {
                if (useNavRail) 80.dp else 72.dp
            } else {
                0.dp
            }
            val totalBottomClearance = bottomNavHeight + miniPlayerExtra
            val railProgress = animateFloatAsState(
                targetValue = if (showNavRail) 1f else 0f,
                animationSpec = tween(
                    durationMillis = 420,
                    easing = SonoraMotion.EmphasizedDecelerateEasing,
                ),
                label = "navRailProgress",
            )
            val navRailStartPadding = if (showNavRail) 80.dp else 0.dp

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Column(
                        modifier = Modifier
                            // No status-bar padding here: each page decides (see ProvideNavAnimatedScope),
                            // so moving between padded and edge-to-edge pages never jumps.
                            .fillMaxSize(),
                    ) {
                    AnimatedVisibility(
                        visible = isOfflineMode,
                        enter = expandVertically(
                            animationSpec = tween(
                                durationMillis = SonoraMotion.MEDIUM_DURATION_MS,
                                easing = SonoraMotion.EmphasizedDecelerateEasing,
                            ),
                            expandFrom = Alignment.Top,
                        ) + fadeIn(tween(SonoraMotion.MEDIUM_DURATION_MS)),
                        exit = shrinkVertically(
                            animationSpec = tween(
                                durationMillis = SonoraMotion.FAST_DURATION_MS,
                                easing = SonoraMotion.StandardEasing,
                            ),
                            shrinkTowards = Alignment.Top,
                        ) + fadeOut(tween(SonoraMotion.FAST_DURATION_MS)),
                    ) {
                        Box(modifier = Modifier.statusBarsPadding()) {
                            OfflineBanner(text = stringResource(R.string.offline_mode_active))
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            // While the offline banner shows, it already covers the status bar.
                            .then(if (isOfflineMode) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier),
                    ) {
                        CompositionLocalProvider(
                            LocalMiniPlayerBottomPadding provides totalBottomClearance,
                            LocalNavRailStartPadding provides navRailStartPadding,
                            LocalHazeState provides hazeState,
                            // Shared artwork between screens (cover → page header and back).
                            LocalSharedTransitionScope provides this@SharedTransitionLayout,
                            LocalArtworkHandoff provides artworkHandoff,
                        ) {
                        overlay()
                        NavHost(
                            navController = navController,
                            startDestination = SonoraRoute.Home,
                            // Push/pop slide subtly with emphasized easing; switching bottom tabs
                            // fades through. Also drives the predictive back gesture.
                            enterTransition = {
                                if (isTabSwitch(initialState.destination, targetState.destination)) {
                                    SonoraTransitions.tabEnter
                                } else {
                                    SonoraTransitions.push
                                }
                            },
                            exitTransition = {
                                if (isTabSwitch(initialState.destination, targetState.destination)) {
                                    SonoraTransitions.tabExit
                                } else {
                                    SonoraTransitions.pushExit
                                }
                            },
                            popEnterTransition = {
                                if (isTabSwitch(initialState.destination, targetState.destination)) {
                                    SonoraTransitions.tabEnter
                                } else {
                                    SonoraTransitions.pop
                                }
                            },
                            popExitTransition = {
                                if (isTabSwitch(initialState.destination, targetState.destination)) {
                                    SonoraTransitions.tabExit
                                } else {
                                    SonoraTransitions.popExit
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(miniScrollState.nestedScrollConnection)
                                .hazeSource(state = hazeState),
                        ) {
                        sonoraDestinations(
                            navController = navController,
                            isOfflineMode = isOfflineMode,
                            currentTrackId = playbackSnapshot.currentTrack?.id,
                            showMessage = showMessage,
                        )
                    }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .layout { measurable, constraints ->
                            val railWidthPx = 80.dp.roundToPx()
                            val placeable = measurable.measure(
                                constraints.copy(
                                    minWidth = railWidthPx,
                                    maxWidth = railWidthPx,
                                ),
                            )
                            val slotWidth = (placeable.width * railProgress.value).roundToInt()
                            layout(slotWidth, placeable.height) {
                                placeable.placeRelative(slotWidth - placeable.width, 0)
                            }
                        }
                        .clipToBounds()
                        .graphicsLayer { alpha = railProgress.value },
                ) {
                    SonoraAndroidNavRail(
                        destinations = destinations,
                        currentDestination = currentDestination,
                        hazeState = hazeState,
                        onSelect = navigateToTopLevel,
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                ) {
                    val isImmersivePage = currentDestination?.hierarchy?.any {
                        it.hasRoute(SonoraRoute.PlaylistDetail::class) ||
                            it.hasRoute(SonoraRoute.ArtistDetail::class) ||
                            it.hasRoute(SonoraRoute.CategoryDetail::class)
                    } == true
                    MiniPlayerOverlay(
                        visible = playbackSnapshot.currentTrack != null && !isNowPlayingOpen,
                        track = playbackSnapshot.currentTrack,
                        isPlaying = playbackSnapshot.isPlaying,
                        isBuffering = playbackSnapshot.status == PlaybackStatus.BUFFERING,
                        hasNext = playbackSnapshot.hasNext,
                        hasPrevious = playbackSnapshot.hasPrevious,
                        isLiked = isCurrentTrackLiked,
                        forceDark = isImmersivePage,
                        useRail = useNavRail,
                        showBottomBar = showBottomBar,
                        navRailStartPadding = navRailStartPadding,
                        positionFlow = positionFlow,
                        scrollState = miniScrollState,
                        hazeState = hazeState,
                        onClick = { isNowPlayingOpen = true },
                        onPlayPauseClick = onPlayPauseClick,
                        onNextClick = onNextClick,
                        onPreviousClick = onPreviousClick,
                        onToggleLike = onToggleLikeCurrentTrack,
                        sharedTransitionScope = this@SharedTransitionLayout,
                    )
                    AnimatedVisibility(
                        visible = showBottomBar,
                        enter = expandVertically(
                            animationSpec = tween(
                                durationMillis = SonoraMotion.MEDIUM_DURATION_MS,
                                easing = SonoraMotion.EmphasizedDecelerateEasing,
                            ),
                            expandFrom = Alignment.Bottom,
                        ) + fadeIn(tween(SonoraMotion.FAST_DURATION_MS)),
                        exit = shrinkVertically(
                            animationSpec = tween(
                                durationMillis = SonoraMotion.FAST_DURATION_MS,
                                easing = SonoraMotion.StandardEasing,
                            ),
                            shrinkTowards = Alignment.Bottom,
                        ) + fadeOut(tween(SonoraMotion.FAST_DURATION_MS)),
                    ) {
                        SonoraAndroidBottomBar(
                            destinations = destinations,
                            currentDestination = currentDestination,
                            hazeState = hazeState,
                            onSelect = navigateToTopLevel,
                        )
                    }
                }
            }
            }
        }

        AnimatedVisibility(
            visible = isNowPlayingOpen && playbackSnapshot.currentTrack != null,
            enter = SonoraTransitions.sheetEnter,
            exit = SonoraTransitions.sheetExit,
        ) {
            // Predictive back: the player shrinks and lifts away under the finger.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = nowPlayingBackProgress.value
                        val s = 1f - 0.1f * p
                        scaleX = s
                        scaleY = s
                        translationY = size.height * 0.06f * p
                        shape = RoundedCornerShape((32f * p).dp)
                        clip = p > 0f
                    },
            ) {
            NowPlayingScreen(
                snapshot = playbackSnapshot,
                enrichedArtworkUrl = enrichedArtworkUrl,
                positionFlow = positionFlow,
                lyricsState = lyricsState,
                isCurrentTrackLiked = isCurrentTrackLiked,
                downloadItem = currentDownload,
                onDownload = onDownloadCurrentTrack,
                audioQualityLabel = audioQualityLabel,
                audioQuality = audioQuality,
                liveBitrateKbps = liveBitrateKbps,
                availableAudioQualities = availableAudioQualities,
                onSetAudioQuality = onSetAudioQuality,
                isExpandedWidth = isExpandedWidth,
                onCollapse = { isNowPlayingOpen = false },
                onToggleLike = onToggleLikeCurrentTrack,
                onArtistClick = { track ->
                    onOpenArtistForTrack(track.id, track.artist, track.artistId) {
                        showMessage(AppText.get(R.string.msg_artist_unavailable, track.artist))
                    }
                },
                onOpenEqualizer = {
                    isNowPlayingOpen = false
                    navController.navigate(SonoraRoute.Equalizer)
                },
                onRetryLyrics = onRetryLyrics,
                onPlayPauseClick = onPlayPauseClick,
                onSeekTo = onSeekTo,
                onNextClick = onNextClick,
                onPreviousClick = onPreviousClick,
                onShuffleClick = onShuffleClick,
                onRepeatClick = onRepeatClick,
                onQueueItemClick = onQueueItemClick,
                onRemoveQueueItem = onRemoveQueueItem,
                onMoveQueueItem = onMoveQueueItem,
                upcomingSongs = upcomingSongs,
                onUpcomingClick = onUpcomingClick,
                onRemoveUpcoming = onRemoveUpcoming,
                onMoveUpcoming = onMoveUpcoming,
                onClearUpNext = onClearUpNext,
                onSetSleepTimer = onSetSleepTimer,
                onSetSleepTimerEndOfSong = onSetSleepTimerEndOfSong,
                onCancelSleepTimer = onCancelSleepTimer,
                onSetPlaybackSpeed = onSetPlaybackSpeed,
                onBuildHandoffOffer = onBuildHandoffOffer,
                onHandoffAccepted = onHandoffAccepted,
                onShowMessage = showMessage,
                sharedTransitionScope = this@SharedTransitionLayout,
                animatedVisibilityScope = this@AnimatedVisibility,
            )
            }
            if (isNowPlayingOpen) {
                SonoraSnackbarHost(
                    hostState = snackbarHostState,
                    hazeState = null,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding(),
                )
            }
        }
        }
    }
}

/** True when both screens are bottom-bar tabs (Home, Search, Library…): use a fade-through. */
private fun isTabSwitch(from: NavDestination, to: NavDestination): Boolean =
    isTopLevel(from) && isTopLevel(to)

private fun isTopLevel(destination: NavDestination): Boolean =
    TopLevelDestination.entries.any { tab -> destination.hierarchy.any { it.hasRoute(tab.route::class) } }
