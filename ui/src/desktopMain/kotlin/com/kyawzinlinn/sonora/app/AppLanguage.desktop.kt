package com.kyawzinlinn.sonora.app

import java.util.Locale

private val deviceLocale: Locale = Locale.getDefault()

actual fun applyAppLanguage(tag: String?) {
    Locale.setDefault(if (tag.isNullOrBlank()) deviceLocale else Locale.forLanguageTag(tag))
}
