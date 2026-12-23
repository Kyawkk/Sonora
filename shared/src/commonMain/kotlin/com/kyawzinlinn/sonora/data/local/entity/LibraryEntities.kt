package com.kyawzinlinn.sonora.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "liked_songs",
    indices = [Index(value = ["likedAt"])],
)
data class LikedSongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String?,
    val artistId: String? = null,
    val albumId: String? = null,
    val artworkUrl: String?,
    val durationMs: Long,
    val likedAt: Long,
)

@Entity(
    tableName = "playlists",
    indices = [
        Index(value = ["isPinned", "updatedAt"]),
        Index(value = ["isLiked", "isCustom"]),
    ],
)
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val artworkUrl: String?,
    val isCustom: Boolean,
    val isLiked: Boolean,
    val isPinned: Boolean,
    val folderId: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["playlistId", "position"])],
)
data class PlaylistTrackEntity(
    val playlistId: String,
    val trackId: String,
    val position: Int,
    val title: String,
    val artist: String,
    val album: String?,
    val artistId: String? = null,
    val albumId: String? = null,
    val artworkUrl: String?,
    val durationMs: Long,
)

@Entity(
    tableName = "playlist_folders",
    indices = [Index(value = ["name"])],
)
data class PlaylistFolderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long,
)

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    COMPLETED,
    FAILED,
    CANCELLED,
}

@Entity(
    tableName = "downloads",
    indices = [
        Index(value = ["updatedAt"]),
        Index(value = ["status", "updatedAt"]),
    ],
)
data class DownloadEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artist: String,
    val album: String?,
    val artistId: String? = null,
    val albumId: String? = null,
    val artworkUrl: String?,
    val durationMs: Long,
    val localFilePath: String?,
    val status: String,
    val progressPercent: Int,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "local_tracks",
    indices = [Index(value = ["addedAt"])],
)
data class LocalTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String?,
    val contentUri: String,
    val artworkUri: String?,
    val durationMs: Long,
    val addedAt: Long,
)

@Entity(
    tableName = "listening_history",
    indices = [
        Index(value = ["playedAt"]),
        Index(value = ["playCount", "playedAt"]),
    ],
)
data class ListeningHistoryEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artist: String,
    val album: String?,
    val artistId: String? = null,
    val albumId: String? = null,
    val artworkUrl: String?,
    val durationMs: Long,
    val playedAt: Long,
    val playCount: Int = 1,
)

@Entity(
    tableName = "favorite_artists",
    indices = [Index(value = ["addedAt"])],
)
data class FavoriteArtistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val artworkUrl: String?,
    val subscriberCount: String?,
    val addedAt: Long,
)
