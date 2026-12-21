package com.kyawzinlinn.sonora.feature.recap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RecapArtistStat(
    val artist: String,
    val playCount: Int,
)

data class SharedRecapUiState(
    val trackCount: Int = 0,
    val totalDurationMs: Long = 0L,
    val topArtists: List<RecapArtistStat> = emptyList(),
    val recentTracks: List<SongItem> = emptyList(),
)

class SharedRecapViewModel(
    libraryRepository: LibraryRepository,
    private val trackPlaybackLauncher: TrackPlaybackLauncher,
) : ViewModel() {

    val uiState: StateFlow<SharedRecapUiState> = libraryRepository.observeListeningHistory(limit = 100)
        .map { history ->
            val topArtists = history
                .filter { it.artist.isNotBlank() }
                .groupingBy { it.artist }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .take(5)
                .map { RecapArtistStat(artist = it.key, playCount = it.value) }
            SharedRecapUiState(
                trackCount = history.size,
                totalDurationMs = history.sumOf { it.durationMs.coerceAtLeast(0L) },
                topArtists = topArtists,
                recentTracks = history.take(25),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SharedRecapUiState(),
        )

    fun playSong(song: SongItem) {
        viewModelScope.launch {
            trackPlaybackLauncher.playSongInList(song, uiState.value.recentTracks)
        }
    }
}
