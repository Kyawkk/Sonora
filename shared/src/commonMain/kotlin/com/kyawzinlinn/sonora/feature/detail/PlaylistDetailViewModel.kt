package com.kyawzinlinn.sonora.feature.detail

import com.kyawzinlinn.sonora.common.SharedText
import com.kyawzinlinn.sonora.common.SharedTexts
import com.kyawzinlinn.sonora.data.auth.AccountLibraryRepository
import com.kyawzinlinn.sonora.data.auth.YouTubeAuthManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.PlaylistDetail
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.LibraryPlaylist
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PlaylistSortOrder {
    DEFAULT,
    TITLE,
    ARTIST,
    DURATION,
}

sealed interface PlaylistDetailUiState {
    data object Loading : PlaylistDetailUiState
    data class Content(val detail: PlaylistDetail) : PlaylistDetailUiState
    data class Error(val message: String) : PlaylistDetailUiState
}

class PlaylistDetailViewModel (
    args: PlaylistDetailArgs,
    private val discoveryRepository: MusicDiscoveryRepository,
    private val libraryRepository: LibraryRepository,
    private val downloadRepository: DownloadRepository,
    private val trackPlaybackLauncher: TrackPlaybackLauncher,
    private val authManager: YouTubeAuthManager? = null,
    private val accountLibraryRepository: AccountLibraryRepository? = null,
) : ViewModel() {

    private val route = args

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
    val isCustomPlaylist: Boolean =
        route.playlistId.startsWith("custom_") ||
            route.playlistId.startsWith("spotify_") ||
            route.playlistId.startsWith("deezer_")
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
                    libraryRepository.observeMostPlayed(25).collect { ranked ->
                        _rawDetail.value = PlaylistDetail(
                            id = route.playlistId,
                            title = SharedTexts.get(SharedText.SMART_MIX_MOST_PLAYED),
                            subtitle = SharedTexts.get(SharedText.SMART_MIX_TRACKS_SUBTITLE, ranked.size),
                            artworkUrl = if (ranked.mapNotNull { it.artworkUrl }.distinct().size >= 2) null else ranked.firstOrNull()?.artworkUrl,
                            songs = ranked,
                        )
                    }
                }
                route.playlistId == "smart_recently_added" -> {
                    libraryRepository.observeLikedSongs().collect { liked ->
                        _rawDetail.value = PlaylistDetail(
                            id = route.playlistId,
                            title = SharedTexts.get(SharedText.SMART_MIX_RECENTLY_ADDED),
                            subtitle = SharedTexts.get(SharedText.SMART_MIX_LIKED_SUBTITLE, liked.size),
                            artworkUrl = if (liked.mapNotNull { it.artworkUrl }.distinct().size >= 2) null else liked.firstOrNull()?.artworkUrl,
                            songs = liked,
                        )
                    }
                }
                route.playlistId == "smart_offline_ready" -> {
                    downloadRepository.observeCompletedDownloads().collect { downloads ->
                        val songs = downloads.map { it.song }
                        _rawDetail.value = PlaylistDetail(
                            id = route.playlistId,
                            title = SharedTexts.get(SharedText.SMART_MIX_OFFLINE_READY),
                            subtitle = SharedTexts.get(SharedText.SMART_MIX_OFFLINE_SUBTITLE, songs.size),
                            artworkUrl = if (songs.mapNotNull { it.artworkUrl }.distinct().size >= 2) null else songs.firstOrNull()?.artworkUrl,
                            songs = songs,
                        )
                    }
                }
                route.playlistId.startsWith("custom_") ||
                    route.playlistId.startsWith("spotify_") ||
                    route.playlistId.startsWith("deezer_") -> {
                    combine(
                        libraryRepository.observePlaylist(route.playlistId),
                        libraryRepository.observePlaylistTracks(route.playlistId),
                    ) { playlist, tracks ->
                        PlaylistDetail(
                            id = route.playlistId,
                            title = playlist?.title ?: SharedTexts.get(SharedText.FALLBACK_PLAYLIST),
                            subtitle = playlist?.subtitle.orEmpty(),
                            artworkUrl = playlist?.artworkUrl ?: if (tracks.mapNotNull { it.artworkUrl }.distinct().size >= 2) null else tracks.firstOrNull()?.artworkUrl,
                            songs = tracks,
                        )
                    }.collect { detail ->
                        _rawDetail.value = detail
                    }
                }
                else -> {
                    when (val res = discoveryRepository.getPlaylistDetail(route.playlistId)) {
                        is AppResult.Success -> _rawDetail.value = res.data.withFallbackTrackArtwork()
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
                is AppResult.Success -> _rawDetail.value = res.data.withFallbackTrackArtwork()
                is AppResult.Failure -> _playbackMessage.value = SharedTexts.get(SharedText.MSG_COULDNT_REFRESH, res.error.userMessage)
            }
            _isRefreshing.value = false
        }
    }

    private fun PlaylistDetail.withFallbackTrackArtwork(): PlaylistDetail {
        val cover = artworkUrl?.takeIf { it.isNotBlank() } ?: return this
        if (songs.all { !it.artworkUrl.isNullOrBlank() }) return this
        return copy(songs = songs.map { if (it.artworkUrl.isNullOrBlank()) it.copy(artworkUrl = cover) else it })
    }

    fun setSortOrder(order: PlaylistSortOrder) {
        _sortOrder.value = order
    }

    fun renameCustomPlaylist(newTitle: String) {
        val trimmed = newTitle.trim()
        if (!isCustomPlaylist || trimmed.isEmpty()) return
        viewModelScope.launch {
            libraryRepository.renamePlaylist(route.playlistId, trimmed)
            _playbackMessage.value = SharedTexts.get(SharedText.MSG_RENAMED_PLAYLIST, trimmed)
        }
    }

    fun downloadAll() {
        val songs = (uiState.value as? PlaylistDetailUiState.Content)?.detail?.songs ?: return
        val pending = songs.filterNot { it.id in downloadedSongIds.value }
        if (pending.isEmpty()) {
            _playbackMessage.value = SharedTexts.get(SharedText.MSG_ALL_DOWNLOADED)
            return
        }
        viewModelScope.launch {
            pending.forEach { downloadRepository.enqueueDownload(it) }
            _playbackMessage.value = SharedTexts.get(SharedText.MSG_QUEUED_N_DOWNLOADS, pending.size)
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
            val wasSaved = libraryRepository.observeSavedPlaylistIds().first().contains(detail.id)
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
            if (authManager?.isSignedIn == true) {
                val nextSaved = !wasSaved
                val summary = com.kyawzinlinn.sonora.domain.model.PlaylistSummary(
                    id = detail.id,
                    title = detail.title,
                    subtitle = detail.subtitle,
                    artworkUrl = detail.artworkUrl,
                    isAlbum = detail.isAlbum,
                )
                accountLibraryRepository?.setPlaylistSavedOptimistic(summary, nextSaved)
                val res = discoveryRepository.setPlaylistSavedStatus(detail.id, saved = nextSaved)
                if (res is AppResult.Failure) {
                    accountLibraryRepository?.setPlaylistSavedOptimistic(summary, wasSaved)
                }
            }
        }
    }

    fun downloadSong(song: SongItem) {
        viewModelScope.launch {
            downloadRepository.enqueueDownload(song)
            _playbackMessage.value = SharedTexts.get(SharedText.MSG_QUEUED_DOWNLOAD, song.title)
        }
    }

    fun addToQueue(song: SongItem) {
        viewModelScope.launch {
            val error = trackPlaybackLauncher.addToQueue(song)
            _playbackMessage.value = error?.userMessage ?: SharedTexts.get(SharedText.MSG_ADDED_TO_QUEUE, song.title)
        }
    }

    fun clearPlaybackMessage() {
        _playbackMessage.value = null
    }
}

/** What a playlist page opens: the playlist id (custom_*, smart_* or a YouTube Music id). */
data class PlaylistDetailArgs(val playlistId: String)
