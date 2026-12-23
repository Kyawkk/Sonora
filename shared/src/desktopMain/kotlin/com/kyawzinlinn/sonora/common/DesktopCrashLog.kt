package com.kyawzinlinn.sonora.common

import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Captures uncaught JVM exceptions on Desktop to `~/.sonora/last_crash.txt` so users can attach
 * them when reporting playback or UI issues.
 */
object DesktopCrashLog {
    private const val MAX_CHARS = 20_000

    private fun crashFile(): File =
        File(File(System.getProperty("user.home"), ".sonora"), "last_crash.txt")

    fun install() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val file = crashFile()
                file.parentFile?.mkdirs()
                val trace = StringWriter().also { error.printStackTrace(PrintWriter(it)) }.toString()
                val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val os = "${System.getProperty("os.name")} ${System.getProperty("os.version")} (${System.getProperty("os.arch")})"
                val report = buildString {
                    appendLine("Sonora Desktop crash report")
                    appendLine("Time: $stamp")
                    appendLine("OS: $os | JVM ${System.getProperty("java.version")}")
                    appendLine("Thread: ${thread.name}")
                    appendLine()
                    append(trace.take(MAX_CHARS))
                }
                file.writeText(report)
            }
            previous?.uncaughtException(thread, error)
        }
    }

    fun read(): String? = runCatching {
        crashFile().takeIf { it.exists() }?.readText()?.takeIf { it.isNotBlank() }
    }.getOrNull()

    fun clear() {
        runCatching { crashFile().delete() }
    }
}
