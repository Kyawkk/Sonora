package com.kyawzinlinn.sonora.feature.recap

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.core.designsystem.component.EmptyState
import com.kyawzinlinn.sonora.core.designsystem.component.SectionHeader
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraAnimatedListItem
import com.kyawzinlinn.sonora.core.designsystem.component.TrackRow
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_back
import com.kyawzinlinn.sonora.core.designsystem.resources.recap_empty_subtitle
import com.kyawzinlinn.sonora.core.designsystem.resources.recap_empty_title
import com.kyawzinlinn.sonora.core.designsystem.resources.recap_recent_favorites
import com.kyawzinlinn.sonora.core.designsystem.resources.recap_title
import com.kyawzinlinn.sonora.core.designsystem.resources.recap_total_time
import com.kyawzinlinn.sonora.core.designsystem.resources.recap_tracks_played
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.core.designsystem.theme.tabularNums
import com.kyawzinlinn.sonora.feature.player.formatDurationMs
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SharedRecapScreen(
    currentPlayingTrackId: String?,
    onBackClick: () -> Unit,
    viewModel: SharedRecapViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(start = com.kyawzinlinn.sonora.ui.components.LocalNavRailStartPadding.current),
    ) {
        TopAppBar(
            title = { Text(stringResource(Res.string.recap_title), fontWeight = FontWeight.SemiBold) },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(Res.string.action_back),
                    )
                }
            },
        )
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (state.recentTracks.isEmpty()) {
                EmptyState(
                    title = stringResource(Res.string.recap_empty_title),
                    subtitle = stringResource(Res.string.recap_empty_subtitle),
                    icon = Icons.Rounded.AutoGraph,
                    modifier = Modifier.widthIn(max = SonoraSpacing.contentMaxWidth),
                )
                return@Box
            }

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = SonoraSpacing.contentMaxWidth)
                    .fillMaxSize(),
                contentPadding = PaddingValues(bottom = SonoraSpacing.lg + LocalMiniPlayerBottomPadding.current),
            ) {
                item(key = "stats_cards") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(SonoraSpacing.md),
                        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                    ) {
                        RecapStatCard(
                            label = stringResource(Res.string.recap_tracks_played),
                            value = "${state.trackCount}",
                            modifier = Modifier.weight(1f),
                        )
                        RecapStatCard(
                            label = stringResource(Res.string.recap_total_time),
                            value = formatDurationMs(state.totalDurationMs),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (state.topArtists.isNotEmpty()) {
                    item(key = "top_artists_header") {
                        SectionHeader(title = "Top Artists")
                    }
                    item(key = "top_artists_chips") {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
                            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                        ) {
                            state.topArtists.forEachIndexed { index, stat ->
                                Surface(
                                    shape = CircleShape,
                                    color = if (index == 0) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                ) {
                                    Text(
                                        text = "${index + 1}. ${stat.artist} · ${stat.playCount}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (index == 0) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "recent_header") {
                    SectionHeader(title = stringResource(Res.string.recap_recent_favorites))
                }

                itemsIndexed(state.recentTracks, key = { index, it -> "${index}_${it.id}" }) { index, song ->
                    SonoraAnimatedListItem(
                        index = index,
                        modifier = Modifier.animateItem(),
                    ) {
                        TrackRow(
                            title = song.title,
                            artist = song.artist,
                            artworkUrl = song.artworkUrl,
                            durationText = song.durationMs.takeIf { it > 0L }?.let(::formatDurationMs),
                            isPlaying = song.id == currentPlayingTrackId,
                            onClick = { viewModel.playSong(song) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecapStatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = SonoraShapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(SonoraSpacing.md)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(SonoraSpacing.xs))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.tabularNums(),
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
