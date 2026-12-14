package com.kyawzinlinn.sonora.data.preferences

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/** The app's Documents folder. */
@OptIn(ExperimentalForeignApi::class)
fun iosDocumentsDirectory(): String {
    val documents = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    return requireNotNull(documents?.path)
}

/** `<Documents>/<name>.preferences_pb` */
fun iosPreferencesPath(name: String): String = iosDocumentsDirectory() + "/$name.preferences_pb"
