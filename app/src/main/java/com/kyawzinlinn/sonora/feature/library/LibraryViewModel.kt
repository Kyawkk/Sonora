package com.kyawzinlinn.sonora.feature.library

import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.common.AppText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.DownloadItem
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.FavoriteArtist
import com.kyawzinlinn.sonora.domain.repository.LibraryPlaylist
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.domain.repository.LocalAudioRepository
import com.kyawzinlinn.sonora.domain.repository.LocalTrack
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LibraryTab {
    PLAYLISTS,
    ARTISTS,
    LIKED,
    DOWNLOADS,
    LOCAL,
    HISTORY,
}

data class LibraryUiState(
    val selectedTab: LibraryTab = LibraryTab.PLAYLISTS,
    val playlists: List<LibraryPlaylist> = emptyList(),
    val favoriteArtists: List<FavoriteArtist> = emptyList(),
    val likedSongs: List<SongItem> = emptyList(),
    val downloads: List<DownloadItem> = emptyList(),
    val localTracks: List<LocalTrack> = emptyList(),
    val history: List<SongItem> = emptyList(),
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val downloadRepository: DownloadRepository,
    private val localAudioRepository: LocalAudioRepository,
    private val trackPlaybackLauncher: TrackPlaybackLauncher,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(LibraryTab.PLAYLISTS)

    val uiState: StateFlow<LibraryUiState> = combine(
        selectedTab,
        libraryRepository.observePlaylists(),
        libraryRepository.observeFavoriteArtists(),
        libraryRepository.observeLikedSongs(),
        downloadRepository.observeDownloads(),
        localAudioRepository.observeLocalTracks(),
        libraryRepository.observeListeningHistory(),
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        LibraryUiState(
            selectedTab = values[0] as LibraryTab,
            playlists = values[1] as List<LibraryPlaylist>,
            favoriteArtists = values[2] as List<FavoriteArtist>,
            likedSongs = values[3] as List<SongItem>,
            downloads = values[4] as List<DownloadItem>,
            localTracks = values[5] as List<LocalTrack>,
            history = values[6] as List<SongItem>,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LibraryUiState(),
    )

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun selectTab(tab: LibraryTab) {
        selectedTab.value = tab
    }

    fun createPlaylist(title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            libraryRepository.createCustomPlaylist(title)
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            libraryRepository.deletePlaylist(playlistId)
        }
    }

    fun togglePinPlaylist(playlist: LibraryPlaylist) {
        viewModelScope.launch {
            libraryRepository.togglePinPlaylist(playlist.id, playlist.isPinned)
        }
    }

    fun playSong(song: SongItem) {
        viewModelScope.launch {
            val state = uiState.value
            val contextSongs = when (state.selectedTab) {
                LibraryTab.LIKED -> state.likedSongs
                LibraryTab.DOWNLOADS -> state.downloads.map { it.song }
                LibraryTab.LOCAL -> state.localTracks.map { it.toSongItem() }
                LibraryTab.HISTORY -> state.history
                else -> emptyList()
            }
            val error = trackPlaybackLauncher.playSongInList(song, contextSongs)
            if (error != null) _message.value = error.userMessage
        }
    }

    fun removeDownload(trackId: String) {
        viewModelScope.launch {
            downloadRepository.cancelOrDeleteDownload(trackId)
        }
    }

    fun importLocalUris(uris: List<String>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val count = localAudioRepository.importFromUris(uris)
            _message.value = AppText.get(R.string.msg_imported_local, count)
        }
    }

    fun scanDeviceAudio() {
        viewModelScope.launch {
            val count = localAudioRepository.scanDeviceAudio()
            _message.value = AppText.get(R.string.msg_found_local, count)
        }
    }

    fun removeLocalTrack(trackId: String) {
        viewModelScope.launch {
            localAudioRepository.removeLocalTrack(trackId)
        }
    }

    fun toggleFavoriteArtist(artist: FavoriteArtist) {
        viewModelScope.launch { libraryRepository.toggleFavoriteArtist(artist) }
    }

    fun clearMessage() {
        _message.value = null
    }
}
