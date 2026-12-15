package com.kyawzinlinn.sonora.feature.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val AudioExtensions = setOf("mp3", "m4a", "aac", "flac", "wav", "ogg", "opus", "aiff", "aif")

/** Desktop: the system file dialog to pick songs; "Scan" looks through the Music folder, no permission needed. */
@Composable
actual fun rememberLocalAudioActions(
    onFilesPicked: (List<String>) -> Unit,
    onScanAllowed: () -> Unit,
): LocalAudioActions {
    val picked by rememberUpdatedState(onFilesPicked)
    val scan by rememberUpdatedState(onScanAllowed)
    val scope = rememberCoroutineScope()
    return remember(scope) {
        LocalAudioActions(
            pickFiles = {
                scope.launch {
                    val files = withContext(Dispatchers.IO) {
                        val dialog = FileDialog(null as Frame?, "Choose music", FileDialog.LOAD).apply {
                            isMultipleMode = true
                            setFilenameFilter { _, name -> name.substringAfterLast('.', "").lowercase() in AudioExtensions }
                            isVisible = true
                        }
                        dialog.files.orEmpty().map(File::getAbsolutePath)
                    }
                    if (files.isNotEmpty()) picked(files)
                }
            },
            scanDevice = { scan() },
        )
    }
}
