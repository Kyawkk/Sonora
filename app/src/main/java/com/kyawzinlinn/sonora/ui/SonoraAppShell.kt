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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import com.kyawzinlinn.sonora.feature.player.MiniPlayer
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
import com.kyawzinlinn.sonora.domain.model.SongItem
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.graphicsLayer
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
    playbackSnapshot: PlaybackSnapshot,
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

    SharedTransitionLayout(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { innerPadding ->
            val isTopLevelDestination = currentDestination == null || destinations.any { destination ->
                currentDestination.hierarchy.any { it.hasRoute(destination.route::class) }
            }
            val showNavRail = useNavRail && isTopLevelDestination
            val showBottomBar = !useNavRail && isTopLevelDestination
            val hazeState = rememberHazeState()
            val navBarInsetsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val bottomNavHeight by animateDpAsState(
                targetValue = if (showBottomBar) 60.dp + navBarInsetsBottom else navBarInsetsBottom,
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

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                // One animated 0..1 value read only in the layout phase: the rail slides in at its
                // full width while its slot grows, so the content is pushed over in lockstep with no
                // recomposition and no re-measuring of the rail itself.
                Box(
                    modifier = Modifier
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
                    NavigationRail(
                        containerColor = Color.Transparent,
                        modifier = Modifier
                            .width(80.dp)
                            .fillMaxHeight()
                            .sonoraFrostedGlass(hazeState = hazeState)
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                    ) {
                        destinations.forEach { destination ->
                            val selected = currentDestination?.hierarchy?.any {
                                it.hasRoute(destination.route::class)
                            } == true
                            val label = stringResource(destination.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(text = label) },
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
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
                            LocalNavRailStartPadding provides 0.dp,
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
                                .hazeSource(state = hazeState),
                        ) {
                        composable<SonoraRoute.Home> {
                            ProvideNavAnimatedScope(this, edgeToEdge = true) {
                            HomeScreen(
                                currentPlayingTrackId = playbackSnapshot.currentTrack?.id,
                                onPlaylistClick = { playlistId ->
                                    navController.navigate(SonoraRoute.PlaylistDetail(playlistId))
                                },
                                onArtistClick = { artistId ->
                                    navController.navigate(SonoraRoute.ArtistDetail(artistId))
                                },
                                onSeeAllClick = { shelf ->
                                    navController.navigate(
                                        SonoraRoute.CategoryDetail(
                                            title = shelf.title,
                                            browseId = shelf.browseId,
                                            browseParams = shelf.browseParams,
                                        ),
                                    )
                                },
                                onRadioClick = {
                                    navController.navigate(SonoraRoute.RadioStations)
                                },
                                onGenreClick = { title, browseId, params ->
                                    navController.navigate(
                                        SonoraRoute.CategoryDetail(
                                            title = title,
                                            browseId = browseId,
                                            browseParams = params,
                                        ),
                                    )
                                },
                                onShowMessage = showMessage,
                            )
                            }
                        }
                        composable<SonoraRoute.Search> {
                            ProvideNavAnimatedScope(this) {
                            SearchScreen(
                                isOfflineMode = isOfflineMode,
                                currentPlayingTrackId = playbackSnapshot.currentTrack?.id,
                                onPlaylistClick = { playlistId ->
                                    navController.navigate(SonoraRoute.PlaylistDetail(playlistId))
                                },
                                onArtistClick = { artistId ->
                                    navController.navigate(SonoraRoute.ArtistDetail(artistId))
                                },
                                onCategoryClick = { title ->
                                    navController.navigate(SonoraRoute.CategoryDetail(title = title))
                                },
                                onShowMessage = showMessage,
                            )
                            }
                        }
                        composable<SonoraRoute.Library> {
                            ProvideNavAnimatedScope(this) {
                            LibraryScreen(
                                currentPlayingTrackId = playbackSnapshot.currentTrack?.id,
                                onPlaylistClick = { playlistId ->
                                    navController.navigate(SonoraRoute.PlaylistDetail(playlistId))
                                },
                                onArtistClick = { artistId ->
                                    navController.navigate(SonoraRoute.ArtistDetail(artistId))
                                },
                                onImportSpotifyClick = {
                                    navController.navigate(SonoraRoute.ImportSpotify)
                                },
                                onRecapClick = {
                                    navController.navigate(SonoraRoute.Recap)
                                },
                                onShowMessage = showMessage,
                            )
                            }
                        }
                        composable<SonoraRoute.ImportSpotify> {
                            ProvideNavAnimatedScope(this) {
                            ImportSpotifyScreen(
                                onBackClick = { navController.popBackStack() },
                            )
                            }
                        }
                        composable<SonoraRoute.Settings> {
                            ProvideNavAnimatedScope(this) {
                            SettingsScreen(
                                onEqualizerClick = {
                                    navController.navigate(SonoraRoute.Equalizer)
                                },
                                onLocalSyncClick = {
                                    navController.navigate(SonoraRoute.LocalSync)
                                },
                                onShowMessage = showMessage,
                            )
                            }
                        }
                        composable<SonoraRoute.Equalizer> {
                            ProvideNavAnimatedScope(this) {
                            EqualizerScreen(
                                onBackClick = { navController.popBackStack() },
                            )
                            }
                        }
                        composable<SonoraRoute.Recap> {
                            ProvideNavAnimatedScope(this) {
                            RecapScreen(
                                currentPlayingTrackId = playbackSnapshot.currentTrack?.id,
                                onBackClick = { navController.popBackStack() },
                            )
                            }
                        }
                        composable<SonoraRoute.LocalSync> {
                            ProvideNavAnimatedScope(this) {
                            LocalSyncScreen(
                                onBackClick = { navController.popBackStack() },
                            )
                            }
                        }
                        composable<SonoraRoute.PlaylistDetail> {
                            ProvideNavAnimatedScope(this, edgeToEdge = true) {
                            PlaylistDetailScreen(
                                currentPlayingTrackId = playbackSnapshot.currentTrack?.id,
                                onBackClick = { navController.popBackStack() },
                                onShowMessage = showMessage,
                                onPlaylistClick = { playlistId ->
                                    navController.navigate(SonoraRoute.PlaylistDetail(playlistId))
                                },
                                onArtistClick = { artistId ->
                                    navController.navigate(SonoraRoute.ArtistDetail(artistId))
                                },
                                onSeeAllClick = { section ->
                                    navController.navigate(
                                        SonoraRoute.CategoryDetail(
                                            title = section.title,
                                            browseId = section.browseId,
                                            browseParams = section.browseParams,
                                        ),
                                    )
                                },
                            )
                            }
                        }
                        composable<SonoraRoute.ArtistDetail> {
                            ProvideNavAnimatedScope(this, edgeToEdge = true) {
                            ArtistDetailScreen(
                                currentPlayingTrackId = playbackSnapshot.currentTrack?.id,
                                onBackClick = { navController.popBackStack() },
                                onPlaylistClick = { playlistId ->
                                    navController.navigate(SonoraRoute.PlaylistDetail(playlistId))
                                },
                                onArtistClick = { artistId ->
                                    navController.navigate(SonoraRoute.ArtistDetail(artistId))
                                },
                                onSeeAllClick = { section ->
                                    navController.navigate(
                                        SonoraRoute.CategoryDetail(
                                            title = section.title,
                                            browseId = section.browseId,
                                            browseParams = section.browseParams,
                                        ),
                                    )
                                },
                                onShowMessage = showMessage,
                            )
                            }
                        }
                        composable<SonoraRoute.CategoryDetail> {
                            ProvideNavAnimatedScope(this, edgeToEdge = true) {
                            CategoryDetailScreen(
                                currentPlayingTrackId = playbackSnapshot.currentTrack?.id,
                                onBackClick = { navController.popBackStack() },
                                onPlaylistClick = { playlistId ->
                                    navController.navigate(SonoraRoute.PlaylistDetail(playlistId))
                                },
                                onShowMessage = showMessage,
                                onSeeAllClick = { section ->
                                    navController.navigate(
                                        SonoraRoute.CategoryDetail(
                                            title = section.title,
                                            browseId = section.browseId,
                                            browseParams = section.browseParams,
                                        ),
                                    )
                                },
                            )
                            }
                        }
                        composable<SonoraRoute.RadioStations> {
                            ProvideNavAnimatedScope(this) {
                            RadioScreen(
                                currentPlayingTrackId = playbackSnapshot.currentTrack?.id,
                                onBackClick = { navController.popBackStack() },
                            )
                            }
                        }
                    }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                ) {
                    AnimatedVisibility(
                        visible = playbackSnapshot.currentTrack != null && !isNowPlayingOpen,
                        modifier = if (useNavRail || !showBottomBar) Modifier.navigationBarsPadding() else Modifier,
                        enter = slideInVertically(
                            animationSpec = tween(SonoraMotion.FAST_DURATION_MS),
                        ) { it } + fadeIn(),
                        exit = slideOutVertically(
                            animationSpec = tween(SonoraMotion.FAST_DURATION_MS),
                        ) { it } + fadeOut(),
                    ) {
                        playbackSnapshot.currentTrack?.let { track ->
                            MiniPlayer(
                                track = track,
                                isPlaying = playbackSnapshot.isPlaying,
                                isBuffering = playbackSnapshot.status == PlaybackStatus.BUFFERING,
                                hasNext = playbackSnapshot.hasNext,
                                positionFlow = positionFlow,
                                onClick = { isNowPlayingOpen = true },
                                onPlayPauseClick = onPlayPauseClick,
                                onNextClick = onNextClick,
                                hazeState = hazeState,
                                sharedTransitionScope = this@SharedTransitionLayout,
                                animatedVisibilityScope = this@AnimatedVisibility,
                            )
                        }
                    }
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
                        Surface(
                            color = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .sonoraFrostedGlass(hazeState = hazeState),
                        ) {
                            Column {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .navigationBarsPadding()
                                        .height(60.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    destinations.forEach { destination ->
                                        val selected = currentDestination?.hierarchy?.any {
                                            it.hasRoute(destination.route::class)
                                        } == true
                                        val label = stringResource(destination.labelRes)
                                        val tint = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    onClick = { navigateToTopLevel(destination) },
                                                )
                                                .padding(vertical = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                                contentDescription = label,
                                                tint = tint,
                                                modifier = Modifier.size(22.dp),
                                            )
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                ),
                                                color = tint,
                                            )
                                        }
                                    }
                                }
                            }
                        }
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
                positionFlow = positionFlow,
                lyricsState = lyricsState,
                isCurrentTrackLiked = isCurrentTrackLiked,
                downloadItem = currentDownload,
                onDownload = onDownloadCurrentTrack,
                audioQualityLabel = audioQualityLabel,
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
                sharedTransitionScope = this@SharedTransitionLayout,
                animatedVisibilityScope = this@AnimatedVisibility,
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
