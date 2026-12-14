package com.kyawzinlinn.sonora.data.local

import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

private const val DATABASE_NAME = "sonora.db"

@OptIn(ExperimentalForeignApi::class)
fun sonoraDatabaseBuilder(): RoomDatabase.Builder<SonoraDatabase> {
    val documents = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    return Room.databaseBuilder<SonoraDatabase>(name = requireNotNull(documents?.path) + "/" + DATABASE_NAME)
}
