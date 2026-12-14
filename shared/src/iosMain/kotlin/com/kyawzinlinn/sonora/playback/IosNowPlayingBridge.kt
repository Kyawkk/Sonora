package com.kyawzinlinn.sonora.playback

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfURL
import platform.MediaPlayer.MPMediaItemArtwork
import platform.MediaPlayer.MPMediaItemPropertyArtwork
import platform.UIKit.UIImage
import com.kyawzinlinn.sonora.playback.model.PlaybackSnapshot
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
    private var artworkUrl: String? = null
    private var artwork: MPMediaItemArtwork? = null
    private var lastSnapshot: PlaybackSnapshot? = null

    /** Larger covers for the lock screen / Dynamic Island (YouTube image URLs carry their size). */
    private fun sharpUrl(url: String): String =
        url.replace(Regex("=w\\d+-h\\d+[^&]*$"), "=w800-h800-l90-rj")
            .replace(Regex("=s\\d+[^&]*$"), "=s800")

    private fun publish(snapshot: PlaybackSnapshot) {
        val track = snapshot.currentTrack
        val center = MPNowPlayingInfoCenter.defaultCenter()
        if (track == null) {
            center.nowPlayingInfo = null
            return
        }
        val info = mutableMapOf<Any?, Any?>(
            MPMediaItemPropertyTitle to track.title,
            MPMediaItemPropertyArtist to track.artist,
            MPMediaItemPropertyPlaybackDuration to track.durationMs / 1000.0,
            MPNowPlayingInfoPropertyPlaybackRate to if (snapshot.isPlaying) 1.0 else 0.0,
        )
        artwork?.let { info[MPMediaItemPropertyArtwork] = it }
        (center.nowPlayingInfo?.get(MPNowPlayingInfoPropertyElapsedPlaybackTime))?.let {
            info[MPNowPlayingInfoPropertyElapsedPlaybackTime] = it
        }
        center.nowPlayingInfo = info
    }

    private fun loadArtwork(url: String) {
        scope.launch {
            val image = withContext(Dispatchers.Default) {
                val nsUrl = NSURL.URLWithString(sharpUrl(url)) ?: NSURL.URLWithString(url)
                val data = nsUrl?.let { NSData.dataWithContentsOfURL(it) }
                data?.let { UIImage.imageWithData(it) }
            }
            if (image != null && artworkUrl == url) {
                artwork = MPMediaItemArtwork(boundsSize = image.size) { _ -> image }
                lastSnapshot?.let { publish(it) }
            }
        }
    }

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
                lastSnapshot = snapshot
                val url = snapshot.currentTrack?.artworkUrl?.takeIf { it.isNotBlank() }
                if (url != artworkUrl) {
                    artworkUrl = url
                    artwork = null
                    if (url != null) loadArtwork(url)
                }
                publish(snapshot)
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
