package com.kyawzinlinn.sonora.common

import java.util.UUID

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

// Log.w is kept in release builds (only v/d/i are stripped), so `adb logcat -s Sonora.Net` shows why.
actual fun logWarn(tag: String, message: String, error: Throwable?) {
    DiagnosticLog.record(tag, message, error)
    android.util.Log.w(tag, message, error)
}

actual fun readPlatformCrashReport(): String? = null

actual class SimpleLock actual constructor() {
    private val lock = Any()
    actual fun <T> withLock(block: () -> T): T = synchronized(lock, block)
}

actual fun randomId(): String = UUID.randomUUID().toString()
