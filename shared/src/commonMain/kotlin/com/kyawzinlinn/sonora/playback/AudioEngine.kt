package com.kyawzinlinn.sonora.playback

/**
 * The part of a player that actually makes sound: Desktop uses FFmpeg, iOS uses AVPlayer.
 * [EnginePlaybackController] puts the queue, shuffle, repeat and sleep timer on top of one.
 *
 * Calls may arrive from any thread; an engine moves them to the thread its player needs.
 * Listener callbacks may come from any thread and must never be answered by calling back into
 * the engine on that same call stack (controllers hop to their own scope first).
 */
interface AudioEngine {
    interface Listener {
        /** The track is loaded; [durationMs] is 0 for a live stream. */
        fun onReady(durationMs: Long)

        /** The track played to its end. */
        fun onEnded()

        fun onError(message: String)

        fun onBuffering(isBuffering: Boolean)

        /** Called when the OS pauses or resumes playback externally (e.g. phone call or headphone unplug). */
        fun onExternalPlayStateChanged(isPlaying: Boolean) {}
    }

    var listener: Listener?

    /** Loads [uri] with the request [headers] it needs. Starts playing when [autoPlay]. */
    fun load(uri: String, headers: Map<String, String>, autoPlay: Boolean, startPositionMs: Long)

    fun play()
    fun pause()
    fun stop()
    fun seekTo(positionMs: Long)
    fun setSpeed(speed: Float)
    fun setVolume(volume: Float) {}

    val positionMs: Long
    val bufferedPositionMs: Long
    val durationMs: Long

    fun release()
}
