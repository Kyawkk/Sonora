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
import platform.MediaPlayer.MPChangePlaybackPositionCommandEvent
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import kotlin.math.abs
import com.kyawzinlinn.sonora.common.currentTimeMillis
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

    /** The length the player reports for the current song; shown on the lock screen like in the app. */
    private var effectiveDurationMs = 0L
    private var effectiveForTrackId: String? = null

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
            MPMediaItemPropertyPlaybackDuration to (if (effectiveForTrackId == track.id && effectiveDurationMs > 0L) effectiveDurationMs else track.durationMs) / 1000.0,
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
        commands.changePlaybackPositionCommand.addTargetWithHandler { event ->
            val seek = event as? MPChangePlaybackPositionCommandEvent
            if (seek != null) controller.seekTo((seek.positionTime * 1000).toLong())
            MPRemoteCommandHandlerStatusSuccess
        }
        scope.launch {
            // The lock screen uses the same length and position as the Now Playing screen. iOS moves the
            // time on by itself while playing, so only changes (a seek, a new length) are sent.
            var lastPos = 0L
            var lastAt = 0L
            controller.positionFlow.collect { position ->
                val center = MPNowPlayingInfoCenter.defaultCenter()
                val info = center.nowPlayingInfo ?: return@collect
                val now = currentTimeMillis()
                val playing = lastSnapshot?.isPlaying == true
                val expected = lastPos + if (playing) now - lastAt else 0L
                val jumped = abs(position.positionMs - expected) > 1_500L
                val trackId = lastSnapshot?.currentTrack?.id
                val lengthChanged = position.durationMs > 0L &&
                    (position.durationMs != effectiveDurationMs || trackId != effectiveForTrackId)
                if (jumped || lengthChanged || now - lastAt > 10_000L) {
                    val update = mutableMapOf<Any?, Any?>(
                        MPNowPlayingInfoPropertyElapsedPlaybackTime to position.positionMs / 1000.0,
                    )
                    if (position.durationMs > 0L) {
                        update[MPMediaItemPropertyPlaybackDuration] = position.durationMs / 1000.0
                        effectiveDurationMs = position.durationMs
                        effectiveForTrackId = trackId
                    }
                    center.nowPlayingInfo = info + update
                    lastPos = position.positionMs
                    lastAt = now
                }
            }
        }
    }
}
