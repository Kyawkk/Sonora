package com.kyawzinlinn.sonora.playback

import com.kyawzinlinn.sonora.common.SimpleLock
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
import kotlinx.coroutines.launch

/**
 * A [PlaybackController] for platforms without Media3: queue, shuffle, repeat, sleep timer and
 * state live here, and an [AudioEngine] does the actual playing.
 */
class EnginePlaybackController(
    private val engine: AudioEngine,
    private val headers: StreamHeaderStore,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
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
            val engineDuration = engine.durationMs
            val metadataDuration = current?.durationMs ?: 0L
            // Trust the player's own length, unless it is missing or far off the song's listed length
            // (some streams report a partial or wrong duration before they are fully loaded).
            val duration = when {
                current?.isLiveStream == true -> 0L
                engineDuration <= 0L -> metadataDuration
                metadataDuration <= 0L -> engineDuration
                kotlin.math.abs(engineDuration - metadataDuration) > 15_000L -> metadataDuration
                else -> engineDuration
            }
            emit(
                PlaybackPosition(
                    positionMs = engine.positionMs.coerceAtLeast(0L),
                    bufferedPositionMs = engine.bufferedPositionMs.coerceAtLeast(0L),
                    durationMs = duration,
                ),
            )
            delay(if (_snapshot.value.isPlaying) 500L else 1_000L)
        }
    }.distinctUntilChanged()

    /** Order the queue is played in when shuffle is on (indexes into the queue). */
    private var shuffleOrder: List<Int> = emptyList()
    private var sleepJob: Job? = null

    init {
        engine.listener = this
    }

    // region queue

    override fun playTrack(track: PlaybackTrack) = playQueue(listOf(track), 0)

    override fun playQueue(tracks: List<PlaybackTrack>, startIndex: Int) {
        if (tracks.isEmpty()) return
        lock.withLock {
            val index = startIndex.coerceIn(0, tracks.lastIndex)
            _snapshot.value = _snapshot.value.copy(queue = tracks, currentIndex = index, error = null)
            rebuildShuffleOrder(keepFirst = index)
            loadCurrent(autoPlay = true, startPositionMs = 0L)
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
                    engine.stop()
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
            if (snap.currentTrack == null) return@withLock
            if (snap.status == PlaybackStatus.ENDED || snap.status == PlaybackStatus.ERROR) {
                _snapshot.value = snap.copy(error = null)
                loadCurrent(autoPlay = true, startPositionMs = 0L)
            } else {
                engine.play()
                _snapshot.value = snap.copy(isPlaying = true)
            }
        }
    }

    override fun pause() {
        lock.withLock {
            engine.pause()
            _snapshot.value = _snapshot.value.copy(isPlaying = false)
        }
    }

    override fun seekTo(positionMs: Long) {
        lock.withLock { engine.seekTo(positionMs.coerceAtLeast(0L)) }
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
            if (engine.positionMs > RESTART_THRESHOLD_MS) {
                engine.seekTo(0L)
                return@withLock
            }
            val previous = previousIndex()
            if (previous == null) {
                engine.seekTo(0L)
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
            engine.setSpeed(clamped)
            _snapshot.value = _snapshot.value.copy(playbackSpeed = clamped)
        }
    }

    /** Crossfade needs two players at once; neither engine does that yet, so this is a no-op. */
    override fun setCrossfadeSeconds(seconds: Int) = Unit

    override fun clearError() {
        lock.withLock { _snapshot.value = _snapshot.value.copy(error = null) }
    }

    override fun stop() {
        lock.withLock {
            engine.stop()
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
            _snapshot.value = _snapshot.value.copy(sleepTimerRemainingMs = durationMs, sleepTimerEndOfSong = false)
            sleepJob = scope.launch {
                var remaining = durationMs
                while (remaining > 0L) {
                    delay(1_000L)
                    remaining -= 1_000L
                    lock.withLock {
                        _snapshot.value = _snapshot.value.copy(sleepTimerRemainingMs = remaining.coerceAtLeast(0L))
                    }
                }
                lock.withLock {
                    engine.pause()
                    _snapshot.value = _snapshot.value.copy(isPlaying = false, sleepTimerRemainingMs = null)
                }
            }
        }
    }

    override fun setSleepTimerEndOfSong() {
        lock.withLock {
            sleepJob?.cancel()
            _snapshot.value = _snapshot.value.copy(sleepTimerRemainingMs = null, sleepTimerEndOfSong = true)
        }
    }

    override fun cancelSleepTimer() {
        lock.withLock {
            sleepJob?.cancel()
            _snapshot.value = _snapshot.value.copy(sleepTimerRemainingMs = null, sleepTimerEndOfSong = false)
        }
    }

    // endregion

    // region engine callbacks (hop to our scope so the engine thread is never re-entered)

    private var consecutiveErrors = 0

    override fun onReady(durationMs: Long) {
        consecutiveErrors = 0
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
                val snap = _snapshot.value
                if (snap.sleepTimerEndOfSong) {
                    _snapshot.value = snap.copy(isPlaying = false, sleepTimerEndOfSong = false)
                    return@withLock
                }
                val next = nextIndex(auto = true)
                if (next == null) {
                    _snapshot.value = snap.copy(isPlaying = false, status = PlaybackStatus.ENDED)
                } else {
                    _snapshot.value = snap.copy(currentIndex = next)
                    loadCurrent(autoPlay = true, startPositionMs = 0L)
                }
            }
        }
    }

    override fun onError(message: String) {
        scope.launch {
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

    // endregion

    private fun loadCurrent(autoPlay: Boolean, startPositionMs: Long) {
        val snap = _snapshot.value
        val track = snap.queue.getOrNull(snap.currentIndex) ?: return
        _snapshot.value = snap.copy(
            isPlaying = autoPlay,
            status = PlaybackStatus.BUFFERING,
            error = null,
        )
        engine.load(track.mediaUri, headers.headersFor(track.mediaUri), autoPlay, startPositionMs)
        engine.setSpeed(snap.playbackSpeed)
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
        engine.release()
    }

    private companion object {
        const val MAX_SKIPS_ON_ERROR = 3
        const val RESTART_THRESHOLD_MS = 3_000L
    }
}
