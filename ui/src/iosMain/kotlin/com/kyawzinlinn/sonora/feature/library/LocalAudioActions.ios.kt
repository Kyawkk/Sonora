package com.kyawzinlinn.sonora.feature.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

// Local audio files aren't supported here yet; the buttons do nothing.
@Composable
actual fun rememberLocalAudioActions(
    onFilesPicked: (List<String>) -> Unit,
    onScanAllowed: () -> Unit,
): LocalAudioActions = remember { LocalAudioActions(pickFiles = {}, scanDevice = {}) }
