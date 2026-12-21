package com.kyawzinlinn.sonora.feature.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap

@Composable
expect fun rememberStoryCardShareAction(
    onResult: (String) -> Unit,
): (fileName: String, image: ImageBitmap) -> Unit
