package com.kyawzinlinn.sonora.feature.recap

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.core.designsystem.component.EmptyState
import com.kyawzinlinn.sonora.core.designsystem.component.SectionHeader
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraAnimatedListItem
import com.kyawzinlinn.sonora.core.designsystem.component.TrackRow
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraTheme
import com.kyawzinlinn.sonora.core.designsystem.theme.tabularNums
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.playback.TrackPlaybackLauncher
import com.kyawzinlinn.sonora.domain.repository.LibraryRepository
import com.kyawzinlinn.sonora.feature.player.formatDurationMs
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RecapUiState(
    val trackCount: Int = 0,
    val totalDurationMs: Long = 0L,
    val recentTracks: List<SongItem> = emptyList(),
)

@HiltViewModel
class RecapViewModel @Inject constructor(
    libraryRepository: LibraryRepository,
    private val trackPlaybackLauncher: TrackPlaybackLauncher,
) : ViewModel() {

    val uiState: StateFlow<RecapUiState> = libraryRepository.observeListeningHistory(limit = 100)
        .map { history ->
            RecapUiState(
                trackCount = history.size,
                totalDurationMs = history.sumOf { it.durationMs.coerceAtLeast(0L) },
                recentTracks = history.take(25),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = RecapUiState(),
        )

    fun playSong(song: SongItem) {
        viewModelScope.launch {
            trackPlaybackLauncher.playSongInList(song, uiState.value.recentTracks)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecapScreen(
    currentPlayingTrackId: String?,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecapViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.recap_title)) },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
            },
        )
        RecapContent(
            state = state,
            currentPlayingTrackId = currentPlayingTrackId,
            onSongClick = viewModel::playSong,
        )
    }
}

@Composable
internal fun RecapContent(
    state: RecapUiState,
    currentPlayingTrackId: String?,
    onSongClick: (SongItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (state.recentTracks.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.recap_empty_title),
                subtitle = stringResource(R.string.recap_empty_subtitle),
                icon = Icons.Rounded.AutoGraph,
                modifier = Modifier.widthIn(max = SonoraSpacing.contentMaxWidth),
            )
            return@Box
        }

        LazyColumn(
            modifier = Modifier
                .widthIn(max = SonoraSpacing.contentMaxWidth)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = SonoraSpacing.lg),
        ) {
            item(key = "stats_cards") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(SonoraSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                ) {
                    StatCard(
                        label = stringResource(R.string.recap_tracks_played),
                        value = "${state.trackCount}",
                        modifier = Modifier.weight(1f),
                    )
                    StatCard(
                        label = stringResource(R.string.recap_total_time),
                        value = formatDurationMs(state.totalDurationMs),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item(key = "recent_header") {
                SectionHeader(title = stringResource(R.string.recap_recent_favorites))
            }

            itemsIndexed(state.recentTracks, key = { _, it -> it.id }) { index, song ->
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
                        onClick = { onSongClick(song) },
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(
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

@Preview(showBackground = true)
@Composable
private fun RecapContentPreview() {
    SonoraTheme(useDynamicColor = false) {
        Surface {
            RecapContent(
                state = RecapUiState(
                    trackCount = 42,
                    totalDurationMs = 9_450_000L,
                    recentTracks = listOf(
                        SongItem(id = "1", title = "Midnight City", artist = "M83", durationMs = 243_000L),
                        SongItem(id = "2", title = "Resonance", artist = "HOME", durationMs = 212_000L),
                    ),
                ),
                currentPlayingTrackId = "1",
                onSongClick = {},
            )
        }
    }
}
