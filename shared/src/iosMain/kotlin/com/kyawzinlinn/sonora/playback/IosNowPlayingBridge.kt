package com.kyawzinlinn.sonora.playback

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import platform.MediaPlayer.MPMediaItemPropertyArtist
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess

/**
 * Lock-screen and Control Center: shows the current song there and lets its play, pause, next,
 * previous and scrubber controls drive [controller].
 */
@OptIn(ExperimentalForeignApi::class)
class IosNowPlayingBridge(private val controller: PlaybackController) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var started = false

    fun start() {
        if (started) return
        started = true
        val commands = MPRemoteCommandCenter.sharedCommandCenter()
        commands.playCommand.addTargetWithHandler { _ ->
            controller.play()
            MPRemoteCommandHandlerStatusSuccess
        }
        commands.pauseCommand.addTargetWithHandler { _ ->
            controller.pause()
            MPRemoteCommandHandlerStatusSuccess
        }
        commands.togglePlayPauseCommand.addTargetWithHandler { _ ->
            controller.togglePlayPause()
            MPRemoteCommandHandlerStatusSuccess
        }
        commands.nextTrackCommand.addTargetWithHandler { _ ->
            controller.skipToNext()
            MPRemoteCommandHandlerStatusSuccess
        }
        commands.previousTrackCommand.addTargetWithHandler { _ ->
            controller.skipToPrevious()
            MPRemoteCommandHandlerStatusSuccess
        }

        scope.launch {
            controller.snapshot.collectLatest { snapshot ->
                val track = snapshot.currentTrack
                val center = MPNowPlayingInfoCenter.defaultCenter()
                if (track == null) {
                    center.nowPlayingInfo = null
                } else {
                    center.nowPlayingInfo = mapOf<Any?, Any?>(
                        MPMediaItemPropertyTitle to track.title,
                        MPMediaItemPropertyArtist to track.artist,
                        MPMediaItemPropertyPlaybackDuration to track.durationMs / 1000.0,
                        MPNowPlayingInfoPropertyPlaybackRate to if (snapshot.isPlaying) 1.0 else 0.0,
                    )
                }
            }
        }
        scope.launch {
            controller.positionFlow.collect { position ->
                val center = MPNowPlayingInfoCenter.defaultCenter()
                val info = center.nowPlayingInfo ?: return@collect
                center.nowPlayingInfo = info + mapOf<Any?, Any?>(
                    MPNowPlayingInfoPropertyElapsedPlaybackTime to position.positionMs / 1000.0,
                )
            }
        }
    }
}
