package com.kyawzinlinn.sonora.app

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.Composable
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.msg_artist_unavailable
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import androidx.compose.runtime.rememberCoroutineScope
import org.jetbrains.compose.resources.getString
import kotlinx.coroutines.launch
import com.kyawzinlinn.sonora.ui.motion.ArtworkHandoff
import com.kyawzinlinn.sonora.ui.motion.LocalArtworkHandoff
import com.kyawzinlinn.sonora.ui.motion.LocalSharedTransitionScope
import com.kyawzinlinn.sonora.ui.motion.ProvideNavAnimatedScope
import com.kyawzinlinn.sonora.feature.player.LocalPlayerPlatformActions
import com.kyawzinlinn.sonora.feature.player.rememberPlayerPlatformActions
import com.kyawzinlinn.sonora.ui.components.LocalToaster
import com.kyawzinlinn.sonora.ui.components.DisclaimerDialog
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.ui.components.LocalHazeState
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import com.kyawzinlinn.sonora.ui.components.PlatformBackHandler
import com.kyawzinlinn.sonora.ui.motion.SonoraTransitions
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraTheme
import androidx.compose.runtime.mutableStateListOf
import com.kyawzinlinn.sonora.domain.repository.HomeShelf
import com.kyawzinlinn.sonora.feature.detail.ArtistDetailArgs
import com.kyawzinlinn.sonora.feature.detail.ArtistDetailScreen
import com.kyawzinlinn.sonora.feature.detail.ArtistDetailViewModel
import com.kyawzinlinn.sonora.feature.detail.CategoryDetailArgs
import com.kyawzinlinn.sonora.feature.detail.CategoryDetailScreen
import com.kyawzinlinn.sonora.feature.detail.CategoryDetailViewModel
import com.kyawzinlinn.sonora.feature.detail.PlaylistDetailArgs
import com.kyawzinlinn.sonora.feature.detail.PlaylistDetailScreen
import com.kyawzinlinn.sonora.feature.detail.PlaylistDetailViewModel
import com.kyawzinlinn.sonora.feature.home.HomeScreen
import org.koin.core.parameter.parametersOf
import com.kyawzinlinn.sonora.feature.home.HomeViewModel
import com.kyawzinlinn.sonora.feature.library.LibraryScreen
import com.kyawzinlinn.sonora.feature.library.LibraryViewModel
import com.kyawzinlinn.sonora.feature.player.MiniPlayer
import com.kyawzinlinn.sonora.feature.player.NowPlayingScreen
import com.kyawzinlinn.sonora.feature.player.PlaybackViewModel
import com.kyawzinlinn.sonora.feature.radio.RadioScreen
import com.kyawzinlinn.sonora.feature.radio.RadioViewModel
import com.kyawzinlinn.sonora.feature.search.SearchScreen
import com.kyawzinlinn.sonora.feature.search.SearchViewModel
import com.kyawzinlinn.sonora.playback.model.PlaybackStatus
import org.koin.mp.KoinPlatform
import com.kyawzinlinn.sonora.data.preferences.AppPreferences
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.link.ExternalLink

/** A page opened on top of the tabs. */
private sealed interface Page {
    data class Playlist(val id: String) : Page
    data class Artist(val id: String) : Page
    data class Category(val args: CategoryDetailArgs) : Page
    data object Radio : Page
}


/** The whole Sonora app for Desktop and iOS: tabs, detail pages, MiniPlayer and Now Playing. */
@Composable
fun SonoraApp() {
    val repository = remember { KoinPlatform.getKoin().get<UserPreferencesRepository>() }
    val loaded by remember { repository.preferences }.collectAsState(null)
    val prefs = loaded ?: return
    val language = prefs.contentLanguage
    // The app's text follows the chosen language; changing it rebuilds the UI in the new language.
    remember(language) { applyAppLanguage(language) }
    key(language) { SonoraAppContent() }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun SonoraAppContent() {
    val koin = remember { KoinPlatform.getKoin() }
    val home = remember { koin.get<HomeViewModel>() }
    val playback = remember { koin.get<PlaybackViewModel>() }
    val snapshot by playback.snapshot.collectAsState()
    val lyrics by playback.lyricsState.collectAsState()
    val liked by playback.isCurrentTrackLiked.collectAsState()
    val download by playback.currentDownload.collectAsState()
    val upcoming by playback.upcoming.collectAsState()
    var nowPlayingOpen by remember { mutableStateOf(false) }
    val artistScope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    val showMessage: (String) -> Unit = {
        println("Sonora: $it")
        message = it
    }
    snapshot.error?.let { err ->
        LaunchedEffect(err) { showMessage("Playback error: ${err.message}") }
    }
    val settingsRepository = remember { koin.get<UserPreferencesRepository>() }
    val appPrefs by remember { settingsRepository.preferences }.collectAsState(AppPreferences())
    SonoraTheme(
        themeMode = appPrefs.themeMode,
        useDynamicColor = appPrefs.useDynamicColor,
        usePureBlack = appPrefs.usePureBlack,
    ) {
        UpdatePrompt()
        if (!appPrefs.disclaimerAccepted) {
            DisclaimerDialog(
                onConfirm = { artistScope.launch { settingsRepository.setDisclaimerAccepted(true) } },
                showDelayMs = 700L,
            )
        }
        CompositionLocalProvider(LocalToaster provides showMessage) {
        val platformActions = rememberPlayerPlatformActions()
        CompositionLocalProvider(LocalPlayerPlatformActions provides platformActions) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            var tab by remember { mutableStateOf(AppTab.Home) }
            val pages = remember { mutableStateListOf<Page>() }
            val openPlaylist: (String) -> Unit = { pages.add(Page.Playlist(it)) }
            val openArtist: (String) -> Unit = { pages.add(Page.Artist(it)) }
            val openShelf: (HomeShelf) -> Unit = {
                pages.add(Page.Category(CategoryDetailArgs(it.title, it.browseId, it.browseParams)))
            }
            val incoming by IncomingLinks.pending.collectAsState()
            LaunchedEffect(incoming) {
                val link = incoming ?: return@LaunchedEffect
                IncomingLinks.consume()
                nowPlayingOpen = false
                when (link) {
                    is ExternalLink.OpenPlaylist -> {
                        link.startVideoId?.let { koin.get<MusicDiscoveryRepository>().rememberPlaylistStart(link.playlistId, it) }
                        pages.add(Page.Playlist(link.playlistId))
                    }
                    is ExternalLink.OpenArtist -> pages.add(Page.Artist(link.artistId))
                    is ExternalLink.PlayVideo -> artistScope.launch {
                        koin.get<TrackPlaybackLauncher>().playFromVideoId(link.videoId)?.let { showMessage(it.userMessage) }
                    }
                }
            }
            val playingId = snapshot.currentTrack?.id
            val hazeState = rememberHazeState()
            val snackbarHostState = remember { SnackbarHostState() }
            LaunchedEffect(message) {
                message?.let {
                    snackbarHostState.showSnackbar(it)
                    message = null
                }
            }
            PlatformBackHandler(enabled = nowPlayingOpen) { nowPlayingOpen = false }
            PlatformBackHandler(enabled = !nowPlayingOpen && pages.isNotEmpty()) { pages.removeAt(pages.lastIndex) }
            LaunchedEffect(snapshot.currentTrack == null) {
                if (snapshot.currentTrack == null) nowPlayingOpen = false
            }
            val artworkHandoff = remember { ArtworkHandoff() }
            SharedTransitionLayout(Modifier.fillMaxSize()) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                // Layout switches have a small dead zone, so dragging a window edge across a breakpoint
                // doesn't flip the layout back and forth on every pixel.
                var railState by remember { mutableStateOf(maxWidth >= 600.dp) }
                var expandedState by remember { mutableStateOf(maxWidth >= 840.dp) }
                if (railState && maxWidth < 576.dp) railState = false
                if (!railState && maxWidth >= 624.dp) railState = true
                if (expandedState && maxWidth < 816.dp) expandedState = false
                if (!expandedState && maxWidth >= 864.dp) expandedState = true
                val useRail = railState
                val isExpanded = expandedState
                val isTopLevel = pages.isEmpty()
                val showBottomBar = !useRail && isTopLevel
                val showRail = useRail && isTopLevel
                val hasMini = snapshot.currentTrack != null && !nowPlayingOpen
                val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val bottomNavHeight by animateDpAsState(
                    targetValue = if (showBottomBar) 60.dp + navInset else navInset,
                    animationSpec = tween(SonoraMotion.MEDIUM_DURATION_MS, easing = SonoraMotion.EmphasizedDecelerateEasing),
                    label = "bottomBarClearance",
                )
                val miniExtra = if (hasMini) (if (useRail) 80.dp else 72.dp) else 0.dp
                Box(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxSize()) {
                        AnimatedVisibility(
                            visible = showRail,
                            enter = expandHorizontally(tween(320, easing = SonoraMotion.EmphasizedDecelerateEasing)) + fadeIn(),
                            exit = shrinkHorizontally(tween(200)) + fadeOut(),
                        ) {
                            SonoraNavRail(selected = tab, onSelect = { pages.clear(); tab = it }, hazeState = hazeState)
                        }
                        Box(Modifier.weight(1f).fillMaxHeight().clipToBounds()) {
                            CompositionLocalProvider(
                                LocalMiniPlayerBottomPadding provides (bottomNavHeight + miniExtra),
                                LocalHazeState provides hazeState,
                                LocalSharedTransitionScope provides this@SharedTransitionLayout,
                                LocalArtworkHandoff provides artworkHandoff,
                            ) {
                                val target: Any = pages.lastOrNull() ?: tab
                                fun depth(x: Any): Int = if (x is Page) {
                                    pages.indexOf(x).let { if (it < 0) Int.MAX_VALUE else it }
                                } else {
                                    -1
                                }
                                AnimatedContent(
                                    targetState = target,
                                    transitionSpec = {
                                        when {
                                            initialState is AppTab && targetState is AppTab ->
                                                SonoraTransitions.tabEnter togetherWith SonoraTransitions.tabExit
                                            depth(targetState) > depth(initialState) ->
                                                SonoraTransitions.push togetherWith SonoraTransitions.pushExit
                                            else ->
                                                SonoraTransitions.pop togetherWith SonoraTransitions.popExit
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize().hazeSource(state = hazeState),
                                    label = "pages",
                                ) { current ->
                                    // Home and the detail pages draw under the status bar themselves; the rest are padded.
                                    val edgeToEdge = current == AppTab.Home || current is Page.Playlist ||
                                        current is Page.Artist || current is Page.Category
                                    ProvideNavAnimatedScope(this, edgeToEdge = edgeToEdge) {
                                        when (current) {
                                            is Page.Playlist -> PlaylistDetailScreen(
                                                currentPlayingTrackId = playingId,
                                                onBackClick = { pages.remove(current) },
                                                onShowMessage = showMessage,
                                                onPlaylistClick = openPlaylist,
                                                onArtistClick = openArtist,
                                                onSeeAllClick = openShelf,
                                                viewModel = remember(current) { koin.get<PlaylistDetailViewModel> { parametersOf(PlaylistDetailArgs(current.id)) } },
                                            )
                                            is Page.Artist -> ArtistDetailScreen(
                                                currentPlayingTrackId = playingId,
                                                onBackClick = { pages.remove(current) },
                                                onPlaylistClick = openPlaylist,
                                                onArtistClick = openArtist,
                                                onSeeAllClick = openShelf,
                                                onShowMessage = showMessage,
                                                viewModel = remember(current) { koin.get<ArtistDetailViewModel> { parametersOf(ArtistDetailArgs(current.id)) } },
                                            )
                                            is Page.Category -> CategoryDetailScreen(
                                                currentPlayingTrackId = playingId,
                                                onBackClick = { pages.remove(current) },
                                                onPlaylistClick = openPlaylist,
                                                onShowMessage = showMessage,
                                                onSeeAllClick = openShelf,
                                                viewModel = remember(current) { koin.get<CategoryDetailViewModel> { parametersOf(current.args) } },
                                            )
                                            Page.Radio -> RadioScreen(
                                                currentPlayingTrackId = playingId,
                                                onBackClick = { pages.remove(current) },
                                                viewModel = remember { koin.get<RadioViewModel>() },
                                            )
                                            AppTab.Home -> HomeScreen(
                                                currentPlayingTrackId = playingId,
                                                onPlaylistClick = openPlaylist,
                                                onArtistClick = openArtist,
                                                onSeeAllClick = openShelf,
                                                onGenreClick = { title, id, params ->
                                                    pages.add(Page.Category(CategoryDetailArgs(title, id, params)))
                                                },
                                                onRadioClick = { pages.add(Page.Radio) },
                                                onShowMessage = showMessage,
                                                viewModel = home,
                                            )
                                            AppTab.Library -> LibraryScreen(
                                                currentPlayingTrackId = playingId,
                                                onPlaylistClick = openPlaylist,
                                                onArtistClick = openArtist,
                                                onImportSpotifyClick = {},
                                                onRecapClick = {},
                                                onShowMessage = showMessage,
                                                viewModel = remember { koin.get<LibraryViewModel>() },
                                            )
                                            AppTab.Search -> SearchScreen(
                                                isOfflineMode = false,
                                                currentPlayingTrackId = playingId,
                                                onPlaylistClick = openPlaylist,
                                                onArtistClick = openArtist,
                                                onCategoryClick = { pages.add(Page.Category(CategoryDetailArgs(it))) },
                                                onShowMessage = showMessage,
                                                viewModel = remember { koin.get<SearchViewModel>() },
                                            )
                                            AppTab.Settings -> SharedSettingsScreen(settingsRepository)
                                            else -> Unit
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                        if (!nowPlayingOpen) SnackbarHost(snackbarHostState)
                        AnimatedVisibility(
                            visible = hasMini,
                            modifier = if (useRail || !showBottomBar) Modifier.navigationBarsPadding() else Modifier,
                            enter = slideInVertically(tween(SonoraMotion.FAST_DURATION_MS)) { it } + fadeIn(),
                            exit = slideOutVertically(tween(SonoraMotion.FAST_DURATION_MS)) { it } + fadeOut(),
                        ) {
                            snapshot.currentTrack?.let { track ->
                                MiniPlayer(
                                    track = track,
                                    isPlaying = snapshot.isPlaying,
                                    isBuffering = snapshot.status == PlaybackStatus.BUFFERING,
                                    hasNext = snapshot.hasNext,
                                    positionFlow = playback.positionFlow,
                                    onClick = { nowPlayingOpen = true },
                                    onPlayPauseClick = playback::togglePlayPause,
                                    onNextClick = playback::skipToNext,
                                    hazeState = hazeState,
                                    sharedTransitionScope = this@SharedTransitionLayout,
                                    animatedVisibilityScope = this@AnimatedVisibility,
                                )
                            }
                        }
                        AnimatedVisibility(
                            visible = showBottomBar,
                            enter = expandVertically(
                                tween(SonoraMotion.MEDIUM_DURATION_MS, easing = SonoraMotion.EmphasizedDecelerateEasing),
                                expandFrom = Alignment.Bottom,
                            ) + fadeIn(tween(SonoraMotion.FAST_DURATION_MS)),
                            exit = shrinkVertically(
                                tween(SonoraMotion.FAST_DURATION_MS, easing = SonoraMotion.StandardEasing),
                                shrinkTowards = Alignment.Bottom,
                            ) + fadeOut(tween(SonoraMotion.FAST_DURATION_MS)),
                        ) {
                            SonoraBottomBar(selected = tab, onSelect = { pages.clear(); tab = it }, hazeState = hazeState)
                        }
                    }
                    AnimatedVisibility(
                        visible = nowPlayingOpen && snapshot.currentTrack != null,
                        enter = SonoraTransitions.sheetEnter,
                        exit = SonoraTransitions.sheetExit,
                    ) {
                        Box(Modifier.fillMaxSize()) {
                            NowPlayingScreen(
                    snapshot = snapshot,
                    positionFlow = playback.positionFlow,
                    lyricsState = lyrics,
                    isCurrentTrackLiked = liked,
                    downloadItem = download,
                    onDownload = playback::downloadCurrentTrack,
                    isExpandedWidth = isExpanded,
                    onCollapse = { nowPlayingOpen = false },
                    onArtistClick = { track ->
                        artistScope.launch {
                            val repo = koin.getOrNull<MusicDiscoveryRepository>()
                            val id = repo?.let { resolveArtistId(it, track.id, track.artist, track.artistId) }
                            if (id != null) {
                                nowPlayingOpen = false
                                pages.add(Page.Artist(id))
                            } else {
                                showMessage(getString(Res.string.msg_artist_unavailable, track.artist))
                            }
                        }
                    },
                    onToggleLike = playback::toggleLikeCurrentTrack,
                    onOpenEqualizer = {},
                    onRetryLyrics = playback::retryLyrics,
                    onPlayPauseClick = playback::togglePlayPause,
                    onSeekTo = playback::seekTo,
                    onNextClick = playback::skipToNext,
                    onPreviousClick = playback::skipToPrevious,
                    onShuffleClick = playback::toggleShuffle,
                    onRepeatClick = playback::cycleRepeatMode,
                    onQueueItemClick = playback::skipToQueueItem,
                    onRemoveQueueItem = playback::removeFromQueue,
                    onMoveQueueItem = playback::moveQueueItem,
                    upcomingSongs = upcoming,
                    onUpcomingClick = playback::playUpcoming,
                    onRemoveUpcoming = playback::removeUpcoming,
                    onMoveUpcoming = playback::moveUpcoming,
                    onClearUpNext = playback::clearUpNext,
                    onSetSleepTimer = playback::setSleepTimer,
                    onSetSleepTimerEndOfSong = playback::setSleepTimerEndOfSong,
                    onCancelSleepTimer = playback::cancelSleepTimer,
                    onSetPlaybackSpeed = playback::setPlaybackSpeed,
                    sharedTransitionScope = this@SharedTransitionLayout,
                    animatedVisibilityScope = this@AnimatedVisibility,
                )
                        }
                    }
                    // Messages (link copied, errors) must show above Now Playing, which covers the main host.
                    if (nowPlayingOpen) {
                        SnackbarHost(
                            snackbarHostState,
                            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 24.dp),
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
