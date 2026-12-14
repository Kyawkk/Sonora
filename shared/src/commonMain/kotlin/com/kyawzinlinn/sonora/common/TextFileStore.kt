package com.kyawzinlinn.sonora.common

/** Small text files kept in one app folder (caches); each platform decides where that is. */
interface TextFileStore {
    /** The file's text, or null if it doesn't exist or can't be read. */
    suspend fun read(name: String): String?

    /** Replaces the file in one step, so a crash mid-write never leaves a broken file. */
    suspend fun write(name: String, text: String)
}

expect class FileTextStore(directory: String) : TextFileStore
