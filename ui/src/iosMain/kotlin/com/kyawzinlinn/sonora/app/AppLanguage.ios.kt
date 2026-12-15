package com.kyawzinlinn.sonora.app

import platform.Foundation.NSUserDefaults

actual fun applyAppLanguage(tag: String?) {
    val defaults = NSUserDefaults.standardUserDefaults
    if (tag.isNullOrBlank()) defaults.removeObjectForKey("AppleLanguages")
    else defaults.setObject(listOf(tag), forKey = "AppleLanguages")
}
