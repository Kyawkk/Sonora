package com.kyawzinlinn.sonora.feature.importspotify

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

@Composable
actual fun rememberPlaylistFilePicker(
    onFileLoaded: (fileName: String, content: String) -> Unit,
): () -> Unit {
    val currentOnLoaded by rememberUpdatedState(onFileLoaded)
    return remember {
        {
            val dialog = FileDialog(null as Frame?, "Import .sonora or CSV Playlist", FileDialog.LOAD).apply {
                setFilenameFilter { _, name ->
                    val lower = name.lowercase()
                    lower.endsWith(".sonora") || lower.endsWith(".json") || lower.endsWith(".csv") || lower.endsWith(".txt")
                }
                isVisible = true
            }
            val dir = dialog.directory
            val file = dialog.file
            if (!dir.isNullOrBlank() && !file.isNullOrBlank()) {
                val text = runCatching { File(dir, file).readText() }.getOrNull()
                if (!text.isNullOrBlank()) {
                    currentOnLoaded(file, text)
                }
            }
        }
    }
}
