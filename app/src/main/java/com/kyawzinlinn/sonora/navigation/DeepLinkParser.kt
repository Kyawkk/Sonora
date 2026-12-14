package com.kyawzinlinn.sonora.navigation

import java.net.URI

sealed interface ParsedExternalIntent {
    data class PlayVideo(val videoId: String) : ParsedExternalIntent
    /** [startVideoId]: a song inside the playlist the link points at (watch?v=…&list=…). */
    data class OpenPlaylist(val playlistId: String, val startVideoId: String? = null) : ParsedExternalIntent
    data class OpenArtist(val artistId: String) : ParsedExternalIntent
}

object DeepLinkParser {

    private val ALLOWED_YT_HOSTS = setOf(
        "youtube.com",
        "www.youtube.com",
        "m.youtube.com",
        "music.youtube.com",
        "youtu.be",
    )

    private val VIDEO_ID_REGEX = Regex("""^[A-Za-z0-9_-]{6,20}$""")
    private val PLAYLIST_ID_REGEX = Regex("""^[A-Za-z0-9_-]{6,64}$""")
    private val URL_EXTRACT_REGEX = Regex("""https?://[^\s]+""")

    fun parseUri(rawUri: String?): ParsedExternalIntent? {
        if (rawUri.isNullOrBlank()) return null
        val uri = runCatching { URI(rawUri.trim()) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase() ?: return null

        if (scheme == "musify" && host == "playlist") {
            val segments = uri.path.orEmpty().split("/").filter { it.isNotBlank() }
            val id = segments.lastOrNull() ?: return null
            return if (PLAYLIST_ID_REGEX.matches(id)) {
                ParsedExternalIntent.OpenPlaylist(id)
            } else {
                null
            }
        }

        if (scheme == "https" && host == ShareLink.HOST) {
            val path = uri.path.orEmpty()
            if (!path.startsWith(ShareLink.PATH_PREFIX)) return null
            val code = path.removePrefix(ShareLink.PATH_PREFIX).trim('/')
            return ShareLink.decode(code)?.let { ParsedExternalIntent.PlayVideo(it) }
        }

        if ((scheme == "https" || scheme == "http") && host in ALLOWED_YT_HOSTS) {
            if (host == "youtu.be") {
                val id = uri.path.orEmpty().trim('/').substringBefore('/')
                if (!VIDEO_ID_REGEX.matches(id)) return null
                // youtu.be/<song>?list=PL… is how the YouTube app shares a song inside a playlist.
                val shortListId = parseQueryParams(uri.rawQuery)["list"]
                if (!shortListId.isNullOrBlank() && PLAYLIST_ID_REGEX.matches(shortListId) && !shortListId.startsWith("RD")) {
                    return ParsedExternalIntent.OpenPlaylist(shortListId, startVideoId = id)
                }
                return ParsedExternalIntent.PlayVideo(id)
            }

            val queryParams = parseQueryParams(uri.rawQuery)
            val listId = queryParams["list"]
            val videoId = queryParams["v"]

            if (!videoId.isNullOrBlank() && VIDEO_ID_REGEX.matches(videoId)) {
                // A real playlist link with a song in it: play that playlist from that song.
                // Auto-generated mixes (RD…) have no browsable page, so those play as a single song + radio.
                if (!listId.isNullOrBlank() && PLAYLIST_ID_REGEX.matches(listId) && !listId.startsWith("RD")) {
                    return ParsedExternalIntent.OpenPlaylist(listId, startVideoId = videoId)
                }
                return ParsedExternalIntent.PlayVideo(videoId)
            }
            if (!listId.isNullOrBlank() && PLAYLIST_ID_REGEX.matches(listId)) {
                return ParsedExternalIntent.OpenPlaylist(listId)
            }

            val pathSegments = uri.path.orEmpty().split("/").filter { it.isNotBlank() }
            // music.youtube.com/browse/<id>: albums (MPREb…), playlists (VL…/OLAK…), artists (UC…)
            // youtube.com/channel/UC…: artists
            if (pathSegments.size >= 2 && (pathSegments[0] == "browse" || pathSegments[0] == "channel")) {
                val id = pathSegments[1]
                if (PLAYLIST_ID_REGEX.matches(id)) {
                    return if (id.startsWith("UC")) {
                        ParsedExternalIntent.OpenArtist(id)
                    } else {
                        ParsedExternalIntent.OpenPlaylist(id)
                    }
                }
            }
            if (pathSegments.size >= 2 && (pathSegments[0] == "shorts" || pathSegments[0] == "live")) {
                val id = pathSegments[1]
                if (VIDEO_ID_REGEX.matches(id)) {
                    return ParsedExternalIntent.PlayVideo(id)
                }
            }
        }

        return null
    }

    fun parseSharedText(sharedText: String?): ParsedExternalIntent? {
        if (sharedText.isNullOrBlank()) return null
        val match = URL_EXTRACT_REGEX.find(sharedText) ?: return null
        return parseUri(match.value)
    }

    private fun parseQueryParams(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        return rawQuery.split("&").mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) null else pair.substring(0, idx) to pair.substring(idx + 1)
        }.toMap()
    }
}
