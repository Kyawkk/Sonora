package com.kyawzinlinn.sonora.playback

import com.kyawzinlinn.sonora.common.logWarn
import uk.co.caprica.vlcj.factory.MediaPlayerFactory
import uk.co.caprica.vlcj.player.base.MediaPlayer
import uk.co.caprica.vlcj.player.base.MediaPlayerEventAdapter

/**
 * Desktop audio through VLC (via vlcj). VLC must be installed: it plays the YouTube streams
 * (m4a / webm-opus) and lets us send the headers they need.
 */
class VlcAudioEngine : AudioEngine {
    override var listener: AudioEngine.Listener? = null

    private val factory: MediaPlayerFactory? = try {
        MediaPlayerFactory("--no-video", "--quiet")
    } catch (e: Throwable) {
        logWarn("Sonora.Playback", "VLC could not be started", e)
        null
    }
    private val player: MediaPlayer? = factory?.mediaPlayers()?.newMediaPlayer()

    @Volatile private var startPositionMs: Long = 0L
    @Volatile private var length: Long = 0L
    @Volatile private var lastRate: Float = 1f

    init {
        player?.events()?.addMediaPlayerEventListener(object : MediaPlayerEventAdapter() {
            override fun playing(mediaPlayer: MediaPlayer) {
                if (startPositionMs > 0L) {
                    mediaPlayer.controls().setTime(startPositionMs)
                    startPositionMs = 0L
                }
                listener?.onBuffering(false)
            }

            override fun lengthChanged(mediaPlayer: MediaPlayer, newLength: Long) {
                length = newLength
                listener?.onReady(newLength.coerceAtLeast(0L))
            }

            override fun buffering(mediaPlayer: MediaPlayer, newCache: Float) {
                listener?.onBuffering(newCache < 100f)
            }

            override fun finished(mediaPlayer: MediaPlayer) {
                listener?.onEnded()
            }

            override fun error(mediaPlayer: MediaPlayer) {
                listener?.onError("This track could not be played.")
            }
        })
    }

    override fun load(uri: String, headers: Map<String, String>, autoPlay: Boolean, startPositionMs: Long) {
        val player = player ?: run {
            listener?.onError("Install VLC to play music on desktop (videolan.org).")
            return
        }
        this.startPositionMs = startPositionMs
        length = 0L
        val options = buildList {
            headers["User-Agent"]?.let { add(":http-user-agent=$it") }
            headers["Referer"]?.let { add(":http-referrer=$it") }
        }.toTypedArray()
        if (autoPlay) {
            player.media().play(uri, *options)
        } else {
            player.media().startPaused(uri, *options)
        }
        player.controls().setRate(lastRate)
    }

    override fun play() {
        player?.controls()?.play()
    }

    override fun pause() {
        player?.controls()?.setPause(true)
    }

    override fun stop() {
        player?.controls()?.stop()
    }

    override fun seekTo(positionMs: Long) {
        player?.controls()?.setTime(positionMs)
    }

    override fun setSpeed(speed: Float) {
        lastRate = speed
        player?.controls()?.setRate(speed)
    }

    override val positionMs: Long get() = player?.status()?.time()?.coerceAtLeast(0L) ?: 0L
    override val bufferedPositionMs: Long get() = positionMs
    override val durationMs: Long get() = length.coerceAtLeast(0L)

    override fun release() {
        player?.release()
        factory?.release()
    }
}
