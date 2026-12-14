package com.kyawzinlinn.sonora.data.update

/** The release ships an unsigned .ipa that people sideload (AltStore / Sideloadly). */
actual fun updateAssetExtensions(): List<String> = listOf(".ipa")
