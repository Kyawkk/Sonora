package com.kyawzinlinn.sonora.feature.search

import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_clear_all
import com.kyawzinlinn.sonora.core.designsystem.resources.action_load_more
import com.kyawzinlinn.sonora.core.designsystem.resources.action_retry
import com.kyawzinlinn.sonora.core.designsystem.resources.action_see_all
import com.kyawzinlinn.sonora.core.designsystem.resources.home_mood_all
import com.kyawzinlinn.sonora.core.designsystem.resources.nav_search
import com.kyawzinlinn.sonora.core.designsystem.resources.search_browse_moods
import com.kyawzinlinn.sonora.core.designsystem.resources.search_hint
import com.kyawzinlinn.sonora.core.designsystem.resources.search_history_title
import com.kyawzinlinn.sonora.core.designsystem.resources.search_no_results_subtitle
import com.kyawzinlinn.sonora.core.designsystem.resources.search_no_results_title
import com.kyawzinlinn.sonora.core.designsystem.resources.search_offline_subtitle
import com.kyawzinlinn.sonora.core.designsystem.resources.search_offline_title
import com.kyawzinlinn.sonora.core.designsystem.resources.search_section_albums
import com.kyawzinlinn.sonora.core.designsystem.resources.search_section_artists
import com.kyawzinlinn.sonora.core.designsystem.resources.search_section_playlists
import com.kyawzinlinn.sonora.core.designsystem.resources.search_filter_free_music
import com.kyawzinlinn.sonora.core.designsystem.resources.search_section_radios
import com.kyawzinlinn.sonora.core.designsystem.resources.search_section_songs
import com.kyawzinlinn.sonora.core.designsystem.resources.search_videos
import com.kyawzinlinn.sonora.common.composeString
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.kyawzinlinn.sonora.core.designsystem.theme.sonoraClickable
import com.kyawzinlinn.sonora.ui.motion.rememberSharedArtworkClick
import com.kyawzinlinn.sonora.ui.motion.sharedArtwork
import com.kyawzinlinn.sonora.ui.motion.sharedTitle
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import com.kyawzinlinn.sonora.ui.components.LocalNavRailStartPadding
import com.kyawzinlinn.sonora.ui.components.sonoraTopBarGlass
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.component.EmptyState
import com.kyawzinlinn.sonora.core.designsystem.component.ErrorState
import com.kyawzinlinn.sonora.core.designsystem.component.GenreCategoryCard
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraGenreCategories
import com.kyawzinlinn.sonora.core.designsystem.component.SectionHeader
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraAnimatedListItem
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraPillTab
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraSearchBar
import com.kyawzinlinn.sonora.core.designsystem.component.TrackListLoadingSkeleton
import com.kyawzinlinn.sonora.core.designsystem.component.TrackRow
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraIconSize
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.domain.repository.SearchFilter
import com.kyawzinlinn.sonora.feature.player.formatDurationMs
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import com.kyawzinlinn.sonora.ui.components.TrackOverflowMenuButton

@Composable
fun SearchScreen(
    isOfflineMode: Boolean,
    currentPlayingTrackId: String?,
    onPlaylistClick: (String) -> Unit,
    onArtistClick: (String) -> Unit,
    onCategoryClick: (String) -> Unit = {},
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = koinViewModel(),
) {
    if (isOfflineMode) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            EmptyState(
                title = stringResource(Res.string.search_offline_title),
                subtitle = stringResource(Res.string.search_offline_subtitle),
                icon = Icons.Rounded.CloudOff,
                modifier = Modifier.widthIn(max = SonoraSpacing.contentMaxWidth),
            )
        }
        return
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedSongIds.collectAsStateWithLifecycle()
    val downloadedIds by viewModel.downloadedSongIds.collectAsStateWithLifecycle()
    val playbackMessage by viewModel.playbackMessage.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    LaunchedEffect(playbackMessage) {
        val msg = playbackMessage
        if (msg != null) {
            onShowMessage(msg)
            viewModel.clearPlaybackMessage()
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val browseColumns = if (maxWidth >= 600.dp) 3 else 2
        val headerHazeState = rememberHazeState()
        val density = LocalDensity.current
        var headerHeightPx by remember { mutableStateOf(0) }
        val headerHeightDp = with(density) { headerHeightPx.toDp() }
        var isContentScrolled by remember { mutableStateOf(false) }
        val headerBlurProgress by animateFloatAsState(
            targetValue = if (isContentScrolled) 1f else 0f,
            animationSpec = tween(180),
            label = "searchHeaderBlur",
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = headerHazeState),
            contentAlignment = Alignment.TopCenter,
        ) {
        Box(
            modifier = Modifier
                .widthIn(max = SonoraSpacing.contentMaxWidth)
                .fillMaxSize()
                .padding(start = LocalNavRailStartPadding.current),
        ) {
            val contentKey = when {
                state.isLoading -> "loading"
                state.errorMessage != null && state.results.isEmpty && state.matchingRadios.isEmpty() -> "error"
                !state.hasSearched && state.query.isNotBlank() && state.suggestions.isNotEmpty() -> "suggestions"
                !state.hasSearched && state.query.isBlank() -> "history"
                state.hasSearched && state.results.isEmpty && state.matchingRadios.isEmpty() -> "empty"
                else -> "results"
            }

            AnimatedContent(
                targetState = contentKey,
                transitionSpec = {
                    (fadeIn(tween(SonoraMotion.FAST_DURATION_MS)) +
                        slideInVertically(tween(SonoraMotion.MEDIUM_DURATION_MS)) { it / 24 }) togetherWith
                        fadeOut(tween(140))
                },
                label = "searchStateTransition",
                modifier = Modifier.fillMaxSize(),
            ) { target ->
                when {
                    target == "loading" -> TrackListLoadingSkeleton(
                        modifier = Modifier.padding(top = headerHeightDp),
                    )
                    target == "error" -> {
                        ErrorState(
                            title = stringResource(Res.string.nav_search),
                            message = state.errorMessage.orEmpty(),
                            retryLabel = stringResource(Res.string.action_retry),
                            onRetry = { viewModel.submitSearch() },
                            modifier = Modifier.padding(top = headerHeightDp),
                        )
                    }
                    target == "suggestions" -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                top = headerHeightDp,
                                bottom = LocalMiniPlayerBottomPadding.current,
                            ),
                        ) {
                            itemsIndexed(
                                items = state.suggestions,
                                key = { _, it -> "suggestion_$it" },
                                contentType = { _, _ -> "suggestion" },
                            ) { index, suggestion ->
                                SonoraAnimatedListItem(
                                    index = index,
                                    modifier = Modifier.animateItem(),
                                ) {
                                    SuggestionRow(
                                        text = suggestion,
                                        isHistory = false,
                                        onClick = {
                                            focusManager.clearFocus()
                                            viewModel.submitSearch(suggestion)
                                        },
                                    )
                                }
                            }
                        }
                    }
                    target == "history" -> {
                        val historyListState = rememberLazyListState()
                        val historyScrolled by remember(historyListState) {
                            derivedStateOf {
                                historyListState.firstVisibleItemIndex > 0 ||
                                    historyListState.firstVisibleItemScrollOffset > 8
                            }
                        }
                        LaunchedEffect(historyScrolled) { isContentScrolled = historyScrolled }
                        val browseRows = remember(browseColumns) { SonoraGenreCategories.chunked(browseColumns) }
                        LazyColumn(
                            state = historyListState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                top = headerHeightDp,
                                bottom = SonoraSpacing.lg + LocalMiniPlayerBottomPadding.current,
                            ),
                        ) {
                            if (state.history.isNotEmpty()) {
                                item(key = "history_header", contentType = "section_header") {
                                    SectionHeader(
                                        title = stringResource(Res.string.search_history_title),
                                        actionLabel = stringResource(Res.string.action_clear_all),
                                        onActionClick = viewModel::clearHistory,
                                    )
                                }
                                itemsIndexed(
                                    items = state.history,
                                    key = { _, it -> "history_$it" },
                                    contentType = { _, _ -> "history_item" },
                                ) { index, historyQuery ->
                                    SonoraAnimatedListItem(
                                        index = index,
                                        modifier = Modifier.animateItem(),
                                    ) {
                                        SuggestionRow(
                                            text = historyQuery,
                                            isHistory = true,
                                            onClick = {
                                                focusManager.clearFocus()
                                                viewModel.submitSearch(historyQuery)
                                            },
                                            onRemove = { viewModel.removeHistoryItem(historyQuery) },
                                        )
                                    }
                                }
                            }
                            item(key = "browse_hdr", contentType = "section_header") {
                                SectionHeader(title = stringResource(Res.string.search_browse_moods))
                            }
                            itemsIndexed(
                                items = browseRows,
                                key = { idx, _ -> "browse_row_${browseColumns}_$idx" },
                                contentType = { _, _ -> "browse_row" },
                            ) { rowIdx, rowItems ->
                                SonoraAnimatedListItem(
                                    index = rowIdx,
                                    modifier = Modifier.animateItem(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = SonoraSpacing.md, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                                    ) {
                                        rowItems.forEach { category ->
                                            GenreCategoryCard(
                                                category = category,
                                                onClick = { onCategoryClick(category.title) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        repeat(browseColumns - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    target == "empty" -> {
                        EmptyState(
                            title = stringResource(Res.string.search_no_results_title),
                            subtitle = stringResource(Res.string.search_no_results_subtitle),
                            icon = Icons.Rounded.Search,
                            modifier = Modifier.padding(top = headerHeightDp),
                        )
                    }
                    else -> {
                        val resultsListState = rememberLazyListState()
                        val resultsScrolled by remember(resultsListState) {
                            derivedStateOf {
                                resultsListState.firstVisibleItemIndex > 0 ||
                                    resultsListState.firstVisibleItemScrollOffset > 8
                            }
                        }
                        LaunchedEffect(resultsScrolled) { isContentScrolled = resultsScrolled }
                        val activeFilter = state.activeCategory
                        val activeListCount = when (activeFilter) {
                            SearchFilter.SONGS -> state.results.songs.size
                            SearchFilter.VIDEOS -> state.results.videos.size
                            SearchFilter.ARTISTS -> state.results.artists.size
                            SearchFilter.ALBUMS -> state.results.albums.size
                            SearchFilter.PLAYLISTS -> state.results.playlists.size
                            SearchFilter.FREE_MUSIC -> state.results.freeMusic.size
                            null -> 0
                        }
                        val shouldLoadMoreCategory by remember(
                            activeFilter,
                            state.categoryContinuation,
                            state.isLoadingMoreCategory,
                            activeListCount,
                        ) {
                            derivedStateOf {
                                if (activeFilter == null ||
                                    state.categoryContinuation == null ||
                                    state.isLoadingMoreCategory
                                ) {
                                    return@derivedStateOf false
                                }
                                val lastVisible = resultsListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                                val totalItems = resultsListState.layoutInfo.totalItemsCount
                                totalItems > 0 && lastVisible >= totalItems - 4
                            }
                        }
                        LaunchedEffect(shouldLoadMoreCategory, activeFilter, state.categoryContinuation) {
                            if (shouldLoadMoreCategory) {
                                viewModel.loadMoreCategory()
                            }
                        }

                        Column(modifier = Modifier.fillMaxSize().padding(top = headerHeightDp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
                                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                            ) {
                                SonoraPillTab(
                                    selected = activeFilter == null,
                                    onClick = { viewModel.openCategory(null) },
                                    label = stringResource(Res.string.home_mood_all),
                                )
                                SearchFilter.entries.forEach { filter ->
                                    val hasItems = when (filter) {
                                        SearchFilter.SONGS -> state.results.songs.isNotEmpty()
                                        SearchFilter.VIDEOS -> state.results.videos.isNotEmpty()
                                        SearchFilter.ARTISTS -> state.results.artists.isNotEmpty()
                                        SearchFilter.ALBUMS -> state.results.albums.isNotEmpty()
                                        SearchFilter.PLAYLISTS -> state.results.playlists.isNotEmpty()
                                        SearchFilter.FREE_MUSIC -> state.results.freeMusic.isNotEmpty()
                                    }
                                    if (hasItems || activeFilter == filter) {
                                        SonoraPillTab(
                                            selected = activeFilter == filter,
                                            onClick = { viewModel.openCategory(filter) },
                                            label = stringResource(filter.label.composeString()),
                                        )
                                    }
                                }
                            }

                            LazyColumn(
                                state = resultsListState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = SonoraSpacing.lg + LocalMiniPlayerBottomPadding.current),
                            ) {
                                val showSongs = activeFilter == null || activeFilter == SearchFilter.SONGS
                                val displayedSongs = if (activeFilter == SearchFilter.SONGS) {
                                    state.results.songs
                                } else {
                                    state.results.songs.take(OVERVIEW_SONGS_LIMIT)
                                }
                                if (showSongs && displayedSongs.isNotEmpty()) {
                                    item(key = "songs_hdr", contentType = "section_header") {
                                        SectionHeader(
                                            title = stringResource(Res.string.search_section_songs),
                                            actionLabel = if (activeFilter == null && state.results.songs.size > 1) stringResource(Res.string.action_see_all) else null,
                                            onActionClick = { viewModel.openCategory(SearchFilter.SONGS) },
                                        )
                                    }
                                    itemsIndexed(
                                        items = displayedSongs,
                                        key = { _, song -> "song_${song.id}" },
                                        contentType = { _, _ -> "song_row" },
                                    ) { index, song ->
                                        SonoraAnimatedListItem(
                                            index = index,
                                            modifier = Modifier.animateItem(),
                                        ) {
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
                                                    onClick = { viewModel.playSong(song) },
                                                    modifier = Modifier.weight(1f),
                                                )
                                                TrackOverflowMenuButton(
                                                    song = song,
                                                    isLiked = song.id in likedIds,
                                                    isDownloaded = song.id in downloadedIds,
                                                    onToggleLike = { viewModel.toggleLike(song) },
                                                    onDownloadClick = { viewModel.downloadSong(song) },
                                                    onAddToQueueClick = { viewModel.addToQueue(song) },
                                                    onGoToArtist = onArtistClick,
                                                    onGoToAlbum = onPlaylistClick,
                                                )
                                            }
                                        }
                                    }
                                }

                                val showVideos = activeFilter == null || activeFilter == SearchFilter.VIDEOS
                                val displayedVideos = if (activeFilter == SearchFilter.VIDEOS) {
                                    state.results.videos
                                } else {
                                    state.results.videos.take(OVERVIEW_OTHER_LIMIT)
                                }
                                if (showVideos && displayedVideos.isNotEmpty()) {
                                    item(key = "videos_hdr", contentType = "section_header") {
                                        SectionHeader(
                                            title = stringResource(Res.string.search_videos),
                                            actionLabel = if (activeFilter == null && state.results.videos.size > 1) stringResource(Res.string.action_see_all) else null,
                                            onActionClick = { viewModel.openCategory(SearchFilter.VIDEOS) },
                                        )
                                    }
                                    itemsIndexed(
                                        items = displayedVideos,
                                        key = { _, video -> "video_${video.id}" },
                                        contentType = { _, _ -> "video_row" },
                                    ) { index, video ->
                                        SonoraAnimatedListItem(
                                            index = index,
                                            modifier = Modifier.animateItem(),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                TrackRow(
                                                    title = video.title,
                                                    artist = video.artist,
                                                    artworkUrl = video.artworkUrl,
                                                    durationText = video.durationMs.takeIf { it > 0L }?.let(::formatDurationMs),
                                                    isPlaying = video.id == currentPlayingTrackId,
                                                    isDownloaded = video.id in downloadedIds,
                                                    onClick = { viewModel.playVideo(video) },
                                                    modifier = Modifier.weight(1f),
                                                )
                                                TrackOverflowMenuButton(
                                                    song = video,
                                                    isLiked = video.id in likedIds,
                                                    isDownloaded = video.id in downloadedIds,
                                                    onToggleLike = { viewModel.toggleLike(video) },
                                                    onDownloadClick = { viewModel.downloadSong(video) },
                                                    onAddToQueueClick = { viewModel.addToQueue(video) },
                                                    onGoToArtist = onArtistClick,
                                                    onGoToAlbum = onPlaylistClick,
                                                )
                                            }
                                        }
                                    }
                                }

                                val showArtists = activeFilter == null || activeFilter == SearchFilter.ARTISTS
                                val displayedArtists = if (activeFilter == SearchFilter.ARTISTS) {
                                    state.results.artists
                                } else {
                                    state.results.artists.take(OVERVIEW_OTHER_LIMIT)
                                }
                                if (showArtists && displayedArtists.isNotEmpty()) {
                                    item(key = "artists_hdr", contentType = "section_header") {
                                        SectionHeader(
                                            title = stringResource(Res.string.search_section_artists),
                                            actionLabel = if (activeFilter == null && state.results.artists.size > 1) stringResource(Res.string.action_see_all) else null,
                                            onActionClick = { viewModel.openCategory(SearchFilter.ARTISTS) },
                                        )
                                    }
                                    itemsIndexed(
                                        items = displayedArtists,
                                        key = { _, artist -> "artist_${artist.id}" },
                                        contentType = { _, _ -> "artist_row" },
                                    ) { index, artist ->
                                        SonoraAnimatedListItem(
                                            index = index,
                                            modifier = Modifier.animateItem(),
                                        ) {
                                            val sharedKey = "ar:search:${artist.id}"
                                            val handleClick = rememberSharedArtworkClick(
                                                targetId = artist.id,
                                                sharedKey = sharedKey,
                                                artworkUrl = artist.artworkUrl,
                                                title = artist.name,
                                                onClick = { onArtistClick(artist.id) },
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable(onClick = handleClick)
                                                    .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.xs),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                ArtworkThumbnail(
                                                    imageUrl = artist.artworkUrl,
                                                    contentDescription = artist.name,
                                                    size = SonoraIconSize.artworkSmall,
                                                    shape = CircleShape,
                                                    modifier = Modifier.sharedArtwork(sharedKey, CircleShape),
                                                )
                                                Spacer(modifier = Modifier.width(SonoraSpacing.sm))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = artist.name,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.sharedTitle(sharedKey),
                                                    )
                                                    artist.subscriberCount?.let { sub ->
                                                        Text(
                                                            text = sub,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                val showAlbums = activeFilter == null || activeFilter == SearchFilter.ALBUMS
                                val displayedAlbums = if (activeFilter == SearchFilter.ALBUMS) {
                                    state.results.albums
                                } else {
                                    state.results.albums.take(OVERVIEW_OTHER_LIMIT)
                                }
                                if (showAlbums && displayedAlbums.isNotEmpty()) {
                                    item(key = "albums_hdr", contentType = "section_header") {
                                        SectionHeader(
                                            title = stringResource(Res.string.search_section_albums),
                                            actionLabel = if (activeFilter == null && state.results.albums.size > 1) stringResource(Res.string.action_see_all) else null,
                                            onActionClick = { viewModel.openCategory(SearchFilter.ALBUMS) },
                                        )
                                    }
                                    itemsIndexed(
                                        items = displayedAlbums,
                                        key = { _, album -> "album_${album.id}" },
                                        contentType = { _, _ -> "album_row" },
                                    ) { index, album ->
                                        SonoraAnimatedListItem(
                                            index = index,
                                            modifier = Modifier.animateItem(),
                                        ) {
                                            TrackRow(
                                                title = album.title,
                                                artist = album.subtitle,
                                                artworkUrl = album.artworkUrl,
                                                onClick = { onPlaylistClick(album.id) },
                                            )
                                        }
                                    }
                                }

                                val showPlaylists = activeFilter == null || activeFilter == SearchFilter.PLAYLISTS
                                val displayedPlaylists = if (activeFilter == SearchFilter.PLAYLISTS) {
                                    state.results.playlists
                                } else {
                                    state.results.playlists.take(OVERVIEW_OTHER_LIMIT)
                                }
                                if (showPlaylists && displayedPlaylists.isNotEmpty()) {
                                    item(key = "playlists_hdr", contentType = "section_header") {
                                        SectionHeader(
                                            title = stringResource(Res.string.search_section_playlists),
                                            actionLabel = if (activeFilter == null && state.results.playlists.size > 1) stringResource(Res.string.action_see_all) else null,
                                            onActionClick = { viewModel.openCategory(SearchFilter.PLAYLISTS) },
                                        )
                                    }
                                    itemsIndexed(
                                        items = displayedPlaylists,
                                        key = { _, playlist -> "playlist_${playlist.id}" },
                                        contentType = { _, _ -> "playlist_row" },
                                    ) { index, playlist ->
                                        SonoraAnimatedListItem(
                                            index = index,
                                            modifier = Modifier.animateItem(),
                                        ) {
                                            TrackRow(
                                                title = playlist.title,
                                                artist = playlist.subtitle,
                                                artworkUrl = playlist.artworkUrl,
                                                onClick = { onPlaylistClick(playlist.id) },
                                            )
                                        }
                                    }
                                }

                                val showFreeMusic = activeFilter == null || activeFilter == SearchFilter.FREE_MUSIC
                                val displayedFreeMusic = if (activeFilter == SearchFilter.FREE_MUSIC) {
                                    state.results.freeMusic
                                } else {
                                    state.results.freeMusic.take(OVERVIEW_OTHER_LIMIT)
                                }
                                if (showFreeMusic && displayedFreeMusic.isNotEmpty()) {
                                    item(key = "free_music_hdr", contentType = "section_header") {
                                        SectionHeader(
                                            title = stringResource(Res.string.search_filter_free_music),
                                            actionLabel = if (activeFilter == null && state.results.freeMusic.size > 1) stringResource(Res.string.action_see_all) else null,
                                            onActionClick = { viewModel.openCategory(SearchFilter.FREE_MUSIC) },
                                        )
                                    }
                                    itemsIndexed(
                                        items = displayedFreeMusic,
                                        key = { _, release -> "free_${release.id}" },
                                        contentType = { _, _ -> "playlist_row" },
                                    ) { index, release ->
                                        SonoraAnimatedListItem(
                                            index = index,
                                            modifier = Modifier.animateItem(),
                                        ) {
                                            TrackRow(
                                                title = release.title,
                                                artist = release.subtitle,
                                                artworkUrl = release.artworkUrl,
                                                onClick = { onPlaylistClick(release.id) },
                                            )
                                        }
                                    }
                                }

                                if (activeFilter == null && state.matchingRadios.isNotEmpty()) {
                                    item(key = "radios_hdr", contentType = "section_header") {
                                        SectionHeader(title = stringResource(Res.string.search_section_radios))
                                    }
                                    itemsIndexed(
                                        items = state.matchingRadios,
                                        key = { _, station -> "radio_${station.id}" },
                                        contentType = { _, _ -> "radio_row" },
                                    ) { index, station ->
                                        SonoraAnimatedListItem(
                                            index = index,
                                            modifier = Modifier.animateItem(),
                                        ) {
                                            TrackRow(
                                                title = station.name,
                                                artist = station.genre,
                                                artworkUrl = station.imageUrl,
                                                isPlaying = station.id == currentPlayingTrackId,
                                                onClick = { viewModel.playRadio(station) },
                                            )
                                        }
                                    }
                                }

                                if (activeFilter != null && (state.isLoadingCategory || state.isLoadingMoreCategory)) {
                                    item(key = "category_loading", contentType = "loading") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = SonoraSpacing.md),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(24.dp),
                                                strokeWidth = 2.5.dp,
                                            )
                                        }
                                    }
                                } else if (activeFilter != null && state.categoryContinuation != null) {
                                    item(key = "category_load_more", contentType = "load_more") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = SonoraSpacing.xs),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            TextButton(onClick = viewModel::loadMoreCategory) {
                                                Text(stringResource(Res.string.action_load_more))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }

            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .onSizeChanged { headerHeightPx = it.height }
                    .sonoraTopBarGlass(
                        hazeState = headerHazeState,
                        scrollProgressProvider = { headerBlurProgress },
                    )
                    .statusBarsPadding()
                    .padding(bottom = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = SonoraSpacing.contentMaxWidth)
                        .fillMaxWidth()
                        .padding(start = LocalNavRailStartPadding.current),
                ) {
                    SonoraSearchBar(
                        query = state.query,
                        onQueryChange = viewModel::onQueryChange,
                        onSearch = {
                            focusManager.clearFocus()
                            viewModel.submitSearch()
                        },
                        placeholder = stringResource(Res.string.search_hint),
                        clearContentDescription = stringResource(Res.string.action_clear_all),
                        modifier = Modifier.padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
                    )
                }
            }
    }
}

@Composable
private fun SuggestionRow(
    text: String,
    isHistory: Boolean,
    onClick: () -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .sonoraClickable(pressedScale = 0.985f, onClick = onClick)
            .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (isHistory) Icons.Rounded.History else Icons.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(SonoraSpacing.sm))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (onRemove != null) {
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(Res.string.action_clear_all),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Icon(
                imageVector = Icons.Rounded.NorthWest,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private const val OVERVIEW_SONGS_LIMIT = 5
private const val OVERVIEW_OTHER_LIMIT = 4
