package com.kyawzinlinn.sonora.feature.detail

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File

@Composable
actual fun rememberPlaylistExportAction(
    onResult: (String) -> Unit,
): (fileName: String, content: String) -> Unit {
    val context = LocalContext.current
    return remember(context, onResult) {
        { fileName, content ->
            runCatching {
                val safeName = fileName.replace(Regex("""[^A-Za-z0-9._-]"""), "_")
                    .trim('_').ifEmpty { "sonora_playlist" }
                val dir = File(context.cacheDir, "shared").apply { mkdirs() }
                val file = File(dir, "$safeName.sonora")
                file.writeText(content)
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file,
                )
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "*/*"
                    putExtra(
                        Intent.EXTRA_MIME_TYPES,
                        arrayOf("application/octet-stream", "application/json", "text/plain"),
                    )
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "$safeName.sonora")
                    clipData = ClipData.newRawUri("$safeName.sonora", uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(intent, "Share $safeName.sonora").apply {
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    if (context !is Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                context.startActivity(chooser)
            }.onFailure { err ->
                onResult(err.message ?: "Failed to export playlist file.")
            }
        }
    }
}
