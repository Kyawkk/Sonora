package com.kyawzinlinn.sonora.desktop

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kyawzinlinn.sonora.feature.radio.RadioScreen
import com.kyawzinlinn.sonora.feature.search.SearchScreen
import com.kyawzinlinn.sonora.feature.search.SearchViewModel
import com.kyawzinlinn.sonora.feature.radio.RadioViewModel
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.kyawzinlinn.sonora.core.designsystem.component.TrackRow
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraTheme
import com.kyawzinlinn.sonora.di.startSonoraKoinDesktop
import com.kyawzinlinn.sonora.feature.home.HomeUiState
import com.kyawzinlinn.sonora.feature.home.HomeViewModel

fun main() {
    val koin = startSonoraKoinDesktop()
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Sonora",
            state = rememberWindowState(size = DpSize(1100.dp, 760.dp)),
        ) {
            val viewModel = remember { koin.get<HomeViewModel>() }
            SonoraTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    var tab by remember { mutableStateOf("home") }
                    Column(Modifier.fillMaxSize()) {
                        Row {
                            TextButton(onClick = { tab = "home" }) { Text("Home") }
                            TextButton(onClick = { tab = "search" }) { Text("Search") }
                            TextButton(onClick = { tab = "radio" }) { Text("Radio") }
                        }
                        if (tab == "home") {
                            HomePreview(viewModel)
                        } else if (tab == "search") {
                            val search = remember { koin.get<SearchViewModel>() }
                            SearchScreen(
                                isOfflineMode = false,
                                currentPlayingTrackId = null,
                                onPlaylistClick = {},
                                onArtistClick = {},
                                onShowMessage = {},
                                viewModel = search,
                            )
                        } else {
                            val radio = remember { koin.get<RadioViewModel>() }
                            RadioScreen(
                                currentPlayingTrackId = null,
                                onBackClick = { tab = "home" },
                                viewModel = radio,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Temporary first screen: the shared Home feed rendered with the shared design system. */
@Composable
private fun HomePreview(viewModel: HomeViewModel) {
    val state by viewModel.uiState.collectAsState()
    when (val s = state) {
        HomeUiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { Text("Loading…") }
        is HomeUiState.Error -> Box(Modifier.fillMaxSize(), Alignment.Center) { Text(s.message) }
        is HomeUiState.Content -> LazyColumn(Modifier.fillMaxSize()) {
            items(s.feed.recommendedSongs, key = { it.id }) { song ->
                TrackRow(
                    title = song.title,
                    artist = song.artist,
                    artworkUrl = song.artworkUrl,
                    onClick = { viewModel.playSong(song) },
                )
            }
        }
    }
}
