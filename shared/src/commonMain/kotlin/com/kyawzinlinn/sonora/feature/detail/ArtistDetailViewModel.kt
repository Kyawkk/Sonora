package com.kyawzinlinn.sonora.feature.detail

import com.kyawzinlinn.sonora.common.SharedText
import com.kyawzinlinn.sonora.common.SharedTexts
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.ArtistDetail
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.FavoriteArtist
import com.kyawzinlinn.sonora.domain.repository.HomeShelf
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ArtistDetailUiState {
    data object Loading : ArtistDetailUiState
    data class Content(val detail: ArtistDetail) : ArtistDetailUiState
    data class Error(val message: String) : ArtistDetailUiState
}

class ArtistDetailViewModel (
    args: ArtistDetailArgs,
    private val discoveryRepository: MusicDiscoveryRepository,
    private val trackPlaybackLauncher: TrackPlaybackLauncher,
    private val libraryRepository: LibraryRepository? = null,
    private val downloadRepository: DownloadRepository? = null,
) : ViewModel() {

    private val route = args
    val artistId: String get() = route.artistId

    private val _uiState = MutableStateFlow<ArtistDetailUiState>(ArtistDetailUiState.Loading)
    val uiState: StateFlow<ArtistDetailUiState> = _uiState.asStateFlow()

    val likedSongIds: StateFlow<Set<String>> =
        (libraryRepository?.observeLikedSongIds() ?: flowOf(emptySet()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val downloadedSongIds: StateFlow<Set<String>> =
        (downloadRepository?.observeCompletedDownloads()?.map { list -> list.map { it.song.id }.toSet() }
            ?: flowOf(emptySet()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val isFavoriteArtist: StateFlow<Boolean> =
        (libraryRepository?.observeFavoriteArtistIds()?.map { ids -> route.artistId in ids }
            ?: flowOf(false))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    private val _playbackMessage = MutableStateFlow<String?>(null)
    val playbackMessage: StateFlow<String?> = _playbackMessage.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = ArtistDetailUiState.Loading
            when (val res = discoveryRepository.getArtistDetail(route.artistId)) {
                is AppResult.Success -> _uiState.value = ArtistDetailUiState.Content(enrichTikTokCreatorVideos(res.data))
                is AppResult.Failure -> _uiState.value = ArtistDetailUiState.Error(res.error.userMessage)
            }
        }
    }

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    /** Pull-to-refresh: reloads while keeping the current page visible. */
    fun refresh() {
        if (_uiState.value !is ArtistDetailUiState.Content) return load()
        if (_isRefreshing.value) return
        _isRefreshing.value = true
        viewModelScope.launch {
            when (val res = discoveryRepository.getArtistDetail(route.artistId)) {
                is AppResult.Success -> _uiState.value = ArtistDetailUiState.Content(enrichTikTokCreatorVideos(res.data))
                is AppResult.Failure -> _playbackMessage.value = SharedTexts.get(SharedText.MSG_COULDNT_REFRESH, res.error.userMessage)
            }
            _isRefreshing.value = false
        }
    }

    private suspend fun enrichTikTokCreatorVideos(detail: ArtistDetail): ArtistDetail {
        if (!detail.id.startsWith("tiktok_user:")) return detail
        val history = libraryRepository?.observeListeningHistory(100)?.firstOrNull().orEmpty()
        val liked = libraryRepository?.observeLikedSongs()?.firstOrNull().orEmpty()
        val downloads = downloadRepository?.observeCompletedDownloads()?.firstOrNull().orEmpty().map { it.song }
        val handle = detail.channelHandle?.removePrefix("@")?.trim()?.lowercase()
        val creatorName = detail.name.trim()
        val localMatches = (history + liked + downloads)
            .filter { song ->
                song.id.startsWith("tiktok_") && (
                    song.artistId == detail.id ||
                        (handle != null && song.artistId == "tiktok_user:$handle") ||
                        song.artist.equals("TikTok • $creatorName", ignoreCase = true) ||
                        song.artist.equals(creatorName, ignoreCase = true)
                    )
            }
            .map { song -> if (song.artistId == null) song.copy(artistId = detail.id) else song }
        if (localMatches.isEmpty()) return detail
        val mergedVideos = (detail.topSongs + localMatches).distinctBy { it.id }
        val nonVideoSections = detail.sections.filterNot { it.id == "tiktok_videos" }
        return detail.copy(
            topSongs = mergedVideos,
            sections = listOf(HomeShelf(id = "tiktok_videos", title = "Videos", songs = mergedVideos)) + nonVideoSections,
        )
    }

    fun applyTikTokVideos(videos: List<SongItem>) {
        if (videos.isEmpty()) return
        discoveryRepository.rememberTikTokCreatorVideos(route.artistId, videos)
        val current = (_uiState.value as? ArtistDetailUiState.Content)?.detail ?: return
        val mergedVideos = (videos + current.topSongs).distinctBy { it.id }
        val nonVideoSections = current.sections.filterNot { it.id == "tiktok_videos" }
        _uiState.value = ArtistDetailUiState.Content(
            current.copy(
                topSongs = mergedVideos,
                sections = listOf(HomeShelf(id = "tiktok_videos", title = "Videos", songs = mergedVideos)) + nonVideoSections,
            ),
        )
    }

    fun playSong(song: SongItem) {
        viewModelScope.launch {
            val topSongs = (_uiState.value as? ArtistDetailUiState.Content)?.detail?.topSongs.orEmpty()
            val error = trackPlaybackLauncher.playSongInList(song, topSongs)
            if (error != null) _playbackMessage.value = error.userMessage
        }
    }

    /** Artist radio: YouTube Music's endless mix seeded by the artist's top song. */
    fun startArtistRadio() {
        val seed = (_uiState.value as? ArtistDetailUiState.Content)?.detail?.topSongs?.firstOrNull() ?: return
        viewModelScope.launch {
            val error = trackPlaybackLauncher.startRadio(seed)
            _playbackMessage.value = error?.userMessage ?: if (seed.artist.isBlank()) SharedTexts.get(SharedText.MSG_PLAYING_RADIO) else SharedTexts.get(SharedText.MSG_PLAYING_ARTIST_RADIO, seed.artist)
        }
    }

    fun playTopSongs(shuffled: Boolean) {
        val topSongs = (_uiState.value as? ArtistDetailUiState.Content)?.detail?.topSongs.orEmpty()
        if (topSongs.isEmpty()) return
        viewModelScope.launch {
            val error = trackPlaybackLauncher.playPlaylistSongs(if (shuffled) topSongs.shuffled() else topSongs, 0)
            if (error != null) _playbackMessage.value = error.userMessage
        }
    }

    fun toggleLike(song: SongItem) {
        viewModelScope.launch { libraryRepository?.toggleLikeSong(song) }
    }

    fun toggleFavoriteArtist() {
        val detail = (uiState.value as? ArtistDetailUiState.Content)?.detail ?: return
        viewModelScope.launch {
            libraryRepository?.toggleFavoriteArtist(
                FavoriteArtist(
                    id = detail.id,
                    name = detail.name,
                    artworkUrl = detail.artworkUrl,
                ),
            )
        }
    }

    fun downloadSong(song: SongItem) {
        viewModelScope.launch {
            downloadRepository?.enqueueDownload(song)
            _playbackMessage.value = SharedTexts.get(SharedText.MSG_QUEUED_DOWNLOAD, song.title)
        }
    }

    /** Plays a song from one of the page's carousels (e.g. Videos) with the rest of it queued. */
    fun playSongInList(song: SongItem, songs: List<SongItem>) {
        viewModelScope.launch {
            val error = trackPlaybackLauncher.playSongInList(song, songs)
            if (error != null) _playbackMessage.value = error.userMessage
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

/** What the artist page opens: the YouTube Music artist id. */
data class ArtistDetailArgs(val artistId: String)
