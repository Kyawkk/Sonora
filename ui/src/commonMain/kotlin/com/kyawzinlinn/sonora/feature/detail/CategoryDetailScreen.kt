package com.kyawzinlinn.sonora.feature.detail

import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_back
import com.kyawzinlinn.sonora.core.designsystem.resources.action_download_all
import com.kyawzinlinn.sonora.core.designsystem.resources.action_play_all
import com.kyawzinlinn.sonora.core.designsystem.resources.action_retry
import com.kyawzinlinn.sonora.core.designsystem.resources.action_see_all
import com.kyawzinlinn.sonora.core.designsystem.resources.action_shuffle
import com.kyawzinlinn.sonora.core.designsystem.resources.category_title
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.core.designsystem.component.DetailLoadingSkeleton
import com.kyawzinlinn.sonora.core.designsystem.component.ErrorState
import com.kyawzinlinn.sonora.core.designsystem.component.SectionHeader
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraAnimatedListItem
import com.kyawzinlinn.sonora.core.designsystem.component.horizontalFadingEdge
import com.kyawzinlinn.sonora.ui.components.LazyListPaginationEffect
import com.kyawzinlinn.sonora.ui.components.paginatedFooter
import com.kyawzinlinn.sonora.core.designsystem.component.TrackRow
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.domain.repository.HomeShelf
import com.kyawzinlinn.sonora.feature.home.PlaylistCarouselCard
import com.kyawzinlinn.sonora.feature.player.formatDurationMs
import com.kyawzinlinn.sonora.ui.components.LocalNavRailStartPadding
import com.kyawzinlinn.sonora.ui.components.TrackOverflowMenuButton
import com.kyawzinlinn.sonora.ui.components.contentColumn
import com.kyawzinlinn.sonora.ui.components.carouselColumn
import com.kyawzinlinn.sonora.ui.components.carouselPadding
import com.kyawzinlinn.sonora.ui.components.BrowseSongCard
import com.kyawzinlinn.sonora.ui.components.adaptivePlaylistItems
import com.kyawzinlinn.sonora.ui.components.adaptiveTrackItems
import com.kyawzinlinn.sonora.ui.components.looksLikeCarousel
import com.kyawzinlinn.sonora.ui.components.rememberPlaylistGridColumns
import com.kyawzinlinn.sonora.ui.components.rememberTrackColumns
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.takeOrElse
import com.kyawzinlinn.sonora.feature.player.contrastingContentColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDetailScreen(
    currentPlayingTrackId: String?,
    onBackClick: () -> Unit,
    onPlaylistClick: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onSeeAllClick: (HomeShelf) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: CategoryDetailViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedSongIds.collectAsStateWithLifecycle()
    val downloadedIds by viewModel.downloadedSongIds.collectAsStateWithLifecycle()
    val playbackMessage by viewModel.playbackMessage.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    LaunchedEffect(playbackMessage) {
        val msg = playbackMessage
        if (msg != null) {
            onShowMessage(msg)
            viewModel.clearPlaybackMessage()
        }
    }

    val content = uiState as? CategoryDetailUiState.Content
    val backdropArtwork = content?.songs?.firstOrNull()?.artworkUrl
        ?: content?.playlists?.firstOrNull()?.artworkUrl

    DetailAtmosphericBackdrop(
        artworkUrl = backdropArtwork,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = LocalNavRailStartPadding.current),
        ) {
            if (content == null) {
                TopAppBar(
                    title = {},
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(Res.string.action_back),
                            )
                        }
                    },
                )
            }

            AnimatedContent(
                targetState = uiState,
                transitionSpec = {
                    fadeIn(tween(SonoraMotion.MEDIUM_DURATION_MS)) togetherWith
                        fadeOut(tween(SonoraMotion.FAST_DURATION_MS))
                },
                contentKey = { it::class },
                label = "categoryStateTransition",
                modifier = Modifier.fillMaxSize(),
            ) { state ->
            when (state) {
                CategoryDetailUiState.Loading -> DetailLoadingSkeleton()
                is CategoryDetailUiState.Error -> ErrorState(
                    title = stringResource(Res.string.category_title),
                    message = state.message,
                    retryLabel = stringResource(Res.string.action_retry),
                    onRetry = viewModel::load,
                )
                is CategoryDetailUiState.Content -> {
                    val listState = rememberLazyListState()
                    val trackColumns = rememberTrackColumns()
                    val playlistGridColumns = rememberPlaylistGridColumns()
                    val singlePlaylistGrid = state.sections.size == 1 &&
                        state.songs.isEmpty() &&
                        state.sections.first().playlists.isNotEmpty()

                    // YouTube Music pages load more sections as you scroll.
                    LazyListPaginationEffect(
                        listState = listState,
                        hasMore = state.continuation != null,
                        isLoadingMore = state.isLoadingMore,
                        onLoadMore = viewModel::loadMore,
                    )

                    val subtitle = listOfNotNull(
                        state.playlists.size.takeIf { it > 0 }?.let { "$it playlists" },
                        state.songs.size.takeIf { it > 0 }?.let { "$it songs" },
                    ).joinToString(" · ")

                    val allDownloaded = state.songs.isNotEmpty() &&
                        state.songs.all { it.id in downloadedIds }

                    val collageUrls = remember(state.playlists, state.songs) {
                        val distinct = (state.playlists.mapNotNull { it.artworkUrl } + state.songs.mapNotNull { it.artworkUrl })
                            .filter { it.isNotBlank() }
                            .distinct()
                            .take(4)
                        if (distinct.size >= 2) List(4) { distinct[it % distinct.size] } else emptyList()
                    }

                    DetailMotionScaffold(
                        title = state.title,
                        subtitle = subtitle,
                        artworkUrl = if (collageUrls.size >= 4) null else backdropArtwork,
                        collageArtworkUrls = collageUrls,
                        artworkShape = SonoraShapes.large,
                        artworkSize = 184.dp,
                        listState = listState,
                        onBackClick = onBackClick,
                        isRefreshing = isRefreshing,
                        onRefresh = viewModel::refresh,
                        heroStyle = collageUrls.size >= 4 || !backdropArtwork.isNullOrBlank(),
                        // Play all / Shuffle / Download only make sense when the page has songs;
                        // pages made only of playlists (e.g. "Party") show no buttons at all.
                        hasActions = state.songs.isNotEmpty(),
                        actionsContent = actionsContent@{ progress ->
                            if (state.songs.isEmpty()) return@actionsContent
                            val accent = LocalDetailAccentColor.current
                                .takeOrElse { MaterialTheme.colorScheme.primary }
                            val onAccent = contrastingContentColor(accent)
                            if (progress > 0.65f) {
                                Row(horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xxs)) {
                                    FilledIconButton(
                                        onClick = { viewModel.playAt(0, shuffled = false) },
                                        enabled = state.songs.isNotEmpty(),
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = accent,
                                            contentColor = onAccent,
                                        ),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = stringResource(Res.string.action_play_all),
                                        )
                                    }
                                    FilledTonalIconButton(
                                        onClick = viewModel::downloadAll,
                                        enabled = state.songs.isNotEmpty() && !allDownloaded,
                                    ) {
                                        Icon(
                                            imageVector = if (allDownloaded) {
                                                Icons.Rounded.DownloadDone
                                            } else {
                                                Icons.Rounded.DownloadForOffline
                                            },
                                            contentDescription = stringResource(Res.string.action_download_all),
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(
                                        6.dp,
                                        Alignment.CenterHorizontally,
                                    ),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Button(
                                        onClick = { viewModel.playAt(0, shuffled = false) },
                                        enabled = state.songs.isNotEmpty(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = accent,
                                            contentColor = onAccent,
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = stringResource(Res.string.action_play_all),
                                            maxLines = 1,
                                            modifier = Modifier.padding(start = 4.dp),
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { viewModel.playAt(0, shuffled = true) },
                                        enabled = state.songs.isNotEmpty(),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Shuffle,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = stringResource(Res.string.action_shuffle),
                                            maxLines = 1,
                                            modifier = Modifier.padding(start = 4.dp),
                                        )
                                    }
                                    FilledTonalIconButton(
                                        onClick = viewModel::downloadAll,
                                        enabled = state.songs.isNotEmpty() && !allDownloaded,
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (allDownloaded) {
                                                Icons.Rounded.DownloadDone
                                            } else {
                                                Icons.Rounded.DownloadForOffline
                                            },
                                            contentDescription = stringResource(Res.string.action_download_all),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        },
                    ) {
                        state.sections.forEach { section ->
                            val hasMore = !section.browseId.isNullOrBlank()
                            val sectionTitle = section.title.ifBlank { state.title }
                            val hideDuplicateHeader = singlePlaylistGrid &&
                                sectionTitle.equals(state.title, ignoreCase = true) &&
                                !hasMore
                            if (!hideDuplicateHeader) {
                                item(key = "${section.id}_hdr", contentType = "section_header") {
                                    SectionHeader(
                                        title = sectionTitle,
                                        actionLabel = if (hasMore) stringResource(Res.string.action_see_all) else null,
                                        onActionClick = if (hasMore) {
                                            { onSeeAllClick(section) }
                                        } else {
                                            null
                                        },
                                        modifier = Modifier.contentColumn().animateItem(),
                                    )
                                }
                            }
                            if (section.playlists.isNotEmpty()) {
                                if (singlePlaylistGrid) {
                                    adaptivePlaylistItems(
                                        playlists = section.playlists,
                                        keyPrefix = section.id,
                                        columns = playlistGridColumns,
                                        onPlaylistClick = onPlaylistClick,
                                    )
                                } else {
                                    item(key = "${section.id}_playlists", contentType = "carousel") {
                                        val rowState = rememberLazyListState()
                                        LazyRow(
                                            state = rowState,
                                            modifier = Modifier
                                                .carouselColumn()
                                                .horizontalFadingEdge(rowState),
                                            contentPadding = carouselPadding(),
                                            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                                        ) {
                                            items(
                                                count = section.playlists.size,
                                                key = { "${section.id}_${section.playlists[it].id}" },
                                                contentType = { "playlist_card" },
                                            ) { index ->
                                                val playlist = section.playlists[index]
                                                SonoraAnimatedListItem(
                                                    index = index,
                                                    modifier = Modifier.animateItem(),
                                                ) {
                                                    PlaylistCarouselCard(
                                                        playlist = playlist,
                                                        onClick = { onPlaylistClick(playlist.id) },
                                                        sharedKey = "pl:${section.id}:${playlist.id}",
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(SonoraSpacing.md))
                                    }
                                }
                            }
                            val isVisualSongCarousel = section.songs.looksLikeCarousel() && (
                                section.title.contains("video", ignoreCase = true) ||
                                    section.title.contains("single", ignoreCase = true) ||
                                    section.title.contains("performance", ignoreCase = true)
                                )
                            if (isVisualSongCarousel) {
                                // Videos / singles: picture cards, like YouTube Music shows them.
                                item(key = "${section.id}_song_cards", contentType = "song_carousel") {
                                    val rowState = rememberLazyListState()
                                    LazyRow(
                                        state = rowState,
                                        modifier = Modifier
                                            .carouselColumn()
                                            .horizontalFadingEdge(rowState),
                                        contentPadding = carouselPadding(),
                                        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                                    ) {
                                        items(section.songs.size, key = { "${section.id}_card_${section.songs[it].id}" }, contentType = { "song_card" }) { index ->
                                            val song = section.songs[index]
                                            SonoraAnimatedListItem(
                                                index = index,
                                                modifier = Modifier.animateItem(),
                                            ) {
                                                BrowseSongCard(
                                                    song = song,
                                                    isPlaying = song.id == currentPlayingTrackId,
                                                    onClick = { viewModel.playFromSection(song, section.songs) },
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                adaptiveTrackItems(
                                    songs = section.songs,
                                    keyPrefix = "${section.id}_song",
                                    columns = trackColumns,
                                ) { index, song, rowModifier ->
                                    SonoraAnimatedListItem(index = index, modifier = rowModifier) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            TrackRow(
                                                title = song.title,
                                                artist = song.artist,
                                                artworkUrl = song.artworkUrl,
                                                durationText = song.durationMs.takeIf { it > 0L }?.let(::formatDurationMs),
                                                isPlaying = song.id == currentPlayingTrackId,
                                                isDownloaded = song.id in downloadedIds,
                                                onClick = { viewModel.playFromSection(song, section.songs) },
                                                modifier = Modifier.weight(1f),
                                            )
                                            TrackOverflowMenuButton(
                                                song = song,
                                                isLiked = song.id in likedIds,
                                                isDownloaded = song.id in downloadedIds,
                                                onToggleLike = { viewModel.toggleLike(song) },
                                                onDownloadClick = { viewModel.downloadSong(song) },
                                                onAddToQueueClick = { viewModel.addToQueue(song) },
                                                onGoToAlbum = onPlaylistClick,
                                            )
                                        }
                                    }
                                }
                            }
                            if (section.songs.isNotEmpty()) {
                                item(key = "${section.id}_songs_end") {
                                    Spacer(modifier = Modifier.height(SonoraSpacing.md))
                                }
                            }
                        }

                        paginatedFooter(
                            key = "cat_loading_more",
                            isLoadingMore = state.isLoadingMore,
                            hasMore = state.continuation != null,
                            onLoadMore = viewModel::loadMore,
                        )
                    }
                }
            }
            }
        }
    }
}
