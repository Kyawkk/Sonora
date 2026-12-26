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
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.abs

enum class LyricsSource(val id: String, val displayName: String) {
    AUTO("auto", "Auto"),
    YOUTUBE_MUSIC("ytm", "YouTube Music"),
    LRCLIB("lrclib", "LRCLIB"),
    LRC_RED("lrcred", "lrc.red"),
    LRCMUX("lrcmux", "LrcMux"),
    LYRIC_RADAR("lyricradar", "LyricRadar"),
    GENIUS("genius", "Genius"),
}

interface LyricsRepository {
    suspend fun fetchLyrics(
        title: String,
        artist: String,
        durationMs: Long = 0L,
        videoId: String? = null,
        preferredSource: LyricsSource = LyricsSource.AUTO,
    ): AppResult<TrackLyrics?>

    /** Bypasses in-memory and offline caches to fetch fresh lyrics from the network. */
    suspend fun refreshLyrics(
        title: String,
        artist: String,
        durationMs: Long = 0L,
        videoId: String? = null,
        preferredSource: LyricsSource = LyricsSource.AUTO,
    ): AppResult<TrackLyrics?> = fetchLyrics(title, artist, durationMs, videoId, preferredSource)

    /** Parses [rawLrc] (synced LRC or plain text) and saves it locally for [trackId]. */
    suspend fun saveCustomLrc(trackId: String, rawLrc: String): TrackLyrics? = null

    /** Deletes locally saved custom/offline lyrics for [trackId]. */
    suspend fun deleteCustomLrc(trackId: String) {}
}

/** Title / artist clean-up that turns YouTube names into lyrics search terms. */
object LyricsQueryCleanup {
    private val TOPIC_SUFFIX = Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE)
    private val VEVO_SUFFIX = Regex("""VEVO$""")
    private val ARTIST_SPLIT = Regex("""\s*(,|\bfeat\.|\bft\.|\bfeaturing\b)\s*""", RegexOption.IGNORE_CASE)
    private val BRACKETS = Regex("""\s*\([^)]*\)|\s*\[[^\]]*\]|\s*【[^】]*】""")
    private val FEAT_SUFFIX = Regex("""\s+(feat\.?|ft\.?|featuring)\s+.*$""", RegexOption.IGNORE_CASE)
    private val YT_NOISE = Regex(
        """\b(official\s+(music\s+)?(video|audio|mv|m/v|visualizer)|music\s+video|lyrics?\s+video)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val MV_SUFFIX = Regex("""\s+M/?V$""")
    private val MULTI_SPACE = Regex("""\s{2,}""")

    /** "Artist - Topic", "ArtistVEVO", "A, B", "A feat. B" → "Artist" / "A". */
    fun cleanArtist(input: String): String = input
        .replace(TOPIC_SUFFIX, "")
        .replace(VEVO_SUFFIX, "")
        .split(ARTIST_SPLIT)
        .firstOrNull()
        .orEmpty()
        .trim()

    /** Strips YouTube noise: "(Official MV)", "[Lyrics]", "ft. X", "Artist - " prefix, "| extra". */
    fun cleanTitle(input: String, artist: String): String {
        var t = input
            .replace(BRACKETS, "")
            .substringBefore(" | ")
            .replace(FEAT_SUFFIX, "")
            // Only phrases that are clearly YouTube labels, so titles like "Video Games" survive.
            .replace(YT_NOISE, "")
            .replace(MV_SUFFIX, "")
        val dash = t.indexOf(" - ")
        if (dash > 0 && artist.isNotEmpty() && t.substring(0, dash).contains(artist, ignoreCase = true)) {
            t = t.substring(dash + 3)
        }
        return t.replace(MULTI_SPACE, " ").trim().trim('-', '–', ' ', '\'', '"', '‘', '’', '“', '”')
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
    private val inFlightMutex = Mutex()
    private val inFlight = mutableMapOf<String, Deferred<AppResult<TrackLyrics?>>>()

    override suspend fun saveCustomLrc(trackId: String, rawLrc: String): TrackLyrics? {
        if (trackId.isBlank() || rawLrc.isBlank()) return null
        return withContext(Dispatchers.IO) {
            val synced = LrcParser.parse(rawLrc)
            val lyrics = if (synced.isNotEmpty()) {
                TrackLyrics(
                    plainText = synced.joinToString("\n") { it.text },
                    syncedLines = synced,
                    source = "Custom LRC",
                    isOffline = true,
                )
            } else {
                TrackLyrics(
                    plainText = rawLrc.trim(),
                    syncedLines = emptyList(),
                    source = "Custom Lyrics",
                    isOffline = true,
                )
            }
            offlineStore?.save(trackId, lyrics)
            cache.clear()
            lyrics
        }
    }

    override suspend fun deleteCustomLrc(trackId: String) {
        if (trackId.isBlank()) return
        withContext(Dispatchers.IO) {
            offlineStore?.delete(trackId)
            cache.clear()
        }
    }

    override suspend fun fetchLyrics(
        title: String,
        artist: String,
        durationMs: Long,
        videoId: String?,
        preferredSource: LyricsSource,
    ): AppResult<TrackLyrics?> = fetchLyricsInternal(
        title = title,
        artist = artist,
        durationMs = durationMs,
        videoId = videoId,
        forceRefresh = false,
        preferredSource = preferredSource,
    )

    override suspend fun refreshLyrics(
        title: String,
        artist: String,
        durationMs: Long,
        videoId: String?,
        preferredSource: LyricsSource,
    ): AppResult<TrackLyrics?> = fetchLyricsInternal(
        title = title,
        artist = artist,
        durationMs = durationMs,
        videoId = videoId,
        forceRefresh = true,
        preferredSource = preferredSource,
    )

    private suspend fun fetchLyricsInternal(
        title: String,
        artist: String,
        durationMs: Long,
        videoId: String?,
        forceRefresh: Boolean,
        preferredSource: LyricsSource,
    ): AppResult<TrackLyrics?> {
        val cleanArtist = cleanArtist(artist)
        val cleanTitle = cleanTitle(title, cleanArtist)
        val ytId = videoId?.takeIf { YOUTUBE_ID.matches(it) }
        val cacheKey = "${cleanArtist.lowercase()}::${cleanTitle.lowercase()}::${durationMs / 1_000}::${ytId.orEmpty()}::${preferredSource.id}"

        val (hadOffline, offlineMatch) = withContext(Dispatchers.IO) {
            val exists = !videoId.isNullOrBlank() && offlineStore?.exists(videoId) == true
            val loaded = if (preferredSource == LyricsSource.AUTO && exists && videoId != null) {
                offlineStore?.load(videoId)?.let { offline ->
                    val isCustom = offline.source == "Custom LRC" || offline.source == "Custom Lyrics"
                    if (!forceRefresh || isCustom) offline.copy(isOffline = true) else null
                }
            } else {
                null
            }
            exists to loaded
        }
        if (offlineMatch != null) {
            return AppResult.Success(offlineMatch)
        }
        if (cleanTitle.isEmpty()) {
            return AppResult.Success(null)
        }
        if (!forceRefresh) {
            cache[cacheKey]?.let { return AppResult.Success(it.lyrics) }
        }

        val (existing, ownDeferred) = inFlightMutex.withLock {
            val active = if (!forceRefresh) inFlight[cacheKey] else null
            if (active != null) {
                active to null
            } else {
                val created = CompletableDeferred<AppResult<TrackLyrics?>>()
                inFlight[cacheKey] = created
                null to created
            }
        }
        if (existing != null) {
            return existing.await()
        }

        val result = try {
            withContext(Dispatchers.IO) {
                try {
                    if (preferredSource != LyricsSource.AUTO) {
                        val direct = fetchFromSpecificSource(
                            source = preferredSource,
                            cleanTitle = cleanTitle,
                            cleanArtist = cleanArtist,
                            durationMs = durationMs,
                            ytId = ytId,
                        )
                        if (direct != null) {
                            cache[cacheKey] = CachedLyrics(direct)
                            return@withContext AppResult.Success(direct)
                        }
                        cache[cacheKey] = CachedLyrics(null)
                        return@withContext AppResult.Success(null)
                    }

                    val lookup = Lookup(cleanTitle, cleanArtist, durationMs)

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

                    // 1. Exact LRCLIB get first (fastest single-shot exact match).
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
                    }

                    // 2. Run fallback synced providers in parallel to avoid multi-timeout stalls.
                    val (lrclibSearchExact, lrclibSearchBroad, lrcmuxRes, lrcRedRes, lyricRadarRes) = coroutineScope {
                        val dExact = if (cleanArtist.isNotEmpty()) {
                            async { request("search", listOf("track_name" to cleanTitle, "artist_name" to cleanArtist)) }
                        } else {
                            null
                        }
                        val dBroad = async { request("search", listOf("q" to "$cleanTitle $cleanArtist".trim())) }
                        val dLrcmux = async { fetchFromLrcmux(cleanTitle, cleanArtist, durationMs) }
                        val dLrcRed = async { fetchFromLrcRed(cleanTitle, cleanArtist, durationMs) }
                        val dLyricRadar = async { fetchFromLyricRadar(cleanTitle, cleanArtist, durationMs) }
                        ParallelLyricsResult(
                            lrclibExact = dExact?.await(),
                            lrclibBroad = dBroad.await(),
                            lrcmux = dLrcmux.await(),
                            lrcRed = dLrcRed.await(),
                            lyricRadar = dLyricRadar.await(),
                        )
                    }

                    lrclibSearchExact?.let { lookup.add(it) }
                    lookup.add(lrclibSearchBroad)
                    lookup.bestSynced()?.let { return@withContext lookup.finish(cacheKey, it, synced = true) }
                    lrcmuxRes?.let { found ->
                        cache[cacheKey] = CachedLyrics(found)
                        return@withContext AppResult.Success(found)
                    }
                    lrcRedRes?.let { found ->
                        cache[cacheKey] = CachedLyrics(found)
                        return@withContext AppResult.Success(found)
                    }
                    if (lyricRadarRes != null && lyricRadarRes.isSynced) {
                        cache[cacheKey] = CachedLyrics(lyricRadarRes)
                        return@withContext AppResult.Success(lyricRadarRes)
                    }

                    // 3. No timed lyrics anywhere: plain lyrics, YouTube Music's first (exact song).
                    if (ytm != null && ytm.plainText.isNotBlank()) {
                        val found = TrackLyrics(ytm.plainText, emptyList(), "YouTube Music")
                        cache[cacheKey] = CachedLyrics(found)
                        return@withContext AppResult.Success(found)
                    }
                    lookup.bestPlain()?.let { return@withContext lookup.finish(cacheKey, it, synced = false) }
                    if (lyricRadarRes != null) {
                        cache[cacheKey] = CachedLyrics(lyricRadarRes)
                        return@withContext AppResult.Success(lyricRadarRes)
                    }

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
        } finally {
            inFlightMutex.withLock {
                if (inFlight[cacheKey] === ownDeferred) {
                    inFlight.remove(cacheKey)
                }
            }
        }
        ownDeferred?.complete(result)
        if ((hadOffline || preferredSource != LyricsSource.AUTO) &&
            forceRefresh &&
            videoId != null &&
            result is AppResult.Success &&
            result.data != null
        ) {
            withContext(Dispatchers.IO) {
                offlineStore?.save(videoId, result.data.copy(isOffline = false))
            }
        }
        return result
    }

    private data class ParallelLyricsResult(
        val lrclibExact: RequestResult?,
        val lrclibBroad: RequestResult,
        val lrcmux: TrackLyrics?,
        val lrcRed: TrackLyrics?,
        val lyricRadar: TrackLyrics?,
    )

    private suspend fun fetchFromSpecificSource(
        source: LyricsSource,
        cleanTitle: String,
        cleanArtist: String,
        durationMs: Long,
        ytId: String?,
    ): TrackLyrics? = when (source) {
        LyricsSource.AUTO -> null
        LyricsSource.YOUTUBE_MUSIC -> {
            val ytm = ytId?.let { id -> (discovery?.getTrackLyrics(id) as? AppResult.Success)?.data }
            when {
                ytm == null -> null
                ytm.timedLines.isNotEmpty() -> TrackLyrics(
                    plainText = ytm.plainText,
                    syncedLines = ytm.timedLines.map { (ms, text) -> LyricsLine(ms, text) },
                    source = "YouTube Music",
                )
                ytm.plainText.isNotBlank() -> TrackLyrics(ytm.plainText, emptyList(), "YouTube Music")
                else -> null
            }
        }
        LyricsSource.LRCLIB -> {
            val lookup = Lookup(cleanTitle, cleanArtist, durationMs)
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
                lookup.add(request("search", listOf("track_name" to cleanTitle, "artist_name" to cleanArtist)))
            }
            lookup.add(request("search", listOf("q" to "$cleanTitle $cleanArtist".trim())))
            lookup.bestSynced()?.let { toTrackLyrics(it, keepTiming = true) }
                ?: lookup.bestPlain()?.let { toTrackLyrics(it, keepTiming = false) }
        }
        LyricsSource.LRC_RED -> fetchFromLrcRed(cleanTitle, cleanArtist, durationMs)
        LyricsSource.LRCMUX -> fetchFromLrcmux(cleanTitle, cleanArtist, durationMs)
        LyricsSource.LYRIC_RADAR -> fetchFromLyricRadar(cleanTitle, cleanArtist, durationMs)
        LyricsSource.GENIUS -> if (cleanArtist.isNotEmpty()) {
            genius.fetch(cleanTitle, cleanArtist)?.let { text ->
                TrackLyrics(plainText = text, syncedLines = emptyList(), source = "genius.com")
            }
        } else {
            null
        }
    }

    /**
     * Queries lrc.red's public search.json & .lrc endpoints for time-synced lyrics,
     * using strict title/version/artist/duration matching so wrong edits or covers are rejected.
     */
    private suspend fun fetchFromLrcRed(title: String, artist: String, durationMs: Long): TrackLyrics? {
        val keyword = listOf(title, artist).filter { it.isNotBlank() }.joinToString(" ")
        if (keyword.isBlank()) return null
        return try {
            val headers = mapOf("User-Agent" to SCRAPER_USER_AGENT)
            val searchResp = transport.execute(
                HttpRequest(
                    url = buildUrl("https://lrc.red/search.json", listOf("q" to keyword)),
                    headers = headers,
                    timeoutMs = 8_000L,
                ),
            )
            if (!searchResp.isSuccessful) return null
            val root = json.parseToJsonElement(searchResp.body) as? JsonObject ?: return null
            val hits = (root["hits"] as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty()

            val wantedTitle = lrcRedCoreOf(title)
            val wantedVersion = lrcRedVersionOf(title)
            val wantedArtists = lrcRedArtistsOf(artist)
            val targetSec = durationMs / 1000.0

            val chosen = hits
                .filter { obj ->
                    val isrc = obj.text("isrc").trim().uppercase()
                    val hitTitle = obj.text("title")
                    if (!LRC_RED_ISRC.matches(isrc) || hitTitle.isBlank()) return@filter false
                    val hitArtist = obj.text("artist")
                    val durSec = runCatchingCancellable { obj["duration"]?.jsonPrimitive?.doubleOrNull }.getOrNull()
                    val withinDuration = durationMs <= 0L || durSec == null || abs(durSec - targetSec) <= 3.0
                    lrcRedCoreOf(hitTitle) == wantedTitle &&
                        lrcRedVersionOf(hitTitle) == wantedVersion &&
                        (wantedArtists.isEmpty() || lrcRedArtistsOf(hitArtist).any { it in wantedArtists }) &&
                        withinDuration
                }
                .minByOrNull { obj ->
                    val durSec = runCatchingCancellable { obj["duration"]?.jsonPrimitive?.doubleOrNull }.getOrNull()
                    if (durationMs > 0L && durSec != null) abs(durSec - targetSec) else 0.0
                } ?: return null

            val isrc = chosen.text("isrc").trim().uppercase()
            val lrcResp = transport.execute(
                HttpRequest(
                    url = "https://lrc.red/s/$isrc.lrc",
                    headers = headers,
                    timeoutMs = 8_000L,
                ),
            )
            if (!lrcResp.isSuccessful || lrcResp.body.isBlank()) return null
            val synced = LrcParser.parse(lrcResp.body)
            if (synced.isEmpty()) return null
            val plain = synced.joinToString("\n") { it.text }
            TrackLyrics(
                plainText = plain,
                syncedLines = synced,
                source = "lrc.red",
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }
    }

    private fun lrcRedCoreOf(title: String): String =
        lrcRedNormalize(title.replace(LRC_RED_BRACKETED, " ").substringBefore(" - "))
            .ifEmpty { lrcRedNormalize(title) }

    private fun lrcRedVersionOf(title: String): Set<String> {
        val extras = LRC_RED_BRACKETED.findAll(title).joinToString(" ") { it.value } +
            " " + title.substringAfter(" - ", "")
        return lrcRedNormalize(extras).split(' ').filter { it in LRC_RED_VERSION_WORDS }.toSet()
    }

    private fun lrcRedArtistsOf(artist: String): Set<String> =
        artist.split(LRC_RED_ARTIST_SEPARATORS).map(::lrcRedNormalize).filter { it.isNotEmpty() }.toSet()

    private fun lrcRedNormalize(value: String): String =
        value.lowercase()
            .map { if (it.isLetterOrDigit()) it else ' ' }
            .joinToString("")
            .replace(LRC_RED_WHITESPACE, " ")
            .trim()

    /** Scrapes lyricradar.com's public search & lyrics JSON endpoints. */
    private suspend fun fetchFromLyricRadar(title: String, artist: String, durationMs: Long): TrackLyrics? {
        val keyword = listOf(title, artist).filter { it.isNotBlank() }.joinToString(" ")
        if (keyword.isBlank()) return null
        return try {
            val headers = mapOf(
                "User-Agent" to SCRAPER_USER_AGENT,
                "Origin" to "https://lyricradar.com",
                "Referer" to "https://lyricradar.com/",
            )
            val songsResp = transport.execute(
                HttpRequest(
                    url = buildUrl("https://ls.1010diy.com/songs", listOf("keyword" to keyword)),
                    headers = headers,
                    timeoutMs = 8_000L,
                ),
            )
            if (!songsResp.isSuccessful) return null
            val root = json.parseToJsonElement(songsResp.body) as? JsonObject ?: return null
            val candidates = (root["data"] as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty()
            val chosen = candidates
                .filter { obj ->
                    val hitTitle = obj.text("title").ifBlank { obj.text("song_name") }
                    val hitArtist = obj.text("artist").ifBlank { obj.text("singer") }
                    if (hitTitle.isNotBlank()) {
                        matchesTrack(hitTitle, hitArtist, title, artist)
                    } else {
                        val infoNorm = lrcRedNormalize(obj.text("song_info"))
                        val wantedCore = lrcRedCoreOf(title)
                        wantedCore.isNotEmpty() && infoNorm.contains(wantedCore)
                    }
                }
                .minByOrNull { obj ->
                    val dur = runCatchingCancellable { obj["duration"]?.jsonPrimitive?.doubleOrNull }.getOrNull() ?: 0.0
                    if (durationMs > 0L && dur > 0.0) abs(dur - durationMs) else 0.0
                } ?: return null
            val songInfo = chosen.text("song_info").ifBlank { return null }

            val lyricsResp = transport.execute(
                HttpRequest(
                    url = buildUrl("https://ls.1010diy.com/lyrics", listOf("keyword" to songInfo)),
                    headers = headers,
                    timeoutMs = 8_000L,
                ),
            )
            if (!lyricsResp.isSuccessful) return null
            val lyricsRoot = json.parseToJsonElement(lyricsResp.body) as? JsonObject ?: return null
            val data = lyricsRoot["data"] as? JsonObject ?: return null
            val syncedLines = LrcParser.parse(data.text("syncedLyrics"))
            val plain = data.text("plainLyrics").ifBlank { syncedLines.joinToString("\n") { it.text } }
            if (plain.isBlank() && syncedLines.isEmpty()) return null
            TrackLyrics(
                plainText = plain,
                syncedLines = syncedLines,
                source = "lyricradar.com",
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            null
        }
    }

    private fun matchesTrack(
        candidateTitle: String,
        candidateArtist: String,
        wantedTitle: String,
        wantedArtist: String,
    ): Boolean {
        val wCore = lrcRedCoreOf(wantedTitle)
        val cCore = lrcRedCoreOf(candidateTitle)
        if (wCore.isEmpty() || cCore.isEmpty()) return false
        val titleMatches = cCore == wCore ||
            (wCore.length >= 5 && (cCore.startsWith("$wCore ") || wCore.startsWith("$cCore ")))
        if (!titleMatches) return false
        if (lrcRedVersionOf(candidateTitle) != lrcRedVersionOf(wantedTitle)) return false
        if (wantedArtist.isBlank() || candidateArtist.isBlank()) return true
        val wArtists = lrcRedArtistsOf(wantedArtist)
        val cArtists = lrcRedArtistsOf(candidateArtist)
        return wArtists.isEmpty() || cArtists.isEmpty() || cArtists.any { ca ->
            wArtists.any { wa -> ca == wa || (wa.length >= 3 && ca.contains(wa)) || (ca.length >= 3 && wa.contains(ca)) }
        }
    }

    /** Collects LRCLIB candidates across lookups and picks the best matching one. */
    private inner class Lookup(
        private val wantedTitle: String,
        private val wantedArtist: String,
        private val targetDurationMs: Long,
    ) {
        private val candidates = mutableListOf<JsonObject>()
        var anyRequestSucceeded = false
            private set

        fun add(result: RequestResult) {
            if (result.succeeded) anyRequestSucceeded = true
            candidates += result.items.filterNot { it.bool("instrumental") }
        }

        private fun metadataMatches(item: JsonObject): Boolean {
            val t = item.text("trackName").ifBlank { item.text("name") }
            val a = item.text("artistName")
            if (t.isBlank()) return false
            return matchesTrack(t, a, wantedTitle, wantedArtist)
        }

        /** Timed lyrics whose title/artist/version and length match the track (within 10 s), closest first. */
        fun bestSynced(): JsonObject? = candidates
            .filter { it.text("syncedLyrics").isNotBlank() && metadataMatches(it) && durationMatches(it) }
            .minByOrNull { durationDiffSec(it) }

        /** Plain lyrics: prefer matching title/artist & length, never falling back to a mismatched song. */
        fun bestPlain(): JsonObject? {
            val withText = candidates.filter {
                (it.text("plainLyrics").isNotBlank() || it.text("syncedLyrics").isNotBlank()) && metadataMatches(it)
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
        const val SCRAPER_USER_AGENT = "Mozilla/5.0"
        val LRC_RED_ISRC = Regex("""[A-Z]{2}[A-Z0-9]{3}\d{7}""")
        val LRC_RED_BRACKETED = Regex("""[(\[][^)\]]*[)\]]""")
        val LRC_RED_WHITESPACE = Regex("""\s+""")
        val LRC_RED_ARTIST_SEPARATORS = Regex(
            """\s*(?:,|&|;|/|\s+and\s+|\s+x\s+|\s+with\s+|\s+feat\.?\s+|\s+ft\.?\s+)\s*""",
            RegexOption.IGNORE_CASE,
        )
        val LRC_RED_VERSION_WORDS = setOf(
            "live", "remix", "remixed", "mix", "acoustic", "unplugged", "instrumental",
            "karaoke", "cappella", "acapella", "demo", "edit", "version", "cover",
            "sped", "slowed", "reverb", "nightcore", "lofi", "orchestral", "extended",
        )
    }
}
