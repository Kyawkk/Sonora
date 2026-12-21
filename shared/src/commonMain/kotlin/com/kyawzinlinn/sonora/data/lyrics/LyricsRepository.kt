package com.kyawzinlinn.sonora.data.lyrics

import com.kyawzinlinn.sonora.common.BoundedCache
import com.kyawzinlinn.sonora.common.logWarn
import com.kyawzinlinn.sonora.common.runCatchingCancellable
import com.kyawzinlinn.sonora.data.network.HttpRequest
import com.kyawzinlinn.sonora.data.network.HttpTransport
import com.kyawzinlinn.sonora.data.network.buildUrl
import com.kyawzinlinn.sonora.domain.model.AppError
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.abs

interface LyricsRepository {
    suspend fun fetchLyrics(
        title: String,
        artist: String,
        durationMs: Long = 0L,
        videoId: String? = null,
    ): AppResult<TrackLyrics?>

    /** Bypasses in-memory and offline caches to fetch fresh lyrics from the network. */
    suspend fun refreshLyrics(
        title: String,
        artist: String,
        durationMs: Long = 0L,
        videoId: String? = null,
    ): AppResult<TrackLyrics?> = fetchLyrics(title, artist, durationMs, videoId)
}

/** Title / artist clean-up that turns YouTube names into lyrics search terms. */
object LyricsQueryCleanup {
    /** "Artist - Topic", "ArtistVEVO", "A, B", "A feat. B" → "Artist" / "A". */
    fun cleanArtist(input: String): String = input
        .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""VEVO$"""), "")
        .split(Regex("""\s*(,|\bfeat\.|\bft\.|\bfeaturing\b)\s*""", RegexOption.IGNORE_CASE))
        .firstOrNull()
        .orEmpty()
        .trim()

    /** Strips YouTube noise: "(Official MV)", "[Lyrics]", "ft. X", "Artist - " prefix, "| extra". */
    fun cleanTitle(input: String, artist: String): String {
        var t = input
            .replace(Regex("""\s*\([^)]*\)|\s*\[[^\]]*\]|\s*【[^】]*】"""), "")
            .substringBefore(" | ")
            .replace(Regex("""\s+(feat\.?|ft\.?|featuring)\s+.*$""", RegexOption.IGNORE_CASE), "")
            // Only phrases that are clearly YouTube labels, so titles like "Video Games" survive.
            .replace(
                Regex(
                    """\b(official\s+(music\s+)?(video|audio|mv|m/v|visualizer)|music\s+video|lyrics?\s+video)\b""",
                    RegexOption.IGNORE_CASE,
                ),
                "",
            )
            .replace(Regex("""\s+M/?V$"""), "")
        val dash = t.indexOf(" - ")
        if (dash > 0 && artist.isNotEmpty() && t.substring(0, dash).contains(artist, ignoreCase = true)) {
            t = t.substring(dash + 3)
        }
        return t.replace(Regex("""\s{2,}"""), " ").trim().trim('-', '–', ' ', '\'', '"', '‘', '’', '“', '”')
    }
}

class LrclibLyricsRepository(
    private val transport: HttpTransport,
    private val json: Json,
    private val discovery: MusicDiscoveryRepository? = null,
    /** Whether the user allows the Genius fallback (a Settings switch). */
    private val geniusEnabled: suspend () -> Boolean = { true },
    private val offlineStore: OfflineLyricsStore? = null,
) : LyricsRepository {

    private val genius = GeniusLyricsScraper(transport, json)

    private class CachedLyrics(val lyrics: TrackLyrics?)

    private val cache = BoundedCache<String, CachedLyrics>(MAX_CACHE_ENTRIES)

    override suspend fun fetchLyrics(
        title: String,
        artist: String,
        durationMs: Long,
        videoId: String?,
    ): AppResult<TrackLyrics?> = fetchLyricsInternal(
        title = title,
        artist = artist,
        durationMs = durationMs,
        videoId = videoId,
        forceRefresh = false,
    )

    override suspend fun refreshLyrics(
        title: String,
        artist: String,
        durationMs: Long,
        videoId: String?,
    ): AppResult<TrackLyrics?> = fetchLyricsInternal(
        title = title,
        artist = artist,
        durationMs = durationMs,
        videoId = videoId,
        forceRefresh = true,
    )

    private suspend fun fetchLyricsInternal(
        title: String,
        artist: String,
        durationMs: Long,
        videoId: String?,
        forceRefresh: Boolean,
    ): AppResult<TrackLyrics?> {
        val cleanArtist = cleanArtist(artist)
        val cleanTitle = cleanTitle(title, cleanArtist)
        if (cleanTitle.isEmpty()) {
            return AppResult.Success(null)
        }

        val ytId = videoId?.takeIf { YOUTUBE_ID.matches(it) }
        val cacheKey = "${cleanArtist.lowercase()}::${cleanTitle.lowercase()}::${durationMs / 1_000}::${ytId.orEmpty()}"
        val hadOffline = !videoId.isNullOrBlank() && offlineStore?.exists(videoId) == true

        if (!forceRefresh) {
            cache[cacheKey]?.let { return AppResult.Success(it.lyrics) }

            if (hadOffline && videoId != null) {
                offlineStore?.load(videoId)?.let { offline ->
                    val tagged = offline.copy(isOffline = true)
                    cache[cacheKey] = CachedLyrics(tagged)
                    return AppResult.Success(tagged)
                }
            }
        }

        val result = withContext(Dispatchers.Default) {
            try {
                val lookup = Lookup(durationMs)

                // 0. YouTube Music's own lyrics for this exact song (right song, no guessing).
                val ytm = ytId?.let { id -> (discovery?.getTrackLyrics(id) as? AppResult.Success)?.data }
                if (ytm != null && ytm.timedLines.isNotEmpty()) {
                    val found = TrackLyrics(
                        plainText = ytm.plainText,
                        syncedLines = ytm.timedLines.map { (ms, text) -> LyricsLine(ms, text) },
                        source = "YouTube Music",
                    )
                    cache[cacheKey] = CachedLyrics(found)
                    return@withContext AppResult.Success(found)
                }

                // 1. Exact match on title + artist (+ duration). Best chance of correct timing.
                if (cleanArtist.isNotEmpty()) {
                    lookup.add(
                        request(
                            "get",
                            buildList {
                                add("track_name" to cleanTitle)
                                add("artist_name" to cleanArtist)
                                if (durationMs > 0L) add("duration" to (durationMs / 1_000).toString())
                            },
                        ),
                    )
                    lookup.bestSynced()?.let { return@withContext lookup.finish(cacheKey, it, synced = true) }

                    // 2. Search by title + artist.
                    lookup.add(request("search", listOf("track_name" to cleanTitle, "artist_name" to cleanArtist)))
                    lookup.bestSynced()?.let { return@withContext lookup.finish(cacheKey, it, synced = true) }
                }

                // 3. Broad search ("title artist") — catches odd artist names and featured credits.
                lookup.add(request("search", listOf("q" to "$cleanTitle $cleanArtist".trim())))
                lookup.bestSynced()?.let { return@withContext lookup.finish(cacheKey, it, synced = true) }

                // 4. LRCLIB has nothing timed: ask lrcmux (Deezer / KuGou / YouTube Music lyrics).
                fetchFromLrcmux(cleanTitle, cleanArtist, durationMs)?.let { found ->
                    cache[cacheKey] = CachedLyrics(found)
                    return@withContext AppResult.Success(found)
                }

                // No timed lyrics anywhere: plain lyrics, YouTube Music's first (it is this exact song).
                if (ytm != null && ytm.plainText.isNotBlank()) {
                    val found = TrackLyrics(ytm.plainText, emptyList(), "YouTube Music")
                    cache[cacheKey] = CachedLyrics(found)
                    return@withContext AppResult.Success(found)
                }
                lookup.bestPlain()?.let { return@withContext lookup.finish(cacheKey, it, synced = false) }

                // Last resort: untimed lyrics from genius.com (unofficial, may stop working).
                val geniusOn = geniusEnabled()
                if (geniusOn && cleanArtist.isNotEmpty()) {
                    genius.fetch(cleanTitle, cleanArtist)?.let { text ->
                        val found = TrackLyrics(plainText = text, syncedLines = emptyList(), source = "genius.com")
                        cache[cacheKey] = CachedLyrics(found)
                        return@withContext AppResult.Success(found)
                    }
                }

                if (!lookup.anyRequestSucceeded) {
                    AppResult.Failure(AppError.NetworkFailure())
                } else {
                    cache[cacheKey] = CachedLyrics(null)
                    AppResult.Success(null)
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                logWarn("Sonora.Net", "Lyrics lookup failed", e)
                AppResult.Failure(AppError.NetworkFailure())
            }
        }
        if (hadOffline && forceRefresh && videoId != null && result is AppResult.Success && result.data != null) {
            offlineStore?.save(videoId, result.data.copy(isOffline = false))
        }
        return result
    }

    /** Collects LRCLIB candidates across lookups and picks the best one. */
    private inner class Lookup(private val targetDurationMs: Long) {
        private val candidates = mutableListOf<JsonObject>()
        var anyRequestSucceeded = false
            private set

        fun add(result: RequestResult) {
            if (result.succeeded) anyRequestSucceeded = true
            candidates += result.items.filterNot { it.bool("instrumental") }
        }

        /** Timed lyrics whose length matches the track (within 10 s), closest first. */
        fun bestSynced(): JsonObject? = candidates
            .filter { it.text("syncedLyrics").isNotBlank() && durationMatches(it) }
            .minByOrNull { durationDiffSec(it) }

        /** Plain lyrics: prefer a length match, otherwise the closest candidate with any text. */
        fun bestPlain(): JsonObject? {
            val withText = candidates.filter {
                it.text("plainLyrics").isNotBlank() || it.text("syncedLyrics").isNotBlank()
            }
            return withText.filter(::durationMatches).minByOrNull { durationDiffSec(it) }
                ?: withText.minByOrNull { durationDiffSec(it) }
        }

        fun finish(cacheKey: String, item: JsonObject, synced: Boolean): AppResult<TrackLyrics?> {
            val parsed = toTrackLyrics(item, keepTiming = synced)
            cache[cacheKey] = CachedLyrics(parsed)
            return AppResult.Success(parsed)
        }

        private fun durationMatches(item: JsonObject): Boolean =
            targetDurationMs <= 0L || durationDiffSec(item) <= MAX_DURATION_DIFF_SEC

        private fun durationDiffSec(item: JsonObject): Double {
            if (targetDurationMs <= 0L) return 0.0
            val sec = runCatchingCancellable { item["duration"]?.jsonPrimitive?.doubleOrNull }.getOrNull()
                ?: return MAX_DURATION_DIFF_SEC / 2 // unknown length: neutral
            return abs(targetDurationMs / 1_000.0 - sec)
        }
    }

    private class RequestResult(val succeeded: Boolean, val items: List<JsonObject>)

    /** GET lrclib.net/api/{endpoint}. "get" returns one object (404 = none), "search" an array. */
    private suspend fun request(endpoint: String, params: List<Pair<String, String>>): RequestResult {
        val url = buildUrl("https://lrclib.net/api/$endpoint", params)
        return try {
            val response = transport.execute(HttpRequest(url, headers = mapOf("User-Agent" to USER_AGENT)))
            if (response.code == 404) return RequestResult(succeeded = true, items = emptyList())
            if (!response.isSuccessful) return RequestResult(succeeded = false, items = emptyList())
            val items = when (val parsed = json.parseToJsonElement(response.body)) {
                is JsonArray -> parsed.mapNotNull { it as? JsonObject }
                is JsonObject -> listOf(parsed)
                else -> emptyList()
            }
            RequestResult(succeeded = true, items = items)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            RequestResult(succeeded = false, items = emptyList())
        }
    }

    /**
     * GET api.lrcmux.dev/get as an LRC file with line timing. Any failure (not found, offline,
     * slow, unexpected text) just means "no lyrics from here", so it never breaks the lookup.
     */
    private suspend fun fetchFromLrcmux(title: String, artist: String, durationMs: Long): TrackLyrics? {
        if (artist.isEmpty()) return null
        val params = buildList {
            add("title" to title)
            add("artist" to artist)
            add("level" to "line")
            add("format" to "lrc")
            if (durationMs > 0L) add("duration" to (durationMs / 1_000).toString())
        }
        return try {
            val response = transport.execute(
                HttpRequest(
                    url = buildUrl("https://api.lrcmux.dev/get", params),
                    headers = mapOf("User-Agent" to USER_AGENT),
                    timeoutMs = 8_000L,
                ),
            )
            if (!response.isSuccessful) return null
            val lines = LrcParser.parse(response.body)
            if (lines.isEmpty()) return null
            TrackLyrics(
                plainText = lines.joinToString("\n") { it.text },
                syncedLines = lines,
                source = "lrcmux.dev",
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }
    }

    private fun toTrackLyrics(obj: JsonObject, keepTiming: Boolean): TrackLyrics? {
        val syncedLines = LrcParser.parse(obj.text("syncedLyrics"))
        val plain = obj.text("plainLyrics").ifBlank { syncedLines.joinToString("\n") { it.text } }
        if (plain.isBlank() && syncedLines.isEmpty()) return null
        return TrackLyrics(
            plainText = plain,
            syncedLines = if (keepTiming) syncedLines else emptyList(),
            source = "lrclib.net",
        )
    }

    private fun JsonObject.text(key: String): String =
        runCatchingCancellable { this[key]?.jsonPrimitive?.contentOrNull }.getOrNull().orEmpty()

    private fun JsonObject.bool(key: String): Boolean =
        runCatchingCancellable { this[key]?.jsonPrimitive?.booleanOrNull }.getOrNull() == true

    private fun cleanArtist(input: String): String = LyricsQueryCleanup.cleanArtist(input)

    private fun cleanTitle(input: String, artist: String): String = LyricsQueryCleanup.cleanTitle(input, artist)

    private companion object {
        const val MAX_CACHE_ENTRIES = 50
        val YOUTUBE_ID = Regex("""[A-Za-z0-9_-]{11}""")
        const val MAX_DURATION_DIFF_SEC = 10.0
        const val USER_AGENT = "Sonora/1.0 (Android)"
    }
}
