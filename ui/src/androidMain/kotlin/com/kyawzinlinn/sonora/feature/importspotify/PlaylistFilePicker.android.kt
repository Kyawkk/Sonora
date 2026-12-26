package com.kyawzinlinn.sonora.feature.importspotify

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberPlaylistFilePicker(
    onFileLoaded: (fileName: String, content: String) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val currentOnLoaded by rememberUpdatedState(onFileLoaded)
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val fileName = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: "playlist.sonora"
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (!text.isNullOrBlank()) {
                currentOnLoaded(fileName, text)
            }
        }
    }
    return remember(launcher) {
        {
            runCatching { launcher.launch(arrayOf("*/*")) }
        }
    }
}
