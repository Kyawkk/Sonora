package com.kyawzinlinn.sonora.playback

import com.kyawzinlinn.sonora.common.logWarn
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.setActive
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.AVPlayerItemDidPlayToEndTimeNotification
import platform.AVFoundation.AVPlayerItemStatusFailed
import platform.AVFoundation.AVPlayerItemStatusReadyToPlay
import platform.AVFoundation.AVURLAsset
import platform.AVFoundation.currentItem
import platform.AVFoundation.currentTime
import platform.AVFoundation.duration
import platform.AVFoundation.pause
import platform.AVFoundation.play
import platform.AVFoundation.rate
import platform.AVFoundation.replaceCurrentItemWithPlayerItem
import platform.AVFoundation.seekToTime
import platform.AVFoundation.setRate
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMakeWithSeconds
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSURL
import platform.darwin.NSEC_PER_SEC

/**
 * iOS audio through AVPlayer. Request headers go in as `AVURLAssetHTTPHeaderFieldsKey`.
 * Background playback also needs the "Audio" background mode in the iOS app's Info.plist.
 */
@OptIn(ExperimentalForeignApi::class)
class AvPlayerAudioEngine : AudioEngine {
    override var listener: AudioEngine.Listener? = null

    private val player = AVPlayer()
    private var rate: Float = 1f
    private var observer: Any? = null
    private var wantsPlaying = false
    private var readyReported = false

    init {
        runCatching {
            val session = AVAudioSession.sharedInstance()
            session.setCategory(AVAudioSessionCategoryPlayback, null)
            session.setActive(true, null)
        }.onFailure { logWarn("Sonora.Playback", "Audio session setup failed", it) }
    }

    override fun load(uri: String, headers: Map<String, String>, autoPlay: Boolean, startPositionMs: Long) {
        val url = NSURL.URLWithString(uri)
        if (url == null) {
            listener?.onError("This track could not be played.")
            return
        }
        observer?.let { NSNotificationCenter.defaultCenter.removeObserver(it) }
        readyReported = false
        wantsPlaying = autoPlay
        val options: Map<Any?, *> = if (headers.isEmpty()) {
            emptyMap<Any?, Any?>()
        } else {
            mapOf("AVURLAssetHTTPHeaderFieldsKey" to headers)
        }
        val item = AVPlayerItem.playerItemWithAsset(AVURLAsset.URLAssetWithURL(url, options))
        observer = NSNotificationCenter.defaultCenter.addObserverForName(
            name = AVPlayerItemDidPlayToEndTimeNotification,
            `object` = item,
            queue = NSOperationQueue.mainQueue,
        ) { _ -> listener?.onEnded() }
        player.replaceCurrentItemWithPlayerItem(item)
        if (startPositionMs > 0L) seekTo(startPositionMs)
        listener?.onBuffering(true)
        if (autoPlay) {
            player.play()
            player.setRate(rate)
        }
    }

    /** AVPlayer reports readiness and failure through KVO; polling the item keeps this simple. */
    fun pollState() {
        val item = player.currentItem ?: return
        when (item.status) {
            AVPlayerItemStatusReadyToPlay -> if (!readyReported) {
                readyReported = true
                listener?.onBuffering(false)
                listener?.onReady(durationMs)
            }
            AVPlayerItemStatusFailed -> {
                readyReported = true
                listener?.onError(item.error?.localizedDescription ?: "This track could not be played.")
            }
            else -> Unit
        }
    }

    override fun play() {
        wantsPlaying = true
        player.play()
        player.setRate(rate)
    }

    override fun pause() {
        wantsPlaying = false
        player.pause()
    }

    override fun stop() {
        wantsPlaying = false
        player.pause()
        player.replaceCurrentItemWithPlayerItem(null)
    }

    override fun seekTo(positionMs: Long) {
        player.seekToTime(CMTimeMakeWithSeconds(positionMs / 1000.0, NSEC_PER_SEC.toInt()))
    }

    override fun setSpeed(speed: Float) {
        rate = speed
        if (wantsPlaying) player.setRate(speed)
    }

    override val positionMs: Long
        get() {
            pollState()
            val seconds = CMTimeGetSeconds(player.currentTime())
            return if (seconds.isNaN()) 0L else (seconds * 1000).toLong()
        }

    override val bufferedPositionMs: Long get() = positionMs

    override val durationMs: Long
        get() {
            val item = player.currentItem ?: return 0L
            val seconds = CMTimeGetSeconds(item.duration)
            return if (seconds.isNaN() || seconds.isInfinite()) 0L else (seconds * 1000).toLong()
        }

    override fun release() {
        observer?.let { NSNotificationCenter.defaultCenter.removeObserver(it) }
        player.pause()
    }
}
