package com.kyawzinlinn.sonora.data.preferences

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/** `<Documents>/<name>.preferences_pb` */
@OptIn(ExperimentalForeignApi::class)
fun iosPreferencesPath(name: String): String {
    val documents = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    return requireNotNull(documents?.path) + "/$name.preferences_pb"
}
