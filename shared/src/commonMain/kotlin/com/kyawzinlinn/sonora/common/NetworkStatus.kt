package com.kyawzinlinn.sonora.common

import com.kyawzinlinn.sonora.data.network.percentEncode

/** Whether the device is on a metered connection (mobile data); each platform provides its own. */
fun interface NetworkStatus {
    fun isMetered(): Boolean
}

/** `file://` URI for a local path (spaces and other characters percent-encoded, slashes kept). */
fun localPathToFileUri(path: String): String {
    val normalized = path.replace('\\', '/')
    val encoded = percentEncode(normalized).replace("%2F", "/")
    return if (encoded.startsWith("/")) "file://$encoded" else "file:///$encoded"
}
