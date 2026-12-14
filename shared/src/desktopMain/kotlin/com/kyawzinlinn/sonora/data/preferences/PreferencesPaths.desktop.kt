package com.kyawzinlinn.sonora.data.preferences

import java.io.File

/** `~/.sonora/datastore/<name>.preferences_pb` */
fun desktopPreferencesPath(name: String): String {
    val dir = File(System.getProperty("user.home"), ".sonora/datastore").apply { mkdirs() }
    return File(dir, "$name.preferences_pb").absolutePath
}
