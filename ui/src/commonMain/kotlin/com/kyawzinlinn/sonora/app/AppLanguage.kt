package com.kyawzinlinn.sonora.app

/**
 * Makes the app's own text follow [tag] ("ko", "zh-TW", …; null = device language). Compose resources
 * read the platform locale when a screen is composed, so callers re-create the UI after this call.
 * Android handles its language itself, so there this does nothing.
 */
expect fun applyAppLanguage(tag: String?)
