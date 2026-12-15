package com.kyawzinlinn.sonora.data.freemusic

import com.kyawzinlinn.sonora.data.network.HttpRequest
import com.kyawzinlinn.sonora.data.network.HttpTransport
import com.kyawzinlinn.sonora.domain.model.PlaylistDetail
import com.kyawzinlinn.sonora.domain.model.PlaylistSummary
import com.kyawzinlinn.sonora.domain.model.SongItem
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject

/**
 * Free, legal music from the Internet Archive's "netlabels" collection: releases that their
 * artists published under Creative Commons licences. No account or key is needed.
 *
 * A release (an "item") is shown as an album; its MP3 files are the songs.
 * Song ids look like `ia:<identifier>~<percent-encoded file name>`, which is enough to rebuild the
 * stream URL without another request and is safe to use as a file name for downloads.
 */
class InternetArchiveSource(
    private val transport: HttpTransport,
    private val json: Json,
) {
    class Page(val items: List<PlaylistSummary>, val nextPage: Int?)

    suspend fun featured(limit: Int = 24): List<PlaylistSummary> =
        query(text = null, limit = limit, page = 1).items

    suspend fun search(text: String, page: Int = 1, limit: Int = PAGE_SIZE): Page =
        query(text = text, limit = limit, page = page)

    private suspend fun query(text: String?, limit: Int, page: Int): Page {
        val terms = text?.let(::cleanTerms).orEmpty()
        val q = buildString {
            append("collection:netlabels AND mediatype:audio")
            if (terms.isNotEmpty()) append(" AND (title:($terms) OR creator:($terms) OR subject:($terms))")
        }
        val sort = if (terms.isEmpty()) "&sort%5B%5D=downloads+desc" else ""
        val url = "$BASE/advancedsearch.php?q=${encode(q)}" +
            "&fl%5B%5D=identifier&fl%5B%5D=title&fl%5B%5D=creator$sort&rows=$limit&page=$page&output=json"

        val response = json.parseToJsonElement(get(url)).jsonObject["response"] as? JsonObject
        val found = (response?.get("numFound") as? JsonPrimitive)?.intOrNull ?: 0
        val docs = (response?.get("docs") as? JsonArray) ?: JsonArray(emptyList())
        val items = docs.mapNotNull { element ->
            val doc = element as? JsonObject ?: return@mapNotNull null
            val identifier = doc.text("identifier") ?: return@mapNotNull null
            PlaylistSummary(
                id = ID_PREFIX + identifier,
                title = doc.text("title") ?: identifier,
                subtitle = doc.text("creator").orEmpty(),
                artworkUrl = "$BASE/services/img/$identifier",
                isAlbum = true,
            )
        }
        return Page(items = items, nextPage = if (page * limit < found) page + 1 else null)
    }

    /** The playable tracks of one release. */
    suspend fun getAlbum(identifier: String): PlaylistDetail {
        val root = json.parseToJsonElement(get("$BASE/metadata/${encode(identifier)}")).jsonObject
        val meta = root["metadata"] as? JsonObject
        val files = (root["files"] as? JsonArray) ?: JsonArray(emptyList())
        val albumTitle = meta?.text("title") ?: identifier
        val albumArtist = meta?.text("creator").orEmpty()
        val license = licenseLabel(meta?.text("licenseurl"))
        val artwork = "$BASE/services/img/$identifier"

        // Each track usually exists in several MP3 encodings; keep the best one per track.
        val tracks = files.mapNotNull { it as? JsonObject }
            .filter { file ->
                val name = file.text("name").orEmpty()
                name.endsWith(".mp3", ignoreCase = true) &&
                    (file.text("format").orEmpty().contains("MP3", ignoreCase = true))
            }
            .groupBy { it.text("name").orEmpty().substringBeforeLast('.') }
            .values
            .mapNotNull { variants ->
                variants.minByOrNull { formatRank(it.text("format").orEmpty()) }
            }
            .sortedWith(
                compareBy<JsonObject> { trackNumber(it) ?: Int.MAX_VALUE }
                    .thenBy { it.text("name").orEmpty().lowercase() },
            )

        val songs = tracks.map { file ->
            val name = file.text("name").orEmpty()
            SongItem(
                id = "$ID_PREFIX$identifier~${encode(name)}",
                title = file.text("title") ?: name.substringBeforeLast('.').substringAfterLast('/'),
                artist = file.text("creator") ?: albumArtist,
                album = albumTitle,
                artworkUrl = artwork,
                durationMs = parseLengthMs(file.text("length")),
            )
        }
        return PlaylistDetail(
            id = ID_PREFIX + identifier,
            title = albumTitle,
            subtitle = listOf(albumArtist, license).filter { it.isNotBlank() }.joinToString(" · "),
            artworkUrl = artwork,
            isAlbum = true,
            songs = songs,
        )
    }

    private suspend fun get(url: String): String {
        val response = transport.execute(
            HttpRequest(url = url, headers = mapOf("Accept" to "application/json"), timeoutMs = 20_000L),
        )
        check(response.isSuccessful) { "Internet Archive returned HTTP ${response.code}" }
        return response.body
    }

    companion object {
        const val ID_PREFIX = "ia:"
        const val PAGE_SIZE = 30
        private const val BASE = "https://archive.org"
        private const val HEX = "0123456789ABCDEF"

        fun isFreeMusicId(id: String): Boolean = id.startsWith(ID_PREFIX)

        /** The direct file URL for a song id made by [getAlbum], or null if the id is malformed. */
        fun streamUrl(songId: String): String? {
            if (!isFreeMusicId(songId)) return null
            val body = songId.removePrefix(ID_PREFIX)
            val split = body.indexOf('~')
            if (split <= 0 || split == body.lastIndex) return null
            val identifier = body.substring(0, split)
            val file = body.substring(split + 1).replace("%2F", "/")
            return "$BASE/download/$identifier/$file"
        }

        private fun cleanTerms(text: String): String =
            text.map { if (it.isLetterOrDigit()) it else ' ' }
                .joinToString("")
                .split(' ')
                .filter { it.isNotBlank() }
                .take(8)
                .joinToString(" AND ")

        private fun encode(value: String): String = buildString {
            for (byte in value.encodeToByteArray()) {
                val code = byte.toInt() and 0xFF
                val ch = code.toChar()
                if (ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9' || ch == '-' || ch == '_' || ch == '.' || ch == '~') {
                    append(ch)
                } else {
                    append('%')
                    append(HEX[code shr 4])
                    append(HEX[code and 15])
                }
            }
        }

        private fun JsonObject.text(key: String): String? = when (val value = this[key]) {
            is JsonPrimitive -> value.contentOrNull
            is JsonArray -> (value.firstOrNull() as? JsonPrimitive)?.contentOrNull
            else -> null
        }?.trim()?.takeIf { it.isNotEmpty() }

        private fun formatRank(format: String): Int = when {
            format.equals("VBR MP3", ignoreCase = true) -> 0
            format.equals("MP3", ignoreCase = true) -> 1
            else -> 2
        }

        private fun trackNumber(file: JsonObject): Int? =
            file.text("track")?.substringBefore('/')?.trim()?.toIntOrNull()

        /** "225.43" (seconds) or "3:45" (m:ss) or "1:02:03" to milliseconds; 0 when unknown. */
        private fun parseLengthMs(length: String?): Long {
            if (length.isNullOrBlank()) return 0L
            if (':' in length) {
                val parts = length.split(':').mapNotNull { it.toDoubleOrNull() }
                if (parts.isEmpty()) return 0L
                return (parts.fold(0.0) { total, part -> total * 60 + part } * 1000).toLong()
            }
            return ((length.toDoubleOrNull() ?: 0.0) * 1000).toLong()
        }

        /** A short licence name for credits, e.g. "CC BY-NC-SA 3.0". */
        private fun licenseLabel(url: String?): String {
            if (url.isNullOrBlank()) return ""
            val match = Regex("creativecommons\\.org/(licenses|publicdomain)/([^/]+)/?([^/]*)").find(url) ?: return ""
            val (_, family, kind, version) = match.groupValues
            return if (family == "publicdomain") {
                "Public domain"
            } else {
                "CC " + kind.uppercase() + if (version.isNotEmpty()) " $version" else ""
            }
        }
    }
}
