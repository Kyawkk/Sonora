package com.kyawzinlinn.sonora.feature.detail

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.awt.FileDialog
import java.awt.Frame
import java.io.File

@Composable
actual fun rememberPlaylistExportAction(
    onResult: (String) -> Unit,
): (fileName: String, content: String) -> Unit {
    return remember(onResult) {
        { fileName, content ->
            runCatching {
                val safeName = fileName.replace(Regex("""[^A-Za-z0-9._-]"""), "_")
                    .trim('_').ifEmpty { "sonora_playlist" }
                val dialog = FileDialog(null as Frame?, "Export Sonora Playlist", FileDialog.SAVE).apply {
                    file = "$safeName.sonora"
                    isVisible = true
                }
                val dir = dialog.directory
                val chosen = dialog.file
                if (!dir.isNullOrBlank() && !chosen.isNullOrBlank()) {
                    val finalName = if (chosen.endsWith(".sonora") || chosen.endsWith(".json")) chosen else "$chosen.sonora"
                    File(dir, finalName).writeText(content)
                    onResult("Exported $finalName")
                }
            }.onFailure { err ->
                onResult(err.message ?: "Failed to export playlist file.")
            }
        }
    }
}
