package com.kyawzinlinn.sonora.feature.search

import androidx.lifecycle.ViewModel
import com.kyawzinlinn.sonora.common.SharedText
import com.kyawzinlinn.sonora.common.SharedTexts
import androidx.lifecycle.viewModelScope
import com.kyawzinlinn.sonora.data.preferences.SearchHistoryRepository
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.RadioStation
import com.kyawzinlinn.sonora.domain.model.SearchResults
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import com.kyawzinlinn.sonora.domain.repository.RadioRepository
import com.kyawzinlinn.sonora.domain.repository.SearchFilter
import com.kyawzinlinn.sonora.playback.PlaybackController
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val suggestions: List<String> = emptyList(),
    val history: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val hasSearched: Boolean = false,
    val results: SearchResults = SearchResults(),
    val matchingRadios: List<RadioStation> = emptyList(),
    val activeCategory: SearchFilter? = null,
    val categoryContinuation: String? = null,
    val isLoadingCategory: Boolean = false,
    val isLoadingMoreCategory: Boolean = false,
    val errorMessage: String? = null,
)

@OptIn(FlowPreview::class)
class SearchViewModel (
    private val discoveryRepository: MusicDiscoveryRepository,
    private val radioRepository: RadioRepository,
    private val searchHistoryRepository: SearchHistoryRepository,
    private val trackPlaybackLauncher: TrackPlaybackLauncher,
    private val playbackController: PlaybackController,
    private val libraryRepository: LibraryRepository? = null,
    private val downloadRepository: DownloadRepository? = null,
) : ViewModel() {

    val likedSongIds: StateFlow<Set<String>> =
        (libraryRepository?.observeLikedSongIds() ?: flowOf(emptySet()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val downloadedSongIds: StateFlow<Set<String>> =
        (downloadRepository?.observeCompletedDownloads()?.map { list -> list.map { it.song.id }.toSet() }
            ?: flowOf(emptySet()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val queryFlow = MutableStateFlow("")

    /** The text the shown results belong to; editing the box away from it brings suggestions back. */
    private var submittedQuery: String? = null
    private val _state = MutableStateFlow(SearchUiState())

    val uiState: StateFlow<SearchUiState> = combine(
        _state,
        searchHistoryRepository.history,
    ) { state, history ->
        state.copy(history = history)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SearchUiState(),
    )

    private val _playbackMessage = MutableStateFlow<String?>(null)
    val playbackMessage: StateFlow<String?> = _playbackMessage.asStateFlow()

    init {
        queryFlow
            .debounce(SUGGESTIONS_DEBOUNCE_MS)
            .distinctUntilChanged()
            .onEach { query ->
                if (query.isBlank()) {
                    _state.update { it.copy(suggestions = emptyList()) }
                } else {
                    when (val res = discoveryRepository.getSearchSuggestions(query)) {
                        is AppResult.Success -> _state.update { it.copy(suggestions = res.data) }
                        is AppResult.Failure -> Unit
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    fun onQueryChange(newQuery: String) {
        queryFlow.value = newQuery
        _state.update {
            it.copy(
                query = newQuery,
                // Results stay only while the box still holds the searched text; typing more shows
                // suggestions for the new text instead of the old results.
                hasSearched = it.hasSearched && newQuery.isNotBlank() && newQuery.trim() == submittedQuery,
                errorMessage = null,
            )
        }
    }

    fun submitSearch(queryOverride: String? = null) {
        val target = (queryOverride ?: _state.value.query).trim()
        if (target.isEmpty()) return

        queryFlow.value = target
        submittedQuery = target
        _state.update {
            it.copy(
                query = target,
                isLoading = true,
                hasSearched = true,
                suggestions = emptyList(),
                activeCategory = null,
                categoryContinuation = null,
                isLoadingCategory = false,
                isLoadingMoreCategory = false,
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            searchHistoryRepository.addQuery(target)

            val stations = radioRepository.observeStations().first()
            val lower = target.lowercase()
            val matchingRadios = stations.filter {
                it.name.lowercase().contains(lower) || it.genre.lowercase().contains(lower)
            }

            when (val result = discoveryRepository.search(target)) {
                is AppResult.Success -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            results = result.data,
                            matchingRadios = matchingRadios,
                            errorMessage = null,
                        )
                    }
                }
                is AppResult.Failure -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            matchingRadios = matchingRadios,
                            errorMessage = result.error.userMessage,
                        )
                    }
                }
            }
        }
    }

    private var emptyCategoryPages = 0

    private fun SearchResults.countFor(filter: SearchFilter): Int = when (filter) {
        SearchFilter.SONGS -> songs.size
        SearchFilter.VIDEOS -> videos.size
        SearchFilter.ARTISTS -> artists.size
        SearchFilter.ALBUMS -> albums.size
        SearchFilter.PLAYLISTS -> playlists.size
        SearchFilter.FREE_MUSIC -> freeMusic.size
    }

    fun openCategory(filter: SearchFilter?) {
        emptyCategoryPages = 0
        if (filter == null) {
            _state.update {
                it.copy(
                    activeCategory = null,
                    categoryContinuation = null,
                    isLoadingCategory = false,
                    isLoadingMoreCategory = false,
                )
            }
            return
        }
        val query = _state.value.query.trim()
        if (query.isEmpty()) return

        _state.update {
            it.copy(
                activeCategory = filter,
                categoryContinuation = null,
                isLoadingCategory = true,
                isLoadingMoreCategory = false,
            )
        }

        viewModelScope.launch {
            when (val res = discoveryRepository.searchCategory(query, filter, continuation = null)) {
                is AppResult.Success -> {
                    _state.update { current ->
                        if (current.activeCategory != filter) return@update current
                        current.copy(
                            results = mergeCategoryResults(current.results, res.data.results, filter, append = false),
                            categoryContinuation = res.data.continuation,
                            isLoadingCategory = false,
                        )
                    }
                }
                is AppResult.Failure -> {
                    _state.update { current ->
                        if (current.activeCategory != filter) return@update current
                        current.copy(isLoadingCategory = false)
                    }
                    _playbackMessage.value = res.error.userMessage
                }
            }
        }
    }

    fun loadMoreCategory() {
        val snapshot = _state.value
        val filter = snapshot.activeCategory ?: return
        val token = snapshot.categoryContinuation ?: return
        if (snapshot.isLoadingCategory || snapshot.isLoadingMoreCategory) return

        _state.update { it.copy(isLoadingMoreCategory = true) }
        viewModelScope.launch {
            when (val res = discoveryRepository.searchCategory(snapshot.query, filter, continuation = token)) {
                is AppResult.Success -> {
                    _state.update { current ->
                        if (current.activeCategory != filter) return@update current
                        val merged = mergeCategoryResults(current.results, res.data.results, filter, append = true)
                        // A page that adds nothing new still moves on to the next one, but give up
                        // after a few in a row instead of requesting forever.
                        emptyCategoryPages = if (merged.countFor(filter) > current.results.countFor(filter)) 0 else emptyCategoryPages + 1
                        current.copy(
                            results = merged,
                            categoryContinuation = res.data.continuation.takeIf { emptyCategoryPages < MAX_EMPTY_PAGES },
                            isLoadingMoreCategory = false,
                        )
                    }
                }
                is AppResult.Failure -> {
                    _state.update { current ->
                        if (current.activeCategory != filter) return@update current
                        current.copy(isLoadingMoreCategory = false)
                    }
                    _playbackMessage.value = res.error.userMessage
                }
            }
        }
    }

    /**
     * Folds a page of "See all" results into what the overview already showed. The first page keeps
     * the overview items (they were visible a moment ago, e.g. a Top result artist) and adds the
     * new ones after them, so "See all" never shows fewer items than the overview did. Later pages
     * simply append.
     */
    private fun mergeCategoryResults(
        existing: SearchResults,
        incoming: SearchResults,
        filter: SearchFilter,
        @Suppress("UNUSED_PARAMETER") append: Boolean,
    ): SearchResults = when (filter) {
        SearchFilter.SONGS -> existing.copy(songs = (existing.songs + incoming.songs).distinctBy { it.id })
        SearchFilter.VIDEOS -> existing.copy(videos = (existing.videos + incoming.videos).distinctBy { it.id })
        SearchFilter.ARTISTS -> existing.copy(artists = (existing.artists + incoming.artists).distinctBy { it.id })
        SearchFilter.ALBUMS -> existing.copy(albums = (existing.albums + incoming.albums).distinctBy { it.id })
        SearchFilter.PLAYLISTS -> existing.copy(playlists = (existing.playlists + incoming.playlists).distinctBy { it.id })
        SearchFilter.FREE_MUSIC -> existing.copy(freeMusic = (existing.freeMusic + incoming.freeMusic).distinctBy { it.id })
    }

    fun removeHistoryItem(query: String) {
        viewModelScope.launch { searchHistoryRepository.removeQuery(query) }
    }

    fun clearHistory() {
        viewModelScope.launch { searchHistoryRepository.clear() }
    }

    fun playSong(song: SongItem) {
        viewModelScope.launch {
            val songs = _state.value.results.songs
            val error = trackPlaybackLauncher.playSongInList(song, songs)
            if (error != null) _playbackMessage.value = error.userMessage
        }
    }

    fun playVideo(video: SongItem) {
        viewModelScope.launch {
            val videos = _state.value.results.videos
            val error = trackPlaybackLauncher.playSongInList(video, videos)
            if (error != null) _playbackMessage.value = error.userMessage
        }
    }

    fun playRadio(station: RadioStation) {
        playbackController.playTrack(station.toPlaybackTrack())
    }

    fun toggleLike(song: SongItem) {
        viewModelScope.launch { libraryRepository?.toggleLikeSong(song) }
    }

    fun downloadSong(song: SongItem) {
        viewModelScope.launch {
            downloadRepository?.enqueueDownload(song)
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

    private companion object {
        const val SUGGESTIONS_DEBOUNCE_MS = 300L
        const val MAX_EMPTY_PAGES = 3
    }
}
