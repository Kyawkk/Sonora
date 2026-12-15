package com.kyawzinlinn.sonora.playback

import com.kyawzinlinn.sonora.playback.model.PlaybackSnapshot

/** Keeps the home-screen widget in step with what is playing (Android only; others ignore it). */
fun interface NowPlayingWidgetSync {
    fun sync(snapshot: PlaybackSnapshot, liked: Boolean)
}

/** Loudness normalization, which each platform's player implements its own way. */
fun interface VolumeNormalizer {
    fun setNormalizeVolume(enabled: Boolean)
}
