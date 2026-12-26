package com.kyawzinlinn.sonora.data.network

import com.kyawzinlinn.sonora.common.SimpleLock
import com.kyawzinlinn.sonora.common.runCatchingCancellable
import com.kyawzinlinn.sonora.data.importexport.CsvTrackRow
import com.kyawzinlinn.sonora.domain.model.AppError
import com.kyawzinlinn.sonora.domain.model.AppResult
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

class DeezerClient(
    private val httpTransport: HttpTransport? = null,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val cacheLock = SimpleLock()
    private val artworkCache = mutableMapOf<String, String?>()

    fun isDeezerUrl(input: String): Boolean {
        val trimmed = input.trim()
        return trimmed.contains("deezer.com", ignoreCase = true) ||
            trimmed.contains("deezer.page.link", ignoreCase = true)
    }

    fun extractDeezerPlaylistId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        return DEEZER_PLAYLIST_URL_REGEX.find(trimmed)?.groupValues?.getOrNull(1)
    }

    suspend fun resolveDeezerPlaylistId(input: String): String? {
        extractDeezerPlaylistId(input)?.let { return it }
        if (!isDeezerUrl(input)) return null
        val transport = httpTransport ?: return null
        val response = runCatchingCancellable {
            transport.execute(
                HttpRequest(
                    url = input.trim(),
                    headers = mapOf(
                        "User-Agent" to "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36",
                        "Accept" to "text/html,application/xhtml+xml",
                    ),
                ),
            )
        }.getOrNull() ?: return null
        if (!response.isSuccessful) return null
        return DEEZER_CANONICAL_PLAYLIST_REGEX.find(response.body)?.groupValues?.getOrNull(1)
            ?: DEEZER_PLAYLIST_URL_REGEX.find(response.body)?.groupValues?.getOrNull(1)
    }

    suspend fun fetchPlaylist(playlistId: String): AppResult<Pair<String?, List<CsvTrackRow>>> {
        val transport = httpTransport
            ?: return AppResult.Failure(AppError.Unknown("Network client is unavailable."))

        val response = runCatchingCancellable {
            transport.execute(
                HttpRequest(
                    url = "https://api.deezer.com/playlist/$playlistId?limit=200",
                    headers = mapOf("Accept" to "application/json"),
                ),
            )
        }.getOrElse { err ->
            return AppResult.Failure(AppError.NetworkFailure(err.message ?: "Failed to reach Deezer."))
        }

        if (!response.isSuccessful) {
            return AppResult.Failure(
                AppError.NetworkFailure("Could not load Deezer playlist (HTTP ${response.code}). Make sure it is public."),
            )
        }

        val root = runCatchingCancellable { json.parseToJsonElement(response.body) as? JsonObject }.getOrNull()
            ?: return AppResult.Failure(AppError.InvalidInput("Invalid response from Deezer."))

        if (root["error"] != null) {
            return AppResult.Failure(
                AppError.InvalidInput("Could not load that Deezer playlist. Make sure the playlist is public."),
            )
        }

        val name = runCatchingCancellable { root["title"]?.jsonPrimitive?.content }.getOrNull()
        val tracksData = (root["tracks"] as? JsonObject)?.get("data") as? JsonArray
            ?: return AppResult.Success(name to emptyList())

        val rows = tracksData.mapNotNull { elem ->
            val obj = elem as? JsonObject ?: return@mapNotNull null
            val title = runCatchingCancellable { obj["title"]?.jsonPrimitive?.content }.getOrNull()
                ?.trim().orEmpty()
            val artist = runCatchingCancellable {
                (obj["artist"] as? JsonObject)?.get("name")?.jsonPrimitive?.content
            }.getOrNull()?.trim().orEmpty()
            if (title.isEmpty()) null else CsvTrackRow(title = title, artist = artist)
        }
        return AppResult.Success(name to rows)
    }

    suspend fun findAlbumArtwork(title: String, artist: String): String? {
        val transport = httpTransport ?: return null
        val cleanTitle = cleanTrackTitle(title)
        val cleanArtist = cleanArtistName(artist)
        if (cleanTitle.isBlank()) return null

        val cacheKey = "${cleanTitle.lowercase()}|${cleanArtist.lowercase()}"
        val cached = cacheLock.withLock {
            if (artworkCache.containsKey(cacheKey)) true to artworkCache[cacheKey] else null
        }
        if (cached != null) return cached.second

        val query = listOf(cleanTitle, cleanArtist).filter { it.isNotBlank() }.joinToString(" ")
        val url = "https://api.deezer.com/search?q=${encodeQueryComponent(query)}&limit=5"

        val response = runCatchingCancellable {
            transport.execute(
                HttpRequest(
                    url = url,
                    headers = mapOf("Accept" to "application/json"),
                ),
            )
        }.getOrNull() ?: return null

        if (!response.isSuccessful) return null

        val root = runCatchingCancellable { json.parseToJsonElement(response.body) as? JsonObject }.getOrNull()
            ?: return null
        val data = root["data"] as? JsonArray ?: return null

        val bestCover = data.firstNotNullOfOrNull { elem ->
            val obj = elem as? JsonObject ?: return@firstNotNullOfOrNull null
            val resultTitle = runCatchingCancellable { obj["title"]?.jsonPrimitive?.content }.getOrNull().orEmpty()
            val resultArtist = runCatchingCancellable {
                (obj["artist"] as? JsonObject)?.get("name")?.jsonPrimitive?.content
            }.getOrNull().orEmpty()

            val titleMatches = resultTitle.contains(cleanTitle, ignoreCase = true) ||
                cleanTitle.contains(resultTitle, ignoreCase = true)
            val artistMatches = cleanArtist.isBlank() ||
                resultArtist.contains(cleanArtist, ignoreCase = true) ||
                cleanArtist.contains(resultArtist, ignoreCase = true)
            if (!titleMatches || !artistMatches) return@firstNotNullOfOrNull null

            val album = obj["album"] as? JsonObject ?: return@firstNotNullOfOrNull null
            runCatchingCancellable {
                album["cover_xl"]?.jsonPrimitive?.content
                    ?: album["cover_big"]?.jsonPrimitive?.content
            }.getOrNull()?.takeIf { it.isNotBlank() }
        }

        cacheLock.withLock {
            if (artworkCache.size >= MAX_CACHE_SIZE) {
                artworkCache.clear()
            }
            artworkCache[cacheKey] = bestCover
        }
        return bestCover
    }

    private fun cleanTrackTitle(raw: String): String =
        raw.replace(TITLE_NOISE_REGEX, "")
            .replace(Regex("""\s+"""), " ")
            .trim()

    private fun cleanArtistName(raw: String): String =
        raw.removeSuffix(" - Topic")
            .split(",", "&", "feat.", "Feat.", "ft.", "Ft.")
            .firstOrNull()
            ?.trim()
            .orEmpty()

    private fun encodeQueryComponent(value: String): String = buildString {
        for (byte in value.encodeToByteArray()) {
            val c = byte.toInt() and 0xFF
            val ch = c.toChar()
            if (ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9' || ch == '-' || ch == '_' || ch == '.' || ch == '~') {
                append(ch)
            } else if (ch == ' ') {
                append('+')
            } else {
                append('%')
                append(HEX_DIGITS[c shr 4])
                append(HEX_DIGITS[c and 0x0F])
            }
        }
    }

    private companion object {
        val DEEZER_PLAYLIST_URL_REGEX = Regex("""deezer\.com/(?:[a-z]{2}/)?playlist/(\d+)""", RegexOption.IGNORE_CASE)
        val DEEZER_CANONICAL_PLAYLIST_REGEX = Regex(
            """(?:canonical|og:url)[^>]*deezer\.com/(?:[a-z]{2}/)?playlist/(\d+)""",
            RegexOption.IGNORE_CASE,
        )
        val TITLE_NOISE_REGEX = Regex(
            """\s*[\(\[](?:official\s*(?:music\s*)?video|official\s*audio|lyric\s*video|lyrics|visualizer|hd|4k|audio|live)[\)\]]""",
            RegexOption.IGNORE_CASE,
        )
        const val HEX_DIGITS = "0123456789ABCDEF"
        const val MAX_CACHE_SIZE = 128
    }
}
