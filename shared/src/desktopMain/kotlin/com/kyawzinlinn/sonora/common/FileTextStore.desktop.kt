package com.kyawzinlinn.sonora.common

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

actual class FileTextStore actual constructor(directory: String) : TextFileStore {
    private val dir = File(directory)

    override suspend fun read(name: String): String? = withContext(Dispatchers.IO) {
        runCatchingCancellable { File(dir, name).takeIf { it.exists() }?.readText() }.getOrNull()
    }

    override suspend fun write(name: String, text: String) {
        withContext(Dispatchers.IO) {
            runCatchingCancellable {
                dir.mkdirs()
                val target = File(dir, name)
                val tmp = File(dir, "$name.tmp")
                tmp.writeText(text)
                tmp.renameTo(target)
            }
        }
    }
}
