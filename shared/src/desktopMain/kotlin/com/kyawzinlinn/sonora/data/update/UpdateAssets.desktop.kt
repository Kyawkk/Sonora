package com.kyawzinlinn.sonora.data.update

actual fun updateAssetExtensions(): List<String> {
    val os = System.getProperty("os.name").orEmpty().lowercase()
    return when {
        os.contains("mac") -> listOf(".dmg", ".pkg")
        os.contains("win") -> listOf(".msi", ".exe")
        else -> listOf(".deb", ".AppImage", ".rpm")
    }
}
