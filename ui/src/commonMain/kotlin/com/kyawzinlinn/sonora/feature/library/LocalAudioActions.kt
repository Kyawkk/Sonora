package com.kyawzinlinn.sonora.feature.library

import androidx.compose.runtime.Composable

/** Picking and scanning audio files, which each platform does its own way. */
class LocalAudioActions(
    val pickFiles: () -> Unit,
    val scanDevice: () -> Unit,
)

@Composable
expect fun rememberLocalAudioActions(
    onFilesPicked: (List<String>) -> Unit,
    onScanAllowed: () -> Unit,
): LocalAudioActions
