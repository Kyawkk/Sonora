package com.kyawzinlinn.sonora.domain.playback

import com.kyawzinlinn.sonora.common.NetworkStatus
import com.kyawzinlinn.sonora.common.SharedText
import com.kyawzinlinn.sonora.common.SharedTexts
import com.kyawzinlinn.sonora.common.localPathToFileUri
import com.kyawzinlinn.sonora.common.runCatchingCancellable
import kotlin.concurrent.Volatile
import com.kyawzinlinn.sonora.data.auth.YouTubeAuthManager
import com.kyawzinlinn.sonora.data.importexport.NearbyPlaybackOffer
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.domain.model.AppError
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.model.toPlaybackTrack
import com.kyawzinlinn.sonora.domain.repository.DownloadRepository
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.domain.repository.LocalAudioRepository
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import com.kyawzinlinn.sonora.playback.PlaybackController
import com.kyawzinlinn.sonora.playback.model.PlaybackSnapshot
import com.kyawzinlinn.sonora.playback.model.PlaybackStatus
import com.kyawzinlinn.sonora.playback.model.PlaybackTrack
import com.kyawzinlinn.sonora.playback.model.RepeatModeConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class TrackPlaybackLauncher(
    private val discoveryRepository: MusicDiscoveryRepository,
    private val playbackController: PlaybackController,
    private val downloadRepository: DownloadRepository? = null,
    private val localAudioRepository: LocalAudioRepository? = null,
    private val libraryRepository: LibraryRepository? = null,
    private val userPreferencesRepository: UserPreferencesRepository? = null,
    private val networkStatus: NetworkStatus? = null,
    private val authManager: YouTubeAuthManager? = null,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val queueMutex = Mutex()
    private var pendingSourceQueue: List<SongItem> = emptyList()
    private var nextPendingIndex: Int = 0
    private var activeQuality: AudioQualityConfig = AudioQualityConfig.HIGH
    private var preferredQuality: AudioQualityConfig = AudioQualityConfig.HIGH
    private var mobileQuality: AudioQualityConfig = AudioQualityConfig.MEDIUM
    @Volatile private var autoplayRadio: Boolean = true
    @Volatile private var pauseHistory: Boolean = false
    private var lastAutoRadioSeedId: String? = null
    private var lastRecoveredTrackId: String? = null
    private var lastRecoveredAtMs: Long = 0L
    private var lastHandoffTrackId: String? = null
    private var lastHandoffPositionMs: Long = 0L

    private val _upcoming = MutableStateFlow<List<SongItem>>(emptyList())

    /**
     * Songs from the current playlist/album that are waiting their turn and not loaded into the
     * player yet (only ~3 are loaded ahead, because each needs a stream URL). The queue screen
     * shows these after the loaded songs so "Up next" reflects the whole playlist.
     */
    val upcoming: StateFlow<List<SongItem>> = _upcoming.asStateFlow()

    /** Call with [queueMutex] held, after any change to the pending list. */
    private fun publishUpcoming() {
        _upcoming.value = if (nextPendingIndex < pendingSourceQueue.size) {
            pendingSourceQueue.subList(nextPendingIndex, pendingSourceQueue.size).toList()
        } else {
            emptyList()
        }
    }

    init {
        userPreferencesRepository?.let { prefsRepo ->
            scope.launch {
                prefsRepo.preferences.collect { prefs ->
                    preferredQuality = prefs.audioQuality
                    mobileQuality = prefs.mobileAudioQuality
                    autoplayRadio = prefs.autoplayRadio
                    pauseHistory = prefs.pauseHistory
                }
            }
        }
        scope.launch {
            playbackController.snapshot
                .distinctUntilChangedBy { it.status to it.currentTrack?.id }
                .collect { snapshot ->
                    val current = snapshot.currentTrack ?: return@collect
                    if (snapshot.status != PlaybackStatus.ERROR || current.isLocal || current.isLiveStream) return@collect
                    val nowMs = com.kyawzinlinn.sonora.common.currentTimeMillis()
                    if (lastRecoveredTrackId == current.id && nowMs - lastRecoveredAtMs < 60_000L) return@collect
                    lastRecoveredTrackId = current.id
                    lastRecoveredAtMs = nowMs
                    discoveryRepository.invalidateStream(current.id)
                    val remote = discoveryRepository.resolveStreamUrl(current.id, activeQuality)
                    if (remote is AppResult.Success) {
                        val currentPosMs = runCatching { playbackController.positionFlow.first().positionMs }.getOrDefault(0L)
                        val resumePos = if (lastHandoffTrackId == current.id) lastHandoffPositionMs else currentPosMs.coerceAtLeast(0L)
                        playbackController.replaceCurrentTrackUri(
                            mediaUri = remote.data,
                            positionMs = resumePos,
                            autoPlay = true,
                        )
                    }
                }
        }
        // The queue ran out while songs were still waiting (their stream links were not ready yet) or
        // Up next could be refilled: fill the queue now and carry on instead of stopping.
        scope.launch {
            playbackController.snapshot
                .distinctUntilChangedBy { it.status }
                .collect { snapshot ->
                    if (snapshot.status != PlaybackStatus.ENDED || snapshot.currentTrack?.isLiveStream == true) return@collect
                    lastAutoRadioSeedId = null
                    ensureLookaheadQueue(snapshot)
                    val latest = playbackController.snapshot.value
                    if (latest.currentIndex < latest.queue.lastIndex) playbackController.skipToNext()
                }
        }
        scope.launch {
            playbackController.snapshot
                .distinctUntilChangedBy { it.currentTrack?.id to it.queue.size }
                .collect { snapshot ->
                    val currentTrack = snapshot.currentTrack ?: return@collect
                    if (currentTrack.isLiveStream) return@collect
                    val remainingAhead = (snapshot.queue.size - 1 - snapshot.currentIndex).coerceAtLeast(0)
                    if (remainingAhead < 2) {
                        ensureLookaheadQueue(snapshot)
                    }
                }
        }
    }

    suspend fun playSong(
        song: SongItem,
        quality: AudioQualityConfig? = null,
    ): AppError? {
        val effectiveQuality = resolveEffectiveQuality(quality)
        val resolved = resolveTrackOfflineFirst(song, effectiveQuality)
        return when (resolved) {
            is AppResult.Success -> {
                queueMutex.withLock {
                    pendingSourceQueue = listOf(song)
                    nextPendingIndex = 1
                    activeQuality = effectiveQuality
                    lastAutoRadioSeedId = null
                    publishUpcoming()
                }
                playbackController.playTrack(resolved.data)
                recordPlay(song)
                scope.launch { ensureLookaheadQueue(playbackController.snapshot.value) }
                null
            }
            is AppResult.Failure -> resolved.error
        }
    }

    suspend fun playSongInList(
        song: SongItem,
        songs: List<SongItem>,
        quality: AudioQualityConfig? = null,
    ): AppError? {
        if (songs.isEmpty()) return playSong(song, quality)
        val idx = songs.indexOfFirst { it.id == song.id }
        return if (idx >= 0) {
            playPlaylistSongs(songs, idx, quality)
        } else {
            playSong(song, quality)
        }
    }

    suspend fun playPlaylistSongs(
        songs: List<SongItem>,
        startIndex: Int = 0,
        quality: AudioQualityConfig? = null,
    ): AppError? {
        if (songs.isEmpty()) return AppError.InvalidInput(SharedTexts.get(SharedText.ERROR_PLAYLIST_EMPTY))
        val effectiveQuality = resolveEffectiveQuality(quality)
        val safeIndex = startIndex.coerceIn(0, songs.lastIndex)
        val firstSong = songs[safeIndex]
        val firstResult = resolveTrackOfflineFirst(firstSong, effectiveQuality)
        if (firstResult is AppResult.Failure) return firstResult.error

        queueMutex.withLock {
            pendingSourceQueue = songs
            nextPendingIndex = safeIndex + 1
            activeQuality = effectiveQuality
            lastAutoRadioSeedId = null
            publishUpcoming()
        }

        playbackController.playTrack((firstResult as AppResult.Success).data)
        recordPlay(firstSong)

        scope.launch { ensureLookaheadQueue(playbackController.snapshot.value) }
        return null
    }

    suspend fun playHandoffOffer(offer: NearbyPlaybackOffer): AppError? {
        if (offer.tracks.isEmpty()) {
            return AppError.InvalidInput(SharedTexts.get(SharedText.ERROR_PLAYLIST_EMPTY))
        }
        val safeIndex = offer.currentIndex.coerceIn(0, offer.tracks.lastIndex)
        val target = offer.tracks[safeIndex]
        if (target.isLiveStream && target.mediaUri.isNotBlank()) {
            queueMutex.withLock {
                pendingSourceQueue = emptyList()
                nextPendingIndex = 0
                lastAutoRadioSeedId = null
                publishUpcoming()
            }
            val liveTrack = PlaybackTrack(
                id = target.id,
                title = target.title,
                artist = target.artist,
                album = target.album,
                artworkUrl = target.artworkUrl,
                durationMs = target.durationMs,
                mediaUri = target.mediaUri,
                isLocal = false,
                isLiveStream = true,
                artistId = target.artistId,
            )
            playbackController.playQueueAt(
                tracks = listOf(liveTrack),
                startIndex = 0,
                startPositionMs = 0L,
                autoPlay = offer.isPlaying,
            )
            return null
        }

        val songs = offer.tracks.map { t ->
            SongItem(
                id = t.id,
                title = t.title,
                artist = t.artist,
                album = t.album,
                artworkUrl = t.artworkUrl,
                durationMs = t.durationMs,
                artistId = t.artistId,
            )
        }
        val effectiveQuality = resolveEffectiveQuality(null)
        val firstSong = songs[safeIndex]
        lastRecoveredTrackId = null
        lastHandoffTrackId = firstSong.id
        lastHandoffPositionMs = offer.positionMs.coerceAtLeast(0L)
        discoveryRepository.invalidateStream(firstSong.id)
        val firstResult = resolveTrackOfflineFirst(firstSong, effectiveQuality)
        if (firstResult is AppResult.Failure) return firstResult.error

        queueMutex.withLock {
            pendingSourceQueue = songs
            nextPendingIndex = safeIndex + 1
            activeQuality = effectiveQuality
            lastAutoRadioSeedId = null
            publishUpcoming()
        }

        val repeat = RepeatModeConfig.entries.firstOrNull { it.name == offer.repeatMode } ?: RepeatModeConfig.OFF
        playbackController.setRepeatMode(repeat)
        if (playbackController.snapshot.value.shuffleEnabled != offer.shuffleEnabled) {
            playbackController.toggleShuffle()
        }
        playbackController.playQueueAt(
            tracks = listOf((firstResult as AppResult.Success).data),
            startIndex = 0,
            startPositionMs = offer.positionMs.coerceAtLeast(0L),
            autoPlay = offer.isPlaying,
        )
        recordPlay(firstSong)
        scope.launch { ensureLookaheadQueue(playbackController.snapshot.value) }
        return null
    }

    private suspend fun ensureLookaheadQueue(snapshot: PlaybackSnapshot) {
        val currentTrack = snapshot.currentTrack ?: return
        if (currentTrack.isLiveStream) return

        // Snapshot candidates under the lock without holding it during network calls.
        val (candidates, quality, shouldFetchRadio, seedTrackId, excludeIds) = queueMutex.withLock {
            val latestSnapshot = playbackController.snapshot.value
            val latestTrack = latestSnapshot.currentTrack ?: return@withLock null
            val remainingAhead = (latestSnapshot.queue.size - 1 - latestSnapshot.currentIndex).coerceAtLeast(0)
            val needed = (3 - remainingAhead).coerceAtLeast(0)
            val queuedIds = latestSnapshot.queue.map { it.id }.toSet()
            val picked = mutableListOf<SongItem>()
            while (picked.size < needed && nextPendingIndex < pendingSourceQueue.size) {
                val candidate = pendingSourceQueue[nextPendingIndex++]
                if (candidate.id !in queuedIds && picked.none { it.id == candidate.id }) {
                    picked.add(candidate)
                }
            }
            if (picked.isNotEmpty()) publishUpcoming()
            val shouldFetchUpNext = (autoplayRadio || (authManager?.isSignedIn == true)) &&
                remainingAhead == 0 &&
                picked.isEmpty() &&
                nextPendingIndex >= pendingSourceQueue.size &&
                lastAutoRadioSeedId != latestTrack.id
            if (shouldFetchUpNext) {
                lastAutoRadioSeedId = latestTrack.id
            }
            val knownIds = (pendingSourceQueue.map { it.id } + queuedIds).toSet()
            LookaheadPlan(picked, activeQuality, shouldFetchUpNext, latestTrack.id, knownIds)
        } ?: return

        val resolvedTracks = if (candidates.isNotEmpty()) {
            kotlinx.coroutines.coroutineScope {
                candidates.map { candidate ->
                    async { (resolveTrackOfflineFirst(candidate, quality) as? AppResult.Success)?.data }
                }.awaitAll().filterNotNull()
            }
        } else {
            emptyList()
        }

        var radioTracksToEnqueue: List<PlaybackTrack> = emptyList()
        if (shouldFetchRadio) {
            val upNext = (discoveryRepository.getRadio(seedTrackId) as? AppResult.Success)?.data.orEmpty()
            val fresh = upNext.filter { it.id !in excludeIds }
            if (fresh.isNotEmpty()) {
                val firstBatch = fresh.take(3)
                radioTracksToEnqueue = kotlinx.coroutines.coroutineScope {
                    firstBatch.map { candidate ->
                        async { (resolveTrackOfflineFirst(candidate, quality) as? AppResult.Success)?.data }
                    }.awaitAll().filterNotNull()
                }
                queueMutex.withLock {
                    val alreadyKnown = (pendingSourceQueue.map { it.id } +
                        playbackController.snapshot.value.queue.map { it.id }).toSet()
                    val dedupedFresh = fresh.filter { it.id !in alreadyKnown }
                    if (dedupedFresh.isNotEmpty()) {
                        pendingSourceQueue = pendingSourceQueue + dedupedFresh
                        nextPendingIndex = (nextPendingIndex + firstBatch.size).coerceAtMost(pendingSourceQueue.size)
                        publishUpcoming()
                    }
                }
            }
        }

        if (resolvedTracks.isNotEmpty() || radioTracksToEnqueue.isNotEmpty()) {
            queueMutex.withLock {
                val queuedIds = playbackController.snapshot.value.queue.map { it.id }.toMutableSet()
                for (track in resolvedTracks + radioTracksToEnqueue) {
                    if (queuedIds.add(track.id)) {
                        playbackController.addToQueue(track)
                    }
                }
            }
        }
    }

    private data class LookaheadPlan(
        val candidates: List<SongItem>,
        val quality: AudioQualityConfig,
        val shouldFetchRadio: Boolean,
        val seedTrackId: String,
        val excludeIds: Set<String>,
    )

    suspend fun addToQueue(
        song: SongItem,
        quality: AudioQualityConfig? = null,
    ): AppError? {
        val effectiveQuality = resolveEffectiveQuality(quality)
        return when (val res = resolveTrackOfflineFirst(song, effectiveQuality)) {
            is AppResult.Success -> {
                playbackController.addToQueue(res.data)
                null
            }
            is AppResult.Failure -> res.error
        }
    }

    /**
     * Jumps to a waiting song ([position] in [upcoming]). Songs before it in the waiting list are
     * skipped, like tapping further down a playlist; the rest stay queued after it.
     */
    suspend fun playUpcoming(position: Int): AppError? {
        val (songs, start) = queueMutex.withLock {
            val absolute = nextPendingIndex + position
            if (absolute !in pendingSourceQueue.indices) return null
            pendingSourceQueue to absolute
        }
        return playPlaylistSongs(songs, start)
    }

    /** Removes a waiting song from Up next. */
    suspend fun removeUpcoming(position: Int) {
        queueMutex.withLock {
            val absolute = nextPendingIndex + position
            if (absolute !in pendingSourceQueue.indices) return
            pendingSourceQueue = pendingSourceQueue.toMutableList().apply { removeAt(absolute) }
            publishUpcoming()
        }
    }

    /** Reorders waiting songs within Up next. */
    suspend fun moveUpcoming(fromPosition: Int, toPosition: Int) {
        queueMutex.withLock {
            val from = nextPendingIndex + fromPosition
            val to = nextPendingIndex + toPosition
            if (from !in pendingSourceQueue.indices || to !in pendingSourceQueue.indices || from == to) return
            pendingSourceQueue = pendingSourceQueue.toMutableList().apply { add(to, removeAt(from)) }
            publishUpcoming()
        }
    }

    /** Drops every waiting song (used by "Clear" in Up next). Auto-radio may refill later. */
    suspend fun clearUpcoming() {
        queueMutex.withLock {
            pendingSourceQueue = pendingSourceQueue.take(nextPendingIndex)
            // The listener asked for an empty Up next: don't top it up with auto-radio for this song.
            lastAutoRadioSeedId = playbackController.snapshot.value.currentTrack?.id
            publishUpcoming()
        }
    }

    /**
     * Starts YouTube Music's endless radio for [seed]: plays the seed now, with the radio queued
     * after it (the existing look-ahead keeps loading it as it plays).
     */
    suspend fun startRadio(seed: SongItem): AppError? {
        val radio = when (val res = discoveryRepository.getRadio(seed.id)) {
            is AppResult.Success -> res.data
            is AppResult.Failure -> return res.error
        }
        val songs = listOf(seed) + radio.filterNot { it.id == seed.id }
        return playPlaylistSongs(songs, 0)
    }

    /**
     * Plays a song known only by its video id (a shared link): looks up its real title, artist and
     * cover through its radio, and queues the radio after it.
     */
    suspend fun playFromVideoId(videoId: String): AppError? {
        val radio = (discoveryRepository.getRadio(videoId) as? AppResult.Success)?.data.orEmpty()
        val seed = (radio.firstOrNull { it.id == videoId }
            ?: SongItem(
                id = videoId,
                title = "YouTube Video",
                artist = "YouTube",
                artworkUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
            )).let {
            if (it.artist.startsWith("YouTube")) it
            else it.copy(artist = if (it.artist.isNotBlank()) "YouTube • ${it.artist}" else "YouTube")
        }
        return if (radio.isEmpty()) {
            playSong(seed)
        } else {
            playPlaylistSongs(listOf(seed) + radio.filterNot { it.id == videoId }, 0)
        }
    }

    /** Resolves a TikTok share URL and plays its audio through the active player. */
    suspend fun playFromTikTokUrl(url: String): AppError? = when (val res = discoveryRepository.resolveTikTokTrack(url)) {
        is AppResult.Success -> playSong(res.data)
        is AppResult.Failure -> res.error
    }

    /** Plays a live radio stream on its own (no queue, no auto-radio top-up). */
    suspend fun playRadio(track: PlaybackTrack) {
        queueMutex.withLock {
            pendingSourceQueue = emptyList()
            nextPendingIndex = 0
            lastAutoRadioSeedId = null
            publishUpcoming()
        }
        playbackController.playTrack(track)
    }

    /** Refreshes the upcoming queue after the current song to match [mood]. */
    suspend fun steerQueueMood(mood: QueueMood): AppError? {
        val current = playbackController.snapshot.value.currentTrack ?: return null
        val songs = if (mood.querySuffix == null) {
            when (val res = discoveryRepository.getRadio(current.id)) {
                is AppResult.Success -> res.data
                is AppResult.Failure -> return res.error
            }
        } else {
            val query = listOf(current.artist, mood.querySuffix)
                .filter { it.isNotBlank() }
                .joinToString(" ")
            when (val res = discoveryRepository.search(query)) {
                is AppResult.Success -> res.data.songs
                is AppResult.Failure -> return res.error
            }
        }.filterNot { it.id == current.id }

        if (songs.isEmpty()) return null
        queueMutex.withLock {
            pendingSourceQueue = songs
            nextPendingIndex = 0
            lastAutoRadioSeedId = current.id
            publishUpcoming()
        }
        ensureLookaheadQueue(playbackController.snapshot.value)
        return null
    }

    suspend fun playNext(
        song: SongItem,
        quality: AudioQualityConfig? = null,
    ): AppError? {
        val effectiveQuality = resolveEffectiveQuality(quality)
        return when (val res = resolveTrackOfflineFirst(song, effectiveQuality)) {
            is AppResult.Success -> {
                playbackController.playNext(res.data)
                null
            }
            is AppResult.Failure -> res.error
        }
    }

    /** Wi-Fi (unmetered) uses the main quality, mobile data the mobile-data quality. */
    private suspend fun resolveEffectiveQuality(override: AudioQualityConfig?): AudioQualityConfig {
        if (override != null) return override
        val prefs = runCatchingCancellable { userPreferencesRepository?.preferences?.first() }.getOrNull()
        val wifi = prefs?.audioQuality ?: preferredQuality
        val mobile = prefs?.mobileAudioQuality ?: mobileQuality
        return if (isOnMeteredNetwork()) mobile else wifi
    }

    private fun isOnMeteredNetwork(): Boolean =
        runCatchingCancellable { networkStatus?.isMetered() }.getOrNull() ?: false

    /** Pre-warms stream URLs for the top [limit] tracks in the background so tapping them starts faster. */
    fun prewarmTracks(songs: List<SongItem>, limit: Int = 2) {
        val candidates = songs.asSequence()
            .filter { !it.id.startsWith("local:") }
            .distinctBy { it.id }
            .take(limit)
            .toList()
        if (candidates.isEmpty()) return
        scope.launch {
            val quality = resolveEffectiveQuality(null)
            for (song in candidates) {
                runCatchingCancellable { resolveTrackOfflineFirst(song, quality) }
            }
        }
    }

    private suspend fun recordPlay(song: SongItem) {
        if (pauseHistory) return
        libraryRepository?.recordPlay(song)
    }

    private suspend fun resolveTrackOfflineFirst(
        song: SongItem,
        quality: AudioQualityConfig,
    ): AppResult<PlaybackTrack> {
        if (song.id.startsWith("local:")) {
            val localUri = localAudioRepository?.getLocalContentUri(song.id)
            if (!localUri.isNullOrBlank()) {
                return AppResult.Success(
                    song.toPlaybackTrack(localUri).copy(isLocal = true),
                )
            }
        }

        val downloadedPath = downloadRepository?.getCompletedLocalPath(song.id)
        if (!downloadedPath.isNullOrBlank()) {
            val fileUri = localPathToFileUri(downloadedPath)
            val offlineArtwork = downloadRepository.getCompletedArtworkUri(song.id)
            return AppResult.Success(
                song.toPlaybackTrack(fileUri).copy(
                    isLocal = true,
                    artworkUrl = offlineArtwork ?: song.artworkUrl,
                ),
            )
        }

        return when (val remote = discoveryRepository.resolveStreamUrl(song.id, quality)) {
            is AppResult.Success -> AppResult.Success(song.toPlaybackTrack(remote.data))
            is AppResult.Failure -> remote
        }
    }

    /** Re-resolves the currently playing remote track at [quality], keeping queue and position. */
    suspend fun reloadCurrentTrackQuality(
        quality: AudioQualityConfig,
        positionMs: Long,
    ) {
        activeQuality = quality
        val snap = playbackController.snapshot.value
        val track = snap.currentTrack ?: return
        if (track.isLocal || track.isLiveStream) return
        val wasPlaying = snap.isPlaying || snap.status == PlaybackStatus.BUFFERING
        val remote = discoveryRepository.resolveStreamUrl(track.id, quality)
        if (remote is AppResult.Success) {
            playbackController.replaceCurrentTrackUri(
                mediaUri = remote.data,
                positionMs = positionMs.coerceAtLeast(0L),
                autoPlay = wasPlaying,
            )
        }
    }
}

enum class QueueMood(val label: String, val querySuffix: String?) {
    SIMILAR("More like this", null),
    CHILL("Chill", "chill lofi acoustic"),
    UPBEAT("Upbeat", "upbeat energetic"),
}
