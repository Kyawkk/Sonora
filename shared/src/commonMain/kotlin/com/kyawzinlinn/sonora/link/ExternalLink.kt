package com.kyawzinlinn.sonora.link

/** What a link (Sonora share link, YouTube / YouTube Music link) asks the app to open. */
sealed interface ExternalLink {
    data class PlayVideo(val videoId: String) : ExternalLink
    data class PlayTikTok(val url: String) : ExternalLink
    data class OpenPlaylist(val playlistId: String, val startVideoId: String? = null) : ExternalLink
    data class OpenArtist(val artistId: String) : ExternalLink
    data class ImportPlaylistPayload(val payload: String) : ExternalLink
    data class ImportWifiPlaylist(val url: String) : ExternalLink
}

object ExternalLinkParser {
    private val YT_HOSTS = setOf("youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com", "youtu.be")
    private val TIKTOK_HOSTS = setOf("tiktok.com", "www.tiktok.com", "m.tiktok.com", "vt.tiktok.com", "vm.tiktok.com")
    private val VIDEO_ID = Regex("""^[A-Za-z0-9_-]{6,20}$""")
    private val PLAYLIST_ID = Regex("""^[A-Za-z0-9_-]{6,64}$""")
    private val URL_IN_TEXT = Regex("""(?:https?|sonora)://[^\s]+""")

    fun parseSharedText(text: String?): ExternalLink? {
        if (text.isNullOrBlank()) return null
        return parse(URL_IN_TEXT.find(text)?.value)
    }

    fun parse(raw: String?): ExternalLink? {
        val text = raw?.trim().orEmpty()
        val schemeEnd = text.indexOf("://")
        if (schemeEnd <= 0) return null
        val scheme = text.substring(0, schemeEnd).lowercase()
        val rest = text.substring(schemeEnd + 3).substringBefore('#')
        val authority = rest.substringBefore('/').substringBefore('?')
        val host = authority.substringAfterLast('@').substringBefore(':').lowercase()
        if (host.isEmpty()) return null
        val afterHost = rest.removePrefix(authority)
        val path = afterHost.substringBefore('?')
        val query = parseQuery(afterHost.substringAfter('?', ""))
        val segments = path.split('/').filter { it.isNotBlank() }

        // sonora://s/<code>, sonora://import?p=..., sonora://wifi?url=...
        if (scheme == ShareLink.APP_SCHEME && host == "s") {
            return segments.firstOrNull()?.let(ShareLink::decode)?.let { ExternalLink.PlayVideo(it) }
        }
        if (scheme == ShareLink.APP_SCHEME && host == "import") {
            return query["p"]?.takeIf { it.isNotBlank() }?.let { ExternalLink.ImportPlaylistPayload(it) }
        }
        if (scheme == ShareLink.APP_SCHEME && host == "wifi") {
            return query["url"]?.takeIf { it.isNotBlank() }?.let { ExternalLink.ImportWifiPlaylist(decodePercent(it)) }
        }
        if (scheme == "https" && host == ShareLink.HOST) {
            if (segments.size == 1 && segments[0] == "p") {
                return query["p"]?.takeIf { it.isNotBlank() }?.let { ExternalLink.ImportPlaylistPayload(it) }
            }
            if (segments.size != 2 || segments[0] != "s") return null
            return ShareLink.decode(segments[1])?.let { ExternalLink.PlayVideo(it) }
        }
        if (scheme == "http" && path.endsWith("/playlist.sonora")) {
            return ExternalLink.ImportWifiPlaylist(text)
        }
        if ((scheme == "https" || scheme == "http") && (host in TIKTOK_HOSTS || host.endsWith(".tiktok.com"))) {
            val firstSeg = segments.firstOrNull()
            if (segments.size == 1 && firstSeg != null && firstSeg.startsWith("@") && firstSeg.length > 1) {
                return ExternalLink.OpenArtist("tiktok_user:${firstSeg.removePrefix("@")}")
            }
            return ExternalLink.PlayTikTok(text)
        }
        if ((scheme != "https" && scheme != "http") || host !in YT_HOSTS) return null

        if (host == "youtu.be") {
            val id = segments.firstOrNull() ?: return null
            if (!VIDEO_ID.matches(id)) return null
            val list = query["list"]
            if (!list.isNullOrBlank() && PLAYLIST_ID.matches(list) && !list.startsWith("RD")) {
                return ExternalLink.OpenPlaylist(list, startVideoId = id)
            }
            return ExternalLink.PlayVideo(id)
        }

        val listId = query["list"]
        val videoId = query["v"]
        if (!videoId.isNullOrBlank() && VIDEO_ID.matches(videoId)) {
            if (!listId.isNullOrBlank() && PLAYLIST_ID.matches(listId) && !listId.startsWith("RD")) {
                return ExternalLink.OpenPlaylist(listId, startVideoId = videoId)
            }
            return ExternalLink.PlayVideo(videoId)
        }
        if (!listId.isNullOrBlank() && PLAYLIST_ID.matches(listId)) return ExternalLink.OpenPlaylist(listId)

        if (segments.size >= 2 && (segments[0] == "browse" || segments[0] == "channel")) {
            val id = segments[1]
            if (PLAYLIST_ID.matches(id)) {
                return if (id.startsWith("UC")) ExternalLink.OpenArtist(id) else ExternalLink.OpenPlaylist(id)
            }
        }
        if (segments.size >= 2 && (segments[0] == "shorts" || segments[0] == "live")) {
            val id = segments[1]
            if (VIDEO_ID.matches(id)) return ExternalLink.PlayVideo(id)
        }
        return null
    }

    private fun parseQuery(raw: String): Map<String, String> =
        raw.split('&').mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) null else pair.substring(0, idx) to pair.substring(idx + 1)
        }.toMap()

    private fun decodePercent(raw: String): String {
        val out = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val ch = raw[i]
            if (ch == '%' && i + 2 < raw.length) {
                val hex = raw.substring(i + 1, i + 3).toIntOrNull(16)
                if (hex != null) {
                    out.append(hex.toChar())
                    i += 3
                    continue
                }
            }
            out.append(if (ch == '+') ' ' else ch)
            i++
        }
        return out.toString()
    }
}
