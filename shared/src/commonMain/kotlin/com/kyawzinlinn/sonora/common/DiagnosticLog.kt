package com.kyawzinlinn.sonora.common

/**
 * Thread-safe in-memory ring buffer of recent non-sensitive warning/playback logs across all
 * platforms (Android, iOS, Desktop). Included when the user taps "Copy diagnostics" in Settings.
 */
object DiagnosticLog {
    private const val MAX_ENTRIES = 120
    private const val MAX_ENTRY_CHARS = 500
    private val lock = SimpleLock()
    private val entries = ArrayDeque<String>(MAX_ENTRIES)

    private val sensitiveParamRegex = Regex(
        """(?i)(sig|lsig|signature|token|auth|cookie|key|secret|password|ip)=[^&\s]+""",
    )

    fun record(tag: String, message: String, error: Throwable? = null) {
        val sanitizedMsg = sanitize(message)
        val errorPart = error?.let { err ->
            val cls = err::class.simpleName ?: "Throwable"
            val msg = err.message?.let { ": ${sanitize(it)}" }.orEmpty()
            " ($cls$msg)"
        }.orEmpty()
        val line = "[${currentTimeMillis()}] W/$tag: $sanitizedMsg$errorPart"
            .take(MAX_ENTRY_CHARS)
        lock.withLock {
            if (entries.size >= MAX_ENTRIES) {
                entries.removeFirst()
            }
            entries.addLast(line)
        }
    }

    fun dump(): String = lock.withLock {
        if (entries.isEmpty()) "" else entries.joinToString("\n")
    }

    fun clear() {
        lock.withLock { entries.clear() }
    }

    private fun sanitize(input: String): String =
        sensitiveParamRegex.replace(input) { "${it.groupValues[1]}=<redacted>" }
}
