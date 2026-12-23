package com.kyawzinlinn.sonora.common

import java.util.UUID

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

actual fun logWarn(tag: String, message: String, error: Throwable?) {
    DiagnosticLog.record(tag, message, error)
    System.err.println("W/$tag: $message")
    error?.printStackTrace()
}

actual fun readPlatformCrashReport(): String? = DesktopCrashLog.read()

actual class SimpleLock actual constructor() {
    private val lock = Any()
    actual fun <T> withLock(block: () -> T): T = synchronized(lock, block)
}

actual fun randomId(): String = UUID.randomUUID().toString()
