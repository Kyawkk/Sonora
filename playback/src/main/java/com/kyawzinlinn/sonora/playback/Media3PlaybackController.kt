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
    @Volatile private var userVolume: Float = 1f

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
            syncSnapshotFromPlayer(rebuildQueue = false)
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncSnapshotFromPlayer(rebuildQueue = false)
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (_snapshot.value.sleepTimerEndOfSong &&
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO
            ) {
                mediaController?.pause()
                cancelSleepTimer()
            }
            syncSnapshotFromPlayer(rebuildQueue = false)
        }

        override fun onTimelineChanged(timeline: Timeline, reason: Int) {
            syncSnapshotFromPlayer(rebuildQueue = true)
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncSnapshotFromPlayer(rebuildQueue = false)
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncSnapshotFromPlayer(rebuildQueue = false)
        }

        override fun onPlayerError(error: PlaybackException) {
            android.util.Log.w(
                "Sonora.Playback",
                "Media3 player error: ${error.errorCodeName} ${error.message}",
                error,
            )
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

    override fun playQueue(tracks: List<PlaybackTrack>, startIndex: Int) =
        playQueueAt(tracks, startIndex, startPositionMs = 0L, autoPlay = true)

    override fun playQueueAt(
        tracks: List<PlaybackTrack>,
        startIndex: Int,
        startPositionMs: Long,
        autoPlay: Boolean,
    ) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        withController { controller ->
            _snapshot.update { it.copy(error = null) }
            controller.setMediaItems(tracks.map { it.toMediaItem() }, safeIndex, startPositionMs.coerceAtLeast(0L))
            controller.setPlaybackSpeed(playbackSpeed)
            controller.prepare()
            if (autoPlay) controller.play() else controller.pause()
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

    override fun replaceCurrentTrackUri(mediaUri: String, positionMs: Long, autoPlay: Boolean) {
        withController { controller ->
            val currentIndex = controller.currentMediaItemIndex
            val snap = _snapshot.value
            val current = snap.currentTrack ?: return@withController
            if (currentIndex !in 0 until controller.mediaItemCount) return@withController
            val safePositionMs = if (current.durationMs > 0L) {
                positionMs.coerceIn(0L, current.durationMs)
            } else {
                positionMs.coerceAtLeast(0L)
            }
            val updatedTrack = current.copy(mediaUri = mediaUri)
            val updatedQueue = snap.queue.mapIndexed { index, item ->
                if (index == currentIndex) updatedTrack else item
            }
            _snapshot.update {
                it.copy(
                    currentTrack = updatedTrack,
                    queue = updatedQueue,
                    status = PlaybackStatus.BUFFERING,
                    error = null,
                )
            }
            controller.replaceMediaItem(currentIndex, updatedTrack.toMediaItem())
            if (safePositionMs > 0L) {
                controller.seekTo(currentIndex, safePositionMs)
            }
            controller.setPlaybackSpeed(playbackSpeed)
            controller.prepare()
            if (autoPlay) {
                controller.play()
            } else {
                controller.pause()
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
        _snapshot.update { it.copy(error = null) }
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
        _snapshot.update { it.copy(error = null) }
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
        _snapshot.update { it.copy(error = null) }
        withController { controller ->
            if (controller.hasNextMediaItem()) {
                controller.seekToNextMediaItem()
                controller.play()
            }
        }
    }

    override fun skipToPrevious() {
        _snapshot.update { it.copy(error = null) }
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
                    mediaController?.volume = ((remaining.toFloat() / SLEEP_FADE_MS) * userVolume).coerceIn(0f, 1f)
                }
            }
            if (isActive) {
                pause()
                sleepFading = false
                mediaController?.volume = userVolume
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
            mediaController?.volume = userVolume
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
        withController { controller ->
            val args = android.os.Bundle().apply {
                putInt(SonoraPlaybackService.EXTRA_CROSSFADE_SECONDS, clamped)
            }
            controller.sendCustomCommand(
                androidx.media3.session.SessionCommand(SonoraPlaybackService.ACTION_SET_CROSSFADE, android.os.Bundle.EMPTY),
                args,
            )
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

    override fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        userVolume = clamped
        withController { controller ->
            controller.volume = clamped
            val args = android.os.Bundle().apply {
                putFloat(SonoraPlaybackService.EXTRA_USER_VOLUME, clamped)
            }
            controller.sendCustomCommand(
                androidx.media3.session.SessionCommand(SonoraPlaybackService.ACTION_SET_VOLUME, android.os.Bundle.EMPTY),
                args,
            )
        }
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

    private fun syncSnapshotFromPlayer(rebuildQueue: Boolean = true) {
        val controller = mediaController ?: return
        val existingQueue = _snapshot.value.queue
        val queue = if (rebuildQueue || existingQueue.size != controller.mediaItemCount) {
            List(controller.mediaItemCount) { index ->
                controller.getMediaItemAt(index).toPlaybackTrack()
            }
        } else {
            existingQueue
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
