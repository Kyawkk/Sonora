package com.kyawzinlinn.sonora.playback.model

data class PlaybackTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    val mediaUri: String,
    val isLocal: Boolean = false,
    val isLiveStream: Boolean = false,
    /** YouTube Music id of the artist, when the song came with one (lets "Go to artist" open the exact profile). */
    val artistId: String? = null,
)

enum class PlaybackStatus {
    IDLE,
    BUFFERING,
    READY,
    ENDED,
    ERROR,
}

enum class RepeatModeConfig {
    OFF,
    ONE,
    ALL,
}

data class PlaybackPosition(
    val positionMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val durationMs: Long = 0L,
)

data class PlaybackError(
    val message: String,
    val isRecoverable: Boolean = true,
)

data class PlaybackSnapshot(
    val currentTrack: PlaybackTrack? = null,
    val queue: List<PlaybackTrack> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeConfig = RepeatModeConfig.OFF,
    val sleepTimerRemainingMs: Long? = null,
    val sleepTimerEndOfSong: Boolean = false,
    val audioSessionId: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val error: PlaybackError? = null,
) {
    val hasNext: Boolean
        get() = queue.isNotEmpty() && (currentIndex in 0 until queue.lastIndex || repeatMode == RepeatModeConfig.ALL)

    val hasPrevious: Boolean
        get() = queue.isNotEmpty() && (currentIndex > 0 || repeatMode == RepeatModeConfig.ALL)
}
