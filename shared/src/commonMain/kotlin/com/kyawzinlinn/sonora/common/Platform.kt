package com.kyawzinlinn.sonora.common

/*
 * The few things shared code needs that differ per platform. Each platform provides its own
 * `actual` in androidMain, desktopMain and iosMain.
 */

/** Milliseconds since 1970-01-01 UTC. */
expect fun currentTimeMillis(): Long

/** Writes a warning to the platform log (logcat on Android, the console elsewhere). */
expect fun logWarn(tag: String, message: String, error: Throwable? = null)

/** Most recent uncaught crash report captured on disk (Desktop/Android), or null if none. */
expect fun readPlatformCrashReport(): String?

/** A small re-entrant lock (`synchronized` is not available in common code). */
expect class SimpleLock() {
    fun <T> withLock(block: () -> T): T
}

/** A random unique id (UUID text). */
expect fun randomId(): String

/**
 * Whether the platform's player can decode Opus/WebM audio streams. iOS (AVPlayer) cannot, so it only
 * gets AAC/M4A streams; a WebM stream would sit loading forever there.
 */
expect fun platformPlaysOpus(): Boolean
