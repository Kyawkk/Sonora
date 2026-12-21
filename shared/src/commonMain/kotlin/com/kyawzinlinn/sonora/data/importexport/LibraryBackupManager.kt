package com.kyawzinlinn.sonora.data.importexport

import com.kyawzinlinn.sonora.common.currentTimeMillis
import com.kyawzinlinn.sonora.domain.model.AppError
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.LibraryPlaylist
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class SonoraBackupTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
)

@Serializable
data class SonoraBackupPlaylist(
    val id: String,
    val title: String,
    val isCustom: Boolean = false,
    val isPinned: Boolean = false,
    val songs: List<SonoraBackupTrack> = emptyList(),
)

@Serializable
data class SonoraLibraryBackup(
    val format: String = "sonora-backup",
    val version: Int = 1,
    val exportedAtMs: Long = 0L,
    val likedSongs: List<SonoraBackupTrack> = emptyList(),
    val playlists: List<SonoraBackupPlaylist> = emptyList(),
)

data class BackupRestoreSummary(
    val playlistsRestored: Int,
    val likedSongsRestored: Int,
)

class SharedLibraryBackupManager(
    private val libraryRepository: LibraryRepository,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportBackupJson(): String {
        val liked = libraryRepository.observeLikedSongs().first()
        val playlists = libraryRepository.observePlaylists().first()
        val backupPlaylists = playlists.map { pl ->
            val tracks = libraryRepository.observePlaylistTracks(pl.id).first()
            SonoraBackupPlaylist(
                id = pl.id,
                title = pl.title,
                isCustom = pl.isCustom,
                isPinned = pl.isPinned,
                songs = tracks.map { it.toBackupTrack() },
            )
        }
        val payload = SonoraLibraryBackup(
            exportedAtMs = currentTimeMillis(),
            likedSongs = liked.map { it.toBackupTrack() },
            playlists = backupPlaylists,
        )
        return json.encodeToString(payload)
    }

    suspend fun restoreBackupJson(raw: String): AppResult<BackupRestoreSummary> {
        val backup = runCatching { json.decodeFromString<SonoraLibraryBackup>(raw.trim()) }.getOrNull()
        if (backup == null || backup.format != "sonora-backup") {
            return AppResult.Failure(AppError.Unknown("Invalid .sonora-backup file."))
        }

        val existingLikedIds = libraryRepository.observeLikedSongIds().first()
        var likedCount = 0
        for (track in backup.likedSongs) {
            if (track.id.isNotBlank() && track.id !in existingLikedIds) {
                libraryRepository.toggleLikeSong(track.toSongItem())
                likedCount++
            }
        }

        val existingPlaylists = libraryRepository.observePlaylists().first()
        val existingIds = existingPlaylists.map { it.id }.toSet()
        val existingTitles = existingPlaylists.map { it.title.lowercase() }.toSet()
        var playlistsCount = 0
        for (pl in backup.playlists) {
            if (pl.id in existingIds || pl.title.lowercase() in existingTitles) continue
            val songs = pl.songs.map { it.toSongItem() }
            if (pl.isCustom || pl.id.startsWith("custom_") || pl.id.startsWith("spotify_") || pl.id.startsWith("deezer_")) {
                val prefix = when {
                    pl.id.startsWith("spotify_") -> "spotify"
                    pl.id.startsWith("deezer_") -> "deezer"
                    else -> "custom"
                }
                val newId = libraryRepository.createCustomPlaylist(
                    title = pl.title,
                    songs = songs,
                    sourcePrefix = prefix,
                )
                if (pl.isPinned) {
                    libraryRepository.togglePinPlaylist(newId, currentlyPinned = false)
                }
            } else {
                libraryRepository.toggleSavePlaylist(
                    playlist = LibraryPlaylist(
                        id = pl.id,
                        title = pl.title,
                        subtitle = "${songs.size} tracks",
                        artworkUrl = songs.firstOrNull()?.artworkUrl,
                        isCustom = false,
                        isPinned = pl.isPinned,
                    ),
                    songs = songs,
                )
            }
            playlistsCount++
        }

        return AppResult.Success(
            BackupRestoreSummary(
                playlistsRestored = playlistsCount,
                likedSongsRestored = likedCount,
            ),
        )
    }

    private fun SongItem.toBackupTrack() = SonoraBackupTrack(
        id = id,
        title = title,
        artist = artist,
        album = album,
        artworkUrl = artworkUrl,
        durationMs = durationMs,
    )

    private fun SonoraBackupTrack.toSongItem() = SongItem(
        id = id,
        title = title,
        artist = artist,
        album = album,
        artworkUrl = artworkUrl,
        durationMs = durationMs,
    )
}
