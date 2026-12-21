package com.kyawzinlinn.sonora.data.importexport

import com.kyawzinlinn.sonora.common.runCatchingCancellable
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.PlaylistSource
import com.kyawzinlinn.sonora.link.ShareLink
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class SonoraPlaylistTrack(
    val id: String,
    val title: String,
    val artist: String = "",
    val album: String? = null,
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
)

@Serializable
data class SonoraPlaylistBundle(
    val version: Int = 1,
    val title: String,
    val source: String? = null,
    val songs: List<SonoraPlaylistTrack>,
)

object SonoraPlaylistCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = false
        encodeDefaults = true
    }

    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    fun sourcePrefixFor(source: String?): String = when (source?.lowercase()) {
        "spotify" -> "spotify"
        "deezer" -> "deezer"
        else -> "custom"
    }

    fun sourceTag(source: PlaylistSource): String = when (source) {
        PlaylistSource.SPOTIFY -> "spotify"
        PlaylistSource.DEEZER -> "deezer"
        PlaylistSource.YOUTUBE_MUSIC -> "youtube"
        PlaylistSource.LOCAL, PlaylistSource.SMART_MIX -> "sonora"
    }

    fun encode(
        title: String,
        source: PlaylistSource,
        songs: List<SongItem>,
    ): String {
        val bundle = SonoraPlaylistBundle(
            version = 1,
            title = title.trim().ifEmpty { "Sonora Playlist" },
            source = sourceTag(source),
            songs = songs.map { song ->
                SonoraPlaylistTrack(
                    id = song.id,
                    title = song.title,
                    artist = song.artist,
                    album = song.album,
                    artworkUrl = song.artworkUrl,
                    durationMs = song.durationMs,
                )
            },
        )
        return json.encodeToString(bundle)
    }

    fun decode(raw: String): SonoraPlaylistBundle? {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{")) return null
        val bundle = runCatchingCancellable { json.decodeFromString<SonoraPlaylistBundle>(trimmed) }.getOrNull()
            ?: return null
        if (bundle.title.isBlank() || bundle.songs.isEmpty()) return null
        return bundle
    }

    /**
     * Compact shareable link (`sonora://import?p=...`) for cross-device sharing.
     * Drops verbose fields (`album`, `artworkUrl`) if needed to keep QR codes scannable.
     */
    fun encodeShareLink(
        title: String,
        source: PlaylistSource,
        songs: List<SongItem>,
        maxTracks: Int = 50,
    ): String? {
        val compact = SonoraPlaylistBundle(
            version = 1,
            title = title.trim().ifEmpty { "Sonora Playlist" },
            source = sourceTag(source),
            songs = songs.take(maxTracks).map { song ->
                SonoraPlaylistTrack(
                    id = song.id,
                    title = song.title,
                    artist = song.artist,
                    durationMs = song.durationMs,
                )
            },
        )
        val payload = encodeBase64Url(json.encodeToString(compact).encodeToByteArray())
        return "${ShareLink.APP_SCHEME}://import?p=$payload"
    }

    fun decodeSharePayload(payload: String): SonoraPlaylistBundle? {
        val bytes = decodeBase64Url(payload.trim()) ?: return null
        return decode(bytes.decodeToString())
    }

    fun extractSharePayloadFromUrl(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val query = trimmed.substringAfter('?', "")
        if (query.isEmpty()) return null
        for (pair in query.split('&')) {
            val idx = pair.indexOf('=')
            if (idx > 0 && pair.substring(0, idx) == "p") {
                return pair.substring(idx + 1).takeIf { it.isNotBlank() }
            }
        }
        return null
    }

    fun SonoraPlaylistBundle.toSongItems(): List<SongItem> = songs.map { track ->
        SongItem(
            id = track.id,
            title = track.title,
            artist = track.artist,
            album = track.album,
            artworkUrl = track.artworkUrl ?: if (!track.id.startsWith("local:") && !track.id.startsWith("ia:")) {
                "https://i.ytimg.com/vi/${track.id}/hqdefault.jpg"
            } else {
                null
            },
            durationMs = track.durationMs,
        )
    }

    private fun encodeBase64Url(data: ByteArray): String {
        val out = StringBuilder((data.size * 4 + 2) / 3)
        var i = 0
        while (i < data.size) {
            val b0 = data[i].toInt() and 0xFF
            val b1 = if (i + 1 < data.size) data[i + 1].toInt() and 0xFF else -1
            val b2 = if (i + 2 < data.size) data[i + 2].toInt() and 0xFF else -1
            out.append(ALPHABET[b0 shr 2])
            out.append(ALPHABET[((b0 and 3) shl 4) or (if (b1 >= 0) b1 shr 4 else 0)])
            if (b1 >= 0) out.append(ALPHABET[((b1 and 15) shl 2) or (if (b2 >= 0) b2 shr 6 else 0)])
            if (b2 >= 0) out.append(ALPHABET[b2 and 63])
            i += 3
        }
        return out.toString()
    }

    private fun decodeBase64Url(text: String): ByteArray? {
        if (text.isEmpty() || text.length > 16_384) return null
        var buffer = 0
        var bits = 0
        val out = ArrayList<Byte>(text.length * 3 / 4)
        for (ch in text) {
            val v = ALPHABET.indexOf(ch)
            if (v < 0) return null
            buffer = (buffer shl 6) or v
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out.add(((buffer shr bits) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }
}
