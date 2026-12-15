package com.kyawzinlinn.sonora.playback

import com.kyawzinlinn.sonora.common.BoundedCache
import com.kyawzinlinn.sonora.data.network.StreamHeaderSink

/** Remembers the request headers each stream URL needs, for players that load the URL themselves. */
class StreamHeaderStore : StreamHeaderSink {
    private val headersByUri = BoundedCache<String, Map<String, String>>(maxSize = 64)

    override fun putHeaders(uri: String, headers: Map<String, String>) {
        if (uri.isNotBlank() && headers.isNotEmpty()) headersByUri[uri] = headers
    }

    fun headersFor(uri: String): Map<String, String> = headersByUri[uri].orEmpty()
}
