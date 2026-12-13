package com.kyawzinlinn.sonora.feature.home

import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.animation.core.animate
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import coil3.compose.AsyncImage
import com.kyawzinlinn.sonora.data.account.AccountState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.kyawzinlinn.sonora.feature.player.rememberArtworkAccentColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.component.EmptyState
import com.kyawzinlinn.sonora.core.designsystem.component.GenreCategory
import com.kyawzinlinn.sonora.core.designsystem.component.GenreCategoryCard
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraGenreCategories
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraAnimatedListItem
import com.kyawzinlinn.sonora.core.designsystem.component.ErrorState
import com.kyawzinlinn.sonora.core.designsystem.component.HomeLoadingSkeleton
import com.kyawzinlinn.sonora.core.designsystem.component.SectionHeader
import com.kyawzinlinn.sonora.core.designsystem.component.ShimmerBox
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraPillTab
import com.kyawzinlinn.sonora.core.designsystem.component.TrackRow
import com.kyawzinlinn.sonora.core.designsystem.component.rememberShimmerProgress
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraIconSize
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraTheme
import com.kyawzinlinn.sonora.domain.model.PlaylistSummary
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.BrowseCategorySection
import com.kyawzinlinn.sonora.domain.repository.FavoriteArtist
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import com.kyawzinlinn.sonora.domain.repository.HomeShelf
import com.kyawzinlinn.sonora.feature.player.formatDurationMs
import com.kyawzinlinn.sonora.ui.components.TrackOverflowMenuButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import com.kyawzinlinn.sonora.domain.model.RadioStation
import com.kyawzinlinn.sonora.feature.radio.RadioStationTile
import com.kyawzinlinn.sonora.ui.motion.LocalArtworkHandoff
import com.kyawzinlinn.sonora.ui.motion.PendingArtwork
import com.kyawzinlinn.sonora.ui.motion.sharedArtwork
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Box
import kotlinx.coroutines.launch
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.runtime.snapshotFlow
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.kyawzinlinn.sonora.ui.components.sonoraFrostedGlass
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    currentPlayingTrackId: String?,
    onPlaylistClick: (String) -> Unit,
    onArtistClick: (String) -> Unit = {},
    onSeeAllClick: (HomeShelf) -> Unit = {},
    onGenreClick: (title: String, browseId: String?, params: String?) -> Unit = { _, _, _ -> },
    onAccountClick: () -> Unit = {},
    onRadioClick: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedSongIds.collectAsStateWithLifecycle()
    val downloadedIds by viewModel.downloadedSongIds.collectAsStateWithLifecycle()
    val favoriteArtists by viewModel.favoriteArtists.collectAsStateWithLifecycle()
    val recentSongs by viewModel.recentSongs.collectAsStateWithLifecycle()
    val selectedMood by viewModel.selectedMood.collectAsStateWithLifecycle()
    val moodSongs by viewModel.moodSongs.collectAsStateWithLifecycle()
    val moodPlaylists by viewModel.moodPlaylists.collectAsStateWithLifecycle()
    val moodChips by viewModel.moodChips.collectAsStateWithLifecycle()
    val browseSections by viewModel.browseSections.collectAsStateWithLifecycle()
    val isMoodLoading by viewModel.isMoodLoading.collectAsStateWithLifecycle()
    val becauseYouListened by viewModel.becauseYouListened.collectAsStateWithLifecycle()
    val playbackMessage by viewModel.playbackMessage.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val radioStations by viewModel.radioStations.collectAsStateWithLifecycle()
    val account by viewModel.accountState.collectAsStateWithLifecycle()

    LaunchedEffect(playbackMessage) {
        val msg = playbackMessage
        if (msg != null) {
            onShowMessage(msg)
            viewModel.clearPlaybackMessage()
        }
    }

    // Pull down to refresh; the current feed stays visible while it reloads.
    val pullState = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.refresh(userInitiated = true) },
        modifier = modifier.fillMaxSize(),
        state = pullState,
        contentAlignment = Alignment.TopCenter,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = isRefreshing,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding(),
            )
        },
    ) {
        AnimatedContent(
            targetState = uiState,
            transitionSpec = {
                fadeIn(tween(SonoraMotion.MEDIUM_DURATION_MS)) togetherWith
                    fadeOut(tween(SonoraMotion.FAST_DURATION_MS))
            },
            // Only animate Loading ↔ Content ↔ Error, not every refreshed feed.
            contentKey = { it::class },
            label = "homeStateTransition",
        ) { state ->
            when (state) {
                HomeUiState.Loading -> HomeLoadingSkeleton(modifier = Modifier.statusBarsPadding())
                is HomeUiState.Error -> ErrorState(
                    modifier = Modifier.statusBarsPadding(),
                    title = stringResource(R.string.home_title),
                    message = state.message,
                    retryLabel = stringResource(R.string.action_retry),
                    onRetry = { viewModel.refresh() },
                )
                is HomeUiState.Content -> {
                    val feed = state.feed
                    if (feed.shelves.isEmpty() && feed.suggestedPlaylists.isEmpty() && feed.recommendedSongs.isEmpty()) {
                        EmptyState(
                            modifier = Modifier.statusBarsPadding(),
                            title = stringResource(R.string.home_empty_title),
                            subtitle = stringResource(R.string.home_empty_subtitle),
                        )
                    } else {
                        HomeContent(
                            shelves = feed.shelves,
                            suggestedPlaylists = feed.suggestedPlaylists,
                            recommendedSongs = feed.recommendedSongs,
                            favoriteArtists = favoriteArtists,
                            recentSongs = recentSongs,
                            selectedMood = selectedMood,
                            moodChips = moodChips,
                            moodSongs = moodSongs,
                            moodPlaylists = moodPlaylists,
                            isMoodLoading = isMoodLoading,
                            browseSections = browseSections,
                            radioStations = radioStations,
                            onStationClick = viewModel::playStation,
                            becauseYouListened = becauseYouListened,
                            currentPlayingTrackId = currentPlayingTrackId,
                            likedSongIds = likedIds,
                            downloadedSongIds = downloadedIds,
                            onMoodSelected = viewModel::selectMood,
                            onPlaylistClick = onPlaylistClick,
                            onArtistClick = onArtistClick,
                            onSongClick = viewModel::playSong,
                            onRecentSongClick = viewModel::playRecentSong,
                            onToggleLike = viewModel::toggleLike,
                            onDownloadSong = viewModel::downloadSong,
                            onAddToQueue = viewModel::addToQueue,
                            onSeeAllClick = onSeeAllClick,
                            onGenreClick = onGenreClick,
                            onBecauseSongClick = viewModel::playBecauseSong,
                            onRadioClick = onRadioClick,
                            account = account,
                            onAccountClick = onAccountClick,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeContent(
    shelves: List<HomeShelf>,
    suggestedPlaylists: List<PlaylistSummary>,
    recommendedSongs: List<SongItem>,
    favoriteArtists: List<FavoriteArtist>,
    recentSongs: List<SongItem>,
    selectedMood: HomeMood?,
    moodChips: List<HomeMood>,
    moodSongs: List<SongItem>,
    moodPlaylists: List<PlaylistSummary>,
    isMoodLoading: Boolean,
    browseSections: List<BrowseCategorySection>,
    radioStations: List<RadioStation>? = emptyList(),
    onStationClick: (RadioStation) -> Unit = {},
    becauseYouListened: BecauseYouListened?,
    currentPlayingTrackId: String?,
    likedSongIds: Set<String>,
    downloadedSongIds: Set<String>,
    onMoodSelected: (HomeMood?) -> Unit,
    onPlaylistClick: (String) -> Unit,
    onArtistClick: (String) -> Unit,
    onSongClick: (SongItem) -> Unit,
    onRecentSongClick: (SongItem) -> Unit,
    onToggleLike: (SongItem) -> Unit,
    onDownloadSong: (SongItem) -> Unit,
    onAddToQueue: (SongItem) -> Unit,
    onSeeAllClick: (HomeShelf) -> Unit = {},
    onGenreClick: (title: String, browseId: String?, params: String?) -> Unit = { _, _, _ -> },
    onBecauseSongClick: (SongItem) -> Unit = {},
    onRadioClick: () -> Unit,
    account: AccountState = AccountState(),
    onAccountClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val fallbackTitle = stringResource(R.string.home_browse_genres)
    val categoryRows = remember(browseSections, fallbackTitle) {
        buildCategoryRows(browseSections, fallbackTitle)
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    // Scroll-linked MotionLayout header over the feed: it collapses by exactly as much as the
    // feed has scrolled (so there's never a gap), then stays pinned while content scrolls under
    // its glass. 0 = expanded, 1 = collapsed.
    val maxCollapsePx = with(LocalDensity.current) {
        (HomeHeaderExpandedHeight - HomeHeaderCollapsedHeight).toPx()
    }.coerceAtLeast(1f)
    // How far the feed has scrolled from the very top, in px. It is accumulated from the scroll
    // deltas instead of read from the first list item: that item can be empty (no mood chosen),
    // so its scroll offset stays 0 and the first-visible index flips straight to 1, which made
    // the header jump to "collapsed" instead of morphing with the finger.
    var scrolledPx by remember { mutableFloatStateOf(0f) }
    val scrollTracker = remember(listState) {
        object : NestedScrollConnection {
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                scrolledPx = if (listState.canScrollBackward) (scrolledPx - consumed.y).coerceAtLeast(0f) else 0f
                return Offset.Zero
            }
        }
    }
    LaunchedEffect(listState) {
        snapshotFlow { listState.canScrollBackward }.collect { if (!it) scrolledPx = 0f }
    }
    val collapseProgress: () -> Float = { (scrolledPx / maxCollapsePx).coerceIn(0f, 1f) }
    // Never leave the header half-collapsed: glide open or closed when scrolling stops. The glide
    // moves the list and the tracked offset together so the header morphs the whole way.
    LaunchedEffect(listState, maxCollapsePx) {
        snapshotFlow { listState.isScrollInProgress }.collect { scrolling ->
            if (!scrolling && scrolledPx > 0f && scrolledPx < maxCollapsePx && listState.firstVisibleItemIndex <= 1) {
                val target = if (scrolledPx < maxCollapsePx / 2) -scrolledPx else maxCollapsePx - scrolledPx
                listState.scroll {
                    var last = 0f
                    animate(
                        initialValue = 0f,
                        targetValue = target,
                        animationSpec = androidx.compose.animation.core.tween(
                            durationMillis = 280,
                            easing = androidx.compose.animation.core.FastOutSlowInEasing,
                        ),
                    ) { value, _ ->
                        val used = scrollBy(value - last)
                        last = value
                        scrolledPx = (scrolledPx + used).coerceAtLeast(0f)
                    }
                }
            }
        }
    }
    val scrollToTop: () -> Unit = {
        scope.launch {
            launch { animate(scrolledPx, 0f, animationSpec = androidx.compose.animation.core.tween(320)) { v, _ -> scrolledPx = v } }
            listState.animateScrollToItem(0)
        }
    }
    // A new mood replaces the content below; start it from the top.
    LaunchedEffect(selectedMood?.key) {
        if (listState.firstVisibleItemIndex > 0) listState.animateScrollToItem(0)
    }
    // Local blur source: the feed. The header blurs whatever scrolls under it.
    val headerHaze = rememberHazeState()
    // Height of the status-bar strip the glass header covers (0 while the offline banner shows).
    var statusBarStrip by remember { mutableStateOf(0.dp) }

    // Artwork-tinted wash at the top of the feed (like YouTube Music): the colour comes from the
    // first item on screen, so it changes softly with the selected mood.
    val heroArtwork = remember(selectedMood?.key, moodSongs, moodPlaylists, recommendedSongs, shelves) {
        if (selectedMood != null) {
            moodSongs.firstOrNull()?.artworkUrl ?: moodPlaylists.firstOrNull()?.artworkUrl
        } else {
            recommendedSongs.firstOrNull()?.artworkUrl
                ?: shelves.firstNotNullOfOrNull { shelf ->
                    shelf.songs.firstOrNull()?.artworkUrl ?: shelf.playlists.firstOrNull()?.artworkUrl
                }
        }
    }
    val heroTint = rememberArtworkAccentColor(heroArtwork, MaterialTheme.colorScheme.primary)
    val background = MaterialTheme.colorScheme.background
    // Gentler on pure black, so it still reads as black.
    val washStrength = if (background == Color.Black) 0.22f else 0.38f
    val washHeightPx = with(LocalDensity.current) { HomeTopWashHeight.toPx() }

    Box(modifier = modifier.fillMaxSize()) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollTracker)
            // The wash is drawn inside the haze source, so the glass header blurs it too.
            .hazeSource(state = headerHaze)
            .drawBehind {
                // Parallax: it moves up at half the feed's speed and fades as the header collapses.
                val scrolled = scrolledPx
                val shift = (scrolled * 0.5f).coerceAtMost(washHeightPx)
                val fade = 1f - (scrolled / washHeightPx).coerceIn(0f, 1f) * 0.6f
                val top = -shift
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to heroTint.copy(alpha = washStrength * fade),
                        0.45f to heroTint.copy(alpha = washStrength * 0.45f * fade),
                        1f to Color.Transparent,
                        startY = top,
                        endY = top + washHeightPx,
                    ),
                    size = size.copy(height = (washHeightPx - shift).coerceAtLeast(0f)),
                )
            },
        contentPadding = PaddingValues(
            top = statusBarStrip + HomeHeaderExpandedHeight + SonoraSpacing.xs,
            bottom = SonoraSpacing.md + LocalMiniPlayerBottomPadding.current,
        ),
    ) {
        item(key = "mood_section", contentType = "mood_section") {
            AnimatedContent(
                targetState = MoodSectionState(selectedMood, isMoodLoading, moodSongs, moodPlaylists),
                transitionSpec = {
                    (fadeIn(tween(SonoraMotion.MEDIUM_DURATION_MS)) +
                        slideInVertically(tween(SonoraMotion.MEDIUM_DURATION_MS)) { it / 16 }) togetherWith
                        fadeOut(tween(SonoraMotion.FAST_DURATION_MS))
                },
                label = "homeMoodTransition",
            ) { (activeMood, loading, tracks, playlists) ->
                if (activeMood != null) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SectionHeader(title = activeMood.title)
                        if (loading && tracks.isEmpty() && playlists.isEmpty()) {
                            val shimmerProgress = rememberShimmerProgress()
                            Column(
                                modifier = Modifier.padding(horizontal = SonoraSpacing.md),
                                verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                            ) {
                                repeat(4) {
                                    ShimmerBox(
                                        progress = shimmerProgress,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(56.dp),
                                        shape = SonoraShapes.medium,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(SonoraSpacing.md))
                        } else if (tracks.isNotEmpty()) {
                            tracks.forEach { song ->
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
                                        isDownloaded = song.id in downloadedSongIds,
                                        onClick = { onSongClick(song) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    TrackOverflowMenuButton(
                                        song = song,
                                        isLiked = song.id in likedSongIds,
                                        isDownloaded = song.id in downloadedSongIds,
                                        onToggleLike = { onToggleLike(song) },
                                        onDownloadClick = { onDownloadSong(song) },
                                        onAddToQueueClick = { onAddToQueue(song) },
                                        onGoToArtist = onArtistClick,
                                        onGoToAlbum = onPlaylistClick,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(SonoraSpacing.md))
                        }
                        if (playlists.isNotEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = SonoraSpacing.md),
                                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                            ) {
                                items(
                                    items = playlists,
                                    key = { "mood_pl_${it.id}" },
                                    contentType = { "playlist_card" },
                                ) { playlist ->
                                    PlaylistCarouselCard(
                                        playlist = playlist,
                                        onClick = { onPlaylistClick(playlist.id) },
                                        sharedKey = "pl:mood:${playlist.id}",
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(SonoraSpacing.md))
                        }
                        if (!loading && tracks.isEmpty() && playlists.isEmpty()) {
                            Text(
                                text = stringResource(R.string.home_mood_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
                            )
                        }
                    }
                }
            }
        }

        if (radioStations != null && radioStations.isEmpty()) {
            item(key = "radio_banner", contentType = "radio_banner") {
                RadioQuickCard(
                    onClick = onRadioClick,
                    modifier = Modifier
                        .widthIn(max = SonoraSpacing.contentMaxWidth)
                        .padding(horizontal = SonoraSpacing.md),
                )
                Spacer(modifier = Modifier.height(SonoraSpacing.md))
            }
        } else {
            // Live radio: station logos you can start with one tap; "See all" opens the radio screen.
            item(key = "radio_hdr", contentType = "section_header") {
                SectionHeader(
                    title = stringResource(R.string.home_live_radio),
                    actionLabel = stringResource(R.string.action_see_all),
                    onActionClick = onRadioClick,
                )
            }
            item(key = "radio_row", contentType = "radio_carousel") {
                // Shimmer tiles first, then a soft cross-fade into the real stations.
                Crossfade(
                    targetState = radioStations == null,
                    animationSpec = tween(320),
                    label = "radioRowLoad",
                ) { loading ->
                    if (loading) {
                        val shimmer = rememberShimmerProgress()
                        Row(
                            modifier = Modifier.padding(horizontal = SonoraSpacing.md),
                            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
                        ) {
                            repeat(6) {
                                Column(modifier = Modifier.width(132.dp)) {
                                    ShimmerBox(
                                        progress = shimmer,
                                        shape = RoundedCornerShape(20.dp),
                                        modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                                    )
                                    Spacer(modifier = Modifier.height(SonoraSpacing.xs))
                                    ShimmerBox(progress = shimmer, modifier = Modifier.fillMaxWidth(0.7f).height(14.dp))
                                    Spacer(modifier = Modifier.height(SonoraSpacing.xxs))
                                    ShimmerBox(progress = shimmer, modifier = Modifier.fillMaxWidth(0.4f).height(10.dp))
                                }
                            }
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = SonoraSpacing.md),
                            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
                        ) {
                            itemsIndexed(
                                items = radioStations.orEmpty().take(12),
                                key = { _, it -> "radio_${it.id}" },
                                contentType = { _, _ -> "radio_tile" },
                            ) { index, station ->
                                SonoraAnimatedListItem(
                                    index = index,
                                    modifier = Modifier
                                        .width(132.dp)
                                        .animateItem(),
                                ) {
                                    RadioStationTile(
                                        station = station,
                                        isPlaying = station.id == currentPlayingTrackId,
                                        onClick = { onStationClick(station) },
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(SonoraSpacing.md))
            }
        }

        if (selectedMood == null) {
            categoryRows.forEachIndexed { rowIndex, row ->
                item(key = "browse_hdr_$rowIndex", contentType = "section_header") {
                    SectionHeader(title = row.title)
                }
                item(key = "browse_row_$rowIndex", contentType = "genre_carousel") {
                    val cardHeight = 72.dp
                    if (row.cards.size > 8) {
                        // Long sections (e.g. Genres) use two rows so more fit on screen.
                        LazyHorizontalGrid(
                            rows = GridCells.Fixed(2),
                            contentPadding = PaddingValues(horizontal = SonoraSpacing.md),
                            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                            modifier = Modifier.height(cardHeight * 2 + SonoraSpacing.sm),
                        ) {
                            items(
                                items = row.cards,
                                key = { "browse_${rowIndex}_${it.category.title}" },
                                contentType = { "genre_card" },
                            ) { card ->
                                GenreCategoryCard(
                                    category = card.category,
                                    onClick = { onGenreClick(card.category.title, card.browseId, card.params) },
                                    modifier = Modifier
                                        .width(148.dp)
                                        .animateItem(),
                                    height = cardHeight,
                                )
                            }
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = SonoraSpacing.md),
                            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                        ) {
                            items(
                                items = row.cards,
                                key = { "browse_${rowIndex}_${it.category.title}" },
                                contentType = { "genre_card" },
                            ) { card ->
                                GenreCategoryCard(
                                    category = card.category,
                                    onClick = { onGenreClick(card.category.title, card.browseId, card.params) },
                                    modifier = Modifier
                                        .width(148.dp)
                                        .animateItem(),
                                    height = 84.dp,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(SonoraSpacing.md))
                }
            }
        }

        if (favoriteArtists.isNotEmpty()) {
            item(key = "fav_artists_hdr", contentType = "section_header") {
                SectionHeader(title = stringResource(R.string.home_favorite_artists))
            }
            item(key = "fav_artists_row", contentType = "artist_carousel") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = SonoraSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
                ) {
                    items(
                        items = favoriteArtists,
                        key = { "fav_artist_${it.id}" },
                        contentType = { "favorite_artist_card" },
                    ) { artist ->
                        Column(
                            modifier = Modifier
                                .width(88.dp)
                                .clip(SonoraShapes.medium)
                                .clickable { onArtistClick(artist.id) }
                                .padding(vertical = SonoraSpacing.xxs),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            ArtworkThumbnail(
                                imageUrl = artist.artworkUrl,
                                contentDescription = artist.name,
                                size = 76.dp,
                                shape = CircleShape,
                            )
                            Spacer(modifier = Modifier.height(SonoraSpacing.xs))
                            Text(
                                text = artist.name,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(SonoraSpacing.md))
            }
        }

        if (recentSongs.isNotEmpty() && selectedMood == null) {
            item(key = "recent_songs_hdr", contentType = "section_header") {
                SectionHeader(title = stringResource(R.string.home_recently_played))
            }
            item(key = "recent_songs_row", contentType = "recent_carousel") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = SonoraSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                ) {
                    items(
                        items = recentSongs,
                        key = { "recent_${it.id}" },
                        contentType = { "recent_song_card" },
                    ) { song ->
                        SongCarouselCard(
                            song = song,
                            isCurrent = song.id == currentPlayingTrackId,
                            onClick = { onRecentSongClick(song) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(SonoraSpacing.md))
            }
        }

        if (becauseYouListened != null && selectedMood == null) {
            item(key = "because_hdr", contentType = "section_header") {
                SectionHeader(title = stringResource(R.string.home_because_you_listened, becauseYouListened.seedTitle))
            }
            item(key = "because_row", contentType = "recent_carousel") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = SonoraSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                ) {
                    items(
                        items = becauseYouListened.songs,
                        key = { "because_${it.id}" },
                        contentType = { "recent_song_card" },
                    ) { song ->
                        SongCarouselCard(
                            song = song,
                            isCurrent = song.id == currentPlayingTrackId,
                            onClick = { onBecauseSongClick(song) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(SonoraSpacing.md))
            }
        }

        if (shelves.isNotEmpty()) {
            shelves.forEach { shelf ->
                if (shelf.playlists.isNotEmpty()) {
                    item(key = "${shelf.id}_pl_hdr", contentType = "section_header") {
                        SectionHeader(
                            title = shelf.title,
                            actionLabel = if (!shelf.browseId.isNullOrBlank() || shelf.playlists.size > 4) stringResource(R.string.action_see_all) else null,
                            onActionClick = if (!shelf.browseId.isNullOrBlank() || shelf.playlists.size > 4) {
                                { onSeeAllClick(shelf) }
                            } else {
                                null
                            },
                        )
                    }
                    item(key = "${shelf.id}_pl_row", contentType = "carousel") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = SonoraSpacing.md),
                            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                        ) {
                            items(
                                items = shelf.playlists,
                                key = { "${shelf.id}_${it.id}" },
                                contentType = { "playlist_card" },
                            ) { playlist ->
                                PlaylistCarouselCard(
                                    playlist = playlist,
                                    onClick = { onPlaylistClick(playlist.id) },
                                    sharedKey = "pl:${shelf.id}:${playlist.id}",
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(SonoraSpacing.md))
                    }
                }
                if (shelf.songs.isNotEmpty()) {
                    val shelfSongs = shelf.songs.take(12)
                    val rowCount = shelfSongs.size.coerceIn(1, 3)
                    val gridHeight = (rowCount * 68).dp
                    item(key = "${shelf.id}_songs_hdr", contentType = "section_header") {
                        SectionHeader(
                            title = shelf.title,
                            actionLabel = stringResource(R.string.action_see_all),
                            onActionClick = { onSeeAllClick(shelf) },
                        )
                    }
                    item(key = "${shelf.id}_songs_grid", contentType = "songs_grid") {
                        LazyHorizontalGrid(
                            rows = GridCells.Fixed(rowCount),
                            contentPadding = PaddingValues(horizontal = SonoraSpacing.md),
                            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xxs),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(gridHeight),
                        ) {
                            items(
                                items = shelfSongs,
                                key = { "${shelf.id}_${it.id}" },
                                contentType = { "grid_track_row" },
                            ) { song ->
                                Row(
                                    modifier = Modifier.width(316.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    TrackRow(
                                        title = song.title,
                                        artist = song.artist,
                                        artworkUrl = song.artworkUrl,
                                        durationText = song.durationMs.takeIf { it > 0L }?.let(::formatDurationMs),
                                        isPlaying = song.id == currentPlayingTrackId,
                                        isDownloaded = song.id in downloadedSongIds,
                                        onClick = { onSongClick(song) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    TrackOverflowMenuButton(
                                        song = song,
                                        isLiked = song.id in likedSongIds,
                                        isDownloaded = song.id in downloadedSongIds,
                                        onToggleLike = { onToggleLike(song) },
                                        onDownloadClick = { onDownloadSong(song) },
                                        onAddToQueueClick = { onAddToQueue(song) },
                                        onGoToArtist = onArtistClick,
                                        onGoToAlbum = onPlaylistClick,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(SonoraSpacing.md))
                    }
                }
            }
        } else {
            if (suggestedPlaylists.isNotEmpty()) {
                item(key = "playlists_header", contentType = "section_header") {
                    SectionHeader(title = stringResource(R.string.home_suggested_playlists))
                }
                item(key = "playlists_row", contentType = "carousel") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = SonoraSpacing.md),
                        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                    ) {
                        items(
                            items = suggestedPlaylists,
                            key = { it.id },
                            contentType = { "playlist_card" },
                        ) { playlist ->
                            PlaylistCarouselCard(
                                playlist = playlist,
                                onClick = { onPlaylistClick(playlist.id) },
                                sharedKey = "pl:suggested:${playlist.id}",
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(SonoraSpacing.md))
                }
            }

            if (recommendedSongs.isNotEmpty()) {
                item(key = "songs_header", contentType = "section_header") {
                    SectionHeader(title = stringResource(R.string.home_recommended_songs))
                }
                itemsIndexed(
                    items = recommendedSongs,
                    key = { _, it -> it.id },
                    contentType = { _, _ -> "track_row" },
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
                                isDownloaded = song.id in downloadedSongIds,
                                onClick = { onSongClick(song) },
                                modifier = Modifier.weight(1f),
                            )
                            TrackOverflowMenuButton(
                                song = song,
                                isLiked = song.id in likedSongIds,
                                isDownloaded = song.id in downloadedSongIds,
                                onToggleLike = { onToggleLike(song) },
                                onDownloadClick = { onDownloadSong(song) },
                                onAddToQueueClick = { onAddToQueue(song) },
                                onGoToArtist = onArtistClick,
                                onGoToAlbum = onPlaylistClick,
                            )
                        }
                    }
                }
            }
        }
    }

    HomeMotionHeader(
        progressProvider = collapseProgress,
        hazeState = headerHaze,
        selectedMood = selectedMood,
        moodChips = moodChips,
        onMoodSelected = onMoodSelected,
        onTitleClick = scrollToTop,
        account = account,
        onAccountClick = onAccountClick,
        onStatusBarStripMeasured = { statusBarStrip = it },
        modifier = Modifier.align(Alignment.TopCenter),
    )
    }
}

@Composable
private fun SongCarouselCard(
    song: SongItem,
    isCurrent: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(132.dp)
            .clip(SonoraShapes.medium)
            .clickable(onClick = onClick)
            .padding(bottom = SonoraSpacing.xxs),
    ) {
        ArtworkThumbnail(
            imageUrl = song.artworkUrl,
            contentDescription = song.title,
            size = 132.dp,
            shape = SonoraShapes.medium,
        )
        Spacer(modifier = Modifier.height(SonoraSpacing.xs))
        Text(
            text = song.title,
            style = MaterialTheme.typography.titleSmall,
            color = if (isCurrent) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = song.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RadioQuickCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = SonoraShapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(SonoraSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
        ) {
            Icon(
                imageVector = Icons.Rounded.Radio,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_radio_banner),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.home_radio_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun PlaylistCarouselCard(
    playlist: PlaylistSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Unique on screen (include the row); enables the cover → page header transition. */
    sharedKey: String? = null,
) {
    val handoff = LocalArtworkHandoff.current
    Column(
        modifier = modifier
            .width(SonoraIconSize.artworkLarge)
            .clickable {
                if (sharedKey != null) {
                    handoff?.prepare(PendingArtwork(playlist.id, sharedKey, playlist.artworkUrl, playlist.title))
                }
                onClick()
            },
    ) {
        ArtworkThumbnail(
            imageUrl = playlist.artworkUrl,
            contentDescription = playlist.title,
            size = SonoraIconSize.artworkLarge,
            shape = SonoraShapes.medium,
            modifier = Modifier.sharedArtwork(sharedKey, SonoraShapes.medium),
        )
        Spacer(modifier = Modifier.height(SonoraSpacing.xs))
        Text(
            text = playlist.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (playlist.subtitle.isNotBlank()) {
            Text(
                text = playlist.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeContentPreview() {
    SonoraTheme(useDynamicColor = false) {
        Surface {
            HomeContent(
                shelves = listOf(
                    HomeShelf(
                        id = "popular",
                        title = "Popular now",
                        playlists = listOf(
                            PlaylistSummary(id = "1", title = "Top Hits", subtitle = "Trending"),
                            PlaylistSummary(id = "2", title = "Night Drive", subtitle = "Synthwave"),
                        ),
                    ),
                    HomeShelf(
                        id = "recommended",
                        title = "Recommended for you",
                        songs = listOf(
                            SongItem(id = "s1", title = "Midnight City", artist = "M83", durationMs = 243_000L),
                            SongItem(id = "s2", title = "Resonance", artist = "HOME", durationMs = 212_000L),
                        ),
                    ),
                ),
                suggestedPlaylists = emptyList(),
                recommendedSongs = emptyList(),
                currentPlayingTrackId = "s1",
                likedSongIds = setOf("s1"),
                downloadedSongIds = setOf("s2"),
                onPlaylistClick = {},
                onArtistClick = {},
                favoriteArtists = emptyList(),
                recentSongs = emptyList(),
                selectedMood = null,
                moodChips = HomeMood.FALLBACK,
                moodSongs = emptyList(),
                moodPlaylists = emptyList(),
                isMoodLoading = false,
                browseSections = emptyList(),
                becauseYouListened = null,
                onMoodSelected = {},
                onSongClick = {},
                onRecentSongClick = {},
                onToggleLike = {},
                onDownloadSong = {},
                onAddToQueue = {},
                onRadioClick = {},
            )
        }
    }
}

private data class MoodSectionState(
    val mood: HomeMood?,
    val loading: Boolean,
    val songs: List<SongItem>,
    val playlists: List<PlaylistSummary>,
)

private data class HomeCategoryCard(
    val category: GenreCategory,
    val browseId: String?,
    val params: String?,
)

private data class HomeCategoryRow(
    val title: String,
    val cards: List<HomeCategoryCard>,
)

/**
 * Turns YouTube Music's Moods & genres sections into card rows, using each tile's own colour
 * (darkened into a gradient so white text stays readable). Falls back to the built-in genre list
 * when nothing could be loaded, in which case tapping a card runs a search for its title.
 */
private fun buildCategoryRows(
    sections: List<BrowseCategorySection>,
    fallbackTitle: String,
): List<HomeCategoryRow> {
    if (sections.isEmpty()) {
        return listOf(
            HomeCategoryRow(
                title = fallbackTitle,
                cards = SonoraGenreCategories.map { HomeCategoryCard(it, browseId = null, params = null) },
            ),
        )
    }
    var paletteIndex = 0
    return sections.map { section ->
        HomeCategoryRow(
            title = section.title.ifBlank { fallbackTitle },
            cards = section.categories.map { category ->
                val gradient = category.colorArgb?.let { argb ->
                    val base = Color(argb or 0xFF000000L)
                    lerp(base, Color.Black, 0.55f) to lerp(base, Color.Black, 0.1f)
                } ?: SonoraGenreCategories[paletteIndex++ % SonoraGenreCategories.size]
                    .let { it.startColor to it.endColor }
                HomeCategoryCard(
                    category = GenreCategory(category.title, gradient.first, gradient.second),
                    browseId = category.browseId,
                    params = category.params,
                )
            },
        )
    }
}

internal val HomeHeaderExpandedHeight = 124.dp
/** How far down the artwork-tinted wash at the top of Home reaches. */
private val HomeTopWashHeight = 360.dp
internal val HomeHeaderCollapsedHeight = 60.dp

/**
 * Home header. Expanded: large title, chips on the row below. Collapsed: small title with the
 * chips beside it on one row, on frosted glass. Progress follows the scroll exactly.
 *
 * Everything animates in the layout and draw phases only: the scroll progress is read inside the
 * measure block and graphicsLayer lambdas, never during composition, so scrolling does not
 * recompose the header (which was the source of dropped frames in release builds). The title is
 * scaled with a graphics layer instead of changing its font size, so no text is re-laid-out.
 */
@Composable
private fun HomeMotionHeader(
    progressProvider: () -> Float,
    hazeState: HazeState,
    selectedMood: HomeMood?,
    moodChips: List<HomeMood>,
    onMoodSelected: (HomeMood?) -> Unit,
    onTitleClick: () -> Unit,
    account: AccountState,
    onAccountClick: () -> Unit,
    onStatusBarStripMeasured: (Dp) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val hairline = MaterialTheme.colorScheme.outlineVariant
    // The glass covers the status bar too, so the clock and icons sit on the same frosted surface.
    Column(
        modifier = modifier
            .fillMaxWidth()
            .sonoraFrostedGlass(hazeState = hazeState) {
                val raw = progressProvider().coerceIn(0f, 1f)
                alpha = raw * raw * (3f - 2f * raw)
            }
            .drawBehind {
                val raw = progressProvider().coerceIn(0f, 1f)
                val p = raw * raw * (3f - 2f * raw)
                if (p > 0f) {
                    drawLine(
                        color = hairline.copy(alpha = 0.7f * p),
                        start = Offset(0f, size.height - 0.5f),
                        end = Offset(size.width, size.height - 0.5f),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            },
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .onSizeChanged { onStatusBarStripMeasured(with(density) { it.height.toDp() }) },
        )
        HomeHeaderLayout(progressProvider = progressProvider) {
            Text(
                text = stringResource(R.string.home_title),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = HomeTitleExpandedSize,
                ),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                modifier = Modifier
                    .layoutId("home_title")
                    .clip(SonoraShapes.small)
                    // Tap to scroll back to the top (and expand the header).
                    .clickable(onClick = onTitleClick),
            )
            Box(modifier = Modifier.layoutId("home_chips")) {
                MoodChipsRow(
                    selectedMood = selectedMood,
                    moodChips = moodChips,
                    onMoodSelected = onMoodSelected,
                )
            }
            // Top right: who is signed in. Only present while an account is signed in.
            if (account.signedIn) {
                HomeAccountAvatar(
                    account = account,
                    onClick = onAccountClick,
                    modifier = Modifier.layoutId("home_account"),
                )
            }
        }
    }
}

private val HomeTitleExpandedSize = 36.sp
private const val HomeTitleCollapsedScale = 22f / 36f

/** Lays out the title and the chips for the current scroll progress, entirely in the layout phase. */
@Composable
private fun HomeHeaderLayout(
    progressProvider: () -> Float,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = Modifier.fillMaxWidth()) { measurables, constraints ->
        val linear = progressProvider().coerceIn(0f, 1f)
        val eased = linear * linear * (3f - 2f * linear)
        val width = constraints.maxWidth
        val marginStart = 16.dp.roundToPx()
        val gap = 10.dp.roundToPx()
        val chipGap = 4.dp.roundToPx()
        val height = androidx.compose.ui.util.lerp(
            HomeHeaderExpandedHeight.roundToPx(),
            HomeHeaderCollapsedHeight.roundToPx(),
            linear,
        )

        val titleMeasurable = measurables.first { it.layoutId == "home_title" }
        val chipsMeasurable = measurables.first { it.layoutId == "home_chips" }
        val avatar = measurables.firstOrNull { it.layoutId == "home_account" }?.measure(Constraints())
        // Once the chips sit beside the title, keep them clear of the account picture.
        val avatarReserve = if (avatar != null) avatar.width + marginStart else 0
        val title = titleMeasurable.measure(Constraints())
        val scale = androidx.compose.ui.util.lerp(1f, HomeTitleCollapsedScale, eased)
        val scaledTitleWidth = title.width * scale

        // Chips start under the title and slide up beside it as the header collapses.
        val chipsX = androidx.compose.ui.util.lerp(0f, marginStart + scaledTitleWidth + chipGap, eased).roundToInt()
        val chipsWidth = (width - chipsX - (avatarReserve * eased).roundToInt()).coerceAtLeast(0)
        val chips = chipsMeasurable.measure(Constraints(minWidth = chipsWidth, maxWidth = chipsWidth))

        val titleCenter = androidx.compose.ui.util.lerp(gap + title.height / 2f, height / 2f, eased)
        val chipsY = androidx.compose.ui.util.lerp(
            (gap + title.height + gap).toFloat(),
            (height - chips.height) / 2f,
            eased,
        )

        layout(width, height) {
            title.placeWithLayer(marginStart, (titleCenter - title.height / 2f).roundToInt()) {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
            chips.place(chipsX, chipsY.roundToInt())
            avatar?.place(width - marginStart - avatar.width, (titleCenter - avatar.height / 2f).roundToInt())
        }
    }
}

/** The signed-in account's picture (or a placeholder) at the top right of Home. */
@Composable
private fun HomeAccountAvatar(
    account: AccountState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.settings_summary_account_in, account.name ?: account.handle.orEmpty())
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (!account.avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = account.avatarUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.AccountCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

/** Mood chips (All + YouTube Music moods); keeps the selected chip in view. */
@Composable
private fun MoodChipsRow(
    selectedMood: HomeMood?,
    moodChips: List<HomeMood>,
    onMoodSelected: (HomeMood?) -> Unit,
) {
    val chipsState = rememberLazyListState()
    LaunchedEffect(selectedMood?.key, moodChips) {
        val index = selectedMood?.let { m -> moodChips.indexOfFirst { it.key == m.key } }
        if (index != null && index >= 0) chipsState.animateScrollToItem(index + 1)
    }
    LazyRow(
        state = chipsState,
        contentPadding = PaddingValues(horizontal = SonoraSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
    ) {
        item(key = "mood_all", contentType = "mood_chip") {
            SonoraPillTab(
                selected = selectedMood == null,
                onClick = { onMoodSelected(null) },
                label = stringResource(R.string.home_mood_all),
            )
        }
        items(
            items = moodChips,
            key = { "mood_${it.key}" },
            contentType = { "mood_chip" },
        ) { mood ->
            SonoraPillTab(
                selected = selectedMood?.key == mood.key,
                onClick = { onMoodSelected(mood) },
                label = mood.title,
                modifier = Modifier.animateItem(),
            )
        }
    }
}
