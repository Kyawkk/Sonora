package com.kyawzinlinn.sonora.playback

import com.kyawzinlinn.sonora.playback.model.PlaybackPosition
import com.kyawzinlinn.sonora.playback.model.PlaybackSnapshot
import com.kyawzinlinn.sonora.playback.model.PlaybackTrack
import com.kyawzinlinn.sonora.playback.model.RepeatModeConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface PlaybackController {
    /** Discrete playback & queue state. Does NOT emit high-frequency position updates. */
    val snapshot: StateFlow<PlaybackSnapshot>

    /** Isolated position stream for seek bars and timestamps only. */
    val positionFlow: Flow<PlaybackPosition>

    fun playTrack(track: PlaybackTrack)
    fun playQueue(tracks: List<PlaybackTrack>, startIndex: Int = 0)
    fun playQueueAt(
        tracks: List<PlaybackTrack>,
        startIndex: Int = 0,
        startPositionMs: Long = 0L,
        autoPlay: Boolean = true,
    ) {
        playQueue(tracks, startIndex)
        if (startPositionMs > 0L) seekTo(startPositionMs)
        if (!autoPlay) pause()
    }
    fun restoreQueue(tracks: List<PlaybackTrack>, startIndex: Int = 0, positionMs: Long = 0L)
    fun replaceCurrentTrackUri(mediaUri: String, positionMs: Long = 0L, autoPlay: Boolean = true)
    fun addToQueue(track: PlaybackTrack)
    fun playNext(track: PlaybackTrack)
    fun removeFromQueue(index: Int)
    fun moveQueueItem(fromIndex: Int, toIndex: Int)
    fun skipToQueueItem(index: Int)

    fun togglePlayPause()
    fun play()
    fun pause()
    fun seekTo(positionMs: Long)
    fun skipToNext()
    fun skipToPrevious()
    fun toggleShuffle()
    fun cycleRepeatMode()
    fun setRepeatMode(mode: RepeatModeConfig)

    fun setSleepTimer(durationMs: Long)
    fun setSleepTimerEndOfSong()
    fun cancelSleepTimer()
    fun setCrossfadeSeconds(seconds: Int)
    fun setPlaybackSpeed(speed: Float)
    fun setVolume(volume: Float) {}

    fun clearError()
    fun stop()
}
