package com.kyawzinlinn.sonora.feature.detail

import androidx.compose.runtime.Composable
import com.kyawzinlinn.sonora.domain.model.SongItem

expect val supportsTikTokProfileBrowser: Boolean

@Composable
expect fun TikTokProfileBrowserDialog(
    handle: String,
    artistName: String,
    artistId: String,
    onVideosCaptured: (List<SongItem>) -> Unit,
    onDismiss: () -> Unit,
)
