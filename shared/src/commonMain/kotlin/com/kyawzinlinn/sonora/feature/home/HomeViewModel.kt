package com.kyawzinlinn.sonora.feature.home

import com.kyawzinlinn.sonora.common.BoundedCache
import com.kyawzinlinn.sonora.common.SharedText
import com.kyawzinlinn.sonora.common.SharedTexts
import com.kyawzinlinn.sonora.data.auth.AccountLibraryRepository
import com.kyawzinlinn.sonora.data.auth.YouTubeAuthManager
import com.kyawzinlinn.sonora.data.auth.YouTubeAuthSession
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kyawzinlinn.sonora.domain.model.AccountLibraryData
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.PlaylistSummary
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.BrowseCategorySection
import com.kyawzinlinn.sonora.domain.repository.CategoryPage
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.FavoriteArtist
import com.kyawzinlinn.sonora.domain.repository.HomeFeed
import com.kyawzinlinn.sonora.domain.repository.HomeShelf
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import com.kyawzinlinn.sonora.feature.common.CategoryPaginator
import com.kyawzinlinn.sonora.feature.common.CategorySectionMerger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.kyawzinlinn.sonora.domain.model.RadioStation
import com.kyawzinlinn.sonora.domain.repository.RadioRepository
import com.kyawzinlinn.sonora.data.local.HomeFeedCache

/**
 * A mood chip on Home. Normally one of YouTube Music's own home chips (browseId + params);
 * when those can't be loaded, one of [FALLBACK], which runs a search instead.
 */
data class HomeMood(
    val title: String,
    val browseId: String? = null,
    val params: String? = null,
    val searchQuery: String? = null,
) {
    val key: String get() = if (browseId != null) "$browseId|$params" else "q|$title"

    companion object {
        /** Shown when YouTube Music's own chips can't load; titles follow the app language. */
        val FALLBACK: List<HomeMood> get() = listOf(
            HomeMood(SharedTexts.get(SharedText.MOOD_FOCUS), searchQuery = "focus study ambient instrumental"),
            HomeMood(SharedTexts.get(SharedText.MOOD_WORKOUT), searchQuery = "workout gym energy hits"),
            HomeMood(SharedTexts.get(SharedText.MOOD_CHILL), searchQuery = "chill lo-fi acoustic"),
            HomeMood(SharedTexts.get(SharedText.MOOD_PARTY), searchQuery = "party dance club hits"),
            HomeMood(SharedTexts.get(SharedText.MOOD_ROMANCE), searchQuery = "romantic love songs"),
            HomeMood(SharedTexts.get(SharedText.MOOD_POP), searchQuery = "pop hits"),
            HomeMood(SharedTexts.get(SharedText.MOOD_HIP_HOP), searchQuery = "hip hop rap hits"),
            HomeMood(SharedTexts.get(SharedText.MOOD_RNB), searchQuery = "r&b soul hits"),
            HomeMood(SharedTexts.get(SharedText.MOOD_ROCK), searchQuery = "rock classics"),
            HomeMood(SharedTexts.get(SharedText.MOOD_LOFI), searchQuery = "lofi beats"),
            HomeMood(SharedTexts.get(SharedText.MOOD_JAZZ), searchQuery = "jazz classics"),
            HomeMood(SharedTexts.get(SharedText.MOOD_SLEEP), searchQuery = "sleep calm relaxing music"),
            HomeMood(SharedTexts.get(SharedText.MOOD_THROWBACK), searchQuery = "throwback hits 2000s"),
        )
    }
}

private data class MoodResult(
    val songs: List<SongItem>,
    val playlists: List<PlaylistSummary>,
    val sections: List<HomeShelf> = emptyList(),
    val continuation: String? = null,
)

data class BecauseYouListened(
    val seedTitle: String,
    val songs: List<SongItem>,
)

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Content(val feed: HomeFeed) : HomeUiState
    data class Error(val message: String) : HomeUiState
}

class HomeViewModel(
    private val discoveryRepository: MusicDiscoveryRepository,
    private val trackPlaybackLauncher: TrackPlaybackLauncher,
    private val libraryRepository: LibraryRepository? = null,
    private val downloadRepository: DownloadRepository? = null,
    private val radioRepository: RadioRepository? = null,
    private val homeFeedCache: HomeFeedCache? = null,
    private val preferencesRepository: UserPreferencesRepository? = null,
    private val authManager: YouTubeAuthManager? = null,
    private val accountLibraryRepository: AccountLibraryRepository? = null,
) : ViewModel() {

    /** Stations for the "Live radio" row (liked stations first). */
    /** null until the first list arrives, so Home can show a shimmer row instead of jumping. */
    val radioStations: StateFlow<List<RadioStation>?> =
        (radioRepository?.observeStations() ?: flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun playStation(station: RadioStation) {
        viewModelScope.launch { trackPlaybackLauncher.playRadio(station.toPlaybackTrack()) }
    }

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    val likedSongIds: StateFlow<Set<String>> =
        (libraryRepository?.observeLikedSongIds() ?: flowOf(emptySet()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val downloadedSongIds: StateFlow<Set<String>> =
        (downloadRepository?.observeCompletedDownloads()?.map { list -> list.map { it.song.id }.toSet() }
            ?: flowOf(emptySet()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val favoriteArtists: StateFlow<List<FavoriteArtist>> =
        (libraryRepository?.observeFavoriteArtists() ?: flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentSongs: StateFlow<List<SongItem>> =
        (libraryRepository?.observeListeningHistory(12) ?: flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Mood chips: YouTube Music's own when the home feed provides them, else the built-in list. */
    val moodChips: StateFlow<List<HomeMood>> = _uiState
        .map { state ->
            val chips = (state as? HomeUiState.Content)?.feed?.moodChips.orEmpty()
            if (chips.isEmpty()) {
                HomeMood.FALLBACK
            } else {
                chips.map { HomeMood(title = it.title, browseId = it.browseId, params = it.params) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeMood.FALLBACK)

    /** Null means "All" (no mood filter). */
    private val _selectedMood = MutableStateFlow<HomeMood?>(null)
    val selectedMood: StateFlow<HomeMood?> = _selectedMood.asStateFlow()

    private val _moodSongs = MutableStateFlow<List<SongItem>>(emptyList())
    val moodSongs: StateFlow<List<SongItem>> = _moodSongs.asStateFlow()

    private val _moodPlaylists = MutableStateFlow<List<PlaylistSummary>>(emptyList())
    val moodPlaylists: StateFlow<List<PlaylistSummary>> = _moodPlaylists.asStateFlow()

    private val _moodSections = MutableStateFlow<List<HomeShelf>>(emptyList())
    val moodSections: StateFlow<List<HomeShelf>> = _moodSections.asStateFlow()

    private val _moodContinuation = MutableStateFlow<String?>(null)
    val moodContinuation: StateFlow<String?> = _moodContinuation.asStateFlow()

    private val _isMoodLoadingMore = MutableStateFlow(false)
    val isMoodLoadingMore: StateFlow<Boolean> = _isMoodLoadingMore.asStateFlow()

    private val _isHomeLoadingMore = MutableStateFlow(false)
    val isHomeLoadingMore: StateFlow<Boolean> = _isHomeLoadingMore.asStateFlow()
    private val homeFeedMutex = kotlinx.coroutines.sync.Mutex()

    private val _isMoodLoading = MutableStateFlow(false)
    val isMoodLoading: StateFlow<Boolean> = _isMoodLoading.asStateFlow()

    private val moodCache = BoundedCache<String, MoodResult>(maxSize = 24)
    private val moodPaginator = CategoryPaginator(viewModelScope)

    /** YouTube Music "Moods & genres" sections. Empty until loaded (or if offline). */
    private val _browseSections = MutableStateFlow<List<BrowseCategorySection>>(emptyList())
    val browseSections: StateFlow<List<BrowseCategorySection>> = _browseSections.asStateFlow()

    private val _becauseYouListened = MutableStateFlow<BecauseYouListened?>(null)
    val becauseYouListened: StateFlow<BecauseYouListened?> = _becauseYouListened.asStateFlow()

    private val _playbackMessage = MutableStateFlow<String?>(null)
    val playbackMessage: StateFlow<String?> = _playbackMessage.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)

    /** True while a pull-to-refresh is running (the current feed stays on screen). */
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val accountSession: StateFlow<YouTubeAuthSession?> =
        (authManager?.session ?: flowOf(null))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), authManager?.session?.value)

    private val _fallbackAccountLibrary = MutableStateFlow<AccountLibraryData?>(null)
    val accountLibrary: StateFlow<AccountLibraryData?> =
        accountLibraryRepository?.accountLibrary ?: _fallbackAccountLibrary.asStateFlow()

    init {
        viewModelScope.launch {
            // Saved Home first (instant start, works offline), then fresh content behind it.
            homeFeedCache?.loadSections()?.takeIf { it.isNotEmpty() }?.let { saved ->
                if (_browseSections.value.isEmpty()) _browseSections.value = saved
            }
            homeFeedCache?.loadFeed()?.let { saved ->
                if (_uiState.value is HomeUiState.Loading) _uiState.value = HomeUiState.Content(saved)
            }
            refresh()
        }
        observeListeningSeed()
        observeContentLocale()
        observeAuthSession()
        viewModelScope.launch {
            accountLibrary.collectLatest { lib ->
                if (lib != null) {
                    val picks = (lib.historySongs + lib.likedSongs).take(2)
                    trackPlaybackLauncher.prewarmTracks(picks, limit = 2)
                }
            }
        }
    }

    private var refreshJob: kotlinx.coroutines.Job? = null

    /** Reload personalized Home shelves when Google sign-in state changes (AccountLibraryRepository handles account data). */
    private fun observeAuthSession() {
        val manager = authManager ?: return
        var lastCookie: String? = manager.session.value?.cookie
        viewModelScope.launch {
            manager.session
                .distinctUntilChangedBy { it?.cookie }
                .collectLatest { session ->
                    if (accountLibraryRepository == null) {
                        if (session != null) {
                            if (session.accountName.isBlank()) {
                                val profile = discoveryRepository.getAccountProfile()
                                if (profile is AppResult.Success) {
                                    manager.updateProfile(
                                        accountName = profile.data.name,
                                        accountHandle = profile.data.handle,
                                        avatarUrl = profile.data.avatarUrl,
                                        isPremium = profile.data.isPremium,
                                    )
                                }
                            }
                            when (val lib = discoveryRepository.getAccountLibrary()) {
                                is AppResult.Success -> _fallbackAccountLibrary.value = lib.data
                                is AppResult.Failure -> Unit
                            }
                        } else {
                            _fallbackAccountLibrary.value = null
                        }
                    }
                    val newCookie = session?.cookie
                    val isInitialRestore = lastCookie == null && newCookie != null && refreshJob?.isActive == true
                    lastCookie = newCookie
                    if (!isInitialRestore && newCookie != null) {
                        moodCache.clear()
                        refresh()
                    } else if (newCookie == null && !isInitialRestore) {
                        moodCache.clear()
                        _browseSections.value = emptyList()
                        refresh()
                    }
                }
        }
    }

    /** A new region or language in Settings means different charts and moods: reload Home. */
    private fun observeContentLocale() {
        val repo = preferencesRepository ?: return
        viewModelScope.launch {
            repo.preferences
                .map { it.contentRegion to it.contentLanguage }
                .distinctUntilChanged()
                .drop(1)
                .collect {
                    moodCache.clear()
                    _browseSections.value = emptyList()
                    refresh()
                    _selectedMood.value?.let(::selectMood)
                }
        }
    }

    private fun observeListeningSeed() {
        val history = libraryRepository?.observeListeningHistory(12) ?: return
        viewModelScope.launch {
            history
                .distinctUntilChanged { old, new -> old.firstOrNull()?.id == new.firstOrNull()?.id }
                .collectLatest { recent ->
                    val seed = recent.firstOrNull()
                    if (seed == null) {
                        _becauseYouListened.value = null
                        return@collectLatest
                    }
                    val artist = seed.artist.trim()
                    val artistIsUsable = artist.isNotBlank() &&
                        artist.lowercase() !in GENERIC_ARTIST_LABELS &&
                        !artist.lowercase().contains(" views")
                    val query = if (artistIsUsable) artist else seed.title
                    when (val res = discoveryRepository.search(query)) {
                        is AppResult.Success -> {
                            val seen = recent.map { it.id }.toSet() + seed.id
                            val picks = res.data.songs.filter { it.id !in seen }.take(12)
                            _becauseYouListened.value = if (picks.isEmpty()) {
                                null
                            } else {
                                BecauseYouListened(seedTitle = seed.title, songs = picks)
                            }
                        }
                        is AppResult.Failure -> Unit
                    }
                }
        }
    }

    fun playBecauseSong(song: SongItem) {
        viewModelScope.launch {
            val songs = _becauseYouListened.value?.songs.orEmpty()
            val error = trackPlaybackLauncher.playSongInList(song, songs)
            if (error != null) _playbackMessage.value = error.userMessage
        }
    }

    /**
     * Reloads the feed, mood chips and Moods & genres. A pull-to-refresh ([userInitiated]) keeps
     * the current feed visible and only shows the spinner; a failed pull shows a message instead
     * of replacing the page with an error.
     */
    fun refresh(userInitiated: Boolean = false) {
        if (_isRefreshing.value || (!userInitiated && refreshJob?.isActive == true)) return
        val hasContent = _uiState.value is HomeUiState.Content
        // Whenever something is on screen (fresh or saved), keep it while reloading.
        val keepContent = hasContent
        if (userInitiated && hasContent) _isRefreshing.value = true

        viewModelScope.launch {
            when (val res = discoveryRepository.getMoodsAndGenres()) {
                is AppResult.Success -> if (res.data.isNotEmpty()) {
                    _browseSections.value = res.data
                    homeFeedCache?.saveSections(res.data)
                }
                is AppResult.Failure -> Unit
            }
        }
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            if (!keepContent) _uiState.value = HomeUiState.Loading
            val accountRefreshJob = if (authManager?.isSignedIn == true) {
                launch {
                    if (accountLibraryRepository != null) {
                        accountLibraryRepository.refresh(refreshProfile = userInitiated)
                    } else {
                        val profile = discoveryRepository.getAccountProfile()
                        if (profile is AppResult.Success) {
                            authManager.updateProfile(
                                accountName = profile.data.name,
                                accountHandle = profile.data.handle,
                                avatarUrl = profile.data.avatarUrl,
                                isPremium = profile.data.isPremium,
                            )
                        }
                        when (val lib = discoveryRepository.getAccountLibrary()) {
                            is AppResult.Success -> _fallbackAccountLibrary.value = lib.data
                            is AppResult.Failure -> Unit
                        }
                    }
                }
            } else {
                null
            }
            when (val result = discoveryRepository.getHomeFeed()) {
                is AppResult.Success -> {
                    _uiState.value = HomeUiState.Content(result.data)
                    homeFeedCache?.saveFeed(result.data)
                }
                is AppResult.Failure -> if (keepContent) {
                    // Saved Home stays; only tell the user when they asked for the refresh.
                    if (userInitiated) _playbackMessage.value = SharedTexts.get(SharedText.MSG_COULDNT_REFRESH, result.error.userMessage)
                } else {
                    _uiState.value = HomeUiState.Error(result.error.userMessage)
                }
            }
            accountRefreshJob?.join()
            _isRefreshing.value = false
        }
        if (userInitiated) {
            // Fresh mood results too.
            moodCache.clear()
            _selectedMood.value?.let(::selectMood)
        }
    }

    fun loadMoreHomeFeed() {
        viewModelScope.launch {
            val token = homeFeedMutex.withLock {
                if (_isHomeLoadingMore.value) return@launch
                val content = _uiState.value as? HomeUiState.Content ?: return@launch
                val tok = content.feed.continuation ?: return@launch
                _isHomeLoadingMore.value = true
                tok
            }
            try {
                when (val res = discoveryRepository.getHomeFeedPage(token)) {
                    is AppResult.Success -> {
                        val content = _uiState.value as? HomeUiState.Content ?: return@launch
                        val existing = content.feed.shelves
                        val seenTitles = existing.map { it.title.lowercase() }.toHashSet()
                        val newShelves = res.data.shelves
                            .filter { seenTitles.add(it.title.lowercase()) }
                            .mapIndexed { idx, shelf ->
                                shelf.copy(id = "home_more_${existing.size + idx}")
                            }
                        val nextToken = res.data.continuation?.takeIf { it != token }
                        val updatedFeed = content.feed.copy(
                            shelves = existing + newShelves,
                            suggestedPlaylists = (content.feed.suggestedPlaylists + res.data.suggestedPlaylists).distinctBy { it.id },
                            recommendedSongs = (content.feed.recommendedSongs + res.data.recommendedSongs).distinctBy { it.id },
                            continuation = nextToken,
                        )
                        _uiState.value = HomeUiState.Content(updatedFeed)
                    }
                    is AppResult.Failure -> Unit
                }
            } finally {
                _isHomeLoadingMore.value = false
            }
        }
    }

    fun selectMood(mood: HomeMood?) {
        if (mood?.key == _selectedMood.value?.key) return
        moodPaginator.reset()
        _selectedMood.value = mood
        if (mood == null) {
            _moodSongs.value = emptyList()
            _moodPlaylists.value = emptyList()
            _moodSections.value = emptyList()
            _moodContinuation.value = null
            _isMoodLoadingMore.value = false
            _isMoodLoading.value = false
            return
        }
        moodCache[mood.key]?.let { cached ->
            _moodSongs.value = cached.songs
            _moodPlaylists.value = cached.playlists
            _moodSections.value = cached.sections
            _moodContinuation.value = cached.continuation
            _isMoodLoadingMore.value = false
            _isMoodLoading.value = false
            return
        }
        moodPaginator.launchLoad(
            onStart = {
                _moodSongs.value = emptyList()
                _moodPlaylists.value = emptyList()
                _moodSections.value = emptyList()
                _moodContinuation.value = null
                _isMoodLoadingMore.value = false
                _isMoodLoading.value = true
            },
            fetch = {
                if (mood.browseId != null) {
                    discoveryRepository.getCategoryPage(mood.browseId, mood.params, mood.title)
                } else {
                    discoveryRepository.getCategoryPage(browseId = null, params = null, title = mood.searchQuery ?: mood.title)
                }
            },
            onSuccess = { page ->
                if (_selectedMood.value?.key != mood.key) return@launchLoad
                val result = MoodResult(
                    songs = page.songs,
                    playlists = page.playlists,
                    sections = CategorySectionMerger.buildShelves(page, keyPrefix = "mood_${mood.key}_sec", offset = 0),
                    continuation = page.continuation,
                )
                moodCache[mood.key] = result
                _moodSongs.value = result.songs
                _moodPlaylists.value = result.playlists
                _moodSections.value = result.sections
                _moodContinuation.value = result.continuation
            },
            onFinally = {
                if (_selectedMood.value?.key == mood.key) _isMoodLoading.value = false
            },
        )
    }

    fun loadMoreMood() {
        val mood = _selectedMood.value ?: return
        moodPaginator.launchLoadMore(
            canStart = { _selectedMood.value?.key == mood.key && _moodContinuation.value != null },
            onStart = { _isMoodLoadingMore.value = true },
            fetch = {
                val token = _moodContinuation.value
                discoveryRepository.getCategoryPage(
                    browseId = mood.browseId,
                    params = mood.params,
                    title = mood.browseId?.let { mood.title } ?: (mood.searchQuery ?: mood.title),
                    continuation = token,
                )
            },
            onSuccess = { page ->
                if (_selectedMood.value?.key != mood.key) return@launchLoadMore
                val token = _moodContinuation.value
                val newSections = CategorySectionMerger.buildShelves(
                    page = page,
                    keyPrefix = "mood_${mood.key}_sec",
                    offset = _moodSections.value.size,
                )
                val mergedSections = CategorySectionMerger.mergeShelves(_moodSections.value, newSections)
                val mergedSongs = (_moodSongs.value + page.songs).distinctBy { it.id }
                val mergedPlaylists = (_moodPlaylists.value + page.playlists).distinctBy { it.id }
                val nextToken = page.continuation?.takeIf { it != token }
                val updated = MoodResult(
                    songs = mergedSongs,
                    playlists = mergedPlaylists,
                    sections = mergedSections,
                    continuation = nextToken,
                )
                moodCache[mood.key] = updated
                _moodSongs.value = mergedSongs
                _moodPlaylists.value = mergedPlaylists
                _moodSections.value = mergedSections
                _moodContinuation.value = nextToken
            },
            onFinally = {
                if (_selectedMood.value?.key == mood.key) _isMoodLoadingMore.value = false
            },
        )
    }

    fun playRecentSong(song: SongItem) {
        viewModelScope.launch {
            val error = trackPlaybackLauncher.playSongInList(song, recentSongs.value)
            if (error != null) _playbackMessage.value = error.userMessage
        }
    }

    fun playSong(song: SongItem) {
        viewModelScope.launch {
            val contextSongs = if (_selectedMood.value != null && _moodSongs.value.isNotEmpty()) {
                _moodSongs.value
            } else {
                val feed = (_uiState.value as? HomeUiState.Content)?.feed
                buildList {
                    feed?.shelves?.forEach { addAll(it.songs) }
                    feed?.recommendedSongs?.let { addAll(it) }
                }.distinctBy { it.id }
            }
            val error = trackPlaybackLauncher.playSongInList(song, contextSongs)
            if (error != null) _playbackMessage.value = error.userMessage
        }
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
        val GENERIC_ARTIST_LABELS = setOf("song", "video", "single", "album", "ep")
    }
}
