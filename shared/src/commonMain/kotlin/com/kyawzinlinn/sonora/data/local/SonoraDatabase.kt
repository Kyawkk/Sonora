package com.kyawzinlinn.sonora.data.local

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteDriver
import androidx.sqlite.execSQL
import androidx.room.migration.Migration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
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
    version = 5,
    exportSchema = false,
)
@ConstructedBy(SonoraDatabaseConstructor::class)
abstract class SonoraDatabase : RoomDatabase() {
    abstract fun libraryDao(): LibraryDao
}

/** Room generates the actual for each platform. */
@Suppress("KotlinNoActualForExpect", "NO_ACTUAL_FOR_EXPECT")
expect object SonoraDatabaseConstructor : RoomDatabaseConstructor<SonoraDatabase> {
    override fun initialize(): SonoraDatabase
}

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `favorite_artists` (
                `id` TEXT NOT NULL,
                `name` TEXT NOT NULL,
                `artworkUrl` TEXT,
                `subscriberCount` TEXT,
                `addedAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent(),
        )
    }
}

/** Artist/album ids so library songs can open their artist and album pages. */
private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        listOf("liked_songs", "playlist_tracks", "downloads", "listening_history").forEach { table ->
            connection.execSQL("ALTER TABLE `$table` ADD COLUMN `artistId` TEXT")
            connection.execSQL("ALTER TABLE `$table` ADD COLUMN `albumId` TEXT")
        }
    }
}

private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `listening_history` ADD COLUMN `playCount` INTEGER NOT NULL DEFAULT 1")
    }
}

private val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_liked_songs_likedAt` ON `liked_songs` (`likedAt`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_playlists_isPinned_updatedAt` ON `playlists` (`isPinned`, `updatedAt`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_playlists_isLiked_isCustom` ON `playlists` (`isLiked`, `isCustom`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_playlist_folders_name` ON `playlist_folders` (`name`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_downloads_updatedAt` ON `downloads` (`updatedAt`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_downloads_status_updatedAt` ON `downloads` (`status`, `updatedAt`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_local_tracks_addedAt` ON `local_tracks` (`addedAt`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_listening_history_playedAt` ON `listening_history` (`playedAt`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_listening_history_playCount_playedAt` ON `listening_history` (`playCount`, `playedAt`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_favorite_artists_addedAt` ON `favorite_artists` (`addedAt`)")
    }
}

/**
 * Finishes a platform's builder (file location) with the migrations. Desktop and iOS pass a bundled
 * SQLite [driver]; Android passes none and uses the phone's own SQLite, which keeps ~2.5 MB of native
 * libraries out of the APK.
 */
fun buildSonoraDatabase(builder: RoomDatabase.Builder<SonoraDatabase>, driver: SQLiteDriver? = null): SonoraDatabase = builder
    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
    .apply { if (driver != null) setDriver(driver) }
    .setQueryCoroutineContext(Dispatchers.IO)
    .build()
