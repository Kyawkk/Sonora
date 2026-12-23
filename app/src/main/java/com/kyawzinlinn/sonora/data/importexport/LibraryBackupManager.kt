package com.kyawzinlinn.sonora.data.importexport

import kotlin.coroutines.cancellation.CancellationException
import com.kyawzinlinn.sonora.common.runCatchingCancellable
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.common.AppText
import com.kyawzinlinn.sonora.core.designsystem.theme.ThemeModeConfig
import com.kyawzinlinn.sonora.data.preferences.UserPreferencesRepository
import com.kyawzinlinn.sonora.domain.model.AppError
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BackupSong(
    val id: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
)

@Serializable
data class BackupPlaylist(
    val id: String,
    val title: String,
    val tracks: List<BackupSong> = emptyList(),
)

@Serializable
data class BackupPreferences(
    val themeMode: String = ThemeModeConfig.DARK.name,
    val useDynamicColor: Boolean = false,
    val usePureBlack: Boolean = false,
    val animatedAlbumArt: Boolean = true,
    val sponsorBlockEnabled: Boolean = false,
)

@Serializable
data class SonoraBackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtEpochMs: Long,
    val preferences: BackupPreferences = BackupPreferences(),
    val likedSongs: List<BackupSong> = emptyList(),
    val customPlaylists: List<BackupPlaylist> = emptyList(),
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

@Singleton
class LibraryBackupManager @Inject constructor(
    private val libraryRepository: LibraryRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val json: Json,
) {
    suspend fun exportJson(): AppResult<String> = withContext(Dispatchers.IO) {
        try {
            val prefs = preferencesRepository.preferences.first()
            val liked = libraryRepository.observeLikedSongs().first()
            val playlists = libraryRepository.observePlaylists().first()
                .filter { it.isCustom }
                .map { playlist ->
                    val tracks = libraryRepository.observePlaylistTracks(playlist.id).first()
                    BackupPlaylist(
                        id = playlist.id,
                        title = playlist.title,
                        tracks = tracks.map { it.toBackupSong() },
                    )
                }

            val payload = SonoraBackupPayload(
                schemaVersion = SonoraBackupPayload.CURRENT_SCHEMA_VERSION,
                exportedAtEpochMs = System.currentTimeMillis(),
                preferences = BackupPreferences(
                    themeMode = prefs.themeMode.name,
                    useDynamicColor = prefs.useDynamicColor,
                    usePureBlack = prefs.usePureBlack,
                    animatedAlbumArt = prefs.animatedAlbumArt,
                    sponsorBlockEnabled = prefs.sponsorBlockEnabled,
                ),
                likedSongs = liked.map { it.toBackupSong() },
                customPlaylists = playlists,
            )
            AppResult.Success(json.encodeToString(payload))
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            AppResult.Failure(AppError.Unknown(AppText.get(R.string.error_backup_export)))
        }
    }

    suspend fun importJson(rawJson: String): AppResult<Int> = withContext(Dispatchers.IO) {
        if (rawJson.length > MAX_BACKUP_BYTES) {
            return@withContext AppResult.Failure(AppError.InvalidInput(AppText.get(R.string.error_backup_too_large)))
        }
        val payload = runCatchingCancellable {
            json.decodeFromString<SonoraBackupPayload>(rawJson)
        }.getOrNull() ?: return@withContext AppResult.Failure(
            AppError.InvalidInput(AppText.get(R.string.error_backup_invalid)),
        )

        if (payload.schemaVersion !in 1..SonoraBackupPayload.CURRENT_SCHEMA_VERSION) {
            return@withContext AppResult.Failure(
                AppError.InvalidInput(AppText.get(R.string.error_backup_version, payload.schemaVersion)),
            )
        }

        try {
            val themeMode = runCatchingCancellable {
                ThemeModeConfig.valueOf(payload.preferences.themeMode)
            }.getOrDefault(ThemeModeConfig.DARK)
            preferencesRepository.setThemeMode(themeMode)
            preferencesRepository.setUseDynamicColor(payload.preferences.useDynamicColor)
            preferencesRepository.setUsePureBlack(payload.preferences.usePureBlack)
            preferencesRepository.setAnimatedAlbumArt(payload.preferences.animatedAlbumArt)
            preferencesRepository.setSponsorBlockEnabled(payload.preferences.sponsorBlockEnabled)

            val existingLikedIds = libraryRepository.observeLikedSongIds().first()
            var importedCount = 0
            for (song in payload.likedSongs) {
                if (song.id !in existingLikedIds) {
                    libraryRepository.toggleLikeSong(song.toSongItem())
                    importedCount++
                }
            }

            val existingPlaylistTitles = libraryRepository.observePlaylists().first()
                .map { it.title.lowercase() }
                .toSet()
            for (playlist in payload.customPlaylists) {
                if (playlist.title.isNotBlank() && playlist.title.lowercase() !in existingPlaylistTitles) {
                    libraryRepository.createCustomPlaylist(
                        title = playlist.title,
                        songs = playlist.tracks.map { it.toSongItem() },
                    )
                    importedCount += playlist.tracks.size
                }
            }
            AppResult.Success(importedCount)
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            AppResult.Failure(AppError.Unknown(AppText.get(R.string.error_backup_restore)))
        }
    }

    private fun SongItem.toBackupSong() = BackupSong(
        id = id,
        title = title,
        artist = artist,
        album = album,
        artworkUrl = artworkUrl,
        durationMs = durationMs,
    )

    private fun BackupSong.toSongItem() = SongItem(
        id = id,
        title = title,
        artist = artist,
        album = album,
        artworkUrl = artworkUrl,
        durationMs = durationMs,
    )

    private companion object {
        const val MAX_BACKUP_BYTES = 32 * 1024 * 1024
    }
}
