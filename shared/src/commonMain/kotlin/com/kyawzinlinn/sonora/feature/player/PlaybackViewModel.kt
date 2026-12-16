package com.kyawzinlinn.sonora.feature.player

import com.kyawzinlinn.sonora.common.localPathToFileUri
import com.kyawzinlinn.sonora.common.runCatchingCancellable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kyawzinlinn.sonora.data.lyrics.LyricsRepository
import com.kyawzinlinn.sonora.data.preferences.PlaybackStateStore
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.data.local.entity.DownloadStatus
import com.kyawzinlinn.sonora.domain.repository.DownloadItem
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.playback.NowPlayingWidgetSync
import com.kyawzinlinn.sonora.playback.PlaybackController
import com.kyawzinlinn.sonora.playback.VolumeNormalizer
import com.kyawzinlinn.sonora.playback.model.PlaybackPosition
import com.kyawzinlinn.sonora.playback.model.PlaybackSnapshot
import com.kyawzinlinn.sonora.playback.model.PlaybackTrack
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

@OptIn(FlowPreview::class)
class PlaybackViewModel(
    private val playbackController: PlaybackController,
    private val lyricsRepository: LyricsRepository? = null,
    private val libraryRepository: LibraryRepository? = null,
    private val volumeNormalizer: VolumeNormalizer? = null,
    private val widgetSync: NowPlayingWidgetSync? = null,
    private val playbackStateStore: PlaybackStateStore? = null,
    private val trackPlaybackLauncher: TrackPlaybackLauncher? = null,
    private val userPreferencesRepository: UserPreferencesRepository? = null,
    private val downloadRepository: DownloadRepository? = null,
) : ViewModel() {

    /** Playlist songs waiting to be loaded into the player; shown after the loaded Up next songs. */
    val upcoming: StateFlow<List<SongItem>> =
        trackPlaybackLauncher?.upcoming ?: MutableStateFlow(emptyList<SongItem>()).asStateFlow()

    fun playUpcoming(position: Int) {
        viewModelScope.launch { trackPlaybackLauncher?.playUpcoming(position) }
    }

    fun removeUpcoming(position: Int) {
        viewModelScope.launch { trackPlaybackLauncher?.removeUpcoming(position) }
    }

    fun moveUpcoming(fromPosition: Int, toPosition: Int) {
        viewModelScope.launch { trackPlaybackLauncher?.moveUpcoming(fromPosition, toPosition) }
    }

    /** "Clear" in Up next: the waiting playlist songs and the songs already loaded after the current one. */
    fun clearUpNext() {
        viewModelScope.launch {
            // Clear the waiting list first so the loader doesn't refill as loaded songs are removed.
            trackPlaybackLauncher?.clearUpcoming()
            val snap = playbackController.snapshot.value
            for (i in snap.queue.lastIndex downTo snap.currentIndex + 1) {
                playbackController.removeFromQueue(i)
            }
        }
    }

    private var lastObservedPositionMs: Long = 0L

    val snapshot: StateFlow<PlaybackSnapshot> = playbackController.snapshot
    val positionFlow: Flow<PlaybackPosition> = playbackController.positionFlow

    val isCurrentTrackLiked: StateFlow<Boolean> = combine(
        snapshot,
        libraryRepository?.observeLikedSongIds() ?: flowOf(emptySet()),
    ) { snap, likedIds ->
        snap.currentTrack?.id?.let { it in likedIds } == true
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Download progress of the playing song; null when it was never downloaded. */
    val currentDownload: StateFlow<DownloadItem?> = combine(
        snapshot,
        downloadRepository?.observeDownloads() ?: flowOf(emptyList()),
    ) { snap, downloads ->
        val id = snap.currentTrack?.id
        downloads.firstOrNull { it.song.id == id && it.status != DownloadStatus.CANCELLED }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Saves the playing song for offline listening. */
    fun downloadCurrentTrack() {
        val track = snapshot.value.currentTrack ?: return
        if (track.isLiveStream) return
        viewModelScope.launch {
            downloadRepository?.enqueueDownload(
                SongItem(
                    id = track.id,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    artworkUrl = track.artworkUrl,
                    durationMs = track.durationMs,
                ),
            )
        }
    }

    private val _lyricsState = MutableStateFlow<LyricsUiState>(LyricsUiState.Empty)
    val lyricsState: StateFlow<LyricsUiState> = _lyricsState.asStateFlow()

    /** The lookup for the song that is playing now; a new song cancels the old lookup. */
    private var lyricsJob: Job? = null

    private fun startLyricsLoad(track: PlaybackTrack?) {
        lyricsJob?.cancel()
        if (track == null) {
            _lyricsState.value = LyricsUiState.Empty
            return
        }
        // Never keep showing the previous song's lyrics while the new ones load.
        _lyricsState.value = LyricsUiState.Loading
        lyricsJob = viewModelScope.launch {
            loadLyricsFor(track.title, track.artist, track.durationMs, track.id)
        }
    }

    init {
        snapshot
            .distinctUntilChangedBy { it.currentTrack?.id }
            .onEach { snap -> startLyricsLoad(snap.currentTrack) }
            .launchIn(viewModelScope)

        if (widgetSync != null) {
            combine(snapshot, isCurrentTrackLiked) { snap, liked -> snap to liked }
                .distinctUntilChanged { a, b ->
                    a.first.currentTrack?.id == b.first.currentTrack?.id &&
                        a.first.isPlaying == b.first.isPlaying &&
                        a.second == b.second
                }
                .onEach { (snap, liked) ->
                    widgetSync.sync(snap, liked)
                }
                .launchIn(viewModelScope)
        }

        if (playbackStateStore != null) {
            viewModelScope.launch {
                val resume = runCatchingCancellable {
                    userPreferencesRepository?.preferences?.first()?.resumeLastSession
                }.getOrNull() ?: true
                if (resume && snapshot.value.queue.isEmpty()) {
                    val saved = playbackStateStore.load()
                    if (saved != null && snapshot.value.queue.isEmpty()) {
                        // A song downloaded since it was saved (or whose saved stream link has expired) plays
                        // from the file on the device: no network, no wait.
                        val tracks = saved.queue.map { it.toPlaybackTrack() }.map { track ->
                            if (track.isLiveStream || track.id.startsWith("local:")) return@map track
                            val path = runCatchingCancellable { downloadRepository?.getCompletedLocalPath(track.id) }.getOrNull()
                            if (path.isNullOrBlank()) track else track.copy(mediaUri = localPathToFileUri(path), isLocal = true)
                        }
                        playbackController.restoreQueue(
                            tracks = tracks,
                            startIndex = saved.currentIndex,
                            positionMs = saved.positionMs,
                        )
                    }
                }
            }

            positionFlow
                .onEach { pos -> lastObservedPositionMs = pos.positionMs }
                .sample(5_000L)
                .onEach { pos ->
                    val snap = snapshot.value
                    if (snap.queue.isNotEmpty() && snap.isPlaying) {
                        playbackStateStore.save(snap.queue, snap.currentIndex, pos.positionMs)
                    }
                }
                .launchIn(viewModelScope)

            snapshot
                .distinctUntilChanged { a, b ->
                    a.currentIndex == b.currentIndex &&
                        a.currentTrack?.id == b.currentTrack?.id &&
                        a.queue.size == b.queue.size
                }
                .debounce(800L)
                .onEach { snap ->
                    if (snap.queue.isNotEmpty()) {
                        playbackStateStore.save(snap.queue, snap.currentIndex, lastObservedPositionMs)
                    }
                }
                .launchIn(viewModelScope)
        }
    }

    fun retryLyrics() {
        startLyricsLoad(snapshot.value.currentTrack ?: return)
    }

    private suspend fun loadLyricsFor(title: String, artist: String, durationMs: Long, videoId: String? = null) {
        val repo = lyricsRepository ?: return
        _lyricsState.value = LyricsUiState.Loading
        val res = repo.fetchLyrics(title, artist, durationMs, videoId)
        // The song may have changed while we waited: drop a stale answer.
        if (videoId != null && snapshot.value.currentTrack?.id != videoId) return
        when (res) {
            is AppResult.Success -> {
                val lyrics = res.data
                _lyricsState.value = if (lyrics == null) {
                    LyricsUiState.Empty
                } else {
                    LyricsUiState.Content(lyrics)
                }
            }
            is AppResult.Failure -> {
                _lyricsState.value = LyricsUiState.Error(res.error.userMessage)
            }
        }
    }

    fun togglePlayPause() = playbackController.togglePlayPause()
    fun seekTo(positionMs: Long) = playbackController.seekTo(positionMs)
    fun skipToNext() = playbackController.skipToNext()
    fun skipToPrevious() = playbackController.skipToPrevious()
    fun toggleShuffle() = playbackController.toggleShuffle()
    fun cycleRepeatMode() = playbackController.cycleRepeatMode()
    fun skipToQueueItem(index: Int) = playbackController.skipToQueueItem(index)
    fun removeFromQueue(index: Int) = playbackController.removeFromQueue(index)
    fun moveQueueItem(fromIndex: Int, toIndex: Int) = playbackController.moveQueueItem(fromIndex, toIndex)
    fun setSleepTimer(durationMs: Long) = playbackController.setSleepTimer(durationMs)
    fun setSleepTimerEndOfSong() = playbackController.setSleepTimerEndOfSong()
    fun cancelSleepTimer() = playbackController.cancelSleepTimer()
    fun setCrossfadeSeconds(seconds: Int) = playbackController.setCrossfadeSeconds(seconds)
    fun setPlaybackSpeed(speed: Float) = playbackController.setPlaybackSpeed(speed)
    fun setNormalizeVolume(enabled: Boolean) {
        volumeNormalizer?.setNormalizeVolume(enabled)
    }
    fun clearError() = playbackController.clearError()

    fun toggleLikeCurrentTrack() {
        val track = snapshot.value.currentTrack ?: return
        viewModelScope.launch {
            libraryRepository?.toggleLikeSong(
                SongItem(
                    id = track.id,
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    artworkUrl = track.artworkUrl,
                    durationMs = track.durationMs,
                ),
            )
        }
    }
}
