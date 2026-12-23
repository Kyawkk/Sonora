package com.kyawzinlinn.sonora.feature.detail

import androidx.compose.runtime.Composable
import com.kyawzinlinn.sonora.domain.model.SongItem

actual val supportsTikTokProfileBrowser: Boolean = false

@Composable
actual fun TikTokProfileBrowserDialog(
    handle: String,
    artistName: String,
    artistId: String,
    onVideosCaptured: (List<SongItem>) -> Unit,
    onDismiss: () -> Unit,
) = Unit
