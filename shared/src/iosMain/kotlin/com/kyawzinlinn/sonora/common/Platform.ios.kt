package com.kyawzinlinn.sonora.common

import platform.Foundation.NSUUID
import platform.Foundation.NSDate
import platform.Foundation.NSRecursiveLock
import platform.Foundation.timeIntervalSince1970

actual fun currentTimeMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()

actual fun logWarn(tag: String, message: String, error: Throwable?) {
    DiagnosticLog.record(tag, message, error)
    println("W/$tag: $message")
    error?.let { println(it.stackTraceToString()) }
}

actual fun readPlatformCrashReport(): String? = null

actual class SimpleLock actual constructor() {
    private val lock = NSRecursiveLock()
    actual fun <T> withLock(block: () -> T): T {
        lock.lock()
        try {
            return block()
        } finally {
            lock.unlock()
        }
    }
}

actual fun randomId(): String = NSUUID().UUIDString()
