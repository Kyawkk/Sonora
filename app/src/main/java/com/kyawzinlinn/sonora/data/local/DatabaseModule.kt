package com.kyawzinlinn.sonora.data.local

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.work.WorkManager
import com.kyawzinlinn.sonora.data.local.dao.LibraryDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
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
        override fun migrate(db: SupportSQLiteDatabase) {
            listOf("liked_songs", "playlist_tracks", "downloads", "listening_history").forEach { table ->
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `artistId` TEXT")
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `albumId` TEXT")
            }
        }
    }

    @Provides
    @Singleton
    fun provideSonoraDatabase(
        @ApplicationContext context: Context,
    ): SonoraDatabase = Room.databaseBuilder(
        context,
        SonoraDatabase::class.java,
        "sonora.db",
    ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()

    @Provides
    fun provideLibraryDao(database: SonoraDatabase): LibraryDao = database.libraryDao()

    @Provides
    @Singleton
    fun provideWorkManager(
        @ApplicationContext context: Context,
    ): WorkManager = WorkManager.getInstance(context)
}
