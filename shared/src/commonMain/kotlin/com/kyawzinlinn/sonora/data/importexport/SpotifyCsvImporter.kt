package com.kyawzinlinn.sonora.data.importexport

import com.kyawzinlinn.sonora.common.SharedText
import com.kyawzinlinn.sonora.common.SharedTexts
import com.kyawzinlinn.sonora.common.runCatchingCancellable
import com.kyawzinlinn.sonora.data.importexport.SonoraPlaylistCodec.toSongItems
import com.kyawzinlinn.sonora.data.network.DeezerClient
import com.kyawzinlinn.sonora.data.network.HttpRequest
import com.kyawzinlinn.sonora.data.network.HttpTransport
import com.kyawzinlinn.sonora.domain.model.AppError
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import com.kyawzinlinn.sonora.link.ExternalLink
import com.kyawzinlinn.sonora.link.ExternalLinkParser
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

data class CsvTrackRow(
    val title: String,
    val artist: String,
)

data class SpotifyImportSummary(
    val playlistId: String,
    val matchedCount: Int,
    val totalCount: Int,
)

class SpotifyCsvImporter(
    private val discoveryRepository: MusicDiscoveryRepository,
    private val libraryRepository: LibraryRepository,
    private val httpTransport: HttpTransport? = null,
    private val deezerClient: DeezerClient? = null,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun importFromUrl(
        playlistUrl: String,
        customPlaylistName: String = "",
        onProgress: (processed: Int, total: Int) -> Unit = { _, _ -> },
    ): AppResult<SpotifyImportSummary> {
        val trimmedUrl = playlistUrl.trim()

        // 1. Sonora compact share link (sonora://import?p=... or https://.../p?p=...)
        SonoraPlaylistCodec.extractSharePayloadFromUrl(trimmedUrl)?.let { payload ->
            val bundle = SonoraPlaylistCodec.decodeSharePayload(payload)
                ?: return AppResult.Failure(AppError.InvalidInput("Invalid Sonora playlist link."))
            return importBundle(bundle, customPlaylistName, onProgress)
        }

        // 2. Local Wi-Fi transfer URL (sonora://wifi?url=... or http://<lan-ip>:<port>/playlist.sonora)
        val parsedWifiLink = (ExternalLinkParser.parse(trimmedUrl) as? ExternalLink.ImportWifiPlaylist)?.url
        if (parsedWifiLink != null) {
            return importFromWifiUrl(parsedWifiLink, customPlaylistName, onProgress)
        }
        if (isWifiTransferUrl(trimmedUrl)) {
            return importFromWifiUrl(trimmedUrl, customPlaylistName, onProgress)
        }

        // 3. Deezer playlist URL (including link.deezer.com short links)
        val deezerId = deezerClient?.resolveDeezerPlaylistId(trimmedUrl)
        if (deezerId != null) {
            return when (val deezerResult = deezerClient.fetchPlaylist(deezerId)) {
                is AppResult.Failure -> deezerResult
                is AppResult.Success -> {
                    val (parsedName, rows) = deezerResult.data
                    if (rows.isEmpty()) {
                        return AppResult.Failure(AppError.InvalidInput("No tracks found in that Deezer playlist. Make sure the playlist is public."))
                    }
                    val finalName = customPlaylistName.trim().ifEmpty { parsedName?.trim().orEmpty() }.ifEmpty { "Deezer Playlist" }
                    importRows(finalName, rows, sourcePrefix = "deezer", onProgress = onProgress)
                }
            }
        }

        val playlistId = extractSpotifyPlaylistId(trimmedUrl)
            ?: return AppResult.Failure(AppError.InvalidInput("Invalid Spotify, Deezer, or Sonora playlist URL."))
        val transport = httpTransport
            ?: return AppResult.Failure(AppError.Unknown("Network client is unavailable."))

        val response = runCatchingCancellable {
            transport.execute(
                HttpRequest(
                    url = "https://open.spotify.com/embed/playlist/$playlistId",
                    headers = mapOf(
                        "User-Agent" to "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36",
                        "Accept" to "text/html,application/xhtml+xml",
                    ),
                ),
            )
        }.getOrElse { err ->
            return AppResult.Failure(AppError.NetworkFailure(err.message ?: "Failed to reach Spotify."))
        }

        if (!response.isSuccessful) {
            return AppResult.Failure(AppError.NetworkFailure("Could not load Spotify playlist (HTTP ${response.code}). Make sure it is public."))
        }

        val (parsedName, rows) = parseSpotifyEmbedHtml(response.body)
        if (rows.isEmpty()) {
            return AppResult.Failure(AppError.InvalidInput("No tracks found in that Spotify playlist. Make sure the playlist is public."))
        }

        val finalName = customPlaylistName.trim().ifEmpty { parsedName?.trim().orEmpty() }.ifEmpty { "Spotify Playlist" }
        return importRows(finalName, rows, sourcePrefix = "spotify", onProgress = onProgress)
    }

    suspend fun importCsv(
        playlistName: String,
        csvContent: String,
        onProgress: (processed: Int, total: Int) -> Unit = { _, _ -> },
    ): AppResult<SpotifyImportSummary> {
        SonoraPlaylistCodec.decode(csvContent)?.let { bundle ->
            return importBundle(bundle, playlistName, onProgress)
        }

        val trimmedName = playlistName.trim()
        if (trimmedName.isEmpty()) {
            return AppResult.Failure(AppError.InvalidInput(SharedTexts.get(SharedText.ERROR_PLAYLIST_NAME_REQUIRED)))
        }

        val rows = parseSpotifyCsv(csvContent)
        if (rows.isEmpty()) {
            return AppResult.Failure(AppError.InvalidInput(SharedTexts.get(SharedText.ERROR_CSV_NO_ROWS)))
        }

        return importRows(trimmedName, rows, sourcePrefix = "spotify", onProgress = onProgress)
    }

    suspend fun importFromWifiUrl(
        url: String,
        customPlaylistName: String = "",
        onProgress: (processed: Int, total: Int) -> Unit = { _, _ -> },
    ): AppResult<SpotifyImportSummary> {
        val directBody = fetchLanHttpText(url)
        val body = if (directBody != null) {
            directBody
        } else {
            val transport = httpTransport
                ?: return AppResult.Failure(AppError.Unknown("Network client is unavailable."))
            val response = runCatchingCancellable {
                transport.execute(
                    HttpRequest(
                        url = url,
                        headers = mapOf("Accept" to "application/json"),
                    ),
                )
            }.getOrElse { err ->
                return AppResult.Failure(AppError.NetworkFailure(err.message ?: "Could not connect to the other device."))
            }
            if (!response.isSuccessful) {
                return AppResult.Failure(AppError.NetworkFailure("Transfer failed (HTTP ${response.code})."))
            }
            response.body
        }
        val bundle = SonoraPlaylistCodec.decode(body)
            ?: return AppResult.Failure(AppError.InvalidInput("Invalid Sonora playlist received."))
        return importBundle(bundle, customPlaylistName, onProgress)
    }

    suspend fun importBundle(
        bundle: SonoraPlaylistBundle,
        customPlaylistName: String = "",
        onProgress: (processed: Int, total: Int) -> Unit = { _, _ -> },
    ): AppResult<SpotifyImportSummary> {
        val songs = bundle.toSongItems().distinctBy { it.id }
        val finalName = customPlaylistName.trim().ifEmpty { bundle.title.trim() }.ifEmpty { "Sonora Playlist" }
        onProgress(songs.size, songs.size)
        val playlistId = libraryRepository.createCustomPlaylist(
            title = finalName,
            songs = songs,
            sourcePrefix = SonoraPlaylistCodec.sourcePrefixFor(bundle.source),
        )
        return AppResult.Success(
            SpotifyImportSummary(
                playlistId = playlistId,
                matchedCount = songs.size,
                totalCount = songs.size,
            ),
        )
    }

    private fun isWifiTransferUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.startsWith("http://") &&
            (lower.contains("/playlist.sonora") ||
                lower.contains("192.168.") ||
                lower.contains("10.") ||
                Regex("""^http://172\.(1[6-9]|2\d|3[01])\.""").containsMatchIn(lower) ||
                lower.contains("localhost") ||
                lower.contains("127.0.0.1"))
    }

    private suspend fun importRows(
        playlistName: String,
        rows: List<CsvTrackRow>,
        sourcePrefix: String = "spotify",
        onProgress: (processed: Int, total: Int) -> Unit,
    ): AppResult<SpotifyImportSummary> {
        val matchedSongs = mutableListOf<SongItem>()
        rows.forEachIndexed { index, row ->
            val query = "${row.title} ${row.artist}".trim()
            val searchResult = discoveryRepository.search(query)
            if (searchResult is AppResult.Success) {
                searchResult.data.songs.firstOrNull()?.let { matchedSongs.add(it) }
            }
            onProgress(index + 1, rows.size)
            if ((index + 1) % BATCH_PAUSE_EVERY == 0) {
                delay(BATCH_PAUSE_MS)
            }
        }

        val distinctSongs = matchedSongs.distinctBy { it.id }
        val playlistId = libraryRepository.createCustomPlaylist(
            title = playlistName,
            songs = distinctSongs,
            sourcePrefix = sourcePrefix,
        )
        return AppResult.Success(
            SpotifyImportSummary(
                playlistId = playlistId,
                matchedCount = distinctSongs.size,
                totalCount = rows.size,
            ),
        )
    }

    fun extractSpotifyPlaylistId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        SPOTIFY_URI_REGEX.find(trimmed)?.let { return it.groupValues[1] }
        SPOTIFY_URL_REGEX.find(trimmed)?.let { return it.groupValues[1] }
        return null
    }

    fun parseSpotifyEmbedHtml(html: String): Pair<String?, List<CsvTrackRow>> {
        val match = NEXT_DATA_REGEX.find(html) ?: return null to emptyList()
        val jsonText = match.groupValues[1]
        val root = runCatchingCancellable { json.parseToJsonElement(jsonText) as? JsonObject }.getOrNull()
            ?: return null to emptyList()
        val entity = (((root["props"] as? JsonObject)
            ?.get("pageProps") as? JsonObject)
            ?.get("state") as? JsonObject)
            ?.get("data")?.let { it as? JsonObject }
            ?.get("entity") as? JsonObject
            ?: return null to emptyList()

        val name = (entity["name"] ?: entity["title"])?.let {
            runCatchingCancellable { it.jsonPrimitive.content }.getOrNull()
        }
        val trackList = entity["trackList"] as? JsonArray ?: return name to emptyList()
        val rows = trackList.take(MAX_IMPORT_ROWS).mapNotNull { elem ->
            val obj = elem as? JsonObject ?: return@mapNotNull null
            val title = runCatchingCancellable { obj["title"]?.jsonPrimitive?.content }.getOrNull()
                ?.replace('\u00A0', ' ')?.trim().orEmpty()
            val artist = runCatchingCancellable { obj["subtitle"]?.jsonPrimitive?.content }.getOrNull()
                ?.replace('\u00A0', ' ')?.trim().orEmpty()
            if (title.isEmpty()) null else CsvTrackRow(title = title, artist = artist)
        }
        return name to rows
    }

    fun parseSpotifyCsv(csvContent: String): List<CsvTrackRow> {
        val lines = csvContent
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .lineSequence()
            .filter { it.isNotBlank() }
            .take(MAX_IMPORT_ROWS + 1)
            .toList()

        if (lines.size < 2) return emptyList()

        val headers = splitCsvLine(lines.first()).map {
            it.removePrefix("\uFEFF").trim().lowercase()
        }
        fun isNameColumn(header: String): Boolean =
            !header.contains("id") && !header.contains("uri") && !header.contains("url") && !header.contains("genre")

        val songIdx = headers.indexOfFirst {
            (it.contains("song") || it.contains("track")) && isNameColumn(it)
        }
        val artistIdx = headers.indexOfFirst {
            it.contains("artist") && isNameColumn(it)
        }
        if (songIdx == -1 || artistIdx == -1) return emptyList()

        return lines.drop(1).mapNotNull { line ->
            val cols = splitCsvLine(line)
            val title = cols.getOrNull(songIdx)?.trim().orEmpty()
            val artist = cols.getOrNull(artistIdx)?.trim().orEmpty()
            if (title.isEmpty()) null else CsvTrackRow(title = title, artist = artist)
        }
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    current.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(c)
            }
            i++
        }
        result.add(current.toString())
        return result
    }

    private companion object {
        const val MAX_IMPORT_ROWS = 500
        const val BATCH_PAUSE_EVERY = 10
        const val BATCH_PAUSE_MS = 150L
        val SPOTIFY_URL_REGEX = Regex("""https?://open\.spotify\.com/(?:embed/)?playlist/([A-Za-z0-9]+)""")
        val SPOTIFY_URI_REGEX = Regex("""spotify:playlist:([A-Za-z0-9]+)""")
        val NEXT_DATA_REGEX = Regex("""<script\s+id="__NEXT_DATA__"\s+type="application/json">(.*?)</script>""", RegexOption.DOT_MATCHES_ALL)
    }
}
