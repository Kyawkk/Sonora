package com.kyawzinlinn.sonora.feature.settings

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSFileManager
import platform.Foundation.NSFileSize
import platform.Foundation.NSLocale
import platform.Foundation.NSLocaleCountryCode
import platform.Foundation.NSLocaleIdentifier
import platform.Foundation.NSNumber
import platform.Foundation.currentLocale
import platform.UIKit.UIDevice

actual fun platformCountryName(code: String): String =
    NSLocale.currentLocale.displayNameForKey(NSLocaleCountryCode, code).orEmpty()

actual fun platformLanguageName(tag: String): String {
    val id = tag.replace('-', '_')
    val own = NSLocale(localeIdentifier = id)
    return own.displayNameForKey(NSLocaleIdentifier, id)
        ?.replaceFirstChar { it.uppercase() }
        ?: tag
}

@OptIn(ExperimentalForeignApi::class)
actual fun fileSizeBytes(path: String): Long {
    val attributes = NSFileManager.defaultManager.attributesOfItemAtPath(path, error = null) ?: return 0L
    return (attributes[NSFileSize] as? NSNumber)?.longLongValue ?: 0L
}

actual fun platformSystemInfo(): String {
    val device = UIDevice.currentDevice
    return "${device.systemName} ${device.systemVersion} | ${device.model}"
}

actual fun platformDefaultRegion(): String =
    (NSLocale.currentLocale.objectForKey(NSLocaleCountryCode) as? String) ?: "US"

actual fun platformSupportsFloatingLyrics(): Boolean = false
