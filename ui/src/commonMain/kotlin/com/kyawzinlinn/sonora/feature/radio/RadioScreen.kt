package com.kyawzinlinn.sonora.feature.radio

import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.radio_genre_other
import com.kyawzinlinn.sonora.core.designsystem.resources.action_back
import com.kyawzinlinn.sonora.core.designsystem.resources.home_mood_all
import com.kyawzinlinn.sonora.core.designsystem.resources.radio_all_stations
import com.kyawzinlinn.sonora.core.designsystem.resources.radio_intro
import com.kyawzinlinn.sonora.core.designsystem.resources.radio_now_on_air
import com.kyawzinlinn.sonora.core.designsystem.resources.radio_title
import com.kyawzinlinn.sonora.core.designsystem.resources.radio_your_stations
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.grid.itemsIndexed
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraAnimatedListItem
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import com.kyawzinlinn.sonora.core.designsystem.component.horizontalFadingEdge
import com.kyawzinlinn.sonora.core.designsystem.component.verticalFadingEdge
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import com.kyawzinlinn.sonora.core.designsystem.component.PlayingEqualizerBars
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraPillTab
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.domain.model.RadioStation
import com.kyawzinlinn.sonora.feature.detail.DetailAtmosphericBackdrop
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import com.kyawzinlinn.sonora.ui.components.SonoraGlassStyle
import com.kyawzinlinn.sonora.ui.components.contentGutterFor
import com.kyawzinlinn.sonora.ui.components.sonoraTopBarGlass
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadioScreen(
    currentPlayingTrackId: String?,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RadioViewModel = koinViewModel(),
) {
    val loadedStations by viewModel.stations.collectAsStateWithLifecycle()
    val stations = loadedStations.orEmpty()
    val otherGenre = stringResource(Res.string.radio_genre_other)
    var selectedGenre by rememberSaveable { mutableStateOf<String?>(null) }

    // Genre chips, most common first (e.g. Pop, Hip Hop, R&B, Rock…).
    val genres = remember(stations) {
        stations.groupingBy { it.primaryGenre(otherGenre) }.eachCount()
            .entries.sortedByDescending { it.value }
            .map { it.key }
    }
    val nowPlaying = remember(stations, currentPlayingTrackId) { stations.firstOrNull { it.id == currentPlayingTrackId } }
    val liked = remember(stations) { stations.filter { it.isLiked } }
    val visible = remember(stations, selectedGenre) {
        if (selectedGenre == null) stations else stations.filter { it.primaryGenre(otherGenre) == selectedGenre }
    }

    val backdropArtwork = nowPlaying?.imageUrl ?: stations.firstOrNull()?.imageUrl
    val gridState = rememberLazyGridState()
    val haze = rememberHazeState()
    val density = LocalDensity.current
    val glassAfterPx = with(density) { 28.dp.toPx() }
    var headerHeight by remember { mutableStateOf(88.dp) }

    DetailAtmosphericBackdrop(artworkUrl = backdropArtwork) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(start = com.kyawzinlinn.sonora.ui.components.LocalNavRailStartPadding.current),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                // Same centred column as the detail pages on tablets.
                val side = SonoraSpacing.md + contentGutterFor(maxWidth)

                AnimatedContent(
                    targetState = loadedStations == null,
                    transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(180)) },
                    label = "radioLoadState",
                    modifier = Modifier.fillMaxSize(),
                ) { isLoading ->
                if (isLoading) {
                    RadioLoadingSkeleton(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = headerHeight, start = side, end = side),
                    )
                    return@AnimatedContent
                }
                LazyVerticalGrid(
                    state = gridState,
                    // Responsive: 2 columns on phones, more on tablets.
                    columns = GridCells.Adaptive(minSize = 148.dp),
                    contentPadding = PaddingValues(
                        top = headerHeight + SonoraSpacing.sm,
                        start = side,
                        end = side,
                        bottom = SonoraSpacing.lg + LocalMiniPlayerBottomPadding.current,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(SonoraSpacing.lg),
                    modifier = Modifier
                        .fillMaxSize()
                        .hazeSource(haze),
                ) {
                item(key = "hero", span = { GridItemSpan(maxLineSpan) }) {
                    if (nowPlaying != null) {
                        NowOnAirCard(
                            station = nowPlaying,
                            onPlayClick = { viewModel.playStation(nowPlaying) },
                        )
                    } else {
                        Text(
                            text = stringResource(Res.string.radio_intro),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (genres.size > 1) {
                    item(key = "genres", span = { GridItemSpan(maxLineSpan) }) {
                        val rowState = rememberLazyListState()
                        LazyRow(
                            state = rowState,
                            modifier = Modifier.horizontalFadingEdge(rowState),
                            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                        ) {
                            item(key = "all") {
                                SonoraPillTab(
                                    selected = selectedGenre == null,
                                    onClick = { selectedGenre = null },
                                    label = stringResource(Res.string.home_mood_all),
                                )
                            }
                            items(genres, key = { it }, contentType = { "genre" }) { genre ->
                                SonoraPillTab(
                                    selected = selectedGenre == genre,
                                    onClick = { selectedGenre = if (selectedGenre == genre) null else genre },
                                    label = genre,
                                )
                            }
                        }
                    }
                }

                if (selectedGenre == null && liked.isNotEmpty()) {
                    item(key = "liked_hdr", span = { GridItemSpan(maxLineSpan) }) {
                        Column {
                            Text(
                                text = stringResource(Res.string.radio_your_stations),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = SonoraSpacing.sm),
                            )
                            val rowState = rememberLazyListState()
                            LazyRow(
                                state = rowState,
                                modifier = Modifier.horizontalFadingEdge(rowState),
                                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
                            ) {
                                items(liked.size, key = { "liked_${liked[it].id}" }, contentType = { "liked_station" }) { index ->
                                    val station = liked[index]
                                    SonoraAnimatedListItem(
                                        index = index,
                                        modifier = Modifier.animateItem(),
                                    ) {
                                        RadioStationTile(
                                            station = station,
                                            isPlaying = station.id == currentPlayingTrackId,
                                            onClick = { viewModel.playStation(station) },
                                            onToggleLike = { viewModel.toggleLike(station.id) },
                                            modifier = Modifier.width(124.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "all_hdr", span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = selectedGenre ?: stringResource(Res.string.radio_all_stations),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }

                itemsIndexed(visible, key = { _, it -> it.id }, contentType = { _, _ -> "station" }) { index, station ->
                    // Staggered fade-up the first time a tile appears; filtering and liking
                    // still animate the grid through animateItem.
                    SonoraAnimatedListItem(index = index, modifier = Modifier.animateItem()) {
                        RadioStationTile(
                            station = station,
                            isPlaying = station.id == currentPlayingTrackId,
                            onClick = { viewModel.playStation(station) },
                            onToggleLike = { viewModel.toggleLike(station.id) },
                        )
                    }
                }
            }
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .sonoraTopBarGlass(
                    hazeState = haze,
                    scrollProgressProvider = {
                        if (gridState.firstVisibleItemIndex > 0) 1f
                        else (gridState.firstVisibleItemScrollOffset / glassAfterPx)
                    },
                    tintColor = Color.Transparent,
                )
                .onSizeChanged { headerHeight = with(density) { it.height.toDp() } }
                .statusBarsPadding()
                .padding(start = SonoraSpacing.xs, end = SonoraSpacing.xs, top = SonoraSpacing.xs, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(Res.string.action_back),
                )
            }
            Text(
                text = stringResource(Res.string.radio_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = SonoraSpacing.xs),
            )
        }
        }
    }
}

/** Big card for the station that's playing right now. */
@Composable
private fun NowOnAirCard(
    station: RadioStation,
    onPlayClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.22f), MaterialTheme.colorScheme.surfaceContainerHigh),
                ),
            )
            .clickable(onClick = onPlayClick)
            .padding(SonoraSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StationLogo(station = station, isPlaying = true, corner = 16.dp, modifier = Modifier.size(96.dp))
        Spacer(Modifier.width(SonoraSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LiveBadge()
                Spacer(Modifier.width(SonoraSpacing.xs))
                Text(
                    text = stringResource(Res.string.radio_now_on_air),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = station.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = station.genre,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(6.dp))
                PlayingEqualizerBars(color = accent)
            }
        }
    }
}
