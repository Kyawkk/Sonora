package com.kyawzinlinn.sonora.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.kyawzinlinn.sonora.data.local.dao.LibraryDao
import com.kyawzinlinn.sonora.data.local.entity.DownloadEntity
import com.kyawzinlinn.sonora.data.local.entity.FavoriteArtistEntity
import com.kyawzinlinn.sonora.data.local.entity.LikedSongEntity
import com.kyawzinlinn.sonora.data.local.entity.ListeningHistoryEntity
import com.kyawzinlinn.sonora.data.local.entity.LocalTrackEntity
import com.kyawzinlinn.sonora.data.local.entity.PlaylistEntity
import com.kyawzinlinn.sonora.data.local.entity.PlaylistFolderEntity
import com.kyawzinlinn.sonora.data.local.entity.PlaylistTrackEntity

@Database(
    entities = [
        LikedSongEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
        PlaylistFolderEntity::class,
        DownloadEntity::class,
        LocalTrackEntity::class,
        ListeningHistoryEntity::class,
        FavoriteArtistEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class SonoraDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao
}
