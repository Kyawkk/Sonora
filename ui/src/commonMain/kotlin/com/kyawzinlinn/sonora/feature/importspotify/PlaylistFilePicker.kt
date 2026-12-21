package com.kyawzinlinn.sonora.feature.importspotify

import androidx.compose.runtime.Composable

@Composable
expect fun rememberPlaylistFilePicker(
    onFileLoaded: (fileName: String, content: String) -> Unit,
): () -> Unit
