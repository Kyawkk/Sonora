package com.kyawzinlinn.sonora.data.sponsorblock

import com.kyawzinlinn.sonora.common.BoundedCache
import com.kyawzinlinn.sonora.data.network.HttpRequest
import com.kyawzinlinn.sonora.data.network.HttpTransport
import com.kyawzinlinn.sonora.data.network.buildUrl
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

data class SponsorSegment(
    val startMs: Long,
    val endMs: Long,
)

interface SponsorBlockRepository {
    suspend fun getSponsorSegments(videoId: String): List<SponsorSegment>
}

class SponsorBlockRepositoryImpl(
    private val transport: HttpTransport,
    private val json: Json,
) : SponsorBlockRepository {

    private val cache = BoundedCache<String, List<SponsorSegment>>(maxSize = 50)

    override suspend fun getSponsorSegments(videoId: String): List<SponsorSegment> {
        if (videoId.isBlank() || videoId.startsWith("local:") || videoId.startsWith("r_")) {
            return emptyList()
        }
        cache[videoId]?.let { return it }

        return try {
            val url = buildUrl(
                "https://sponsor.ajay.app/api/skipSegments",
                listOf("videoID" to videoId, "category" to "sponsor"),
            )
            val response = transport.execute(HttpRequest(url, timeoutMs = 8_000L))
            if (!response.isSuccessful) return emptyList()
            val array = json.parseToJsonElement(response.body) as? JsonArray ?: return emptyList()
            val segments = array.mapNotNull { el ->
                val segArr = (el as? JsonObject)?.get("segment")?.jsonArray ?: return@mapNotNull null
                val startSec = segArr.getOrNull(0)?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                val endSec = segArr.getOrNull(1)?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                if (endSec <= startSec) null else SponsorSegment(
                    startMs = (startSec * 1_000).toLong().coerceAtLeast(0L),
                    endMs = (endSec * 1_000).toLong(),
                )
            }.sortedBy { it.startMs }
            cache[videoId] = segments
            segments
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            emptyList()
        }
    }
}
