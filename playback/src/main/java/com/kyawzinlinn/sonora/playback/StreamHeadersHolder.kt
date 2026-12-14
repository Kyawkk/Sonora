package com.kyawzinlinn.sonora.playback

import com.kyawzinlinn.sonora.data.network.StreamHeaderSink
import java.util.Collections
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StreamHeadersHolder @Inject constructor() : StreamHeaderSink {
    private val headersByUri: MutableMap<String, Map<String, String>> =
        Collections.synchronizedMap(
            object : LinkedHashMap<String, Map<String, String>>(64, 0.75f, true) {
                override fun removeEldestEntry(
                    eldest: MutableMap.MutableEntry<String, Map<String, String>>?,
                ): Boolean = size > 64
            },
        )

    override fun putHeaders(uri: String, headers: Map<String, String>) {
        if (uri.isNotBlank() && headers.isNotEmpty()) {
            headersByUri[uri] = headers
        }
    }

    fun getHeaders(uri: String): Map<String, String> = headersByUri[uri].orEmpty()
}
