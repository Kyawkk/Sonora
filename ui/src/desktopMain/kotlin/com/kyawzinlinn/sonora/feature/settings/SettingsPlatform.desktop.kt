package com.kyawzinlinn.sonora.feature.settings

import java.io.File
import java.util.Locale

actual fun platformCountryName(code: String): String =
    runCatching { Locale.Builder().setRegion(code).build().displayCountry }.getOrNull().orEmpty()

actual fun platformLanguageName(tag: String): String {
    val locale = Locale.forLanguageTag(tag)
    return locale.getDisplayName(locale).replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
}

actual fun fileSizeBytes(path: String): Long = File(path).takeIf { it.exists() }?.length() ?: 0L

actual fun platformSystemInfo(): String =
    "${System.getProperty("os.name")} ${System.getProperty("os.version")} (${System.getProperty("os.arch")}) | Java ${System.getProperty("java.version")}"

actual fun platformDefaultRegion(): String = Locale.getDefault().country.ifBlank { "US" }

actual fun platformSupportsFloatingLyrics(): Boolean = true
