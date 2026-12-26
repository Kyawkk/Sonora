package com.kyawzinlinn.sonora.feature.player

import com.kyawzinlinn.sonora.common.localPathToFileUri
import com.kyawzinlinn.sonora.common.runCatchingCancellable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kyawzinlinn.sonora.data.auth.AccountLibraryRepository
import com.kyawzinlinn.sonora.data.auth.YouTubeAuthManager
import com.kyawzinlinn.sonora.data.importexport.NearbyHandoffTrack
import com.kyawzinlinn.sonora.data.importexport.NearbyPlaybackOffer
import com.kyawzinlinn.sonora.data.importexport.RemotePlaybackCommand
import com.kyawzinlinn.sonora.data.importexport.RemotePlaybackState
import com.kyawzinlinn.sonora.data.importexport.WifiNearbyHub
import com.kyawzinlinn.sonora.data.lyrics.LyricsRepository
import com.kyawzinlinn.sonora.data.lyrics.LyricsSource
import com.kyawzinlinn.sonora.data.network.AudioQualityOption
import com.kyawzinlinn.sonora.data.network.DeezerClient
import com.kyawzinlinn.sonora.data.network.StreamQualityRegistry
import com.kyawzinlinn.sonora.data.preferences.PlaybackStateStore
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.data.sponsorblock.SponsorBlockRepository
import com.kyawzinlinn.sonora.data.sponsorblock.SponsorSegment
import com.kyawzinlinn.sonora.domain.model.AppError
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.data.local.entity.DownloadStatus
import com.kyawzinlinn.sonora.domain.repository.DownloadItem
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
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
import kotlinx.coroutines.flow.map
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
    private val deezerClient: DeezerClient? = null,
    private val discoveryRepository: MusicDiscoveryRepository? = null,
    private val authManager: YouTubeAuthManager? = null,
    private val accountLibraryRepository: AccountLibraryRepository? = null,
    private val sponsorBlockRepository: SponsorBlockRepository? = null,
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
    private var sponsorBlockEnabled: Boolean = false
    private var sponsorSegmentsForTrack: Pair<String, List<SponsorSegment>>? = null
    private var lastSkippedSponsorKey: String? = null

    val snapshot: StateFlow<PlaybackSnapshot> = playbackController.snapshot
    val positionFlow: Flow<PlaybackPosition> = playbackController.positionFlow

    val audioQuality: StateFlow<AudioQualityConfig> =
        (userPreferencesRepository?.preferences?.map { it.audioQuality } ?: flowOf(AudioQualityConfig.HIGH))
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AudioQualityConfig.HIGH)

    val currentStreamBitrateKbps: StateFlow<Int?> = combine(
        snapshot,
        StreamQualityRegistry.byUrl,
        StreamQualityRegistry.byVideoId,
    ) { snap, byUrl, byVideoId ->
        val track = snap.currentTrack ?: return@combine null
        if (track.isLocal || track.isLiveStream) return@combine null
        byUrl[track.mediaUri] ?: byVideoId[track.id]
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val availableAudioQualities: StateFlow<List<AudioQualityOption>> = combine(
        snapshot,
        StreamQualityRegistry.optionsByVideoId,
    ) { snap, optionsMap ->
        val track = snap.currentTrack ?: return@combine emptyList()
        if (track.isLocal || track.isLiveStream) return@combine emptyList()
        optionsMap[track.id].orEmpty()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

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

    private val _volume = MutableStateFlow(1f)
    val volume: StateFlow<Float> = _volume.asStateFlow()

    private val _lyricsState = MutableStateFlow<LyricsUiState>(LyricsUiState.Empty)
    val lyricsState: StateFlow<LyricsUiState> = _lyricsState.asStateFlow()

    private val _selectedLyricsSource = MutableStateFlow(LyricsSource.AUTO)
    val selectedLyricsSource: StateFlow<LyricsSource> = _selectedLyricsSource.asStateFlow()

    val lyricsOffsets: StateFlow<Map<String, Long>> =
        (userPreferencesRepository?.preferences?.map { it.lyricsOffsets } ?: flowOf(emptyMap()))
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    fun setLyricsOffset(trackId: String, offsetMs: Long) {
        val repo = userPreferencesRepository ?: return
        viewModelScope.launch { repo.setLyricsOffset(trackId, offsetMs) }
    }

    /** Official square album cover resolved via Deezer when a track only has a 16:9 YouTube video thumbnail. */
    private val _enrichedArtwork = MutableStateFlow<Pair<String, String>?>(null)
    val enrichedArtwork: StateFlow<Pair<String, String>?> = _enrichedArtwork.asStateFlow()

    /** The lookup for the song that is playing now; a new song cancels the old lookup. */
    private var lyricsJob: Job? = null
    private var artworkJob: Job? = null

    private fun startArtworkEnrichment(track: PlaybackTrack?) {
        artworkJob?.cancel()
        if (track == null || track.isLiveStream) {
            _enrichedArtwork.value = null
            return
        }
        val currentUrl = track.artworkUrl
        val needsOfficialAlbumArt = currentUrl.isNullOrBlank() || currentUrl.contains("ytimg.com")
        if (!needsOfficialAlbumArt) {
            _enrichedArtwork.value = null
            return
        }
        _enrichedArtwork.value = null
        val client = deezerClient ?: return
        artworkJob = viewModelScope.launch {
            val coverUrl = client.findAlbumArtwork(track.title, track.artist)
            if (!coverUrl.isNullOrBlank() && snapshot.value.currentTrack?.id == track.id) {
                _enrichedArtwork.value = track.id to coverUrl
            }
        }
    }

    private fun startLyricsLoad(
        track: PlaybackTrack?,
        forceRefresh: Boolean = false,
        preferredSource: LyricsSource = _selectedLyricsSource.value,
    ) {
        lyricsJob?.cancel()
        if (track == null) {
            _lyricsState.value = LyricsUiState.Empty
            return
        }
        // Never keep showing the previous song's lyrics while the new ones load.
        _lyricsState.value = LyricsUiState.Loading
        lyricsJob = viewModelScope.launch {
            loadLyricsFor(track.title, track.artist, track.durationMs, track.id, forceRefresh, preferredSource)
        }
    }

    init {
        snapshot
            .distinctUntilChanged { a, b ->
                a.currentTrack?.id == b.currentTrack?.id &&
                    a.currentTrack?.title == b.currentTrack?.title &&
                    a.currentTrack?.artist == b.currentTrack?.artist
            }
            .onEach { snap ->
                _selectedLyricsSource.value = LyricsSource.AUTO
                startLyricsLoad(snap.currentTrack, preferredSource = LyricsSource.AUTO)
                startArtworkEnrichment(snap.currentTrack)
            }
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
                            val offlineArt = if (!path.isNullOrBlank()) {
                                runCatchingCancellable { downloadRepository?.getCompletedArtworkUri(track.id) }.getOrNull()
                            } else {
                                null
                            }
                            if (path.isNullOrBlank()) {
                                track
                            } else {
                                track.copy(
                                    mediaUri = localPathToFileUri(path),
                                    isLocal = true,
                                    artworkUrl = offlineArt ?: track.artworkUrl,
                                )
                            }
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
                .onEach { pos ->
                    lastObservedPositionMs = pos.positionMs
                    val snap = snapshot.value
                    val track = snap.currentTrack
                    if (sponsorBlockEnabled && track != null && !track.isLocal && !track.isLiveStream) {
                        val cached = sponsorSegmentsForTrack
                        if (cached != null && cached.first == track.id) {
                            val hit = cached.second.firstOrNull { seg ->
                                pos.positionMs in seg.startMs until (seg.endMs - 300L).coerceAtLeast(seg.startMs + 1L)
                            }
                            if (hit != null) {
                                val segKey = "${track.id}:${hit.startMs}"
                                if (lastSkippedSponsorKey != segKey) {
                                    lastSkippedSponsorKey = segKey
                                    val duration = track.durationMs
                                    if (duration > 0L && hit.endMs >= duration - 500L) {
                                        skipToNext()
                                    } else {
                                        seekTo(hit.endMs)
                                    }
                                }
                            }
                        }
                    }
                }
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

        if (sponsorBlockRepository != null && userPreferencesRepository != null) {
            combine(
                userPreferencesRepository.preferences.map { it.sponsorBlockEnabled }.distinctUntilChanged(),
                snapshot.map { it.currentTrack }.distinctUntilChangedBy { it?.id },
            ) { enabled, track -> enabled to track }
                .onEach { (enabled, track) ->
                    sponsorBlockEnabled = enabled
                    lastSkippedSponsorKey = null
                    if (!enabled || track == null || track.isLocal || track.isLiveStream) {
                        sponsorSegmentsForTrack = null
                    } else {
                        val segments = sponsorBlockRepository.getSponsorSegments(track.id)
                        sponsorSegmentsForTrack = track.id to segments
                    }
                }
                .launchIn(viewModelScope)
        }

        WifiNearbyHub.incomingRemoteCommands
            .onEach { cmd ->
                when (cmd.action) {
                    "PLAY_PAUSE" -> togglePlayPause()
                    "NEXT" -> skipToNext()
                    "PREVIOUS" -> skipToPrevious()
                    "SEEK" -> seekTo(cmd.positionMs.coerceAtLeast(0L))
                    "ADD_TO_QUEUE" -> {
                        val id = cmd.trackId?.takeIf { it.isNotBlank() }
                        if (id != null) {
                            trackPlaybackLauncher?.addToQueue(
                                SongItem(
                                    id = id,
                                    title = cmd.trackTitle.orEmpty(),
                                    artist = cmd.trackArtist.orEmpty(),
                                    artworkUrl = cmd.trackArtworkUrl,
                                    durationMs = cmd.trackDurationMs,
                                ),
                            )
                        }
                    }
                }
            }
            .launchIn(viewModelScope)

        combine(
            snapshot,
            positionFlow.sample(1_000L),
        ) { snap, pos ->
            val track = snap.currentTrack
            RemotePlaybackState(
                trackTitle = track?.title.orEmpty(),
                trackArtist = track?.artist.orEmpty(),
                artworkUrl = track?.artworkUrl,
                isPlaying = snap.isPlaying,
                positionMs = pos.positionMs,
                durationMs = track?.durationMs ?: 0L,
            )
        }
            .onEach { WifiNearbyHub.updateLocalPlaybackState(it) }
            .launchIn(viewModelScope)
    }

    fun retryLyrics() {
        startLyricsLoad(snapshot.value.currentTrack ?: return, forceRefresh = true)
    }

    fun selectLyricsSource(source: LyricsSource) {
        _selectedLyricsSource.value = source
        val track = snapshot.value.currentTrack ?: return
        startLyricsLoad(track, forceRefresh = source != LyricsSource.AUTO, preferredSource = source)
    }

    fun saveCustomLrc(rawLrc: String) {
        val track = snapshot.value.currentTrack ?: return
        val repo = lyricsRepository ?: return
        lyricsJob?.cancel()
        lyricsJob = viewModelScope.launch {
            val saved = repo.saveCustomLrc(track.id, rawLrc)
            if (saved != null && snapshot.value.currentTrack?.id == track.id) {
                _selectedLyricsSource.value = LyricsSource.AUTO
                _lyricsState.value = LyricsUiState.Content(saved)
            }
        }
    }

    fun clearCustomLrc() {
        val track = snapshot.value.currentTrack ?: return
        val repo = lyricsRepository ?: return
        viewModelScope.launch {
            repo.deleteCustomLrc(track.id)
            if (snapshot.value.currentTrack?.id == track.id) {
                _selectedLyricsSource.value = LyricsSource.AUTO
                startLyricsLoad(track, forceRefresh = true, preferredSource = LyricsSource.AUTO)
            }
        }
    }

    private suspend fun loadLyricsFor(
        title: String,
        artist: String,
        durationMs: Long,
        videoId: String? = null,
        forceRefresh: Boolean = false,
        preferredSource: LyricsSource = LyricsSource.AUTO,
    ) {
        val repo = lyricsRepository ?: return
        _lyricsState.value = LyricsUiState.Loading
        val res = if (forceRefresh) {
            repo.refreshLyrics(title, artist, durationMs, videoId, preferredSource)
        } else {
            repo.fetchLyrics(title, artist, durationMs, videoId, preferredSource)
        }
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

    fun seekBy(deltaMs: Long) {
        val track = snapshot.value.currentTrack ?: return
        val maxMs = track.durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE
        val target = (lastObservedPositionMs + deltaMs).coerceIn(0L, maxMs)
        lastObservedPositionMs = target
        playbackController.seekTo(target)
    }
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
    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _volume.value = clamped
        playbackController.setVolume(clamped)
    }
    fun setNormalizeVolume(enabled: Boolean) {
        volumeNormalizer?.setNormalizeVolume(enabled)
    }

    fun setAudioQuality(quality: AudioQualityConfig) {
        viewModelScope.launch {
            userPreferencesRepository?.setAudioQuality(quality)
            trackPlaybackLauncher?.reloadCurrentTrackQuality(quality, lastObservedPositionMs)
        }
    }

    fun clearError() = playbackController.clearError()

    fun pauseForHandoff() {
        if (snapshot.value.isPlaying) {
            playbackController.pause()
        }
    }

    fun buildHandoffOffer(deviceName: String = "Sonora"): NearbyPlaybackOffer? {
        val snap = snapshot.value
        val current = snap.currentTrack ?: return null
        val enrichedUrl = _enrichedArtwork.value?.takeIf { it.first == current.id }?.second
        val loaded = snap.queue.map { track ->
            NearbyHandoffTrack(
                id = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                artworkUrl = if (track.id == current.id) (enrichedUrl ?: track.artworkUrl) else track.artworkUrl,
                durationMs = track.durationMs,
                mediaUri = if (track.isLiveStream) track.mediaUri else "",
                isLiveStream = track.isLiveStream,
                artistId = track.artistId,
            )
        }
        val waiting = upcoming.value.map { song ->
            NearbyHandoffTrack(
                id = song.id,
                title = song.title,
                artist = song.artist,
                album = song.album,
                artworkUrl = song.artworkUrl,
                durationMs = song.durationMs,
                artistId = song.artistId,
            )
        }
        val allTracks = if (loaded.isNotEmpty()) {
            val loadedIds = loaded.mapTo(HashSet()) { it.id }
            loaded + waiting.filterNot { it.id in loadedIds }
        } else {
            listOf(
                NearbyHandoffTrack(
                    id = current.id,
                    title = current.title,
                    artist = current.artist,
                    album = current.album,
                    artworkUrl = enrichedUrl ?: current.artworkUrl,
                    durationMs = current.durationMs,
                    mediaUri = if (current.isLiveStream) current.mediaUri else "",
                    isLiveStream = current.isLiveStream,
                    artistId = current.artistId,
                ),
            ) + waiting
        }
        val safeIndex = snap.currentIndex.coerceIn(0, allTracks.lastIndex)
        return NearbyPlaybackOffer(
            tracks = allTracks,
            currentIndex = safeIndex,
            positionMs = lastObservedPositionMs.coerceAtLeast(0L),
            isPlaying = snap.isPlaying,
            shuffleEnabled = snap.shuffleEnabled,
            repeatMode = snap.repeatMode.name,
            deviceName = deviceName,
            senderId = WifiNearbyHub.instanceId,
        )
    }

    fun acceptPlaybackHandoff(
        offer: NearbyPlaybackOffer,
        onError: (AppError) -> Unit = {},
    ) {
        viewModelScope.launch {
            val err = trackPlaybackLauncher?.playHandoffOffer(offer)
            if (err != null) onError(err)
        }
    }

    fun steerQueueMood(mood: com.kyawzinlinn.sonora.domain.playback.QueueMood) {
        viewModelScope.launch {
            trackPlaybackLauncher?.steerQueueMood(mood)
        }
    }

    fun sendRemoteCommand(
        ip: String,
        action: String,
        positionMs: Long = 0L,
    ) {
        viewModelScope.launch {
            WifiNearbyHub.sendRemoteCommandToDevice(
                ip = ip,
                command = RemotePlaybackCommand(
                    action = action,
                    positionMs = positionMs,
                    senderId = WifiNearbyHub.instanceId,
                ),
            )
        }
    }

    fun sendRemoteQueueTrack(
        ip: String,
        track: PlaybackTrack,
    ) {
        viewModelScope.launch {
            WifiNearbyHub.sendRemoteCommandToDevice(
                ip = ip,
                command = RemotePlaybackCommand(
                    action = "ADD_TO_QUEUE",
                    senderId = WifiNearbyHub.instanceId,
                    trackId = track.id,
                    trackTitle = track.title,
                    trackArtist = track.artist,
                    trackArtworkUrl = track.artworkUrl,
                    trackDurationMs = track.durationMs,
                ),
            )
        }
    }

    fun toggleLikeCurrentTrack() {
        val track = snapshot.value.currentTrack ?: return
        viewModelScope.launch {
            val wasLiked = libraryRepository?.observeLikedSongIds()?.first()?.contains(track.id) == true
            val song = SongItem(
                id = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                artworkUrl = track.artworkUrl,
                durationMs = track.durationMs,
            )
            libraryRepository?.toggleLikeSong(song)
            if (authManager?.isSignedIn == true) {
                val nextLiked = !wasLiked
                accountLibraryRepository?.setSongLikedOptimistic(song, nextLiked)
                val res = discoveryRepository?.setSongLikeStatus(track.id, liked = nextLiked)
                if (res is AppResult.Failure) {
                    accountLibraryRepository?.setSongLikedOptimistic(song, wasLiked)
                }
            }
        }
    }
}
