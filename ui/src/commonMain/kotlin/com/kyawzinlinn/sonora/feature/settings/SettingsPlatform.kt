package com.kyawzinlinn.sonora.feature.settings

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.kyawzinlinn.sonora.data.preferences.AppPreferences
import kotlin.math.roundToInt

/**
 * What differs between the apps. Settings shows every setting that works on the current platform;
 * the slots let Android add its own rows (overlay permission, battery help, APK updates, crash
 * report, stream cache) without the shared pages knowing about them.
 */
class SettingsPlatform(
    val dynamicColorSupported: Boolean = false,
    val equalizerSupported: Boolean = false,
    val desktopEqSupported: Boolean = false,
    val backupSupported: Boolean = false,
    val localSyncSupported: Boolean = false,
    /** Whether this app keeps a stream cache that "Clear cache" can empty. */
    val cacheSupported: Boolean = true,
    val systemInfo: String = platformSystemInfo(),
    val playbackExtras: @Composable ColumnScope.(AppPreferences, SettingsActions) -> Unit = { _, _ -> },
    val storageExtras: @Composable ColumnScope.(SettingsActions) -> Unit = {},
    val aboutExtras: @Composable ColumnScope.(SettingsActions) -> Unit = {},
    val updatesPage: (@Composable ColumnScope.() -> Unit)? = null,
)

val LocalSettingsPlatform = compositionLocalOf { SettingsPlatform() }

data class StorageStats(
    val downloadedBytes: Long = 0L,
    val cacheBytes: Long = 0L,
    val downloadCount: Int = 0,
) {
    fun formattedDownloads(): String = formatShortFileSize(downloadedBytes)
    fun formattedCache(): String = formatShortFileSize(cacheBytes)
}

/** "1.2 MB", "340 kB", "12 MB" — decimal units, like Android's own file size text. */
fun formatShortFileSize(bytes: Long): String {
    if (bytes < 1000L) return "$bytes B"
    val units = listOf("kB", "MB", "GB", "TB")
    var value = bytes / 1000.0
    var index = 0
    while (value >= 1000.0 && index < units.lastIndex) {
        value /= 1000.0
        index++
    }
    val text = if (value >= 10.0) {
        value.roundToInt().toString()
    } else {
        val tenths = (value * 10).roundToInt()
        "${tenths / 10}.${tenths % 10}"
    }
    return "$text ${units[index]}"
}

/** A country's name in the device language, e.g. "Vietnam"; blank when unknown. */
expect fun platformCountryName(code: String): String

/** A language's own name, e.g. "Tiếng Việt", from a tag like "vi" or "zh-CN". */
expect fun platformLanguageName(tag: String): String

/** Size of a file in bytes, 0 when it doesn't exist. */
expect fun fileSizeBytes(path: String): Long

/** Device and OS line for diagnostics. */
expect fun platformSystemInfo(): String

/** The device's region code (e.g. "VN") used when the content region is "Automatic". */
expect fun platformDefaultRegion(): String

/** True where Sonora can float the current lyric line above other windows (Desktop). */
expect fun platformSupportsFloatingLyrics(): Boolean
