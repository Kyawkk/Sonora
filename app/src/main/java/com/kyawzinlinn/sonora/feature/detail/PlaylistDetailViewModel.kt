package com.kyawzinlinn.sonora.feature.detail

import androidx.annotation.StringRes
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.common.AppText
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.PlaylistDetail
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.LibraryPlaylist
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import com.kyawzinlinn.sonora.navigation.SonoraRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class PlaylistSortOrder(@StringRes val labelRes: Int) {
    DEFAULT(R.string.sort_default),
    TITLE(R.string.sort_title),
    ARTIST(R.string.sort_artist),
    DURATION(R.string.sort_duration),
}

sealed interface PlaylistDetailUiState {
    data object Loading : PlaylistDetailUiState
    data class Content(val detail: PlaylistDetail) : PlaylistDetailUiState
    data class Error(val message: String) : PlaylistDetailUiState
}

@HiltViewModel
class PlaylistDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val discoveryRepository: MusicDiscoveryRepository,
    private val libraryRepository: LibraryRepository,
    private val downloadRepository: DownloadRepository,
    private val trackPlaybackLauncher: TrackPlaybackLauncher,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<SonoraRoute.PlaylistDetail>()

    private val _rawDetail = MutableStateFlow<PlaylistDetail?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _sortOrder = MutableStateFlow(PlaylistSortOrder.DEFAULT)
    val sortOrder: StateFlow<PlaylistSortOrder> = _sortOrder.asStateFlow()

    val uiState: StateFlow<PlaylistDetailUiState> = combine(_rawDetail, _errorMessage, _sortOrder) { detail, err, order ->
        when {
            err != null -> PlaylistDetailUiState.Error(err)
            detail == null -> PlaylistDetailUiState.Loading
            else -> {
                val sorted = when (order) {
                    PlaylistSortOrder.DEFAULT -> detail.songs
                    PlaylistSortOrder.TITLE -> detail.songs.sortedBy { it.title.lowercase() }
                    PlaylistSortOrder.ARTIST -> detail.songs.sortedBy { it.artist.lowercase() }
                    PlaylistSortOrder.DURATION -> detail.songs.sortedByDescending { it.durationMs }
                }
                PlaylistDetailUiState.Content(detail.copy(songs = sorted))
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlaylistDetailUiState.Loading)

    val playlistId: String get() = route.playlistId
    val isCustomPlaylist: Boolean = route.playlistId.startsWith("custom_")
    val isSmartPlaylist: Boolean = route.playlistId.startsWith("smart_")

    val likedSongIds: StateFlow<Set<String>> = libraryRepository.observeLikedSongIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val downloadedSongIds: StateFlow<Set<String>> = downloadRepository.observeCompletedDownloads()
        .map { list -> list.map { it.song.id }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val isPlaylistSaved: StateFlow<Boolean> = libraryRepository.observeSavedPlaylistIds()
        .map { ids -> route.playlistId in ids }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _playbackMessage = MutableStateFlow<String?>(null)
    val playbackMessage: StateFlow<String?> = _playbackMessage.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _rawDetail.value = null
            _errorMessage.value = null
            when {
                route.playlistId == "smart_most_played" -> {
                    libraryRepository.observeListeningHistory(200).collect { history ->
                        val counts = history.groupingBy { it.id }.eachCount()
                        val ranked = history.distinctBy { it.id }
                            .sortedByDescending { counts[it.id] ?: 0 }
                            .take(25)
                        _rawDetail.value = PlaylistDetail(
                            id = route.playlistId,
                            title = AppText.get(R.string.smart_mix_most_played),
                            subtitle = AppText.get(R.string.smart_mix_tracks_subtitle, ranked.size),
                            artworkUrl = ranked.firstOrNull()?.artworkUrl,
                            songs = ranked,
                        )
                    }
                }
                route.playlistId == "smart_recently_added" -> {
                    libraryRepository.observeLikedSongs().collect { liked ->
                        _rawDetail.value = PlaylistDetail(
                            id = route.playlistId,
                            title = AppText.get(R.string.smart_mix_recently_added),
                            subtitle = AppText.get(R.string.smart_mix_liked_subtitle, liked.size),
                            artworkUrl = liked.firstOrNull()?.artworkUrl,
                            songs = liked,
                        )
                    }
                }
                route.playlistId == "smart_offline_ready" -> {
                    downloadRepository.observeCompletedDownloads().collect { downloads ->
                        val songs = downloads.map { it.song }
                        _rawDetail.value = PlaylistDetail(
                            id = route.playlistId,
                            title = AppText.get(R.string.smart_mix_offline_ready),
                            subtitle = AppText.get(R.string.smart_mix_offline_subtitle, songs.size),
                            artworkUrl = songs.firstOrNull()?.artworkUrl,
                            songs = songs,
                        )
                    }
                }
                route.playlistId.startsWith("custom_") -> {
                    combine(
                        libraryRepository.observePlaylist(route.playlistId),
                        libraryRepository.observePlaylistTracks(route.playlistId),
                    ) { playlist, tracks ->
                        PlaylistDetail(
                            id = route.playlistId,
                            title = playlist?.title ?: AppText.get(R.string.fallback_playlist),
                            subtitle = playlist?.subtitle.orEmpty(),
                            artworkUrl = playlist?.artworkUrl ?: tracks.firstOrNull()?.artworkUrl,
                            songs = tracks,
                        )
                    }.collect { detail ->
                        _rawDetail.value = detail
                    }
                }
                else -> {
                    when (val res = discoveryRepository.getPlaylistDetail(route.playlistId)) {
                        is AppResult.Success -> _rawDetail.value = res.data
                        is AppResult.Failure -> _errorMessage.value = res.error.userMessage
                    }
                }
            }
        }
    }

    /** Only YouTube Music playlists/albums can be refreshed; local and smart ones update live. */
    val canRefresh: Boolean = !isCustomPlaylist && !isSmartPlaylist

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    /** Pull-to-refresh: reloads while keeping the current tracks visible. */
    fun refresh() {
        if (!canRefresh || _isRefreshing.value) return
        if (_rawDetail.value == null) return load()
        _isRefreshing.value = true
        viewModelScope.launch {
            when (val res = discoveryRepository.getPlaylistDetail(route.playlistId)) {
                is AppResult.Success -> _rawDetail.value = res.data
                is AppResult.Failure -> _playbackMessage.value = AppText.get(R.string.msg_couldnt_refresh, res.error.userMessage)
            }
            _isRefreshing.value = false
        }
    }

    fun setSortOrder(order: PlaylistSortOrder) {
        _sortOrder.value = order
    }

    fun renameCustomPlaylist(newTitle: String) {
        val trimmed = newTitle.trim()
        if (!isCustomPlaylist || trimmed.isEmpty()) return
        viewModelScope.launch {
            libraryRepository.renamePlaylist(route.playlistId, trimmed)
            _playbackMessage.value = AppText.get(R.string.msg_renamed_playlist, trimmed)
        }
    }

    fun downloadAll() {
        val songs = (uiState.value as? PlaylistDetailUiState.Content)?.detail?.songs ?: return
        val pending = songs.filterNot { it.id in downloadedSongIds.value }
        if (pending.isEmpty()) {
            _playbackMessage.value = AppText.get(R.string.msg_all_downloaded)
            return
        }
        viewModelScope.launch {
            pending.forEach { downloadRepository.enqueueDownload(it) }
            _playbackMessage.value = AppText.get(R.string.msg_queued_n_downloads, pending.size)
        }
    }

    fun playAt(index: Int, shuffled: Boolean = false) {
        val songs = (uiState.value as? PlaylistDetailUiState.Content)?.detail?.songs ?: return
        if (songs.isEmpty()) return
        val targetList = if (shuffled) songs.shuffled() else songs
        val startIdx = if (shuffled) 0 else index
        viewModelScope.launch {
            val error = trackPlaybackLauncher.playPlaylistSongs(targetList, startIdx)
            if (error != null) _playbackMessage.value = error.userMessage
        }
    }

    /** Plays a song from one of the page's extra shelves with the rest of that shelf queued. */
    fun playSongInList(song: SongItem, songs: List<SongItem>) {
        viewModelScope.launch {
            val error = trackPlaybackLauncher.playSongInList(song, songs)
            if (error != null) _playbackMessage.value = error.userMessage
        }
    }

    fun toggleLike(song: SongItem) {
        viewModelScope.launch { libraryRepository.toggleLikeSong(song) }
    }

    fun toggleSavePlaylist() {
        val detail = (uiState.value as? PlaylistDetailUiState.Content)?.detail ?: return
        viewModelScope.launch {
            libraryRepository.toggleSavePlaylist(
                playlist = LibraryPlaylist(
                    id = detail.id,
                    title = detail.title,
                    subtitle = detail.subtitle,
                    artworkUrl = detail.artworkUrl,
                    isCustom = false,
                ),
                songs = detail.songs,
            )
        }
    }

    fun downloadSong(song: SongItem) {
        viewModelScope.launch {
            downloadRepository.enqueueDownload(song)
            _playbackMessage.value = AppText.get(R.string.msg_queued_download, song.title)
        }
    }

    fun addToQueue(song: SongItem) {
        viewModelScope.launch {
            val error = trackPlaybackLauncher.addToQueue(song)
            _playbackMessage.value = error?.userMessage ?: AppText.get(R.string.msg_added_to_queue, song.title)
        }
    }

    fun clearPlaybackMessage() {
        _playbackMessage.value = null
    }
}
