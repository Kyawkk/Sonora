package com.kyawzinlinn.sonora.feature.player

import com.kyawzinlinn.sonora.playback.PlaybackController
import com.kyawzinlinn.sonora.playback.model.PlaybackPosition
import com.kyawzinlinn.sonora.playback.model.PlaybackSnapshot
import com.kyawzinlinn.sonora.playback.model.PlaybackTrack
import com.kyawzinlinn.sonora.playback.model.RepeatModeConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackViewModelTest {

    @Test
    fun `viewModel forwards transport and timer intents to controller`() {
        val controller = FakePlaybackController()
        val viewModel = PlaybackViewModel(controller)

        viewModel.togglePlayPause()
        assertTrue(controller.snapshot.value.isPlaying)

        viewModel.toggleShuffle()
        assertTrue(controller.snapshot.value.shuffleEnabled)

        viewModel.cycleRepeatMode()
        assertEquals(RepeatModeConfig.ALL, controller.snapshot.value.repeatMode)

        viewModel.setSleepTimer(900_000L)
        assertEquals(900_000L, controller.snapshot.value.sleepTimerRemainingMs)

        viewModel.cancelSleepTimer()
        assertEquals(null, controller.snapshot.value.sleepTimerRemainingMs)
    }

    private class FakePlaybackController : PlaybackController {
        private val _snapshot = MutableStateFlow(PlaybackSnapshot())
        override val snapshot: StateFlow<PlaybackSnapshot> = _snapshot.asStateFlow()
        override val positionFlow: Flow<PlaybackPosition> = MutableStateFlow(PlaybackPosition())

        override fun playTrack(track: PlaybackTrack) {}
        override fun playQueue(tracks: List<PlaybackTrack>, startIndex: Int) {}
        override fun restoreQueue(tracks: List<PlaybackTrack>, startIndex: Int, positionMs: Long) {}
        override fun replaceCurrentTrackUri(mediaUri: String, positionMs: Long, autoPlay: Boolean) {}
        override fun addToQueue(track: PlaybackTrack) {}
        override fun playNext(track: PlaybackTrack) {}
        override fun removeFromQueue(index: Int) {}
        override fun moveQueueItem(fromIndex: Int, toIndex: Int) {}
        override fun skipToQueueItem(index: Int) {}
        override fun play() { _snapshot.update { it.copy(isPlaying = true) } }
        override fun pause() { _snapshot.update { it.copy(isPlaying = false) } }
        override fun togglePlayPause() { _snapshot.update { it.copy(isPlaying = !it.isPlaying) } }
        override fun seekTo(positionMs: Long) {}
        override fun skipToNext() {}
        override fun skipToPrevious() {}
        override fun toggleShuffle() { _snapshot.update { it.copy(shuffleEnabled = !it.shuffleEnabled) } }
        override fun cycleRepeatMode() {
            val next = when (_snapshot.value.repeatMode) {
                RepeatModeConfig.OFF -> RepeatModeConfig.ALL
                RepeatModeConfig.ALL -> RepeatModeConfig.ONE
                RepeatModeConfig.ONE -> RepeatModeConfig.OFF
            }
            setRepeatMode(next)
        }
        override fun setRepeatMode(mode: RepeatModeConfig) { _snapshot.update { it.copy(repeatMode = mode) } }
        override fun setSleepTimer(durationMs: Long) {
            _snapshot.update { it.copy(sleepTimerRemainingMs = durationMs, sleepTimerEndOfSong = false) }
        }
        override fun setSleepTimerEndOfSong() {
            _snapshot.update { it.copy(sleepTimerRemainingMs = null, sleepTimerEndOfSong = true) }
        }
        override fun cancelSleepTimer() {
            _snapshot.update { it.copy(sleepTimerRemainingMs = null, sleepTimerEndOfSong = false) }
        }
        override fun setPlaybackSpeed(speed: Float) {
            _snapshot.update { it.copy(playbackSpeed = speed) }
        }
        override fun setCrossfadeSeconds(seconds: Int) {}
        override fun clearError() { _snapshot.update { it.copy(error = null) } }
        override fun stop() {}
    }
}
