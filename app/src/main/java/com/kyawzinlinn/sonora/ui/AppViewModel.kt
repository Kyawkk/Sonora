package com.kyawzinlinn.sonora.ui

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kyawzinlinn.sonora.data.importexport.PlaylistImportManager
import com.kyawzinlinn.sonora.data.preferences.AppPreferences
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.data.update.ApkDownloadState
import com.kyawzinlinn.sonora.data.update.ReleaseInfo
import com.kyawzinlinn.sonora.data.update.UpdateRepository
import com.kyawzinlinn.sonora.data.update.UpdateState
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import com.kyawzinlinn.sonora.link.ExternalLink
import com.kyawzinlinn.sonora.link.ExternalLinkParser
import com.kyawzinlinn.sonora.navigation.DeepLinkParser
import com.kyawzinlinn.sonora.navigation.ParsedExternalIntent
import org.koin.mp.KoinPlatform
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UpdatePrompt(val release: ReleaseInfo, val currentVersion: String)

/** A song someone shared with the app; shown for the listener to play or queue, never started on its own. */
data class SharedSongPrompt(
    val song: com.kyawzinlinn.sonora.domain.model.SongItem,
    /** Songs that follow it (its YouTube Music radio), played after it if the listener chooses Play. */
    val upNext: List<com.kyawzinlinn.sonora.domain.model.SongItem> = emptyList(),
)

@HiltViewModel
class AppViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val trackPlaybackLauncher: TrackPlaybackLauncher? = null,
    private val discoveryRepository: MusicDiscoveryRepository? = null,
    private val updateRepository: UpdateRepository? = null,
) : ViewModel() {

    init {
        // At most one GitHub request per day, and only when the user left auto-check on.
        updateRepository?.let { repo -> viewModelScope.launch { repo.maybeAutoCheck() } }
    }

    val appPreferences: StateFlow<AppPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppPreferences(),
        )

    private val dismissedUpdate = MutableStateFlow<String?>(null)

    /** The user tapped "I understand" on the first-launch notice. */
    fun acceptDisclaimer() {
        viewModelScope.launch { preferencesRepository.setDisclaimerAccepted(true) }
    }

    /** A newer release to offer right after launch; null when there is nothing to show. */
    val updatePrompt: StateFlow<UpdatePrompt?> = combine(
        updateRepository?.state ?: flowOf(UpdateState()),
        appPreferences,
        dismissedUpdate,
    ) { update, prefs, dismissed ->
        val latest = update.latest
        if (
            latest != null && update.updateAvailable && prefs.autoCheckUpdates &&
            latest.version != prefs.skippedUpdateVersion && latest.version != dismissed
        ) {
            UpdatePrompt(latest, update.currentVersion)
        } else {
            null
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val apkState: StateFlow<ApkDownloadState> = (updateRepository?.apkState ?: flowOf(ApkDownloadState.Idle))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ApkDownloadState.Idle)

    fun downloadUpdate(release: ReleaseInfo) { updateRepository?.downloadApk(release) }

    fun cancelUpdateDownload() { updateRepository?.cancelDownload() }

    fun installUpdateIntent(): Intent? =
        (apkState.value as? ApkDownloadState.Ready)?.let { updateRepository?.installIntent(it.file) }

    /** "Later": hide for this launch only. */
    fun dismissUpdatePrompt() {
        dismissedUpdate.value = updatePrompt.value?.release?.version
    }

    /** "Skip this version": don't offer this release again. */
    fun skipUpdatePrompt() {
        val version = updatePrompt.value?.release?.version ?: return
        viewModelScope.launch { preferencesRepository.setSkippedUpdateVersion(version) }
    }

    private val _pendingPlaylistRoute = MutableStateFlow<String?>(null)
    val pendingPlaylistRoute: StateFlow<String?> = _pendingPlaylistRoute.asStateFlow()

    private val _pendingArtistRoute = MutableStateFlow<String?>(null)
    val pendingArtistRoute: StateFlow<String?> = _pendingArtistRoute.asStateFlow()

    private val _pendingCategoryRoute = MutableStateFlow<String?>(null)
    val pendingCategoryRoute: StateFlow<String?> = _pendingCategoryRoute.asStateFlow()

    fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        // Tapped the media notification / lock-screen player: show Now Playing.
        if (intent.getBooleanExtra(EXTRA_OPEN_NOW_PLAYING, false)) {
            intent.removeExtra(EXTRA_OPEN_NOW_PLAYING)
            _openNowPlayingRequest.value = true
            return
        }
        val rawText = when (intent.action) {
            Intent.ACTION_VIEW -> intent.dataString
            Intent.ACTION_SEND -> intent.getStringExtra(Intent.EXTRA_TEXT)
            else -> null
        }
        val externalLink = ExternalLinkParser.parseSharedText(rawText)
        if (externalLink is ExternalLink.ImportPlaylistPayload) {
            KoinPlatform.getKoin().getOrNull<PlaylistImportManager>()?.importExternalPayload(externalLink.payload) { playlistId, _ ->
                if (playlistId != null) _pendingPlaylistRoute.value = playlistId
            }
            return
        }
        if (externalLink is ExternalLink.ImportWifiPlaylist) {
            KoinPlatform.getKoin().getOrNull<PlaylistImportManager>()?.importExternalWifiUrl(externalLink.url) { playlistId, _ ->
                if (playlistId != null) _pendingPlaylistRoute.value = playlistId
            }
            return
        }
        if (externalLink is ExternalLink.OpenArtist) {
            _pendingArtistRoute.value = externalLink.artistId
            return
        }
        if (externalLink is ExternalLink.PlayTikTok) {
            val launcher = trackPlaybackLauncher ?: return
            viewModelScope.launch {
                val error = launcher.playFromTikTokUrl(externalLink.url)
                if (error == null) {
                    _openNowPlayingRequest.value = true
                }
            }
            return
        }

        val parsed = when (intent.action) {
            Intent.ACTION_VIEW -> DeepLinkParser.parseUri(intent.dataString)
            Intent.ACTION_SEND -> DeepLinkParser.parseSharedText(intent.getStringExtra(Intent.EXTRA_TEXT))
            else -> null
        } ?: return

        when (parsed) {
            is ParsedExternalIntent.OpenPlaylist -> {
                // Open the playlist page and let the listener choose what to play.
                parsed.startVideoId?.let { discoveryRepository?.rememberPlaylistStart(parsed.playlistId, it) }
                openSharedPlaylist(parsed.playlistId, parsed.startVideoId)
            }
            is ParsedExternalIntent.OpenArtist -> {
                _pendingArtistRoute.value = parsed.artistId
            }
            is ParsedExternalIntent.PlayVideo -> showSharedSong(parsed.videoId)
        }
    }

    private val _sharedSong = MutableStateFlow<SharedSongPrompt?>(null)

    /** The song a shared link points at, waiting for the listener to play it, queue it or dismiss it. */
    val sharedSong: StateFlow<SharedSongPrompt?> = _sharedSong.asStateFlow()

    private fun showSharedSong(videoId: String) {
        val repo = discoveryRepository ?: return
        // Show it straight away with the cover YouTube serves for any video, then fill in the real details.
        _sharedSong.value = SharedSongPrompt(
            song = com.kyawzinlinn.sonora.domain.model.SongItem(
                id = videoId,
                title = "YouTube Video",
                artist = "YouTube",
                artworkUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
            ),
        )
        viewModelScope.launch {
            val radio = (repo.getRadio(videoId) as? AppResult.Success)?.data.orEmpty()
            val seed = radio.firstOrNull { it.id == videoId } ?: return@launch
            // Dismissed, or replaced by another shared song, while the lookup ran.
            if (_sharedSong.value?.song?.id != videoId) return@launch
            val sourcedSeed = seed.copy(
                artist = if (seed.artist.isNotBlank()) "YouTube • ${seed.artist}" else "YouTube",
            )
            _sharedSong.value = SharedSongPrompt(sourcedSeed, radio.filterNot { it.id == videoId })
        }
    }

    fun dismissSharedSong() {
        _sharedSong.value = null
    }

    fun playSharedSong() {
        val prompt = _sharedSong.value ?: return
        val launcher = trackPlaybackLauncher ?: return
        _sharedSong.value = null
        viewModelScope.launch {
            val error = if (prompt.upNext.isEmpty()) {
                launcher.playSong(prompt.song)
            } else {
                launcher.playPlaylistSongs(listOf(prompt.song) + prompt.upNext, 0)
            }
            if (error == null) _openNowPlayingRequest.value = true
        }
    }

    fun queueSharedSong() {
        val prompt = _sharedSong.value ?: return
        val launcher = trackPlaybackLauncher ?: return
        _sharedSong.value = null
        viewModelScope.launch { launcher.addToQueue(prompt.song) }
    }

    private fun openSharedPlaylist(playlistId: String, startVideoId: String?) {
        val repo = discoveryRepository ?: return
        viewModelScope.launch {
            // YouTube Music playlists have a page with the full track list. Regular YouTube
            // playlists and mixes often don't, so fall back to the player's own queue for them.
            var songs = (repo.getPlaylistDetail(playlistId) as? AppResult.Success)?.data?.songs.orEmpty()
            if (songs.isEmpty()) {
                songs = (repo.getPlaylistQueue(playlistId, startVideoId) as? AppResult.Success)?.data.orEmpty()
            }
            // Hand the same songs to the playlist page so it never opens empty. Nothing plays until
            // the listener taps a song or Play.
            if (songs.isNotEmpty()) repo.rememberPlaylistSongs(playlistId, songs)
            _pendingPlaylistRoute.value = playlistId
        }
    }

    private val _openNowPlayingRequest = MutableStateFlow(false)

    /** Set when a shared song link starts playing, so the app opens Now Playing. */
    val openNowPlayingRequest: StateFlow<Boolean> = _openNowPlayingRequest.asStateFlow()

    fun requestOpenNowPlaying() {
        _openNowPlayingRequest.value = true
    }

    fun consumeOpenNowPlayingRequest() {
        _openNowPlayingRequest.value = false
    }

    fun consumePendingPlaylistRoute() {
        _pendingPlaylistRoute.value = null
    }

    /**
     * "Go to artist" for the song that is playing. The artist id travels with the song; if it does
     * not (older queue entries), the song's own YouTube Music entry is asked for it. Only when both
     * fail is the artist looked up by name, and a name search never opens an artist that does not
     * match the name.
     */
    fun openArtistForTrack(
        trackId: String,
        artistName: String,
        artistId: String?,
        onUnavailable: () -> Unit = {},
    ) {
        artistId?.takeIf { it.isNotBlank() }?.let {
            _pendingArtistRoute.value = it
            return
        }
        val repo = discoveryRepository ?: return onUnavailable()
        viewModelScope.launch {
            if (VIDEO_ID_REGEX.matches(trackId)) {
                val fromSong = (repo.getRadio(trackId) as? AppResult.Success)?.data
                    ?.firstOrNull { it.id == trackId }?.artistId
                if (!fromSong.isNullOrBlank()) {
                    _pendingArtistRoute.value = fromSong
                    return@launch
                }
            }
            openArtistByName(artistName, onUnavailable)
        }
    }

    fun openArtistByName(artistName: String, onUnavailable: () -> Unit = {}) {
        val repo = discoveryRepository ?: return onUnavailable()
        val full = artistName.trim()
            .removePrefix("TikTok • ")
            .removePrefix("YouTube • ")
            .trim()
        if (full.isEmpty() || full.equals("TikTok", ignoreCase = true) || full.equals("YouTube", ignoreCase = true)) {
            onUnavailable()
            return
        }
        // "A, B & C" or "A feat. B": the first name is the main artist.
        val primary = full.split(Regex("""\s*(,|&|;|\bfeat\.?\b|\bft\.?\b|\bx\b)\s*""", RegexOption.IGNORE_CASE))
            .firstOrNull { it.isNotBlank() }?.trim()?.removePrefix("@") ?: full
        viewModelScope.launch {
            for (name in listOf(full, primary, primary.removePrefix("@")).distinct()) {
                val topArtists = (repo.search(name) as? AppResult.Success)?.data?.artists.orEmpty()
                val artists = topArtists.ifEmpty {
                    (repo.searchCategory(name, com.kyawzinlinn.sonora.domain.repository.SearchFilter.ARTISTS) as? AppResult.Success)
                        ?.data?.results?.artists.orEmpty()
                }
                val match = artists.firstOrNull { it.name.equals(name, ignoreCase = true) }
                    ?: artists.firstOrNull {
                        it.name.contains(name, ignoreCase = true) || name.contains(it.name, ignoreCase = true)
                    }
                    ?: artists.firstOrNull()
                if (match != null) {
                    _pendingArtistRoute.value = match.id
                    return@launch
                }
            }
            // No dedicated YouTube Music artist channel (e.g. TikTok creator or lyric channel):
            // open a paginated discovery page for that creator/channel instead of failing.
            _pendingCategoryRoute.value = primary
        }
    }

    fun consumePendingArtistRoute() {
        _pendingArtistRoute.value = null
    }

    fun consumePendingCategoryRoute() {
        _pendingCategoryRoute.value = null
    }
}

private val VIDEO_ID_REGEX = Regex("^[A-Za-z0-9_-]{11}$")

private const val EXTRA_OPEN_NOW_PLAYING = "com.kyawzinlinn.sonora.OPEN_NOW_PLAYING"
