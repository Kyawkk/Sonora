package com.kyawzinlinn.sonora.feature.home

import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.common.AppText
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.PlaylistSummary
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.BrowseCategorySection
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.FavoriteArtist
import com.kyawzinlinn.sonora.domain.repository.HomeFeed
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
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
            HomeMood(AppText.get(R.string.mood_focus), searchQuery = "focus study ambient instrumental"),
            HomeMood(AppText.get(R.string.mood_workout), searchQuery = "workout gym energy hits"),
            HomeMood(AppText.get(R.string.mood_chill), searchQuery = "chill lo-fi acoustic"),
            HomeMood(AppText.get(R.string.mood_party), searchQuery = "party dance club hits"),
            HomeMood(AppText.get(R.string.mood_romance), searchQuery = "romantic love songs"),
            HomeMood(AppText.get(R.string.mood_pop), searchQuery = "pop hits"),
            HomeMood(AppText.get(R.string.mood_hip_hop), searchQuery = "hip hop rap hits"),
            HomeMood(AppText.get(R.string.mood_rnb), searchQuery = "r&b soul hits"),
            HomeMood(AppText.get(R.string.mood_rock), searchQuery = "rock classics"),
            HomeMood(AppText.get(R.string.mood_lofi), searchQuery = "lofi beats"),
            HomeMood(AppText.get(R.string.mood_jazz), searchQuery = "jazz classics"),
            HomeMood(AppText.get(R.string.mood_sleep), searchQuery = "sleep calm relaxing music"),
            HomeMood(AppText.get(R.string.mood_throwback), searchQuery = "throwback hits 2000s"),
        )
    }
}

private data class MoodResult(
    val songs: List<SongItem>,
    val playlists: List<PlaylistSummary>,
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

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val discoveryRepository: MusicDiscoveryRepository,
    private val trackPlaybackLauncher: TrackPlaybackLauncher,
    private val libraryRepository: LibraryRepository? = null,
    private val downloadRepository: DownloadRepository? = null,
    private val radioRepository: RadioRepository? = null,
    private val homeFeedCache: HomeFeedCache? = null,
    private val preferencesRepository: UserPreferencesRepository? = null,
    private val session: com.kyawzinlinn.sonora.data.account.YouTubeMusicSession? = null,
) : ViewModel() {

    /** Stations for the "Live radio" row (liked stations first). */
    /** null until the first list arrives, so Home can show a shimmer row instead of jumping. */
    val radioStations: StateFlow<List<RadioStation>?> =
        (radioRepository?.observeStations() ?: flowOf(emptyList()))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun playStation(station: RadioStation) {
        viewModelScope.launch { trackPlaybackLauncher.playRadio(station.toPlaybackTrack()) }
    }

    /** The signed-in YouTube Music account, shown at the top right of Home. */
    val accountState: StateFlow<com.kyawzinlinn.sonora.data.account.AccountState> =
        session?.state ?: MutableStateFlow(com.kyawzinlinn.sonora.data.account.AccountState())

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

    private val _isMoodLoading = MutableStateFlow(false)
    val isMoodLoading: StateFlow<Boolean> = _isMoodLoading.asStateFlow()

    private val moodCache = mutableMapOf<String, MoodResult>()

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
        observeAccount()
    }

    /** Signing in or out means a different Home: drop the saved one and reload. */
    private fun observeAccount() {
        val account = session ?: return
        viewModelScope.launch {
            account.state
                .map { it.signedIn }
                .distinctUntilChanged()
                .drop(1)
                .collect {
                    homeFeedCache?.clear()
                    moodCache.clear()
                    _browseSections.value = emptyList()
                    refresh()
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
        if (_isRefreshing.value) return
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
        viewModelScope.launch {
            if (!keepContent) _uiState.value = HomeUiState.Loading
            when (val result = discoveryRepository.getHomeFeed()) {
                is AppResult.Success -> {
                    _uiState.value = HomeUiState.Content(result.data)
                    homeFeedCache?.saveFeed(result.data)
                }
                is AppResult.Failure -> if (keepContent) {
                    // Saved Home stays; only tell the user when they asked for the refresh.
                    if (userInitiated) _playbackMessage.value = AppText.get(R.string.msg_couldnt_refresh, result.error.userMessage)
                } else {
                    _uiState.value = HomeUiState.Error(result.error.userMessage)
                }
            }
            _isRefreshing.value = false
        }
        if (userInitiated) {
            // Fresh mood results too.
            moodCache.clear()
            _selectedMood.value?.let(::selectMood)
        }
    }

    fun selectMood(mood: HomeMood?) {
        _selectedMood.value = mood
        if (mood == null) {
            _moodSongs.value = emptyList()
            _moodPlaylists.value = emptyList()
            _isMoodLoading.value = false
            return
        }
        moodCache[mood.key]?.let { cached ->
            _moodSongs.value = cached.songs
            _moodPlaylists.value = cached.playlists
            _isMoodLoading.value = false
            return
        }
        _moodSongs.value = emptyList()
        _moodPlaylists.value = emptyList()
        _isMoodLoading.value = true
        viewModelScope.launch {
            val result: MoodResult? = if (mood.browseId != null) {
                when (val res = discoveryRepository.getCategoryPage(mood.browseId, mood.params, mood.title)) {
                    is AppResult.Success -> MoodResult(res.data.songs.take(15), res.data.playlists.take(20))
                    is AppResult.Failure -> null
                }
            } else {
                when (val res = discoveryRepository.search(mood.searchQuery ?: mood.title)) {
                    is AppResult.Success -> MoodResult(res.data.songs.take(15), res.data.playlists.take(20))
                    is AppResult.Failure -> null
                }
            }
            if (result != null) {
                moodCache[mood.key] = result
                if (_selectedMood.value?.key == mood.key) {
                    _moodSongs.value = result.songs
                    _moodPlaylists.value = result.playlists
                }
            }
            if (_selectedMood.value?.key == mood.key) _isMoodLoading.value = false
        }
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

    private companion object {
        val GENERIC_ARTIST_LABELS = setOf("song", "video", "single", "album", "ep")
    }
}
