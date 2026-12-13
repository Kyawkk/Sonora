package com.kyawzinlinn.sonora.data.lyrics

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Last-resort plain (untimed) lyrics read from genius.com's public pages.
 *
 * Genius has no lyrics API, so this reads the song page, which Genius's terms do not allow and
 * which can stop working or be blocked at any time. Every failure just returns null.
 */
internal class GeniusLyricsScraper(
    private val okHttpClient: OkHttpClient,
    private val json: Json,
) {
    fun fetch(title: String, artist: String): String? {
        return try {
            val client = okHttpClient.newBuilder().callTimeout(10, TimeUnit.SECONDS).build()
            val url = findSongUrl(client, title, artist) ?: return null
            val html = get(client, url) ?: return null
            parseLyrics(html)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            android.util.Log.w("Sonora.Net", "Genius lyrics failed", e)
            null
        }
    }

    private fun findSongUrl(client: OkHttpClient, title: String, artist: String): String? {
        val url = "https://genius.com/api/search/song".toHttpUrl().newBuilder()
            .addQueryParameter("q", "$title $artist".trim())
            .build()
        val body = get(client, url.toString(), accept = "application/json") ?: return null
        val hits = runCatching {
            json.parseToJsonElement(body).jsonObject["response"]?.jsonObject
                ?.get("sections")?.jsonArray?.firstOrNull()?.jsonObject
                ?.get("hits") as? JsonArray
        }.getOrNull() ?: return null
        return pickSongUrl(hits.mapNotNull { (it as? JsonObject)?.get("result") as? JsonObject }, title, artist)
    }

    private fun get(client: OkHttpClient, url: String, accept: String = "text/html"): String? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124 Mobile Safari/537.36")
            .header("Accept", accept)
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            return response.body?.string()
        }
    }

    internal companion object {
        /**
         * Best search result whose artist matches and whose title matches: exact first, then one
         * that starts with the other, then one that merely contains the other (min 4 letters, so a
         * short title like "Love" doesn't match any song with that word in it).
         */
        fun pickSongUrl(results: List<JsonObject>, title: String, artist: String): String? {
            val wantTitle = norm(title)
            val wantArtist = norm(artist)
            if (wantTitle.isEmpty()) return null
            var bestUrl: String? = null
            var bestRank = Int.MAX_VALUE
            for (r in results) {
                val url = r["url"]?.jsonPrimitive?.contentOrNull ?: continue
                val gotTitle = norm(r["title"]?.jsonPrimitive?.contentOrNull.orEmpty())
                if (gotTitle.isEmpty() || gotTitle.contains("translation")) continue
                val gotArtist = norm(
                    r["primary_artist"]?.jsonObject?.get("name")?.jsonPrimitive?.contentOrNull.orEmpty() +
                        " " + r["artist_names"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                )
                val artistOk = wantArtist.isEmpty() || gotArtist.contains(wantArtist) ||
                    wantArtist.split(' ').any { it.length >= 3 && gotArtist.contains(it) }
                if (!artistOk) continue
                val rank = when {
                    gotTitle == wantTitle -> 0
                    gotTitle.startsWith(wantTitle) || wantTitle.startsWith(gotTitle) && gotTitle.length >= 3 -> 1
                    minOf(gotTitle.length, wantTitle.length) >= 4 &&
                        (gotTitle.contains(wantTitle) || wantTitle.contains(gotTitle)) -> 2
                    else -> continue
                }
                if (rank < bestRank) {
                    bestRank = rank
                    bestUrl = url
                }
            }
            return bestUrl
        }

        private fun norm(s: String): String = s.lowercase()
            .replace(Regex("""\([^)]*\)|\[[^]]*]"""), " ")
            .replace(Regex("""[^\p{L}\p{N} ]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

        private const val MARKER = "data-lyrics-container=\"true\""

        /** Text of every lyrics block on a Genius song page, one line per `<br>`. */
        fun parseLyrics(html: String): String? {
            val blocks = mutableListOf<String>()
            var from = 0
            while (true) {
                val at = html.indexOf(MARKER, from)
                if (at < 0) break
                val open = html.lastIndexOf("<div", at)
                val start = html.indexOf('>', at) + 1
                if (open < 0 || start <= 0) break
                val end = matchingDivEnd(html, start)
                blocks += html.substring(start, end)
                from = end
            }
            if (blocks.isEmpty()) return null
            val text = blocks.joinToString("\n") { htmlToText(it) }
                .lines().map { it.trimEnd() }
                .joinToString("\n")
                .replace(Regex("""\n{3,}"""), "\n\n")
                .trim()
            return text.takeIf { it.length >= 20 }
        }

        /** Index of the `</div>` that closes the div whose content starts at [start]. */
        private fun matchingDivEnd(html: String, start: Int): Int {
            var depth = 1
            var i = start
            val tag = Regex("""<(/?)div\b""")
            while (depth > 0) {
                val m = tag.find(html, i) ?: return html.length
                depth += if (m.groupValues[1].isEmpty()) 1 else -1
                if (depth == 0) return m.range.first
                i = m.range.last + 1
            }
            return html.length
        }

        private fun htmlToText(fragment: String): String {
            var s = fragment
            // Nested blocks Genius marks as not part of the lyrics (contributors, translations, ads).
            s = removeExcluded(s)
            s = s.replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
                .replace(Regex("""<[^>]+>"""), "")
            return decodeEntities(s)
        }

        private fun removeExcluded(input: String): String {
            var s = input
            while (true) {
                val at = s.indexOf("data-exclude-from-selection=\"true\"")
                if (at < 0) return s
                val open = s.lastIndexOf("<div", at)
                val start = s.indexOf('>', at) + 1
                if (open < 0 || start <= 0) return s
                val end = matchingDivEnd(s, start)
                val close = s.indexOf('>', end).let { if (it < 0) s.length else it + 1 }
                s = s.removeRange(open, close)
            }
        }

        private fun decodeEntities(s: String): String = s
            .replace(Regex("""&#x([0-9a-fA-F]+);""")) { String(Character.toChars(it.groupValues[1].toInt(16))) }
            .replace(Regex("""&#(\d+);""")) { String(Character.toChars(it.groupValues[1].toInt())) }
            .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
            .replace("&quot;", "\"").replace("&apos;", "'").replace("&nbsp;", " ")
    }
}
