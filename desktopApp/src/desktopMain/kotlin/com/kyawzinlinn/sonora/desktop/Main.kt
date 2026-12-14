package com.kyawzinlinn.sonora.desktop

import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraTheme
import com.kyawzinlinn.sonora.di.startSonoraKoinDesktop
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

/** A page opened on top of the tabs. */
private sealed interface Page {
    data class Playlist(val id: String) : Page
    data class Artist(val id: String) : Page
    data class Category(val args: CategoryDetailArgs) : Page
}

fun main() {
    val koin = startSonoraKoinDesktop()
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Sonora",
            state = rememberWindowState(size = DpSize(1100.dp, 760.dp)),
        ) {
            val home = remember { koin.get<HomeViewModel>() }
            val playback = remember { koin.get<PlaybackViewModel>() }
            val snapshot by playback.snapshot.collectAsState()
            val lyrics by playback.lyricsState.collectAsState()
            val liked by playback.isCurrentTrackLiked.collectAsState()
            val download by playback.currentDownload.collectAsState()
            val upcoming by playback.upcoming.collectAsState()
            var nowPlayingOpen by remember { mutableStateOf(false) }
            var message by remember { mutableStateOf<String?>(null) }
            val showMessage: (String) -> Unit = {
                println("Sonora: $it")
                message = it
            }
            snapshot.error?.let { err ->
                androidx.compose.runtime.LaunchedEffect(err) { showMessage("Playback error: ${err.message}") }
            }
            SonoraTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    var tab by remember { mutableStateOf("home") }
                    val pages = remember { mutableStateListOf<Page>() }
                    val openPlaylist: (String) -> Unit = { pages.add(Page.Playlist(it)) }
                    val openArtist: (String) -> Unit = { pages.add(Page.Artist(it)) }
                    val openShelf: (HomeShelf) -> Unit = {
                        pages.add(Page.Category(CategoryDetailArgs(it.title, it.browseId, it.browseParams)))
                    }
                    val playingId = snapshot.currentTrack?.id
                    Box(Modifier.fillMaxSize()) {
                    Column(Modifier.fillMaxSize()) {
                        Row {
                            TextButton(onClick = { pages.clear(); tab = "home" }) { Text("Home") }
                            TextButton(onClick = { pages.clear(); tab = "search" }) { Text("Search") }
                            TextButton(onClick = { pages.clear(); tab = "library" }) { Text("Library") }
                            TextButton(onClick = { pages.clear(); tab = "radio" }) { Text("Radio") }
                        }
                        Box(Modifier.weight(1f)) {
                            val page = pages.lastOrNull()
                            if (page != null) {
                                val back: () -> Unit = { pages.removeAt(pages.lastIndex) }
                                androidx.compose.runtime.key(page, pages.size) {
                                    when (page) {
                                        is Page.Playlist -> PlaylistDetailScreen(
                                            currentPlayingTrackId = playingId,
                                            onBackClick = back,
                                            onShowMessage = showMessage,
                                            onPlaylistClick = openPlaylist,
                                            onArtistClick = openArtist,
                                            onSeeAllClick = openShelf,
                                            viewModel = remember { koin.get<PlaylistDetailViewModel> { parametersOf(PlaylistDetailArgs(page.id)) } },
                                        )
                                        is Page.Artist -> ArtistDetailScreen(
                                            currentPlayingTrackId = playingId,
                                            onBackClick = back,
                                            onPlaylistClick = openPlaylist,
                                            onArtistClick = openArtist,
                                            onSeeAllClick = openShelf,
                                            onShowMessage = showMessage,
                                            viewModel = remember { koin.get<ArtistDetailViewModel> { parametersOf(ArtistDetailArgs(page.id)) } },
                                        )
                                        is Page.Category -> CategoryDetailScreen(
                                            currentPlayingTrackId = playingId,
                                            onBackClick = back,
                                            onPlaylistClick = openPlaylist,
                                            onShowMessage = showMessage,
                                            onSeeAllClick = openShelf,
                                            viewModel = remember { koin.get<CategoryDetailViewModel> { parametersOf(page.args) } },
                                        )
                                    }
                                }
                            } else when (tab) {
                                "home" -> HomeScreen(
                                    currentPlayingTrackId = playingId,
                                    onPlaylistClick = openPlaylist,
                                    onArtistClick = openArtist,
                                    onSeeAllClick = openShelf,
                                    onGenreClick = { title, id, params ->
                                        pages.add(Page.Category(CategoryDetailArgs(title, id, params)))
                                    },
                                    onRadioClick = { tab = "radio" },
                                    onShowMessage = showMessage,
                                    viewModel = home,
                                )
                                "library" -> LibraryScreen(
                                    currentPlayingTrackId = playingId,
                                    onPlaylistClick = openPlaylist,
                                    onArtistClick = openArtist,
                                    onImportSpotifyClick = {},
                                    onRecapClick = {},
                                    onShowMessage = showMessage,
                                    viewModel = remember { koin.get<LibraryViewModel>() },
                                )
                                "search" -> SearchScreen(
                                    isOfflineMode = false,
                                    currentPlayingTrackId = playingId,
                                    onPlaylistClick = openPlaylist,
                                    onArtistClick = openArtist,
                                    onCategoryClick = { pages.add(Page.Category(CategoryDetailArgs(it))) },
                                    onShowMessage = showMessage,
                                    viewModel = remember { koin.get<SearchViewModel>() },
                                )
                                else -> RadioScreen(
                                    currentPlayingTrackId = playingId,
                                    onBackClick = { tab = "home" },
                                    viewModel = remember { koin.get<RadioViewModel>() },
                                )
                            }
                        }
                        message?.let { text ->
                            TextButton(onClick = { message = null }) { Text(text, color = MaterialTheme.colorScheme.error) }
                        }
                        snapshot.currentTrack?.takeIf { !nowPlayingOpen }?.let { track ->
                            MiniPlayer(
                                track = track,
                                isPlaying = snapshot.isPlaying,
                                isBuffering = snapshot.status == PlaybackStatus.BUFFERING,
                                hasNext = snapshot.hasNext,
                                positionFlow = playback.positionFlow,
                                onClick = {
                                    println("Sonora: opening Now Playing")
                                    nowPlayingOpen = true
                                },
                                onPlayPauseClick = playback::togglePlayPause,
                                onNextClick = playback::skipToNext,
                            )
                        }
                    }
                    if (nowPlayingOpen && snapshot.currentTrack != null) {
                        NowPlayingScreen(
                            snapshot = snapshot,
                            positionFlow = playback.positionFlow,
                            lyricsState = lyrics,
                            isCurrentTrackLiked = liked,
                            downloadItem = download,
                            onDownload = playback::downloadCurrentTrack,
                            isExpandedWidth = true,
                            onCollapse = { nowPlayingOpen = false },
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
                        )
                    }
                    }
                }
            }
        }
    }
}
