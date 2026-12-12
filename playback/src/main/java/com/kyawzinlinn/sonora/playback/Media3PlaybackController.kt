package com.kyawzinlinn.sonora.playback

import android.content.ComponentName
import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.kyawzinlinn.sonora.playback.mapper.toMedia3RepeatMode
import com.kyawzinlinn.sonora.playback.mapper.toMediaItem
import com.kyawzinlinn.sonora.playback.mapper.toPlaybackTrack
import com.kyawzinlinn.sonora.playback.mapper.toRepeatModeConfig
import com.kyawzinlinn.sonora.playback.model.PlaybackError
import com.kyawzinlinn.sonora.playback.model.PlaybackPosition
import com.kyawzinlinn.sonora.playback.model.PlaybackSnapshot
import com.kyawzinlinn.sonora.playback.model.PlaybackStatus
import com.kyawzinlinn.sonora.playback.model.PlaybackTrack
import com.kyawzinlinn.sonora.playback.model.RepeatModeConfig
import com.kyawzinlinn.sonora.playback.service.SonoraPlaybackService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class Media3PlaybackController @Inject constructor(
    @ApplicationContext private val context: Context,
) : PlaybackController {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaController: MediaController? = null
    private val pendingActions = mutableListOf<(MediaController) -> Unit>()
    private var sleepTimerJob: Job? = null
    @Volatile private var sleepFading = false
    private var crossfadeJob: Job? = null
    private var crossfadeFadeInJob: Job? = null
    private var crossfadeSeconds: Int = 0
    private var playbackSpeed: Float = 1.0f

    private val _snapshot = MutableStateFlow(PlaybackSnapshot())
    override val snapshot: StateFlow<PlaybackSnapshot> = _snapshot.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    override val positionFlow: Flow<PlaybackPosition> = _snapshot
        .map { Triple(it.isPlaying, it.currentTrack?.id, it.status) }
        .distinctUntilChanged()
        .flatMapLatest { (isPlaying, _, _) ->
            flow {
                emit(readCurrentPosition())
                if (isPlaying) {
                    while (true) {
                        delay(POSITION_POLL_INTERVAL_MS)
                        emit(readCurrentPosition())
                    }
                }
            }
        }
        .distinctUntilChanged()

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            syncSnapshotFromPlayer()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncSnapshotFromPlayer()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (_snapshot.value.sleepTimerEndOfSong &&
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO
            ) {
                mediaController?.pause()
                cancelSleepTimer()
            } else if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && crossfadeSeconds > 0) {
                startCrossfadeFadeIn()
            } else if (crossfadeSeconds == 0) {
                mediaController?.volume = 1f
            }
            syncSnapshotFromPlayer()
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            syncSnapshotFromPlayer()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncSnapshotFromPlayer()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncSnapshotFromPlayer()
        }

        override fun onPlayerError(error: PlaybackException) {
            _snapshot.update {
                it.copy(
                    status = PlaybackStatus.ERROR,
                    isPlaying = false,
                    error = PlaybackError(
                        message = error.localizedMessage ?: "Playback failed",
                        isRecoverable = true,
                    ),
                )
            }
        }
    }

    init {
        connectToService()
    }

    private fun connectToService() {
        val sessionToken = SessionToken(
            context,
            ComponentName(context, SonoraPlaybackService::class.java),
        )
        val controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture.addListener(
            {
                runCatching { controllerFuture.get() }
                    .onSuccess { controller ->
                        mediaController = controller
                        controller.addListener(playerListener)
                        syncSnapshotFromPlayer()
                        val actions = pendingActions.toList()
                        pendingActions.clear()
                        actions.forEach { it(controller) }
                    }
                    .onFailure { error ->
                        _snapshot.update {
                            it.copy(
                                status = PlaybackStatus.ERROR,
                                error = PlaybackError(
                                    message = error.localizedMessage ?: "Unable to connect to playback service",
                                    isRecoverable = true,
                                ),
                            )
                        }
                    }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    private fun withController(action: (MediaController) -> Unit) {
        val runOnMain = Runnable {
            val controller = mediaController
            if (controller != null) {
                action(controller)
            } else {
                pendingActions.add(action)
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            runOnMain.run()
        } else {
            mainHandler.post(runOnMain)
        }
    }

    override fun playTrack(track: PlaybackTrack) {
        playQueue(listOf(track), startIndex = 0)
    }

    override fun playQueue(tracks: List<PlaybackTrack>, startIndex: Int) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        withController { controller ->
            _snapshot.update { it.copy(error = null) }
            controller.setMediaItems(tracks.map { it.toMediaItem() }, safeIndex, 0L)
            controller.setPlaybackSpeed(playbackSpeed)
            controller.prepare()
            controller.play()
        }
    }

    override fun restoreQueue(tracks: List<PlaybackTrack>, startIndex: Int, positionMs: Long) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        withController { controller ->
            if (controller.mediaItemCount == 0) {
                controller.setMediaItems(
                    tracks.map { it.toMediaItem() },
                    safeIndex,
                    positionMs.coerceAtLeast(0L),
                )
                controller.setPlaybackSpeed(playbackSpeed)
                controller.prepare()
            }
        }
    }

    override fun addToQueue(track: PlaybackTrack) {
        withController { controller ->
            controller.addMediaItem(track.toMediaItem())
            if (controller.playbackState == Player.STATE_IDLE) {
                controller.prepare()
            }
        }
    }

    override fun playNext(track: PlaybackTrack) {
        withController { controller ->
            val insertIndex = if (controller.mediaItemCount == 0) {
                0
            } else {
                (controller.currentMediaItemIndex + 1).coerceAtMost(controller.mediaItemCount)
            }
            controller.addMediaItem(insertIndex, track.toMediaItem())
            if (controller.playbackState == Player.STATE_IDLE) {
                controller.prepare()
            }
        }
    }

    override fun removeFromQueue(index: Int) {
        withController { controller ->
            if (index in 0 until controller.mediaItemCount) {
                controller.removeMediaItem(index)
            }
        }
    }

    override fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        withController { controller ->
            if (fromIndex in 0 until controller.mediaItemCount &&
                toIndex in 0 until controller.mediaItemCount &&
                fromIndex != toIndex
            ) {
                controller.moveMediaItem(fromIndex, toIndex)
            }
        }
    }

    override fun skipToQueueItem(index: Int) {
        withController { controller ->
            if (index in 0 until controller.mediaItemCount) {
                controller.seekToDefaultPosition(index)
                controller.play()
            }
        }
    }

    override fun togglePlayPause() {
        withController { controller ->
            if (controller.isPlaying) {
                controller.pause()
            } else {
                if (controller.playbackState == Player.STATE_IDLE && controller.mediaItemCount > 0) {
                    controller.prepare()
                }
                controller.play()
            }
        }
    }

    override fun play() {
        withController { it.play() }
    }

    override fun pause() {
        withController { it.pause() }
    }

    override fun seekTo(positionMs: Long) {
        withController { controller ->
            controller.seekTo(positionMs.coerceAtLeast(0L))
        }
    }

    override fun skipToNext() {
        withController { controller ->
            if (controller.hasNextMediaItem()) {
                controller.seekToNextMediaItem()
                controller.play()
            }
        }
    }

    override fun skipToPrevious() {
        withController { controller ->
            if (controller.currentPosition > PREVIOUS_RESTART_THRESHOLD_MS) {
                controller.seekTo(0L)
            } else if (controller.hasPreviousMediaItem()) {
                controller.seekToPreviousMediaItem()
                controller.play()
            } else {
                controller.seekTo(0L)
            }
        }
    }

    override fun toggleShuffle() {
        withController { controller ->
            controller.shuffleModeEnabled = !controller.shuffleModeEnabled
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
        withController { controller ->
            controller.repeatMode = mode.toMedia3RepeatMode()
        }
    }

    override fun setSleepTimer(durationMs: Long) {
        if (durationMs <= 0L) {
            cancelSleepTimer()
            return
        }
        sleepTimerJob?.cancel()
        _snapshot.update {
            it.copy(
                sleepTimerRemainingMs = durationMs,
                sleepTimerEndOfSong = false,
            )
        }
        sleepTimerJob = scope.launch {
            var remaining = durationMs
            while (isActive && remaining > 0L) {
                delay(SLEEP_TIMER_TICK_MS)
                remaining = (remaining - SLEEP_TIMER_TICK_MS).coerceAtLeast(0L)
                _snapshot.update { it.copy(sleepTimerRemainingMs = remaining) }
                // Ease the volume down over the last seconds instead of cutting the music off.
                if (remaining in 1L until SLEEP_FADE_MS) {
                    sleepFading = true
                    mediaController?.volume = (remaining.toFloat() / SLEEP_FADE_MS).coerceIn(0f, 1f)
                }
            }
            if (isActive) {
                pause()
                sleepFading = false
                mediaController?.volume = 1f
                _snapshot.update { it.copy(sleepTimerRemainingMs = null) }
            }
        }
    }

    override fun setSleepTimerEndOfSong() {
        sleepTimerJob?.cancel()
        _snapshot.update {
            it.copy(
                sleepTimerRemainingMs = null,
                sleepTimerEndOfSong = true,
            )
        }
    }

    override fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        if (sleepFading) {
            sleepFading = false
            mediaController?.volume = 1f
        }
        _snapshot.update {
            it.copy(
                sleepTimerRemainingMs = null,
                sleepTimerEndOfSong = false,
            )
        }
    }

    override fun setCrossfadeSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(0, 12)
        if (crossfadeSeconds == clamped) return
        crossfadeSeconds = clamped
        crossfadeJob?.cancel()
        crossfadeFadeInJob?.cancel()
        if (clamped == 0) {
            withController { it.volume = 1f }
            return
        }
        crossfadeJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying && !(_snapshot.value.currentTrack?.isLiveStream == true)) {
                    val duration = controller.duration
                    val position = controller.currentPosition
                    val crossfadeMs = clamped * 1_000L
                    if (duration > crossfadeMs * 2 && position >= 0L) {
                        val remaining = duration - position
                        if (remaining in 1L..crossfadeMs && controller.hasNextMediaItem()) {
                            val fraction = (remaining.toFloat() / crossfadeMs.toFloat()).coerceIn(0.22f, 1f)
                            controller.volume = fraction
                        } else if (!sleepFading && crossfadeFadeInJob?.isActive != true && controller.volume < 0.99f) {
                            controller.volume = 1f
                        }
                    }
                }
                delay(120L)
            }
        }
    }

    private fun startCrossfadeFadeIn() {
        val fadeDurationMs = (crossfadeSeconds * 500L).coerceIn(400L, 3_000L)
        crossfadeFadeInJob?.cancel()
        crossfadeFadeInJob = scope.launch {
            val steps = 12
            val stepDelay = fadeDurationMs / steps
            for (i in 1..steps) {
                val vol = 0.25f + (0.75f * (i.toFloat() / steps))
                mediaController?.volume = vol.coerceIn(0.25f, 1f)
                delay(stepDelay)
            }
            mediaController?.volume = 1f
        }
    }

    override fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        playbackSpeed = clamped
        withController { controller ->
            controller.setPlaybackSpeed(clamped)
        }
        _snapshot.update { it.copy(playbackSpeed = clamped) }
    }

    override fun clearError() {
        _snapshot.update { it.copy(error = null) }
    }

    override fun stop() {
        cancelSleepTimer()
        withController { controller ->
            controller.stop()
            controller.clearMediaItems()
        }
    }

    private fun readCurrentPosition(): PlaybackPosition {
        val controller = mediaController ?: return PlaybackPosition()
        val duration = controller.duration.takeIf { it > 0L }
            ?: _snapshot.value.currentTrack?.durationMs
            ?: 0L
        return PlaybackPosition(
            positionMs = controller.currentPosition.coerceAtLeast(0L),
            bufferedPositionMs = controller.bufferedPosition.coerceAtLeast(0L),
            durationMs = duration,
        )
    }

    private fun syncSnapshotFromPlayer() {
        val controller = mediaController ?: return
        val queue = List(controller.mediaItemCount) { index ->
            controller.getMediaItemAt(index).toPlaybackTrack()
        }
        val currentIndex = controller.currentMediaItemIndex
            .takeIf { it in queue.indices } ?: -1
        val currentTrack = queue.getOrNull(currentIndex)
        val status = when (controller.playbackState) {
            Player.STATE_BUFFERING -> PlaybackStatus.BUFFERING
            Player.STATE_READY -> PlaybackStatus.READY
            Player.STATE_ENDED -> PlaybackStatus.ENDED
            else -> if (_snapshot.value.error != null) PlaybackStatus.ERROR else PlaybackStatus.IDLE
        }

        _snapshot.update { previous ->
            previous.copy(
                currentTrack = currentTrack,
                queue = queue,
                currentIndex = currentIndex,
                isPlaying = controller.isPlaying,
                status = status,
                shuffleEnabled = controller.shuffleModeEnabled,
                repeatMode = controller.repeatMode.toRepeatModeConfig(),
                playbackSpeed = controller.playbackParameters.speed,
            )
        }
    }

    private companion object {
        const val POSITION_POLL_INTERVAL_MS = 300L
        const val SLEEP_TIMER_TICK_MS = 1_000L
        const val SLEEP_FADE_MS = 15_000L
        const val PREVIOUS_RESTART_THRESHOLD_MS = 3_000L
    }
}
