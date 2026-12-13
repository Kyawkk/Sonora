package com.kyawzinlinn.sonora.ui

import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import com.kyawzinlinn.sonora.navigation.DeepLinkParser
import com.kyawzinlinn.sonora.navigation.ParsedExternalIntent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UpdatePrompt(val release: ReleaseInfo, val currentVersion: String)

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

    fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        // Tapped the media notification / lock-screen player: show Now Playing.
        if (intent.getBooleanExtra(EXTRA_OPEN_NOW_PLAYING, false)) {
            intent.removeExtra(EXTRA_OPEN_NOW_PLAYING)
            _openNowPlayingRequest.value = true
            return
        }
        val parsed = when (intent.action) {
            Intent.ACTION_VIEW -> DeepLinkParser.parseUri(intent.dataString)
            Intent.ACTION_SEND -> DeepLinkParser.parseSharedText(intent.getStringExtra(Intent.EXTRA_TEXT))
            else -> null
        } ?: return

        when (parsed) {
            is ParsedExternalIntent.OpenPlaylist -> {
                // Open the playlist page and start playing it right away.
                parsed.startVideoId?.let { discoveryRepository?.rememberPlaylistStart(parsed.playlistId, it) }
                playSharedPlaylist(parsed.playlistId, parsed.startVideoId)
            }
            is ParsedExternalIntent.OpenArtist -> {
                _pendingArtistRoute.value = parsed.artistId
            }
            is ParsedExternalIntent.PlayVideo -> {
                val launcher = trackPlaybackLauncher ?: return
                viewModelScope.launch {
                    // Real title/artist/cover + radio queued after it, then show the player.
                    if (launcher.playFromVideoId(parsed.videoId) == null) {
                        _openNowPlayingRequest.value = true
                    }
                }
            }
        }
    }

    private fun playSharedPlaylist(playlistId: String, startVideoId: String?) {
        val repo = discoveryRepository ?: return
        val launcher = trackPlaybackLauncher ?: return
        viewModelScope.launch {
            // YouTube Music playlists have a page with the full track list. Regular YouTube
            // playlists and mixes often don't, so fall back to the player's own queue for them.
            var songs = (repo.getPlaylistDetail(playlistId) as? AppResult.Success)?.data?.songs.orEmpty()
            if (songs.isEmpty()) {
                songs = (repo.getPlaylistQueue(playlistId, startVideoId) as? AppResult.Success)?.data.orEmpty()
            }
            if (songs.isEmpty()) {
                _pendingPlaylistRoute.value = playlistId
                return@launch
            }
            // Hand the same songs to the playlist page so it never opens empty while they play.
            repo.rememberPlaylistSongs(playlistId, songs)
            _pendingPlaylistRoute.value = playlistId
            val start = startVideoId
                ?.let { id -> songs.indexOfFirst { it.id == id } }
                ?.takeIf { it >= 0 }
                ?: 0
            launcher.playPlaylistSongs(songs, start)
        }
    }

    private val _openNowPlayingRequest = MutableStateFlow(false)

    /** Set when a shared song link starts playing, so the app opens Now Playing. */
    val openNowPlayingRequest: StateFlow<Boolean> = _openNowPlayingRequest.asStateFlow()

    fun consumeOpenNowPlayingRequest() {
        _openNowPlayingRequest.value = false
    }

    fun consumePendingPlaylistRoute() {
        _pendingPlaylistRoute.value = null
    }

    fun openArtistByName(artistName: String, onUnavailable: () -> Unit = {}) {
        val repo = discoveryRepository ?: return onUnavailable()
        val trimmed = artistName.trim()
        if (trimmed.isEmpty()) {
            onUnavailable()
            return
        }
        viewModelScope.launch {
            when (val res = repo.search(trimmed)) {
                is AppResult.Success -> {
                    val match = res.data.artists.firstOrNull {
                        it.name.equals(trimmed, ignoreCase = true)
                    } ?: res.data.artists.firstOrNull()
                    if (match != null) {
                        _pendingArtistRoute.value = match.id
                    } else {
                        onUnavailable()
                    }
                }
                is AppResult.Failure -> onUnavailable()
            }
        }
    }

    fun consumePendingArtistRoute() {
        _pendingArtistRoute.value = null
    }
}

private const val EXTRA_OPEN_NOW_PLAYING = "com.kyawzinlinn.sonora.OPEN_NOW_PLAYING"
