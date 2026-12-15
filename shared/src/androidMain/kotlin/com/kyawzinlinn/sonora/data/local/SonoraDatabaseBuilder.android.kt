package com.kyawzinlinn.sonora.data.local

import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context

private const val DATABASE_NAME = "sonora.db"

fun sonoraDatabaseBuilder(context: Context): RoomDatabase.Builder<SonoraDatabase> {
    val appContext = context.applicationContext
    return Room.databaseBuilder<SonoraDatabase>(
        context = appContext,
        name = appContext.getDatabasePath(DATABASE_NAME).absolutePath,
    )
}
