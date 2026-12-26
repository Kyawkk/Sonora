package com.kyawzinlinn.sonora.playback

import com.kyawzinlinn.sonora.common.SimpleLock
import com.kyawzinlinn.sonora.common.currentTimeMillis
import com.kyawzinlinn.sonora.playback.model.PlaybackError
import com.kyawzinlinn.sonora.playback.model.PlaybackPosition
import com.kyawzinlinn.sonora.playback.model.PlaybackSnapshot
import com.kyawzinlinn.sonora.playback.model.PlaybackStatus
import com.kyawzinlinn.sonora.playback.model.PlaybackTrack
import com.kyawzinlinn.sonora.playback.model.RepeatModeConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A [PlaybackController] for platforms without Media3: queue, shuffle, repeat, sleep timer and
 * state live here, and an [AudioEngine] does the actual playing.
 */
class EnginePlaybackController(
    private val engine: AudioEngine,
    private val headers: StreamHeaderStore,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
    private val refreshTrackUri: (suspend (PlaybackTrack) -> String?)? = null,
    private val secondaryEngine: AudioEngine? = null,
) : PlaybackController, AudioEngine.Listener {

    private val lock = SimpleLock()
    /** The snapshot, with `currentTrack` always kept in step with the queue and current index. */
    private class SnapshotHolder {
        val flow = MutableStateFlow(PlaybackSnapshot())
        var value: PlaybackSnapshot
            get() = flow.value
            set(next) {
                flow.value = next.copy(currentTrack = next.queue.getOrNull(next.currentIndex))
            }
    }

    private val _snapshot = SnapshotHolder()
    override val snapshot: StateFlow<PlaybackSnapshot> = _snapshot.flow.asStateFlow()

    override val positionFlow: Flow<PlaybackPosition> = flow {
        while (true) {
            val current = _snapshot.value.currentTrack
            val engineDuration = activeEngine.durationMs
            val metadataDuration = current?.durationMs ?: 0L
            // The player's own length is what actually plays, so it wins (the listed length can be off
            // by a lot for some uploads). The listed length is only used until the player knows it.
            val position = activeEngine.positionMs.coerceAtLeast(0L)
            val duration = when {
                current?.isLiveStream == true -> 0L
                engineDuration > 0L -> engineDuration
                else -> maxOf(metadataDuration, position)
            }
            emit(
                PlaybackPosition(
                    positionMs = position,
                    bufferedPositionMs = activeEngine.bufferedPositionMs.coerceAtLeast(0L),
                    durationMs = duration,
                ),
            )
            delay(if (_snapshot.value.isPlaying) 500L else 1_000L)
        }
    }.distinctUntilChanged()

    /** Order the queue is played in when shuffle is on (indexes into the queue). */
    private var activeEngine: AudioEngine = engine
    private var standbyEngine: AudioEngine? = secondaryEngine
    private var shuffleOrder: List<Int> = emptyList()
    private var sleepJob: Job? = null
    private var crossfadeSeconds: Int = 0
    private var userVolume: Float = 1f
    private var transitionMonitorJob: Job? = null
    private var crossfadeFadeInJob: Job? = null
    private var pendingFadeInOnReady = false
    private var prefetchedTrackKey: String? = null
    private var preloadedTrackKey: String? = null
    private var preloadedTrackIdx: Int = -1
    private var crossfadeActive = false
    private var crossfadeTargetIdx = -1

    init {
        activeEngine.listener = this
        startTransitionMonitor()
    }

    // region queue

    override fun playTrack(track: PlaybackTrack) = playQueue(listOf(track), 0)

    override fun playQueue(tracks: List<PlaybackTrack>, startIndex: Int) =
        playQueueAt(tracks, startIndex, startPositionMs = 0L, autoPlay = true)

    override fun playQueueAt(
        tracks: List<PlaybackTrack>,
        startIndex: Int,
        startPositionMs: Long,
        autoPlay: Boolean,
    ) {
        if (tracks.isEmpty()) return
        lock.withLock {
            val index = startIndex.coerceIn(0, tracks.lastIndex)
            _snapshot.value = _snapshot.value.copy(queue = tracks, currentIndex = index, error = null)
            rebuildShuffleOrder(keepFirst = index)
            loadCurrent(autoPlay = autoPlay, startPositionMs = startPositionMs.coerceAtLeast(0L))
        }
    }

    override fun restoreQueue(tracks: List<PlaybackTrack>, startIndex: Int, positionMs: Long) {
        if (tracks.isEmpty()) return
        lock.withLock {
            val index = startIndex.coerceIn(0, tracks.lastIndex)
            _snapshot.value = _snapshot.value.copy(queue = tracks, currentIndex = index, error = null)
            rebuildShuffleOrder(keepFirst = index)
            loadCurrent(autoPlay = false, startPositionMs = positionMs)
        }
    }

    override fun replaceCurrentTrackUri(mediaUri: String, positionMs: Long, autoPlay: Boolean) {
        lock.withLock {
            val snap = _snapshot.value
            val current = snap.currentTrack ?: return@withLock
            val updatedTrack = current.copy(mediaUri = mediaUri)
            val updatedQueue = snap.queue.mapIndexed { index, item ->
                if (index == snap.currentIndex) updatedTrack else item
            }
            _snapshot.value = snap.copy(
                currentTrack = updatedTrack,
                queue = updatedQueue,
                error = null,
            )
            loadCurrent(autoPlay = autoPlay, startPositionMs = positionMs.coerceAtLeast(0L))
        }
    }

    override fun addToQueue(track: PlaybackTrack) {
        lock.withLock {
            val snap = _snapshot.value
            if (snap.queue.isEmpty()) {
                playTrack(track)
                return@withLock
            }
            _snapshot.value = snap.copy(queue = snap.queue + track)
            rebuildShuffleOrder(keepFirst = snap.currentIndex)
        }
    }

    override fun playNext(track: PlaybackTrack) {
        lock.withLock {
            val snap = _snapshot.value
            if (snap.queue.isEmpty()) {
                playTrack(track)
                return@withLock
            }
            val queue = snap.queue.toMutableList().apply { add(snap.currentIndex + 1, track) }
            _snapshot.value = snap.copy(queue = queue)
            rebuildShuffleOrder(keepFirst = snap.currentIndex)
        }
    }

    override fun removeFromQueue(index: Int) {
        lock.withLock {
            val snap = _snapshot.value
            if (index !in snap.queue.indices) return@withLock
            val queue = snap.queue.toMutableList().apply { removeAt(index) }
            when {
                queue.isEmpty() -> {
                    sleepJob?.cancel()
                    sleepJob = null
                    cancelCrossfade()
                    activeEngine.stop()
                    shuffleOrder = emptyList()
                    _snapshot.value = PlaybackSnapshot(
                        shuffleEnabled = snap.shuffleEnabled,
                        repeatMode = snap.repeatMode,
                        playbackSpeed = snap.playbackSpeed,
                    )
                }
                index < snap.currentIndex -> {
                    _snapshot.value = snap.copy(queue = queue, currentIndex = snap.currentIndex - 1)
                    rebuildShuffleOrder(keepFirst = snap.currentIndex - 1)
                }
                index == snap.currentIndex -> {
                    val next = snap.currentIndex.coerceAtMost(queue.lastIndex)
                    _snapshot.value = snap.copy(queue = queue, currentIndex = next)
                    rebuildShuffleOrder(keepFirst = next)
                    loadCurrent(autoPlay = snap.isPlaying, startPositionMs = 0L)
                }
                else -> {
                    _snapshot.value = snap.copy(queue = queue)
                    rebuildShuffleOrder(keepFirst = snap.currentIndex)
                }
            }
        }
    }

    override fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        lock.withLock {
            val snap = _snapshot.value
            if (fromIndex !in snap.queue.indices || toIndex !in snap.queue.indices || fromIndex == toIndex) return@withLock
            val queue = snap.queue.toMutableList()
            val moved = queue.removeAt(fromIndex)
            queue.add(toIndex, moved)
            val current = when (snap.currentIndex) {
                fromIndex -> toIndex
                in minOf(fromIndex, toIndex)..maxOf(fromIndex, toIndex) ->
                    if (fromIndex < toIndex) snap.currentIndex - 1 else snap.currentIndex + 1
                else -> snap.currentIndex
            }
            _snapshot.value = snap.copy(queue = queue, currentIndex = current)
            rebuildShuffleOrder(keepFirst = current)
        }
    }

    override fun skipToQueueItem(index: Int) {
        lock.withLock {
            val snap = _snapshot.value
            if (index !in snap.queue.indices) return@withLock
            _snapshot.value = snap.copy(currentIndex = index, error = null)
            loadCurrent(autoPlay = true, startPositionMs = 0L)
        }
    }

    // endregion

    // region transport

    override fun togglePlayPause() {
        if (_snapshot.value.isPlaying) pause() else play()
    }

    override fun play() {
        lock.withLock {
            val snap = _snapshot.value
            val track = snap.currentTrack ?: return@withLock
            if (pendingRefreshPositionMs >= 0L) {
                val pos = pendingRefreshPositionMs
                pendingRefreshPositionMs = -1L
                _snapshot.value = snap.copy(error = null)
                loadCurrent(autoPlay = true, startPositionMs = pos)
            } else if (snap.status == PlaybackStatus.ENDED || snap.status == PlaybackStatus.ERROR) {
                _snapshot.value = snap.copy(error = null)
                loadCurrent(autoPlay = true, startPositionMs = 0L)
            } else if (!track.isLocal && !track.isLiveStream &&
                (isStreamExpired(track.mediaUri) || headers.headersFor(track.mediaUri).isEmpty())
            ) {
                val resumePos = activeEngine.positionMs.coerceAtLeast(0L)
                _snapshot.value = snap.copy(error = null)
                loadCurrent(autoPlay = true, startPositionMs = resumePos)
            } else {
                activeEngine.play()
                _snapshot.value = snap.copy(isPlaying = true)
            }
        }
    }

    override fun pause() {
        lock.withLock {
            cancelCrossfade()
            activeEngine.pause()
            _snapshot.value = _snapshot.value.copy(isPlaying = false)
        }
    }

    override fun seekTo(positionMs: Long) {
        lock.withLock {
            cancelCrossfade()
            activeEngine.seekTo(positionMs.coerceAtLeast(0L))
        }
    }

    override fun skipToNext() {
        lock.withLock {
            val next = nextIndex(auto = false) ?: return@withLock
            _snapshot.value = _snapshot.value.copy(currentIndex = next, error = null)
            loadCurrent(autoPlay = true, startPositionMs = 0L)
        }
    }

    override fun skipToPrevious() {
        lock.withLock {
            if (activeEngine.positionMs > RESTART_THRESHOLD_MS) {
                cancelCrossfade()
                activeEngine.seekTo(0L)
                return@withLock
            }
            val previous = previousIndex()
            if (previous == null) {
                cancelCrossfade()
                activeEngine.seekTo(0L)
            } else {
                _snapshot.value = _snapshot.value.copy(currentIndex = previous, error = null)
                loadCurrent(autoPlay = true, startPositionMs = 0L)
            }
        }
    }

    override fun toggleShuffle() {
        lock.withLock {
            val snap = _snapshot.value
            _snapshot.value = snap.copy(shuffleEnabled = !snap.shuffleEnabled)
            rebuildShuffleOrder(keepFirst = snap.currentIndex)
        }
    }

    override fun cycleRepeatMode() {
        val next = when (_snapshot.value.repeatMode) {
            RepeatModeConfig.OFF -> RepeatModeConfig.ALL
            RepeatModeConfig.ALL -> RepeatModeConfig.ONE
            RepeatModeConfig.ONE -> RepeatModeConfig.OFF
        }
        setRepeatMode(next)
    }

    override fun setRepeatMode(mode: RepeatModeConfig) {
        lock.withLock { _snapshot.value = _snapshot.value.copy(repeatMode = mode) }
    }

    override fun setPlaybackSpeed(speed: Float) {
        lock.withLock {
            val clamped = speed.coerceIn(0.25f, 3f)
            activeEngine.setSpeed(clamped)
            standbyEngine?.setSpeed(clamped)
            _snapshot.value = _snapshot.value.copy(playbackSpeed = clamped)
        }
    }

    override fun setVolume(volume: Float) {
        lock.withLock {
            val clamped = volume.coerceIn(0f, 1f)
            userVolume = clamped
            if (!crossfadeActive) {
                activeEngine.setVolume(clamped)
                standbyEngine?.setVolume(clamped)
            }
        }
    }

    override fun setCrossfadeSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(0, 12)
        if (crossfadeSeconds == clamped) return
        crossfadeSeconds = clamped
        pendingFadeInOnReady = false
        if (clamped == 0 && crossfadeActive) {
            cancelCrossfade()
        }
    }

    private fun cancelCrossfade() {
        crossfadeActive = false
        crossfadeTargetIdx = -1
        preloadedTrackKey = null
        preloadedTrackIdx = -1
        crossfadeFadeInJob?.cancel()
        pendingFadeInOnReady = false
        standbyEngine?.let {
            it.listener = null
            it.stop()
            it.setVolume(userVolume)
        }
        activeEngine.setVolume(userVolume)
    }

    private fun startTransitionMonitor() {
        transitionMonitorJob?.cancel()
        transitionMonitorJob = scope.launch {
            while (isActive) {
                    var nextDelayMs = 100L
                    val isCurrentlyCrossfading = lock.withLock {
                    val snap = _snapshot.value
                    val current = snap.currentTrack
                    if (snap.isPlaying && current != null && !current.isLiveStream) {
                        val duration = activeEngine.durationMs.takeIf { it > 0L } ?: current.durationMs
                        val position = activeEngine.positionMs.coerceAtLeast(0L)
                        if (duration > 0L) {
                            val remaining = duration - position
                            val nextIdx = nextIndex(auto = true)
                            if (remaining in 1L..15_000L && nextIdx != null && nextIdx != snap.currentIndex) {
                                prefetchNextIfNeeded(snap.queue.getOrNull(nextIdx), nextIdx)
                            }
                            val crossfadeSec = crossfadeSeconds
                            val crossfadeMs = if (crossfadeSec > 0) crossfadeSec * 1_000L else 0L
                            val preloadWindowMs = (crossfadeMs + 10_000L).coerceAtLeast(10_000L)
                            if (remaining in 1L..preloadWindowMs && nextIdx != null && nextIdx != snap.currentIndex) {
                                val nextTrack = snap.queue.getOrNull(nextIdx)
                                val standby = standbyEngine
                                val nextKey = "${nextIdx}:${nextTrack?.id}"
                                if (!crossfadeActive && standby != null && nextTrack != null &&
                                    nextTrack.mediaUri.isNotBlank() && !isStreamExpired(nextTrack.mediaUri) &&
                                    preloadedTrackKey != nextKey
                                ) {
                                    preloadedTrackKey = nextKey
                                    preloadedTrackIdx = nextIdx
                                    standby.listener = null
                                    standby.setVolume(0f)
                                    standby.load(nextTrack.mediaUri, headers.headersFor(nextTrack.mediaUri), false, 0L)
                                    standby.setSpeed(snap.playbackSpeed)
                                }
                            }
                            if (crossfadeSec > 0 && duration > crossfadeMs * 2 && remaining in 1L..crossfadeMs &&
                                nextIdx != null && nextIdx != snap.currentIndex
                            ) {
                                val nextTrack = snap.queue.getOrNull(nextIdx)
                                val standby = standbyEngine
                                if (!crossfadeActive && standby != null && nextTrack != null &&
                                    nextTrack.mediaUri.isNotBlank() && !isStreamExpired(nextTrack.mediaUri)
                                ) {
                                    crossfadeActive = true
                                    crossfadeTargetIdx = nextIdx
                                    standby.listener = null
                                    standby.setVolume(0f)
                                    val nextKey = "${nextIdx}:${nextTrack.id}"
                                    if (preloadedTrackKey == nextKey && preloadedTrackIdx == nextIdx) {
                                        standby.setSpeed(snap.playbackSpeed)
                                        standby.play()
                                    } else {
                                        standby.load(nextTrack.mediaUri, headers.headersFor(nextTrack.mediaUri), true, 0L)
                                        standby.setSpeed(snap.playbackSpeed)
                                    }
                                }
                                val t = (1f - (remaining.toFloat() / crossfadeMs.toFloat())).coerceIn(0f, 1f)
                                val s = t * t * (3f - 2f * t)
                                val angle = s * (PI / 2.0)
                                val outVol = (cos(angle).toFloat() * userVolume).coerceIn(0f, 1f)
                                activeEngine.setVolume(outVol)
                                if (crossfadeActive) {
                                    val inVol = (sin(angle).toFloat() * userVolume).coerceIn(0f, 1f)
                                    standby?.setVolume(inVol)
                                    if (remaining <= 160L) {
                                        completeDeckSwap()
                                    }
                                }
                            } else if (!crossfadeActive && crossfadeFadeInJob?.isActive != true && !pendingFadeInOnReady &&
                                snap.sleepTimerRemainingMs == null
                            ) {
                                activeEngine.setVolume(userVolume)
                                if (remaining > preloadWindowMs + 2_000L) {
                                    nextDelayMs = minOf(1_500L, remaining - preloadWindowMs - 1_000L)
                                }
                            }
                        } else {
                            nextDelayMs = 400L
                        }
                    } else {
                        nextDelayMs = 400L
                    }
                    crossfadeActive
                }
                delay(if (isCurrentlyCrossfading) 40L else nextDelayMs)
            }
        }
    }

    private fun completeGaplessSwap(targetIdx: Int) {
        lock.withLock {
            if (preloadedTrackIdx != targetIdx) return@withLock
            val nextEngine = standbyEngine ?: return@withLock
            val oldEngine = activeEngine
            oldEngine.listener = null
            oldEngine.stop()
            oldEngine.setVolume(userVolume)
            activeEngine = nextEngine
            standbyEngine = oldEngine
            activeEngine.listener = this
            activeEngine.setVolume(userVolume)
            activeEngine.play()
            crossfadeActive = false
            crossfadeTargetIdx = -1
            preloadedTrackKey = null
            preloadedTrackIdx = -1
            prefetchedTrackKey = null
            val snap = _snapshot.value
            if (targetIdx in snap.queue.indices) {
                val track = snap.queue[targetIdx]
                lastLoadedTrackKey = "${targetIdx}:${track.id}"
                retriedRefreshForCurrent = false
                _snapshot.value = snap.copy(
                    currentIndex = targetIdx,
                    status = PlaybackStatus.READY,
                    isPlaying = true,
                    error = null,
                )
            }
        }
    }

    private fun completeDeckSwap() {
        lock.withLock {
            if (!crossfadeActive) return@withLock
            val targetIdx = crossfadeTargetIdx
            val nextEngine = standbyEngine ?: run {
                crossfadeActive = false
                crossfadeTargetIdx = -1
                return@withLock
            }
            val oldEngine = activeEngine
            oldEngine.listener = null
            oldEngine.stop()
            oldEngine.setVolume(userVolume)
            activeEngine = nextEngine
            standbyEngine = oldEngine
            activeEngine.listener = this
            activeEngine.setVolume(userVolume)
            crossfadeActive = false
            crossfadeTargetIdx = -1
            preloadedTrackKey = null
            preloadedTrackIdx = -1
            prefetchedTrackKey = null
            val snap = _snapshot.value
            if (targetIdx in snap.queue.indices) {
                val track = snap.queue[targetIdx]
                lastLoadedTrackKey = "${targetIdx}:${track.id}"
                retriedRefreshForCurrent = false
                _snapshot.value = snap.copy(
                    currentIndex = targetIdx,
                    status = PlaybackStatus.READY,
                    isPlaying = true,
                    error = null,
                )
            }
        }
    }

    private fun prefetchNextIfNeeded(nextTrack: PlaybackTrack?, nextIdx: Int) {
        if (nextTrack == null || nextTrack.isLocal || nextTrack.isLiveStream) return
        val key = "${nextIdx}:${nextTrack.id}"
        if (prefetchedTrackKey == key) return
        val resolver = refreshTrackUri ?: return
        if (nextTrack.mediaUri.isNotBlank() && !isStreamExpired(nextTrack.mediaUri)) return
        prefetchedTrackKey = key
        scope.launch {
            val freshUri = runCatching { resolver.invoke(nextTrack) }.getOrNull() ?: return@launch
            if (freshUri.isBlank()) return@launch
            lock.withLock {
                val latest = _snapshot.value
                val item = latest.queue.getOrNull(nextIdx) ?: return@withLock
                if (item.id == nextTrack.id) {
                    val updated = latest.queue.toMutableList().apply {
                        set(nextIdx, item.copy(mediaUri = freshUri))
                    }
                    _snapshot.value = latest.copy(queue = updated)
                }
            }
        }
    }

    private fun startCrossfadeFadeIn() {
        val fadeDurationMs = (crossfadeSeconds * 500L).coerceIn(400L, 3_000L)
        crossfadeFadeInJob?.cancel()
        crossfadeFadeInJob = scope.launch {
            val steps = 16
            val stepDelay = (fadeDurationMs / steps).coerceAtLeast(16L)
            for (i in 1..steps) {
                val t = i.toFloat() / steps
                val s = t * t * (3f - 2f * t)
                activeEngine.setVolume((s * userVolume).coerceIn(0f, 1f))
                delay(stepDelay)
            }
            activeEngine.setVolume(userVolume)
        }
    }

    override fun clearError() {
        lock.withLock { _snapshot.value = _snapshot.value.copy(error = null) }
    }

    override fun stop() {
        lock.withLock {
            cancelCrossfade()
            activeEngine.stop()
            sleepJob?.cancel()
            _snapshot.value = _snapshot.value.copy(
                isPlaying = false,
                status = PlaybackStatus.IDLE,
                sleepTimerRemainingMs = null,
                sleepTimerEndOfSong = false,
            )
        }
    }

    // endregion

    // region sleep timer

    override fun setSleepTimer(durationMs: Long) {
        lock.withLock {
            sleepJob?.cancel()
            activeEngine.setVolume(userVolume)
            _snapshot.value = _snapshot.value.copy(sleepTimerRemainingMs = durationMs, sleepTimerEndOfSong = false)
            sleepJob = scope.launch {
                val fadeWindowMs = 5_000L.coerceAtMost(durationMs).coerceAtLeast(1_000L)
                var remaining = durationMs
                val tickMs = 200L
                var secondAccumulator = 0L
                while (remaining > 0L) {
                    val step = tickMs.coerceAtMost(remaining)
                    delay(step)
                    remaining -= step
                    secondAccumulator += step
                    if (remaining <= fadeWindowMs) {
                        val fraction = (remaining.toFloat() / fadeWindowMs.toFloat()).coerceIn(0f, 1f)
                        activeEngine.setVolume((fraction * fraction * userVolume).coerceIn(0f, 1f))
                    }
                    if (secondAccumulator >= 1_000L || remaining <= 0L) {
                        secondAccumulator %= 1_000L
                        lock.withLock {
                            _snapshot.value = _snapshot.value.copy(sleepTimerRemainingMs = remaining.coerceAtLeast(0L))
                        }
                    }
                }
                lock.withLock {
                    activeEngine.pause()
                    activeEngine.setVolume(userVolume)
                    _snapshot.value = _snapshot.value.copy(isPlaying = false, sleepTimerRemainingMs = null)
                }
            }
        }
    }

    override fun setSleepTimerEndOfSong() {
        lock.withLock {
            sleepJob?.cancel()
            activeEngine.setVolume(userVolume)
            _snapshot.value = _snapshot.value.copy(sleepTimerRemainingMs = null, sleepTimerEndOfSong = true)
        }
    }

    override fun cancelSleepTimer() {
        lock.withLock {
            sleepJob?.cancel()
            activeEngine.setVolume(userVolume)
            _snapshot.value = _snapshot.value.copy(sleepTimerRemainingMs = null, sleepTimerEndOfSong = false)
        }
    }

    // endregion

    // region engine callbacks (hop to our scope so the engine thread is never re-entered)

    private var consecutiveErrors = 0
    private var loadGeneration = 0
    private var pendingRefreshPositionMs = -1L
    private var retriedRefreshForCurrent = false
    private var lastLoadedTrackKey: String? = null

    override fun onReady(durationMs: Long) {
        consecutiveErrors = 0
        val shouldFadeIn = pendingFadeInOnReady
        pendingFadeInOnReady = false
        if (shouldFadeIn) {
            startCrossfadeFadeIn()
        }
        scope.launch {
            lock.withLock {
                val snap = _snapshot.value
                if (snap.status == PlaybackStatus.BUFFERING || snap.status == PlaybackStatus.IDLE) {
                    _snapshot.value = snap.copy(status = PlaybackStatus.READY)
                }
            }
        }
    }

    override fun onBuffering(isBuffering: Boolean) {
        scope.launch {
            lock.withLock {
                val snap = _snapshot.value
                if (snap.currentTrack == null) return@withLock
                _snapshot.value = snap.copy(
                    status = if (isBuffering) PlaybackStatus.BUFFERING else PlaybackStatus.READY,
                )
            }
        }
    }

    override fun onEnded() {
        scope.launch {
            lock.withLock {
                if (crossfadeActive && crossfadeTargetIdx >= 0) {
                    completeDeckSwap()
                    return@withLock
                }
                val snap = _snapshot.value
                if (snap.sleepTimerEndOfSong) {
                    _snapshot.value = snap.copy(isPlaying = false, sleepTimerEndOfSong = false)
                    return@withLock
                }
                val next = nextIndex(auto = true)
                if (next == null) {
                    activeEngine.setVolume(userVolume)
                    _snapshot.value = snap.copy(isPlaying = false, status = PlaybackStatus.ENDED)
                } else if (crossfadeSeconds == 0 && preloadedTrackIdx == next && standbyEngine != null) {
                    completeGaplessSwap(next)
                } else {
                    pendingFadeInOnReady = true
                    activeEngine.setVolume(0.02f)
                    _snapshot.value = snap.copy(currentIndex = next)
                    loadCurrent(autoPlay = true, startPositionMs = 0L)
                }
            }
        }
    }

    override fun onError(message: String) {
        scope.launch {
            val refreshCandidate: Pair<Int, PlaybackTrack>? = lock.withLock {
                val snap = _snapshot.value
                val track = snap.currentTrack
                if (!retriedRefreshForCurrent &&
                    refreshTrackUri != null &&
                    track != null &&
                    !track.isLocal &&
                    !track.isLiveStream
                ) {
                    retriedRefreshForCurrent = true
                    loadGeneration += 1
                    loadGeneration to track
                } else {
                    null
                }
            }
            if (refreshCandidate != null) {
                val (gen, track) = refreshCandidate
                val freshUri = runCatching { refreshTrackUri?.invoke(track) }.getOrNull()
                if (!freshUri.isNullOrBlank()) {
                    var loaded = false
                    lock.withLock {
                        val snap = _snapshot.value
                        val current = snap.queue.getOrNull(snap.currentIndex)
                        if (gen == loadGeneration && current?.id == track.id) {
                            val resumePos = activeEngine.positionMs.coerceAtLeast(0L)
                            val updatedQueue = snap.queue.toMutableList().apply {
                                set(snap.currentIndex, current.copy(mediaUri = freshUri))
                            }
                            _snapshot.value = snap.copy(
                                queue = updatedQueue,
                                isPlaying = true,
                                status = PlaybackStatus.BUFFERING,
                                error = null,
                            )
                            activeEngine.load(freshUri, headers.headersFor(freshUri), true, resumePos)
                            activeEngine.setSpeed(snap.playbackSpeed)
                            loaded = true
                        }
                    }
                    if (loaded) return@launch
                }
            }
            lock.withLock {
                // A song that can't be played moves on to the next one (a few in a row at most,
                // so being offline doesn't skip through the whole queue).
                if (consecutiveErrors < MAX_SKIPS_ON_ERROR && !_snapshot.value.queue.isEmpty()) {
                    val next = nextIndex(auto = true)
                    if (next != null && next != _snapshot.value.currentIndex) {
                        consecutiveErrors++
                        _snapshot.value = _snapshot.value.copy(currentIndex = next)
                        loadCurrent(autoPlay = true, startPositionMs = 0L)
                        return@withLock
                    }
                }
                _snapshot.value = _snapshot.value.copy(
                    isPlaying = false,
                    status = PlaybackStatus.ERROR,
                    error = PlaybackError(message),
                )
            }
        }
    }

    override fun onExternalPlayStateChanged(isPlaying: Boolean) {
        scope.launch {
            lock.withLock {
                val current = _snapshot.value
                if (current.status == PlaybackStatus.ERROR ||
                    current.queue.getOrNull(current.currentIndex) == null
                ) {
                    return@withLock
                }
                _snapshot.value = current.copy(
                    isPlaying = isPlaying,
                    status = if (current.status == PlaybackStatus.IDLE) PlaybackStatus.READY else current.status,
                )
            }
        }
    }

    // endregion

    private fun loadCurrent(autoPlay: Boolean, startPositionMs: Long) {
        val snap = _snapshot.value
        val track = snap.queue.getOrNull(snap.currentIndex) ?: return
        val trackKey = "${snap.currentIndex}:${track.id}"
        if (lastLoadedTrackKey != trackKey) {
            lastLoadedTrackKey = trackKey
            retriedRefreshForCurrent = false
        }
        if (crossfadeActive) cancelCrossfade()
        val gen = ++loadGeneration
        val needsRefresh = !track.isLocal &&
            !track.isLiveStream &&
            refreshTrackUri != null &&
            (isStreamExpired(track.mediaUri) || headers.headersFor(track.mediaUri).isEmpty())

        if (needsRefresh && !autoPlay) {
            pendingRefreshPositionMs = startPositionMs
            _snapshot.value = snap.copy(
                isPlaying = false,
                status = PlaybackStatus.READY,
                error = null,
            )
            return
        }

        if (needsRefresh) {
            pendingRefreshPositionMs = -1L
            _snapshot.value = snap.copy(
                isPlaying = true,
                status = PlaybackStatus.BUFFERING,
                error = null,
            )
            scope.launch {
                val freshUri = runCatching { refreshTrackUri?.invoke(track) }.getOrNull()
                if (freshUri.isNullOrBlank()) {
                    onError("This track could not be played.")
                    return@launch
                }
                lock.withLock {
                    val latest = _snapshot.value
                    val current = latest.queue.getOrNull(latest.currentIndex) ?: return@withLock
                    if (gen != loadGeneration || current.id != track.id) return@withLock
                    val updatedQueue = latest.queue.toMutableList().apply {
                        set(latest.currentIndex, current.copy(mediaUri = freshUri))
                    }
                    _snapshot.value = latest.copy(
                        queue = updatedQueue,
                        isPlaying = true,
                        status = PlaybackStatus.BUFFERING,
                        error = null,
                    )
                    activeEngine.load(freshUri, headers.headersFor(freshUri), true, startPositionMs)
                    activeEngine.setSpeed(latest.playbackSpeed)
                }
            }
            return
        }

        pendingRefreshPositionMs = -1L
        _snapshot.value = snap.copy(
            isPlaying = autoPlay,
            status = PlaybackStatus.BUFFERING,
            error = null,
        )
        activeEngine.load(track.mediaUri, headers.headersFor(track.mediaUri), autoPlay, startPositionMs)
        activeEngine.setSpeed(snap.playbackSpeed)
    }

    private fun isStreamExpired(uri: String): Boolean {
        if (!uri.startsWith("http", ignoreCase = true)) return false
        val match = EXPIRE_PARAM_REGEX.find(uri) ?: return false
        val expireSec = match.groupValues[1].toLongOrNull() ?: return false
        val nowSec = currentTimeMillis() / 1000L
        return expireSec <= nowSec + 60L
    }

    /** The index that plays after the current one, or null at the end (when not repeating). */
    private fun nextIndex(auto: Boolean): Int? {
        val snap = _snapshot.value
        if (snap.queue.isEmpty()) return null
        if (auto && snap.repeatMode == RepeatModeConfig.ONE) return snap.currentIndex
        val order = playOrder()
        val position = order.indexOf(snap.currentIndex)
        return when {
            position in 0 until order.lastIndex -> order[position + 1]
            snap.repeatMode == RepeatModeConfig.ALL -> order.first()
            else -> null
        }
    }

    private fun previousIndex(): Int? {
        val snap = _snapshot.value
        if (snap.queue.isEmpty()) return null
        val order = playOrder()
        val position = order.indexOf(snap.currentIndex)
        return when {
            position > 0 -> order[position - 1]
            snap.repeatMode == RepeatModeConfig.ALL -> order.last()
            else -> null
        }
    }

    private fun playOrder(): List<Int> {
        val snap = _snapshot.value
        return if (snap.shuffleEnabled && shuffleOrder.size == snap.queue.size) {
            shuffleOrder
        } else {
            snap.queue.indices.toList()
        }
    }

    /** A fresh random order with [keepFirst] (the playing song) first, so shuffle never skips it. */
    private fun rebuildShuffleOrder(keepFirst: Int) {
        val snap = _snapshot.value
        shuffleOrder = if (snap.shuffleEnabled && snap.queue.isNotEmpty()) {
            listOf(keepFirst) + snap.queue.indices.filter { it != keepFirst }.shuffled()
        } else {
            emptyList()
        }
    }

    fun release() {
        sleepJob?.cancel()
        transitionMonitorJob?.cancel()
        crossfadeFadeInJob?.cancel()
        activeEngine.release()
        standbyEngine?.release()
    }

    private companion object {
        const val MAX_SKIPS_ON_ERROR = 3
        const val RESTART_THRESHOLD_MS = 3_000L
        val EXPIRE_PARAM_REGEX = Regex("""[?&]expire=(\d+)""")
    }
}
