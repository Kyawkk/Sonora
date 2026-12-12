package com.kyawzinlinn.sonora.data.importexport

import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.common.AppText
import com.kyawzinlinn.sonora.domain.model.AppError
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import kotlinx.coroutines.delay
import javax.inject.Inject
import javax.inject.Singleton

data class CsvTrackRow(
    val title: String,
    val artist: String,
)

data class SpotifyImportSummary(
    val playlistId: String,
    val matchedCount: Int,
    val totalCount: Int,
)

@Singleton
class SpotifyCsvImporter @Inject constructor(
    private val discoveryRepository: MusicDiscoveryRepository,
    private val libraryRepository: LibraryRepository,
) {
    suspend fun importCsv(
        playlistName: String,
        csvContent: String,
        onProgress: (processed: Int, total: Int) -> Unit = { _, _ -> },
    ): AppResult<SpotifyImportSummary> {
        val trimmedName = playlistName.trim()
        if (trimmedName.isEmpty()) {
            return AppResult.Failure(AppError.InvalidInput(AppText.get(R.string.error_playlist_name_required)))
        }

        val rows = parseSpotifyCsv(csvContent)
        if (rows.isEmpty()) {
            return AppResult.Failure(AppError.InvalidInput(AppText.get(R.string.error_csv_no_rows)))
        }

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
        val playlistId = libraryRepository.createCustomPlaylist(trimmedName, distinctSongs)
        return AppResult.Success(
            SpotifyImportSummary(
                playlistId = playlistId,
                matchedCount = distinctSongs.size,
                totalCount = rows.size,
            ),
        )
    }

    internal fun parseSpotifyCsv(csvContent: String): List<CsvTrackRow> {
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
    }
}
