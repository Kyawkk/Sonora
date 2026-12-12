package com.kyawzinlinn.sonora.feature.detail

import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.common.AppText
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.PlaylistSummary
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.CategoryPage
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.HomeShelf
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import com.kyawzinlinn.sonora.navigation.SonoraRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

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

@HiltViewModel
class CategoryDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val discoveryRepository: MusicDiscoveryRepository,
    private val libraryRepository: LibraryRepository,
    private val downloadRepository: DownloadRepository,
    private val trackPlaybackLauncher: TrackPlaybackLauncher,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<SonoraRoute.CategoryDetail>()

    private val _uiState = MutableStateFlow<CategoryDetailUiState>(CategoryDetailUiState.Loading)
    val uiState: StateFlow<CategoryDetailUiState> = _uiState.asStateFlow()

    val likedSongIds: StateFlow<Set<String>> = libraryRepository.observeLikedSongIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val downloadedSongIds: StateFlow<Set<String>> = downloadRepository.observeCompletedDownloads()
        .map { list -> list.map { it.song.id }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _playbackMessage = MutableStateFlow<String?>(null)
    val playbackMessage: StateFlow<String?> = _playbackMessage.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = CategoryDetailUiState.Loading
            when (
                val res = discoveryRepository.getCategoryPage(
                    browseId = route.browseId,
                    params = route.browseParams,
                    title = route.title,
                )
            ) {
                is AppResult.Success -> {
                    val sections = sectionsOf(res.data, offset = 0)
                    _uiState.value = CategoryDetailUiState.Content(
                        title = route.title,
                        songs = allSongs(sections, res.data.songs),
                        playlists = res.data.playlists,
                        continuation = res.data.continuation,
                        sections = sections,
                    )
                }
                is AppResult.Failure -> {
                    _uiState.value = CategoryDetailUiState.Error(res.error.userMessage)
                }
            }
        }
    }

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    /** Pull-to-refresh: reloads the first page while keeping the current one visible. */
    fun refresh() {
        if (_uiState.value !is CategoryDetailUiState.Content) return load()
        if (_isRefreshing.value) return
        _isRefreshing.value = true
        viewModelScope.launch {
            when (
                val res = discoveryRepository.getCategoryPage(
                    browseId = route.browseId,
                    params = route.browseParams,
                    title = route.title,
                )
            ) {
                is AppResult.Success -> {
                    val sections = sectionsOf(res.data, offset = 0)
                    _uiState.value = CategoryDetailUiState.Content(
                        title = route.title,
                        songs = allSongs(sections, res.data.songs),
                        playlists = res.data.playlists,
                        continuation = res.data.continuation,
                        sections = sections,
                    )
                }
                is AppResult.Failure -> _playbackMessage.value = AppText.get(R.string.msg_couldnt_refresh, res.error.userMessage)
            }
            _isRefreshing.value = false
        }
    }

    fun loadMore() {
        val current = _uiState.value as? CategoryDetailUiState.Content ?: return
        val token = current.continuation ?: return
        if (current.isLoadingMore) return

        viewModelScope.launch {
            _uiState.value = current.copy(isLoadingMore = true)
            when (
                val res = discoveryRepository.getCategoryPage(
                    browseId = route.browseId,
                    params = route.browseParams,
                    title = route.title,
                    continuation = token,
                )
            ) {
                is AppResult.Success -> {
                    val newSections = sectionsOf(res.data, offset = current.sections.size)
                    val mergedSections = current.sections + newSections
                    val mergedPlaylists = (current.playlists + res.data.playlists).distinctBy { it.id }
                    _uiState.value = current.copy(
                        songs = allSongs(mergedSections, current.songs + res.data.songs),
                        playlists = mergedPlaylists,
                        continuation = res.data.continuation,
                        isLoadingMore = false,
                        sections = mergedSections,
                    )
                }
                is AppResult.Failure -> {
                    _uiState.value = current.copy(isLoadingMore = false)
                }
            }
        }
    }

    /** Plays [song] with the rest of its section queued after it. */
    fun playFromSection(song: SongItem, sectionSongs: List<SongItem>) {
        viewModelScope.launch {
            val error = trackPlaybackLauncher.playSongInList(song, sectionSongs)
            if (error != null) _playbackMessage.value = error.userMessage
        }
    }

    /**
     * The page's own sections, or — for search-based fallbacks that have none — a "Playlists"
     * section and a "Songs" section. Ids are re-assigned so they stay unique across pages.
     */
    private fun sectionsOf(page: CategoryPage, offset: Int): List<HomeShelf> {
        val sections = page.sections.ifEmpty {
            listOfNotNull(
                page.playlists.takeIf { it.isNotEmpty() }?.let {
                    HomeShelf(id = "", title = PLAYLISTS_TITLE, playlists = it)
                },
                page.songs.takeIf { it.isNotEmpty() }?.let {
                    HomeShelf(id = "", title = SONGS_TITLE, songs = it)
                },
            )
        }
        // Distinct items per section keep list keys unique.
        return sections.mapIndexed { i, section ->
            section.copy(
                id = "cat_section_${offset + i}",
                songs = section.songs.distinctBy { it.id },
                playlists = section.playlists.distinctBy { it.id },
            )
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
            _playbackMessage.value = AppText.get(R.string.msg_queued_download, song.title)
        }
    }

    fun downloadAll() {
        val songs = (_uiState.value as? CategoryDetailUiState.Content)?.songs ?: return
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

    fun addToQueue(song: SongItem) {
        viewModelScope.launch {
            val error = trackPlaybackLauncher.addToQueue(song)
            _playbackMessage.value = error?.userMessage ?: AppText.get(R.string.msg_added_to_queue, song.title)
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
