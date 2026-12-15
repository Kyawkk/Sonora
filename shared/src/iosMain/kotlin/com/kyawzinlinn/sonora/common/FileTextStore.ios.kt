package com.kyawzinlinn.sonora.common

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toPath

actual class FileTextStore actual constructor(directory: String) : TextFileStore {
    private val dir = directory.toPath()
    private val fs = FileSystem.SYSTEM

    override suspend fun read(name: String): String? = withContext(Dispatchers.Default) {
        runCatchingCancellable {
            val file = dir / name
            if (fs.exists(file)) fs.read(file) { readUtf8() } else null
        }.getOrNull()
    }

    override suspend fun write(name: String, text: String) {
        withContext(Dispatchers.Default) {
            runCatchingCancellable {
                fs.createDirectories(dir)
                val tmp = dir / "$name.tmp"
                fs.write(tmp) { writeUtf8(text) }
                fs.atomicMove(tmp, dir / name)
            }
        }
    }
}
