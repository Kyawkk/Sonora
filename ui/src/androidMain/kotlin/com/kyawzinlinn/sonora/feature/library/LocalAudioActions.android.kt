package com.kyawzinlinn.sonora.feature.library

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

@Composable
actual fun rememberLocalAudioActions(
    onFilesPicked: (List<String>) -> Unit,
    onScanAllowed: () -> Unit,
): LocalAudioActions {
    val picked by rememberUpdatedState(onFilesPicked)
    val allowed by rememberUpdatedState(onScanAllowed)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        picked(uris.map { it.toString() })
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) allowed()
    }
    return remember(picker, permission) {
        LocalAudioActions(
            pickFiles = { picker.launch(arrayOf("audio/*")) },
            scanDevice = {
                val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Manifest.permission.READ_MEDIA_AUDIO
                } else {
                    Manifest.permission.READ_EXTERNAL_STORAGE
                }
                permission.launch(perm)
            },
        )
    }
}
