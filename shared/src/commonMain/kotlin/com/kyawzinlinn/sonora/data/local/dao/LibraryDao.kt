package com.kyawzinlinn.sonora.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.kyawzinlinn.sonora.data.local.entity.DownloadEntity
import com.kyawzinlinn.sonora.data.local.entity.FavoriteArtistEntity
import com.kyawzinlinn.sonora.data.local.entity.LikedSongEntity
import com.kyawzinlinn.sonora.data.local.entity.ListeningHistoryEntity
import com.kyawzinlinn.sonora.data.local.entity.LocalTrackEntity
import com.kyawzinlinn.sonora.data.local.entity.PlaylistEntity
import com.kyawzinlinn.sonora.data.local.entity.PlaylistFolderEntity
import com.kyawzinlinn.sonora.data.local.entity.PlaylistTrackEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LibraryDao {

    // Liked songs
    @Query("SELECT * FROM liked_songs ORDER BY likedAt DESC")
    fun observeLikedSongs(): Flow<List<LikedSongEntity>>

    @Query("SELECT id FROM liked_songs")
    fun observeLikedSongIds(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM liked_songs WHERE id = :trackId)")
    suspend fun isSongLiked(trackId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLikedSong(song: LikedSongEntity)

    @Query("DELETE FROM liked_songs WHERE id = :trackId")
    suspend fun deleteLikedSong(trackId: String)

    // Playlists & folders
    @Query("SELECT * FROM playlists ORDER BY isPinned DESC, updatedAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlists WHERE id = :playlistId LIMIT 1")
    fun observePlaylist(playlistId: String): Flow<PlaylistEntity?>

    @Query("SELECT * FROM playlists WHERE id = :playlistId LIMIT 1")
    suspend fun getPlaylistById(playlistId: String): PlaylistEntity?

    @Query("SELECT id FROM playlists WHERE isLiked = 1 OR isCustom = 1")
    fun observeSavedPlaylistIds(): Flow<List<String>>

    @Query("SELECT * FROM playlist_tracks WHERE playlistId = :playlistId ORDER BY position ASC")
    fun observePlaylistTracks(playlistId: String): Flow<List<PlaylistTrackEntity>>

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun getMaxPlaylistPosition(playlistId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(playlist: PlaylistEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylistTracks(tracks: List<PlaylistTrackEntity>)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun deleteTrackFromPlaylist(playlistId: String, trackId: String)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: String)

    @Query("UPDATE playlists SET isPinned = :pinned, updatedAt = :updatedAt WHERE id = :playlistId")
    suspend fun setPlaylistPinned(playlistId: String, pinned: Boolean, updatedAt: Long)

    @Query("UPDATE playlists SET title = :title, updatedAt = :updatedAt WHERE id = :playlistId")
    suspend fun renamePlaylist(playlistId: String, title: String, updatedAt: Long)

    @Transaction
    suspend fun createPlaylistWithTracks(
        playlist: PlaylistEntity,
        tracks: List<PlaylistTrackEntity>,
    ) {
        upsertPlaylist(playlist)
        if (tracks.isNotEmpty()) {
            upsertPlaylistTracks(tracks)
        }
    }

    @Query("SELECT * FROM playlist_folders ORDER BY name ASC")
    fun observeFolders(): Flow<List<PlaylistFolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: PlaylistFolderEntity)

    @Query("DELETE FROM playlist_folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: String)

    // Downloads
    @Query("SELECT * FROM downloads ORDER BY updatedAt DESC")
    fun observeDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE status = 'COMPLETED' ORDER BY updatedAt DESC")
    fun observeCompletedDownloads(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE trackId = :trackId LIMIT 1")
    suspend fun getDownload(trackId: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownload(download: DownloadEntity)

    @Query("DELETE FROM downloads WHERE trackId = :trackId")
    suspend fun deleteDownload(trackId: String)

    // Local tracks
    @Query("SELECT * FROM local_tracks ORDER BY addedAt DESC")
    fun observeLocalTracks(): Flow<List<LocalTrackEntity>>

    @Query("SELECT * FROM local_tracks WHERE id = :trackId LIMIT 1")
    suspend fun getLocalTrack(trackId: String): LocalTrackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocalTracks(tracks: List<LocalTrackEntity>)

    @Query("DELETE FROM local_tracks WHERE id = :trackId")
    suspend fun deleteLocalTrack(trackId: String)

    // Listening history
    @Query("SELECT * FROM listening_history ORDER BY playedAt DESC LIMIT :limit")
    fun observeListeningHistory(limit: Int = 50): Flow<List<ListeningHistoryEntity>>

    @Query("SELECT * FROM listening_history ORDER BY playCount DESC, playedAt DESC LIMIT :limit")
    fun observeMostPlayed(limit: Int = 25): Flow<List<ListeningHistoryEntity>>

    @Query("SELECT playCount FROM listening_history WHERE trackId = :trackId")
    suspend fun getPlayCount(trackId: String): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertListeningHistory(entry: ListeningHistoryEntity)

    @Query("DELETE FROM listening_history")
    suspend fun clearListeningHistory()

    // Favorite artists
    @Query("SELECT * FROM favorite_artists ORDER BY addedAt DESC")
    fun observeFavoriteArtists(): Flow<List<FavoriteArtistEntity>>

    @Query("SELECT id FROM favorite_artists")
    fun observeFavoriteArtistIds(): Flow<List<String>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_artists WHERE id = :artistId)")
    suspend fun isFavoriteArtist(artistId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavoriteArtist(artist: FavoriteArtistEntity)

    @Query("DELETE FROM favorite_artists WHERE id = :artistId")
    suspend fun deleteFavoriteArtist(artistId: String)
}
