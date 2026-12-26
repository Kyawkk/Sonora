package com.kyawzinlinn.sonora.app

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.Composable
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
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
import com.kyawzinlinn.sonora.feature.player.LocalLyricsOffsetStore
import com.kyawzinlinn.sonora.feature.player.LocalPlayerPlatformActions
import com.kyawzinlinn.sonora.feature.player.LocalVolumeController
import com.kyawzinlinn.sonora.feature.player.LyricsOffsetStore
import com.kyawzinlinn.sonora.feature.player.VolumeController
import com.kyawzinlinn.sonora.feature.player.rememberPlayerPlatformActions
import com.kyawzinlinn.sonora.ui.components.LocalToaster
import com.kyawzinlinn.sonora.ui.components.DisclaimerDialog
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.width
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import com.kyawzinlinn.sonora.ui.components.SonoraSnackbarHost
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.ui.components.LocalHazeState
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import com.kyawzinlinn.sonora.ui.components.LocalNavRailStartPadding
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
import com.kyawzinlinn.sonora.feature.player.MiniPlayerOverlay
import com.kyawzinlinn.sonora.feature.player.rememberMiniPlayerScrollState
import com.kyawzinlinn.sonora.feature.player.NowPlayingScreen
import com.kyawzinlinn.sonora.feature.player.PlaybackViewModel
import com.kyawzinlinn.sonora.feature.radio.RadioScreen
import com.kyawzinlinn.sonora.feature.radio.RadioViewModel
import com.kyawzinlinn.sonora.feature.recap.SharedRecapScreen
import com.kyawzinlinn.sonora.feature.recap.SharedRecapViewModel
import com.kyawzinlinn.sonora.feature.search.SearchScreen
import com.kyawzinlinn.sonora.feature.search.SearchViewModel
import com.kyawzinlinn.sonora.playback.model.PlaybackStatus
import org.koin.mp.KoinPlatform
import com.kyawzinlinn.sonora.data.preferences.AppPreferences
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.data.importexport.PlaylistImportManager
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.feature.importspotify.ImportSpotifyViewModel
import com.kyawzinlinn.sonora.feature.importspotify.SharedImportSpotifyScreen
import com.kyawzinlinn.sonora.link.ExternalLink

/** A page opened on top of the tabs. */
private sealed interface Page {
    data class Playlist(val id: String) : Page
    data class Artist(val id: String) : Page
    data class Category(val args: CategoryDetailArgs) : Page
    data object Radio : Page
    data object ImportSpotify : Page
    data object Recap : Page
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
    val enrichedArtwork by playback.enrichedArtwork.collectAsState()
    val audioQuality by playback.audioQuality.collectAsState()
    val liveBitrateKbps by playback.currentStreamBitrateKbps.collectAsState()
    val availableAudioQualities by playback.availableAudioQualities.collectAsState()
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
    LaunchedEffect(appPrefs.crossfadeSeconds) {
        playback.setCrossfadeSeconds(appPrefs.crossfadeSeconds)
    }
    SonoraTheme(
        themeMode = appPrefs.themeMode,
        useDynamicColor = appPrefs.useDynamicColor,
        usePureBlack = appPrefs.usePureBlack,
    ) {
        UpdatePrompt()
        val pages = remember { mutableStateListOf<Page>() }
        if (!appPrefs.disclaimerAccepted) {
            DisclaimerDialog(
                onConfirm = { artistScope.launch { settingsRepository.setDisclaimerAccepted(true) } },
                showDelayMs = 700L,
            )
        }
        val lyricsOffsets by playback.lyricsOffsets.collectAsState()
        val lyricsOffsetStore = remember(lyricsOffsets, playback) {
            LyricsOffsetStore(
                offsetFor = { id -> lyricsOffsets[id] ?: 0L },
                saveOffset = playback::setLyricsOffset,
            )
        }
        val volumeController = remember(playback) {
            VolumeController(
                volume = playback.volume,
                setVolume = playback::setVolume,
            )
        }
        val lyricsSourceController = remember(playback) {
            com.kyawzinlinn.sonora.feature.player.LyricsSourceController(
                selectedSource = playback.selectedLyricsSource,
                selectSource = playback::selectLyricsSource,
                onSaveCustomLrc = { raw ->
                    playback.saveCustomLrc(raw)
                    showMessage("Saved custom lyrics locally")
                },
                onClearCustomLrc = {
                    playback.clearCustomLrc()
                    showMessage("Removed saved lyrics")
                },
            )
        }
        CompositionLocalProvider(
            LocalToaster provides showMessage,
            LocalLyricsOffsetStore provides lyricsOffsetStore,
            LocalVolumeController provides volumeController,
            com.kyawzinlinn.sonora.feature.player.LocalLyricsSourceController provides lyricsSourceController,
        ) {
        val platformActions = rememberPlayerPlatformActions()
        CompositionLocalProvider(LocalPlayerPlatformActions provides platformActions) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            var tab by remember { mutableStateOf(AppTab.Home) }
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
                    is ExternalLink.PlayTikTok -> artistScope.launch {
                        koin.get<TrackPlaybackLauncher>().playFromTikTokUrl(link.url)?.let { showMessage(it.userMessage) }
                    }
                    is ExternalLink.ImportPlaylistPayload -> {
                        koin.getOrNull<PlaylistImportManager>()?.importExternalPayload(link.payload) { playlistId, msg ->
                            showMessage(msg)
                            if (playlistId != null) pages.add(Page.Playlist(playlistId))
                        }
                    }
                    is ExternalLink.ImportWifiPlaylist -> {
                        koin.getOrNull<PlaylistImportManager>()?.importExternalWifiUrl(link.url) { playlistId, msg ->
                            showMessage(msg)
                            if (playlistId != null) pages.add(Page.Playlist(playlistId))
                        }
                    }
                }
            }
            val playingId = snapshot.currentTrack?.id
            val hazeState = rememberHazeState()
            val miniScrollState = rememberMiniPlayerScrollState()
            LaunchedEffect(tab, pages.size, snapshot.currentTrack?.id) {
                miniScrollState.expand()
            }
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
            var desktopSidePanel by remember { mutableStateOf<DesktopSidePanel?>(null) }
            SharedTransitionLayout(
                Modifier
                    .fillMaxSize()
                    .onKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                        val mod = event.isMetaPressed || event.isCtrlPressed
                        when {
                            event.key == Key.Spacebar && !mod && snapshot.currentTrack != null -> {
                                playback.togglePlayPause()
                                true
                            }
                            event.key == Key.Escape -> when {
                                nowPlayingOpen -> { nowPlayingOpen = false; true }
                                desktopSidePanel != null -> { desktopSidePanel = null; true }
                                pages.isNotEmpty() -> { pages.removeAt(pages.lastIndex); true }
                                else -> false
                            }
                            event.key == Key.F && mod -> {
                                nowPlayingOpen = false
                                pages.clear()
                                tab = AppTab.Search
                                true
                            }
                            event.key == Key.DirectionRight && mod && snapshot.currentTrack != null -> {
                                playback.skipToNext()
                                true
                            }
                            event.key == Key.DirectionLeft && mod && snapshot.currentTrack != null -> {
                                playback.skipToPrevious()
                                true
                            }
                            event.key == Key.DirectionRight && !mod && snapshot.currentTrack != null -> {
                                playback.seekBy(10_000L)
                                true
                            }
                            event.key == Key.DirectionLeft && !mod && snapshot.currentTrack != null -> {
                                playback.seekBy(-10_000L)
                                true
                            }
                            event.key == Key.L && mod && snapshot.currentTrack != null -> {
                                playback.toggleLikeCurrentTrack()
                                true
                            }
                            else -> false
                        }
                    },
            ) {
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
                val useDesktopChrome = isExpanded
                val isTopLevel = pages.isEmpty()
                val showBottomBar = !useRail && isTopLevel
                val showRail = useRail && !useDesktopChrome && (isTopLevel || pages.lastOrNull() == Page.Radio)
                val hasMini = snapshot.currentTrack != null && !nowPlayingOpen
                val libraryRepo = remember { koin.getOrNull<LibraryRepository>() }
                val sidebarPlaylists by remember(libraryRepo) {
                    libraryRepo?.observePlaylists() ?: kotlinx.coroutines.flow.flowOf(emptyList())
                }.collectAsState(emptyList())
                val canShowSidePanel = useDesktopChrome && maxWidth >= 1040.dp
                val showDesktopSidePanel = canShowSidePanel &&
                    desktopSidePanel != null && snapshot.currentTrack != null && !nowPlayingOpen
                val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val bottomNavHeight by animateDpAsState(
                    targetValue = if (showBottomBar) 64.dp + navInset else navInset,
                    animationSpec = tween(SonoraMotion.MEDIUM_DURATION_MS, easing = SonoraMotion.EmphasizedDecelerateEasing),
                    label = "bottomBarClearance",
                )
                val navRailStartPadding = if (showRail) 80.dp else 0.dp
                val miniExtra = when {
                    !hasMini -> 0.dp
                    useDesktopChrome -> 84.dp
                    useRail -> 80.dp
                    else -> 72.dp
                }
                Box(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxSize()) {
                        AnimatedVisibility(
                            visible = useDesktopChrome,
                            enter = expandHorizontally(tween(320, easing = SonoraMotion.EmphasizedDecelerateEasing)) + fadeIn(),
                            exit = shrinkHorizontally(tween(200)) + fadeOut(),
                        ) {
                            DesktopSidebar(
                                selectedTab = tab,
                                isRadioActive = pages.lastOrNull() == Page.Radio,
                                activePlaylistId = (pages.lastOrNull() as? Page.Playlist)?.id,
                                canGoBack = pages.isNotEmpty(),
                                playlists = sidebarPlaylists,
                                onBackClick = { if (pages.isNotEmpty()) pages.removeAt(pages.lastIndex) },
                                onSelectTab = { pages.clear(); tab = it },
                                onOpenRadio = {
                                    if (pages.lastOrNull() != Page.Radio) {
                                        pages.clear()
                                        pages.add(Page.Radio)
                                    }
                                },
                                onOpenPlaylist = { playlistId ->
                                    if ((pages.lastOrNull() as? Page.Playlist)?.id != playlistId) {
                                        pages.clear()
                                        pages.add(Page.Playlist(playlistId))
                                    }
                                },
                                modifier = Modifier.padding(bottom = if (hasMini) 88.dp else 0.dp),
                            )
                        }
                        Box(Modifier.weight(1f).fillMaxHeight().clipToBounds()) {
                            CompositionLocalProvider(
                                LocalMiniPlayerBottomPadding provides (bottomNavHeight + miniExtra),
                                LocalNavRailStartPadding provides navRailStartPadding,
                                LocalHazeState provides hazeState,
                                LocalSharedTransitionScope provides this@SharedTransitionLayout,
                                LocalArtworkHandoff provides artworkHandoff,
                            ) {
                                com.kyawzinlinn.sonora.feature.importspotify.IncomingNearbyPlaylistHandler(
                                    onShowMessage = showMessage,
                                    onImported = { id ->
                                        nowPlayingOpen = false
                                        if ((pages.lastOrNull() as? Page.Playlist)?.id != id) {
                                            pages.add(Page.Playlist(id))
                                        }
                                    },
                                )
                                com.kyawzinlinn.sonora.feature.player.IncomingPlaybackHandoffHandler(
                                    onAcceptOffer = { offer ->
                                        playback.acceptPlaybackHandoff(offer) { err ->
                                            showMessage(err.userMessage)
                                        }
                                        nowPlayingOpen = true
                                    },
                                )
                                com.kyawzinlinn.sonora.feature.auth.IncomingAuthSyncHandler(
                                    authManager = koin.get(),
                                    onSignedIn = { showMessage("Google account synced") },
                                )
                                val saveableStateHolder = rememberSaveableStateHolder()
                                val pageViewModels = remember { mutableMapOf<Any, Any>() }
                                val libraryVm = remember { koin.get<LibraryViewModel>() }
                                val searchVm = remember { koin.get<SearchViewModel>() }
                                val activePagesSnapshot = pages.toList()
                                DisposableEffect(activePagesSnapshot) {
                                    onDispose {
                                        val keep = pages.toSet()
                                        val removed = pageViewModels.keys.filter { it !in keep }
                                        removed.forEach {
                                            pageViewModels.remove(it)
                                            saveableStateHolder.removeState(it)
                                        }
                                    }
                                }
                                val target: Any = pages.lastOrNull() ?: tab
                                var lastStackSnapshot by remember { mutableStateOf<List<Page>>(emptyList()) }
                                val stackAtTransition = remember(target) {
                                    val snap = lastStackSnapshot
                                    lastStackSnapshot = pages.toList()
                                    snap
                                }
                                fun depthIn(stack: List<Page>, x: Any): Int =
                                    if (x is Page) stack.indexOf(x) else -1
                                val swipeThresholdPx = with(LocalDensity.current) { 32.dp.toPx() }
                                Box(modifier = Modifier.fillMaxSize()) {
                                AnimatedContent(
                                    targetState = target,
                                    contentKey = { it },
                                    transitionSpec = {
                                        when {
                                            initialState is AppTab && targetState is AppTab ->
                                                (SonoraTransitions.tabEnter togetherWith SonoraTransitions.tabExit)
                                                    .apply { targetContentZIndex = 0f }
                                            targetState is Page && (initialState is AppTab || depthIn(pages, targetState) > depthIn(stackAtTransition, initialState)) ->
                                                (SonoraTransitions.push togetherWith SonoraTransitions.pushExit)
                                                    .apply { targetContentZIndex = 1f }
                                            else ->
                                                (SonoraTransitions.pop togetherWith SonoraTransitions.popExit)
                                                    .apply { targetContentZIndex = -1f }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .nestedScroll(miniScrollState.nestedScrollConnection)
                                        .hazeSource(state = hazeState),
                                    label = "pages",
                                ) { current ->
                                    // Home, Search, Library, Settings, Recap, Import, and detail pages draw under the status bar themselves.
                                    val edgeToEdge = current == AppTab.Home || current == AppTab.Search ||
                                        current == AppTab.Library || current == AppTab.Settings ||
                                        current is Page.ImportSpotify || current is Page.Recap ||
                                        current is Page.Playlist || current is Page.Artist ||
                                        current is Page.Category || current is Page.Radio
                                    ProvideNavAnimatedScope(this, edgeToEdge = edgeToEdge) {
                                        saveableStateHolder.SaveableStateProvider(current) {
                                        Box(
                                            modifier = if (edgeToEdge) {
                                                Modifier.fillMaxSize()
                                            } else {
                                                Modifier.fillMaxSize().padding(start = navRailStartPadding)
                                            },
                                        ) {
                                        when (current) {
                                            is Page.Playlist -> PlaylistDetailScreen(
                                                currentPlayingTrackId = playingId,
                                                onBackClick = { pages.remove(current) },
                                                onShowMessage = showMessage,
                                                onPlaylistClick = openPlaylist,
                                                onArtistClick = openArtist,
                                                onSeeAllClick = openShelf,
                                                viewModel = remember(current) {
                                                    @Suppress("UNCHECKED_CAST")
                                                    pageViewModels.getOrPut(current) {
                                                        koin.get<PlaylistDetailViewModel> { parametersOf(PlaylistDetailArgs(current.id)) }
                                                    } as PlaylistDetailViewModel
                                                },
                                            )
                                            is Page.Artist -> ArtistDetailScreen(
                                                currentPlayingTrackId = playingId,
                                                onBackClick = { pages.remove(current) },
                                                onPlaylistClick = openPlaylist,
                                                onArtistClick = openArtist,
                                                onSeeAllClick = openShelf,
                                                onShowMessage = showMessage,
                                                viewModel = remember(current) {
                                                    @Suppress("UNCHECKED_CAST")
                                                    pageViewModels.getOrPut(current) {
                                                        koin.get<ArtistDetailViewModel> { parametersOf(ArtistDetailArgs(current.id)) }
                                                    } as ArtistDetailViewModel
                                                },
                                            )
                                            is Page.Category -> CategoryDetailScreen(
                                                currentPlayingTrackId = playingId,
                                                onBackClick = { pages.remove(current) },
                                                onPlaylistClick = openPlaylist,
                                                onShowMessage = showMessage,
                                                onSeeAllClick = openShelf,
                                                viewModel = remember(current) {
                                                    @Suppress("UNCHECKED_CAST")
                                                    pageViewModels.getOrPut(current) {
                                                        koin.get<CategoryDetailViewModel> { parametersOf(current.args) }
                                                    } as CategoryDetailViewModel
                                                },
                                            )
                                            Page.Radio -> RadioScreen(
                                                currentPlayingTrackId = playingId,
                                                onBackClick = { pages.remove(current) },
                                                viewModel = remember(current) {
                                                    @Suppress("UNCHECKED_CAST")
                                                    pageViewModels.getOrPut(current) {
                                                        koin.get<RadioViewModel>()
                                                    } as RadioViewModel
                                                },
                                            )
                                            Page.ImportSpotify -> SharedImportSpotifyScreen(
                                                onBackClick = { pages.remove(current) },
                                                viewModel = remember(current) {
                                                    @Suppress("UNCHECKED_CAST")
                                                    pageViewModels.getOrPut(current) {
                                                        koin.get<ImportSpotifyViewModel>()
                                                    } as ImportSpotifyViewModel
                                                },
                                                onImported = { playlistId ->
                                                    pages.remove(current)
                                                    if ((pages.lastOrNull() as? Page.Playlist)?.id != playlistId) {
                                                        pages.add(Page.Playlist(playlistId))
                                                    }
                                                },
                                            )
                                            Page.Recap -> SharedRecapScreen(
                                                currentPlayingTrackId = playingId,
                                                onBackClick = { pages.remove(current) },
                                                viewModel = remember(current) {
                                                    @Suppress("UNCHECKED_CAST")
                                                    pageViewModels.getOrPut(current) {
                                                        koin.get<SharedRecapViewModel>()
                                                    } as SharedRecapViewModel
                                                },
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
                                                onImportSpotifyClick = { pages.add(Page.ImportSpotify) },
                                                onRecapClick = { pages.add(Page.Recap) },
                                                onShowMessage = showMessage,
                                                viewModel = libraryVm,
                                            )
                                            AppTab.Search -> SearchScreen(
                                                isOfflineMode = false,
                                                currentPlayingTrackId = playingId,
                                                onPlaylistClick = openPlaylist,
                                                onArtistClick = openArtist,
                                                onCategoryClick = { pages.add(Page.Category(CategoryDetailArgs(it))) },
                                                onShowMessage = showMessage,
                                                viewModel = searchVm,
                                            )
                                            AppTab.Settings -> SharedSettingsScreen(settingsRepository)
                                            else -> Unit
                                        }
                                        }
                                        }
                                    }
                                }
                                if (pages.isNotEmpty() && !nowPlayingOpen && !showRail) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterStart)
                                            .width(28.dp)
                                            .fillMaxHeight()
                                            .zIndex(2f)
                                            .pointerInput(Unit) {
                                                var totalDrag = 0f
                                                var popped = false
                                                detectHorizontalDragGestures(
                                                    onDragStart = {
                                                        totalDrag = 0f
                                                        popped = false
                                                    },
                                                    onHorizontalDrag = { change, dragAmount ->
                                                        if (popped) return@detectHorizontalDragGestures
                                                        if (dragAmount <= 0f && totalDrag <= 0f) return@detectHorizontalDragGestures
                                                        change.consume()
                                                        totalDrag = (totalDrag + dragAmount).coerceAtLeast(0f)
                                                        if ((totalDrag >= swipeThresholdPx || dragAmount >= 18f) && pages.isNotEmpty()) {
                                                            popped = true
                                                            pages.removeAt(pages.lastIndex)
                                                        }
                                                    },
                                                )
                                            },
                                    )
                                }
                                }
                            }
                        }
                        AnimatedVisibility(
                            visible = showDesktopSidePanel,
                            enter = expandHorizontally(tween(260, easing = SonoraMotion.EmphasizedDecelerateEasing)) + fadeIn(),
                            exit = shrinkHorizontally(tween(180)) + fadeOut(),
                        ) {
                            DesktopSidePanelView(
                                activeTab = desktopSidePanel ?: DesktopSidePanel.QUEUE,
                                snapshot = snapshot,
                                positionFlow = playback.positionFlow,
                                lyricsState = lyrics,
                                upcomingSongs = upcoming,
                                onSelectTab = { desktopSidePanel = it },
                                onClose = { desktopSidePanel = null },
                                onSeekTo = playback::seekTo,
                                onRetryLyrics = playback::retryLyrics,
                                onQueueItemClick = playback::skipToQueueItem,
                                onRemoveQueueItem = playback::removeFromQueue,
                                onMoveQueueItem = playback::moveQueueItem,
                                onUpcomingClick = playback::playUpcoming,
                                onRemoveUpcoming = playback::removeUpcoming,
                                onMoveUpcoming = playback::moveUpcoming,
                                onClearUpNext = playback::clearUpNext,
                                modifier = Modifier.padding(bottom = if (hasMini) 88.dp else 0.dp),
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = showRail,
                        modifier = Modifier.align(Alignment.CenterStart),
                        enter = expandHorizontally(tween(320, easing = SonoraMotion.EmphasizedDecelerateEasing)) + fadeIn(),
                        exit = shrinkHorizontally(tween(200)) + fadeOut(),
                    ) {
                        SonoraNavRail(
                            selected = tab,
                            onSelect = { pages.clear(); tab = it },
                            hazeState = hazeState,
                            isRadioSelected = pages.lastOrNull() == Page.Radio,
                            onOpenRadio = {
                                if (pages.lastOrNull() != Page.Radio) {
                                    pages.clear()
                                    pages.add(Page.Radio)
                                }
                            },
                        )
                    }
                    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                        if (!nowPlayingOpen) SonoraSnackbarHost(snackbarHostState, hazeState = hazeState)
                        AnimatedVisibility(
                            visible = hasMini && useDesktopChrome,
                            enter = slideInVertically(tween(SonoraMotion.FAST_DURATION_MS)) { it } + fadeIn(),
                            exit = slideOutVertically(tween(SonoraMotion.FAST_DURATION_MS)) { it } + fadeOut(),
                        ) {
                            DesktopPlayerBar(
                                snapshot = snapshot,
                                positionFlow = playback.positionFlow,
                                isLiked = liked,
                                activeSidePanel = if (showDesktopSidePanel) desktopSidePanel else null,
                                hazeState = hazeState,
                                onArtistClick = { track ->
                                    artistScope.launch {
                                        val repo = koin.getOrNull<MusicDiscoveryRepository>()
                                        val id = repo?.let { resolveArtistId(it, track.id, track.artist, track.artistId) }
                                        if (id != null) {
                                            pages.add(Page.Artist(id))
                                        } else {
                                            showMessage(getString(Res.string.msg_artist_unavailable, track.artist))
                                        }
                                    }
                                },
                                onToggleLike = playback::toggleLikeCurrentTrack,
                                onPlayPauseClick = playback::togglePlayPause,
                                onPreviousClick = playback::skipToPrevious,
                                onNextClick = playback::skipToNext,
                                onShuffleClick = playback::toggleShuffle,
                                onRepeatClick = playback::cycleRepeatMode,
                                onSeekTo = playback::seekTo,
                                onToggleSidePanel = { panel ->
                                    if (!canShowSidePanel) {
                                        nowPlayingOpen = true
                                    } else {
                                        desktopSidePanel = if (desktopSidePanel == panel) null else panel
                                    }
                                },
                                onExpandNowPlaying = { nowPlayingOpen = true },
                                sharedTransitionScope = this@SharedTransitionLayout,
                                animatedVisibilityScope = this@AnimatedVisibility,
                            )
                        }
                        val isImmersivePage = pages.lastOrNull().let {
                            it is Page.Playlist || it is Page.Artist || it is Page.Category || it is Page.Radio
                        }
                        MiniPlayerOverlay(
                            visible = hasMini && !useDesktopChrome,
                            track = snapshot.currentTrack,
                            isPlaying = snapshot.isPlaying,
                            isBuffering = snapshot.status == PlaybackStatus.BUFFERING,
                            hasNext = snapshot.hasNext,
                            hasPrevious = snapshot.hasPrevious,
                            isLiked = liked,
                            forceDark = isImmersivePage,
                            useRail = useRail,
                            showBottomBar = showBottomBar,
                            navRailStartPadding = navRailStartPadding,
                            positionFlow = playback.positionFlow,
                            scrollState = miniScrollState,
                            hazeState = hazeState,
                            onClick = { nowPlayingOpen = true },
                            onPlayPauseClick = playback::togglePlayPause,
                            onNextClick = playback::skipToNext,
                            onPreviousClick = playback::skipToPrevious,
                            onToggleLike = playback::toggleLikeCurrentTrack,
                            sharedTransitionScope = this@SharedTransitionLayout,
                        )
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
                    enrichedArtworkUrl = enrichedArtwork?.takeIf { it.first == snapshot.currentTrack?.id }?.second,
                    onBuildHandoffOffer = { playback.buildHandoffOffer() },
                    onHandoffAccepted = { playback.pauseForHandoff() },
                    onShowMessage = showMessage,
                    positionFlow = playback.positionFlow,
                    lyricsState = lyrics,
                    isCurrentTrackLiked = liked,
                    audioQualityLabel = if (appPrefs.showAudioQualityBadge && liveBitrateKbps != null) {
                        "$liveBitrateKbps kbps"
                    } else {
                        null
                    },
                    audioQuality = audioQuality,
                    liveBitrateKbps = liveBitrateKbps,
                    availableAudioQualities = availableAudioQualities,
                    onSetAudioQuality = playback::setAudioQuality,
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
                        SonoraSnackbarHost(
                            snackbarHostState,
                            hazeState = null,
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
