package com.kyawzinlinn.sonora.common

import android.content.Context
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Keeps the most recent uncaught exception on disk so it can be shared from
 * Settings → About → Share last crash log. Nothing leaves the device unless the user shares it.
 */
object CrashLog {
    private const val FILE_NAME = "last_crash.txt"
    private const val MAX_CHARS = 20_000

    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching {
                val trace = StringWriter().also { error.printStackTrace(PrintWriter(it)) }.toString()
                val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val report = buildString {
                    appendLine("Sonora crash report")
                    appendLine("Time: $stamp")
                    appendLine("Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) | ${Build.MANUFACTURER} ${Build.MODEL}")
                    appendLine("Thread: ${thread.name}")
                    appendLine()
                    append(trace.take(MAX_CHARS))
                }
                File(app.filesDir, FILE_NAME).writeText(report)
            }
            previous?.uncaughtException(thread, error)
        }
    }

    /** The saved report, or null if the app hasn't crashed since it was last cleared. */
    fun read(context: Context): String? =
        runCatching {
            File(context.applicationContext.filesDir, FILE_NAME).takeIf { it.exists() }?.readText()
        }.getOrNull()?.takeIf { it.isNotBlank() }

    fun clear(context: Context) {
        runCatching { File(context.applicationContext.filesDir, FILE_NAME).delete() }
    }
}
