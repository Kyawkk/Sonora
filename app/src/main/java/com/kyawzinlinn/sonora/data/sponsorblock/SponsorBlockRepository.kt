package com.kyawzinlinn.sonora.data.sponsorblock

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import javax.inject.Inject
import javax.inject.Singleton

data class SponsorSegment(
    val startMs: Long,
    val endMs: Long,
)

interface SponsorBlockRepository {
    suspend fun getSponsorSegments(videoId: String): List<SponsorSegment>
}

@Singleton
class SponsorBlockRepositoryImpl @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val json: Json,
) : SponsorBlockRepository {

    private val cache = object : LinkedHashMap<String, List<SponsorSegment>>(50, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<SponsorSegment>>?): Boolean =
            size > 50
    }

    override suspend fun getSponsorSegments(videoId: String): List<SponsorSegment> {
        if (videoId.isBlank() || videoId.startsWith("local:") || videoId.startsWith("r_")) {
            return emptyList()
        }
        synchronized(cache) {
            cache[videoId]?.let { return it }
        }

        return withContext(Dispatchers.IO) {
            try {
                val url = "https://sponsor.ajay.app/api/skipSegments".toHttpUrl().newBuilder()
                    .addQueryParameter("videoID", videoId)
                    .addQueryParameter("category", "sponsor")
                    .build()
                val request = Request.Builder().url(url).get().build()
                val body = okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext emptyList()
                    response.body?.string().orEmpty()
                }
                val array = json.parseToJsonElement(body) as? JsonArray ?: return@withContext emptyList()
                val segments = array.mapNotNull { el ->
                    val segArr = (el as? JsonObject)?.get("segment")?.jsonArray ?: return@mapNotNull null
                    val startSec = segArr.getOrNull(0)?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                    val endSec = segArr.getOrNull(1)?.jsonPrimitive?.doubleOrNull ?: return@mapNotNull null
                    if (endSec <= startSec) null else SponsorSegment(
                        startMs = (startSec * 1_000).toLong(),
                        endMs = (endSec * 1_000).toLong(),
                    )
                }.sortedBy { it.startMs }
                synchronized(cache) { cache[videoId] = segments }
                segments
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SponsorBlockModule {
    @Binds
    @Singleton
    abstract fun bindSponsorBlockRepository(impl: SponsorBlockRepositoryImpl): SponsorBlockRepository
}
