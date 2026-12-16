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

    /** Newest position from the player, so every Now Playing update carries the real time, never an old one. */
    private var latestPositionMs = 0L
    /** What the lock screen was last told (iOS counts on from there), and when. */
    private var sentPositionMs = 0L
    private var sentAtMs = 0L
    /** Track, play state and speed as last published; other snapshot changes don't touch the lock screen. */
    private var publishedKey: String? = null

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
            // The real speed: iOS counts the time on at this rate, so a fixed 1.0 drifts at 1.5x.
            MPNowPlayingInfoPropertyPlaybackRate to if (snapshot.isPlaying) snapshot.playbackSpeed.toDouble() else 0.0,
            MPNowPlayingInfoPropertyElapsedPlaybackTime to latestPositionMs / 1000.0,
        )
        artwork?.let { info[MPMediaItemPropertyArtwork] = it }
        center.nowPlayingInfo = info
        sentPositionMs = latestPositionMs
        sentAtMs = currentTimeMillis()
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
                val trackId = snapshot.currentTrack?.id
                val key = "$trackId|${snapshot.isPlaying}|${snapshot.playbackSpeed}"
                if (key != publishedKey) {
                    // A new song starts at 0, not at where the last one was.
                    if (trackId != publishedKey?.substringBefore('|')) latestPositionMs = 0L
                    publishedKey = key
                    publish(snapshot)
                }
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
            controller.positionFlow.collect { position ->
                latestPositionMs = position.positionMs
                val center = MPNowPlayingInfoCenter.defaultCenter()
                val info = center.nowPlayingInfo ?: return@collect
                val now = currentTimeMillis()
                val snap = lastSnapshot
                val speed = if (snap?.isPlaying == true) snap.playbackSpeed.toDouble() else 0.0
                val expected = sentPositionMs + ((now - sentAtMs) * speed).toLong()
                val jumped = abs(position.positionMs - expected) > 1_500L
                val trackId = lastSnapshot?.currentTrack?.id
                val lengthChanged = position.durationMs > 0L &&
                    (position.durationMs != effectiveDurationMs || trackId != effectiveForTrackId)
                if (jumped || lengthChanged || now - sentAtMs > 10_000L) {
                    val update = mutableMapOf<Any?, Any?>(
                        MPNowPlayingInfoPropertyElapsedPlaybackTime to position.positionMs / 1000.0,
                    )
                    if (position.durationMs > 0L) {
                        update[MPMediaItemPropertyPlaybackDuration] = position.durationMs / 1000.0
                        effectiveDurationMs = position.durationMs
                        effectiveForTrackId = trackId
                    }
                    center.nowPlayingInfo = info + update
                    sentPositionMs = position.positionMs
                    sentAtMs = now
                }
            }
        }
    }
}
