package com.kyawzinlinn.sonora.feature.importspotify

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun ImportSpotifyScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ImportSpotifyViewModel = koinViewModel(),
) {
    SharedImportSpotifyScreen(
        onBackClick = onBackClick,
        viewModel = viewModel,
        modifier = modifier,
    )
}
