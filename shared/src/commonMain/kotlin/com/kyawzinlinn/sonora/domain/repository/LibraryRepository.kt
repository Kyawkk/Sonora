package com.kyawzinlinn.sonora.domain.repository

import com.kyawzinlinn.sonora.data.local.entity.DownloadStatus
import com.kyawzinlinn.sonora.domain.model.SongItem
import kotlinx.coroutines.flow.Flow

enum class PlaylistSource {
    SPOTIFY,
    DEEZER,
    YOUTUBE_MUSIC,
    LOCAL,
    SMART_MIX,
}

fun playlistSourceOf(playlistId: String, isCustom: Boolean = false): PlaylistSource = when {
    playlistId.startsWith("spotify_") -> PlaylistSource.SPOTIFY
    playlistId.startsWith("deezer_") -> PlaylistSource.DEEZER
    playlistId.startsWith("smart_") -> PlaylistSource.SMART_MIX
    playlistId.startsWith("custom_") || isCustom -> PlaylistSource.LOCAL
    else -> PlaylistSource.YOUTUBE_MUSIC
}

data class LibraryPlaylist(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val artworkUrl: String? = null,
    val isCustom: Boolean = true,
    val isLiked: Boolean = false,
    val isPinned: Boolean = false,
    val folderId: String? = null,
)

data class LibraryFolder(
    val id: String,
    val name: String,
)

data class FavoriteArtist(
    val id: String,
    val name: String,
    val artworkUrl: String? = null,
    val subscriberCount: String? = null,
)

data class DownloadItem(
    val song: SongItem,
    val status: DownloadStatus,
    val progressPercent: Int,
    val localFilePath: String?,
)

data class LocalTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val contentUri: String,
    val artworkUri: String? = null,
    val durationMs: Long = 0L,
) {
    fun toSongItem(): SongItem = SongItem(
        id = id,
        title = title,
        artist = artist,
        album = album,
        artworkUrl = artworkUri,
        durationMs = durationMs,
    )
}

interface LibraryRepository {
    fun observeLikedSongs(): Flow<List<SongItem>>
    fun observeLikedSongIds(): Flow<Set<String>>
    suspend fun toggleLikeSong(song: SongItem)

    fun observePlaylists(): Flow<List<LibraryPlaylist>>
    fun observeSavedPlaylistIds(): Flow<Set<String>>
    fun observePlaylist(playlistId: String): Flow<LibraryPlaylist?>
    fun observePlaylistTracks(playlistId: String): Flow<List<SongItem>>
    suspend fun createCustomPlaylist(
        title: String,
        songs: List<SongItem> = emptyList(),
        sourcePrefix: String = "custom",
    ): String
    suspend fun toggleSavePlaylist(playlist: LibraryPlaylist, songs: List<SongItem> = emptyList())
    suspend fun renamePlaylist(playlistId: String, newTitle: String)
    suspend fun deletePlaylist(playlistId: String)
    suspend fun togglePinPlaylist(playlistId: String, currentlyPinned: Boolean)
    suspend fun addSongToPlaylist(playlistId: String, song: SongItem)
    suspend fun removeSongFromPlaylist(playlistId: String, trackId: String)

    fun observeFolders(): Flow<List<LibraryFolder>>
    suspend fun createFolder(name: String)
    suspend fun deleteFolder(folderId: String)

    fun observeListeningHistory(limit: Int = 50): Flow<List<SongItem>>
    fun observeMostPlayed(limit: Int = 25): Flow<List<SongItem>> = observeListeningHistory(limit)
    suspend fun recordPlay(song: SongItem)
    suspend fun clearListeningHistory() {}

    fun observeFavoriteArtists(): Flow<List<FavoriteArtist>>
    fun observeFavoriteArtistIds(): Flow<Set<String>>
    suspend fun toggleFavoriteArtist(artist: FavoriteArtist)
}

interface DownloadRepository {
    fun observeDownloads(): Flow<List<DownloadItem>>
    fun observeCompletedDownloads(): Flow<List<DownloadItem>>
    suspend fun getCompletedLocalPath(trackId: String): String?
    suspend fun getCompletedArtworkUri(trackId: String): String? = null
    suspend fun enqueueDownload(song: SongItem)

    /** Like [enqueueDownload], but [unmeteredOnly] waits for Wi-Fi before downloading. */
    suspend fun enqueueDownload(song: SongItem, unmeteredOnly: Boolean) = enqueueDownload(song)
    suspend fun cancelOrDeleteDownload(trackId: String)

    /** Re-queues every failed or cancelled download. */
    suspend fun retryFailed() {}

    /** Stops everything still queued or downloading and removes it from the list. */
    suspend fun cancelPending() {}
}

interface LocalAudioRepository {
    fun observeLocalTracks(): Flow<List<LocalTrack>>
    suspend fun getLocalContentUri(trackId: String): String?
    suspend fun importFromUris(uris: List<String>): Int
    suspend fun scanDeviceAudio(): Int
    suspend fun removeLocalTrack(trackId: String)
}
