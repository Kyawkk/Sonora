package com.kyawzinlinn.sonora.feature.detail

import androidx.compose.runtime.Composable

@Composable
expect fun rememberPlaylistExportAction(
    onResult: (String) -> Unit,
): (fileName: String, content: String) -> Unit
