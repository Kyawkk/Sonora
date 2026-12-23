package com.kyawzinlinn.sonora.feature.detail

import com.kyawzinlinn.sonora.common.SharedText
import com.kyawzinlinn.sonora.common.SharedTexts
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.PlaylistSummary
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.CategoryPage
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.HomeShelf
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import com.kyawzinlinn.sonora.feature.common.CategoryPaginator
import com.kyawzinlinn.sonora.feature.common.CategorySectionMerger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CategoryDetailUiState {
    data object Loading : CategoryDetailUiState
    data class Content(
        val title: String,
        val songs: List<SongItem>,
        val playlists: List<PlaylistSummary>,
        val continuation: String?,
        val isLoadingMore: Boolean = false,
        /** Titled sections in YouTube Music's order. Never empty when there is content. */
        val sections: List<HomeShelf> = emptyList(),
    ) : CategoryDetailUiState
    data class Error(val message: String) : CategoryDetailUiState
}

class CategoryDetailViewModel (
    args: CategoryDetailArgs,
    private val discoveryRepository: MusicDiscoveryRepository,
    private val libraryRepository: LibraryRepository,
    private val downloadRepository: DownloadRepository,
    private val trackPlaybackLauncher: TrackPlaybackLauncher,
) : ViewModel() {

    private val route = args

    private val _uiState = MutableStateFlow<CategoryDetailUiState>(CategoryDetailUiState.Loading)
    val uiState: StateFlow<CategoryDetailUiState> = _uiState.asStateFlow()

    val likedSongIds: StateFlow<Set<String>> = libraryRepository.observeLikedSongIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val downloadedSongIds: StateFlow<Set<String>> = downloadRepository.observeCompletedDownloads()
        .map { list -> list.map { it.song.id }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _playbackMessage = MutableStateFlow<String?>(null)
    val playbackMessage: StateFlow<String?> = _playbackMessage.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val paginator = CategoryPaginator(viewModelScope)

    init {
        load()
    }

    fun load() {
        paginator.launchLoad(
            onStart = {
                _isRefreshing.value = false
                _uiState.value = CategoryDetailUiState.Loading
            },
            fetch = {
                discoveryRepository.getCategoryPage(
                    browseId = route.browseId,
                    params = route.browseParams,
                    title = route.title,
                )
            },
            onSuccess = { page ->
                val sections = CategorySectionMerger.buildShelves(page, keyPrefix = "cat_section", offset = 0)
                _uiState.value = CategoryDetailUiState.Content(
                    title = route.title,
                    songs = allSongs(sections, page.songs),
                    playlists = page.playlists,
                    continuation = page.continuation,
                    sections = sections,
                )
            },
            onFailure = { error ->
                _uiState.value = CategoryDetailUiState.Error(error.userMessage)
            },
        )
    }

    /** Pull-to-refresh: reloads the first page while keeping the current one visible. */
    fun refresh() {
        if (_uiState.value !is CategoryDetailUiState.Content) return load()
        if (_isRefreshing.value) return
        paginator.launchLoad(
            onStart = { _isRefreshing.value = true },
            fetch = {
                discoveryRepository.getCategoryPage(
                    browseId = route.browseId,
                    params = route.browseParams,
                    title = route.title,
                )
            },
            onSuccess = { page ->
                val sections = CategorySectionMerger.buildShelves(page, keyPrefix = "cat_section", offset = 0)
                _uiState.value = CategoryDetailUiState.Content(
                    title = route.title,
                    songs = allSongs(sections, page.songs),
                    playlists = page.playlists,
                    continuation = page.continuation,
                    sections = sections,
                )
            },
            onFailure = { error ->
                _playbackMessage.value = SharedTexts.get(SharedText.MSG_COULDNT_REFRESH, error.userMessage)
            },
            onFinally = { _isRefreshing.value = false },
        )
    }

    fun loadMore() {
        paginator.launchLoadMore(
            canStart = {
                val current = _uiState.value as? CategoryDetailUiState.Content
                current != null && current.continuation != null
            },
            onStart = {
                val current = _uiState.value as? CategoryDetailUiState.Content
                if (current != null) _uiState.value = current.copy(isLoadingMore = true)
            },
            fetch = {
                val token = (_uiState.value as? CategoryDetailUiState.Content)?.continuation
                discoveryRepository.getCategoryPage(
                    browseId = route.browseId,
                    params = route.browseParams,
                    title = route.title,
                    continuation = token,
                )
            },
            onSuccess = { page ->
                val current = _uiState.value as? CategoryDetailUiState.Content ?: return@launchLoadMore
                val newSections = CategorySectionMerger.buildShelves(page, keyPrefix = "cat_section", offset = current.sections.size)
                val mergedSections = CategorySectionMerger.mergeShelves(current.sections, newSections)
                val mergedPlaylists = (current.playlists + page.playlists).distinctBy { it.id }
                _uiState.value = current.copy(
                    songs = allSongs(mergedSections, current.songs + page.songs),
                    playlists = mergedPlaylists,
                    continuation = page.continuation?.takeIf { it != current.continuation },
                    isLoadingMore = false,
                    sections = mergedSections,
                )
            },
            onFinally = {
                val current = _uiState.value as? CategoryDetailUiState.Content
                if (current != null && current.isLoadingMore) {
                    _uiState.value = current.copy(isLoadingMore = false)
                }
            },
        )
    }

    /** Plays [song] with the rest of its section queued after it. */
    fun playFromSection(song: SongItem, sectionSongs: List<SongItem>) {
        viewModelScope.launch {
            val error = trackPlaybackLauncher.playSongInList(song, sectionSongs)
            if (error != null) _playbackMessage.value = error.userMessage
        }
    }

    private fun allSongs(sections: List<HomeShelf>, extra: List<SongItem>): List<SongItem> =
        (sections.flatMap { it.songs } + extra).distinctBy { it.id }

    fun playAt(index: Int, shuffled: Boolean = false) {
        val songs = (_uiState.value as? CategoryDetailUiState.Content)?.songs ?: return
        if (songs.isEmpty()) return
        val targetList = if (shuffled) songs.shuffled() else songs
        val startIdx = if (shuffled) 0 else index
        viewModelScope.launch {
            val error = trackPlaybackLauncher.playPlaylistSongs(targetList, startIdx)
            if (error != null) _playbackMessage.value = error.userMessage
        }
    }

    fun toggleLike(song: SongItem) {
        viewModelScope.launch { libraryRepository.toggleLikeSong(song) }
    }

    fun downloadSong(song: SongItem) {
        viewModelScope.launch {
            downloadRepository.enqueueDownload(song)
            _playbackMessage.value = SharedTexts.get(SharedText.MSG_QUEUED_DOWNLOAD, song.title)
        }
    }

    fun downloadAll() {
        val songs = (_uiState.value as? CategoryDetailUiState.Content)?.songs ?: return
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

    fun addToQueue(song: SongItem) {
        viewModelScope.launch {
            val error = trackPlaybackLauncher.addToQueue(song)
            _playbackMessage.value = error?.userMessage ?: SharedTexts.get(SharedText.MSG_ADDED_TO_QUEUE, song.title)
        }
    }

    fun clearPlaybackMessage() {
        _playbackMessage.value = null
    }

    private companion object {
        const val PLAYLISTS_TITLE = "Playlists"
        const val SONGS_TITLE = "Songs"
    }
}

/** What a mood / genre / chart page opens. */
data class CategoryDetailArgs(
    val title: String,
    val browseId: String? = null,
    val browseParams: String? = null,
)
