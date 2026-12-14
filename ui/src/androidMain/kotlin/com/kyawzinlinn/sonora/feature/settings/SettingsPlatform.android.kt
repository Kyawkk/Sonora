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
    "Android ${android.os.Build.VERSION.RELEASE} (SDK ${android.os.Build.VERSION.SDK_INT}) | ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}"

actual fun platformDefaultRegion(): String = Locale.getDefault().country.ifBlank { "US" }

actual fun platformSupportsFloatingLyrics(): Boolean = false
