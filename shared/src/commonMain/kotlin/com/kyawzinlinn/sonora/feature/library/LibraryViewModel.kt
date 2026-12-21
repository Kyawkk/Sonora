package com.kyawzinlinn.sonora.feature.library

import androidx.lifecycle.ViewModel
import com.kyawzinlinn.sonora.common.SharedText
import com.kyawzinlinn.sonora.common.SharedTexts
import androidx.lifecycle.viewModelScope
import com.kyawzinlinn.sonora.data.auth.AccountLibraryRepository
import com.kyawzinlinn.sonora.data.auth.YouTubeAuthManager
import com.kyawzinlinn.sonora.domain.model.AccountLibraryData
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.DownloadItem
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.FavoriteArtist
import com.kyawzinlinn.sonora.domain.repository.LibraryPlaylist
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.domain.repository.LocalAudioRepository
import com.kyawzinlinn.sonora.domain.repository.LocalTrack
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
    val query: String = "",
)

/** Case-insensitive match on title / artist, used by the library search box. */
fun SongItem.matchesQuery(query: String): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return true
    return title.contains(q, ignoreCase = true) || artist.contains(q, ignoreCase = true)
}

class LibraryViewModel (
    private val libraryRepository: LibraryRepository,
    private val downloadRepository: DownloadRepository,
    private val localAudioRepository: LocalAudioRepository,
    private val trackPlaybackLauncher: TrackPlaybackLauncher,
    private val discoveryRepository: MusicDiscoveryRepository? = null,
    private val authManager: YouTubeAuthManager? = null,
    private val accountLibraryRepository: AccountLibraryRepository? = null,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(LibraryTab.PLAYLISTS)
    private val query = MutableStateFlow("")

    val isSignedIn: StateFlow<Boolean> = (
        authManager?.session?.map { it != null } ?: flowOf(false)
    ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = authManager?.isSignedIn == true,
    )

    private val _fallbackAccountLibrary = MutableStateFlow<AccountLibraryData?>(null)
    val accountLibrary: StateFlow<AccountLibraryData?> =
        accountLibraryRepository?.accountLibrary ?: _fallbackAccountLibrary.asStateFlow()

    private val _isAccountLoading = MutableStateFlow(false)
    val isAccountLoading: StateFlow<Boolean> =
        accountLibraryRepository?.isLoading ?: _isAccountLoading.asStateFlow()

    init {
        if (authManager != null && accountLibraryRepository == null) {
            viewModelScope.launch {
                authManager.session
                    .distinctUntilChangedBy { it?.cookie }
                    .collect { session ->
                        if (session != null) {
                            refreshAccountLibrary()
                        } else {
                            _fallbackAccountLibrary.value = null
                        }
                    }
            }
        }
    }

    fun refreshAccountLibrary() {
        if (accountLibraryRepository != null) {
            viewModelScope.launch { accountLibraryRepository.refresh(refreshProfile = true) }
            return
        }
        val repo = discoveryRepository ?: return
        if (authManager?.isSignedIn != true) return
        viewModelScope.launch {
            _isAccountLoading.value = true
            try {
                when (val result = repo.getAccountLibrary()) {
                    is AppResult.Success -> _fallbackAccountLibrary.value = result.data
                    is AppResult.Failure -> Unit
                }
            } finally {
                _isAccountLoading.value = false
            }
        }
    }

    fun playSongList(song: SongItem, songs: List<SongItem>) {
        viewModelScope.launch {
            val error = trackPlaybackLauncher.playSongInList(song, songs)
            if (error != null) _message.value = error.userMessage
        }
    }

    val uiState: StateFlow<LibraryUiState> = combine(
        selectedTab,
        libraryRepository.observePlaylists(),
        libraryRepository.observeFavoriteArtists(),
        libraryRepository.observeLikedSongs(),
        downloadRepository.observeDownloads(),
        localAudioRepository.observeLocalTracks(),
        libraryRepository.observeListeningHistory(),
        query,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val q = values[7] as String
        @Suppress("UNCHECKED_CAST")
        LibraryUiState(
            selectedTab = values[0] as LibraryTab,
            playlists = values[1] as List<LibraryPlaylist>,
            favoriteArtists = values[2] as List<FavoriteArtist>,
            likedSongs = (values[3] as List<SongItem>).filter { it.matchesQuery(q) },
            downloads = (values[4] as List<DownloadItem>).filter { it.song.matchesQuery(q) },
            localTracks = (values[5] as List<LocalTrack>).filter { it.toSongItem().matchesQuery(q) },
            history = (values[6] as List<SongItem>).filter { it.matchesQuery(q) },
            query = q,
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
        query.value = ""
    }

    fun setQuery(value: String) {
        query.value = value
    }

    fun retryFailedDownloads() {
        viewModelScope.launch { downloadRepository.retryFailed() }
    }

    fun cancelPendingDownloads() {
        viewModelScope.launch { downloadRepository.cancelPending() }
    }

    fun createPlaylist(title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            libraryRepository.createCustomPlaylist(trimmed)
            if (authManager?.isSignedIn == true) {
                val res = discoveryRepository?.createRemotePlaylist(trimmed)
                if (res is AppResult.Success) {
                    accountLibraryRepository?.refresh(refreshProfile = false)
                }
            }
        }
    }

    fun addSongsToPlaylist(playlist: LibraryPlaylist, songs: List<SongItem>) {
        if (songs.isEmpty()) return
        viewModelScope.launch {
            songs.forEach { song ->
                libraryRepository.addSongToPlaylist(playlist.id, song)
            }
            if (authManager?.isSignedIn == true && !playlist.id.startsWith("custom_")) {
                val remoteIds = songs.mapNotNull { it.id.takeIf { id -> !id.startsWith("local:") && !it.isLive } }
                if (remoteIds.isNotEmpty()) {
                    discoveryRepository?.addSongsToRemotePlaylist(playlist.id, remoteIds)
                    accountLibraryRepository?.refresh(refreshProfile = false)
                }
            }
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
            _message.value = SharedTexts.get(SharedText.MSG_IMPORTED_LOCAL, count)
        }
    }

    fun scanDeviceAudio() {
        viewModelScope.launch {
            val count = localAudioRepository.scanDeviceAudio()
            _message.value = SharedTexts.get(SharedText.MSG_FOUND_LOCAL, count)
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
