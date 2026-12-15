package com.kyawzinlinn.sonora.data.local

import androidx.room.Room
import androidx.room.RoomDatabase
import java.io.File

private const val DATABASE_NAME = "sonora.db"

fun sonoraDatabaseBuilder(): RoomDatabase.Builder<SonoraDatabase> {
    val dir = File(System.getProperty("user.home"), ".sonora").apply { mkdirs() }
    return Room.databaseBuilder<SonoraDatabase>(name = File(dir, DATABASE_NAME).absolutePath)
}
