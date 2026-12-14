package com.kyawzinlinn.sonora.core.designsystem.component

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraTheme
import com.kyawzinlinn.sonora.core.designsystem.theme.ThemeModeConfig

@Preview(showBackground = true, name = "TrackRow Light")
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "TrackRow Dark")
@Composable
private fun TrackRowPreview() {
    SonoraTheme(
        themeMode = ThemeModeConfig.SYSTEM,
        useDynamicColor = false,
    ) {
        Surface {
            Column {
                TrackRow(
                    title = "Midnight City",
                    artist = "M83",
                    artworkUrl = null,
                    durationText = "4:03",
                    isPlaying = true,
                    isDownloaded = true,
                    onClick = {},
                    onMoreClick = {},
                )
                TrackRow(
                    title = "Resonance (Extended Mix With Long Title Overflow)",
                    artist = "HOME",
                    artworkUrl = null,
                    durationText = "3:32",
                    isPlaying = false,
                    isDownloaded = false,
                    onClick = {},
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "SectionHeader & OfflineBanner")
@Composable
private fun SectionAndBannerPreview() {
    SonoraTheme(useDynamicColor = false) {
        Surface {
            Column {
                OfflineBanner(text = "Offline mode active")
                SectionHeader(
                    title = "Suggested playlists",
                    actionLabel = "See all",
                    onActionClick = {},
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "EmptyState")
@Composable
private fun EmptyStatePreview() {
    SonoraTheme(useDynamicColor = false) {
        Surface {
            EmptyState(
                title = "Your library is empty",
                subtitle = "Liked songs, playlists, and downloads will appear here.",
                actionLabel = "Explore",
                onAction = {},
            )
        }
    }
}

@Preview(showBackground = true, name = "ErrorState")
@Composable
private fun ErrorStatePreview() {
    SonoraTheme(useDynamicColor = false) {
        Surface {
            ErrorState(
                title = "Connection error",
                message = "Unable to reach music service.",
                retryLabel = "Retry",
                onRetry = {},
            )
        }
    }
}

@Preview(showBackground = true, name = "Streaming Primitives Dark")
@Composable
private fun StreamingPrimitivesPreview() {
    SonoraTheme(themeMode = ThemeModeConfig.DARK, useDynamicColor = false) {
        Surface {
            Column(
                modifier = Modifier.padding(SonoraSpacing.md),
                verticalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
            ) {
                SonoraSearchBar(
                    query = "",
                    onQueryChange = {},
                    onSearch = {},
                    placeholder = "Search songs, artists, albums…",
                    clearContentDescription = "Clear",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs)) {
                    SonoraPillTab(label = "Playlists", selected = true, onClick = {})
                    SonoraPillTab(label = "Liked", selected = false, onClick = {})
                    SonoraPillTab(label = "Downloads", selected = false, onClick = {})
                }
                SonoraSeekBar(
                    value = 0.42f,
                    bufferedFraction = 0.72f,
                    onValueChange = {},
                    onValueChangeFinished = {},
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "HomeLoadingSkeleton Dark")
@Composable
private fun HomeLoadingSkeletonPreview() {
    SonoraTheme(themeMode = ThemeModeConfig.DARK, useDynamicColor = false) {
        Surface {
            HomeLoadingSkeleton()
        }
    }
}
