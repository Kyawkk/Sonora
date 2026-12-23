package com.kyawzinlinn.sonora.feature.home

import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_retry
import com.kyawzinlinn.sonora.core.designsystem.resources.home_because_you_listened
import com.kyawzinlinn.sonora.core.designsystem.resources.home_browse_genres
import com.kyawzinlinn.sonora.core.designsystem.resources.home_empty_subtitle
import com.kyawzinlinn.sonora.core.designsystem.resources.home_empty_title
import com.kyawzinlinn.sonora.core.designsystem.resources.home_mood_all
import com.kyawzinlinn.sonora.core.designsystem.resources.home_recently_played
import com.kyawzinlinn.sonora.core.designsystem.resources.home_title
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Person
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
import androidx.compose.ui.graphics.luminance
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.component.EmptyState
import com.kyawzinlinn.sonora.core.designsystem.component.GenreCategory
import com.kyawzinlinn.sonora.core.designsystem.component.GenreCategoryCard
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraGenreCategories
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraAnimatedListItem
import com.kyawzinlinn.sonora.core.designsystem.component.horizontalFadingEdge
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
import com.kyawzinlinn.sonora.ui.components.LocalNavRailStartPadding
import com.kyawzinlinn.sonora.domain.repository.HomeShelf
import com.kyawzinlinn.sonora.feature.player.formatDurationMs
import com.kyawzinlinn.sonora.ui.components.TrackOverflowMenuButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TextButton
import androidx.compose.runtime.derivedStateOf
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
import com.kyawzinlinn.sonora.ui.components.BlurredArtworkBackdrop
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.drawWithContent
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
import com.kyawzinlinn.sonora.ui.components.LazyListPaginationEffect
import com.kyawzinlinn.sonora.ui.components.paginatedFooter
import com.kyawzinlinn.sonora.ui.components.sonoraFrostedGlass
import com.kyawzinlinn.sonora.ui.components.sonoraTopBarGlass
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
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
    onRadioClick: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedSongIds.collectAsStateWithLifecycle()
    val downloadedIds by viewModel.downloadedSongIds.collectAsStateWithLifecycle()
    val favoriteArtists by viewModel.favoriteArtists.collectAsStateWithLifecycle()
    val recentSongs by viewModel.recentSongs.collectAsStateWithLifecycle()
    val selectedMood by viewModel.selectedMood.collectAsStateWithLifecycle()
    val moodSongs by viewModel.moodSongs.collectAsStateWithLifecycle()
    val moodPlaylists by viewModel.moodPlaylists.collectAsStateWithLifecycle()
    val moodSections by viewModel.moodSections.collectAsStateWithLifecycle()
    val moodContinuation by viewModel.moodContinuation.collectAsStateWithLifecycle()
    val isMoodLoadingMore by viewModel.isMoodLoadingMore.collectAsStateWithLifecycle()
    val isHomeLoadingMore by viewModel.isHomeLoadingMore.collectAsStateWithLifecycle()
    val moodChips by viewModel.moodChips.collectAsStateWithLifecycle()
    val browseSections by viewModel.browseSections.collectAsStateWithLifecycle()
    val isMoodLoading by viewModel.isMoodLoading.collectAsStateWithLifecycle()
    val becauseYouListened by viewModel.becauseYouListened.collectAsStateWithLifecycle()
    val playbackMessage by viewModel.playbackMessage.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val radioStations by viewModel.radioStations.collectAsStateWithLifecycle()
    val accountSession by viewModel.accountSession.collectAsStateWithLifecycle()
    val accountLibrary by viewModel.accountLibrary.collectAsStateWithLifecycle()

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
            // Animate Loading ↔ Content ↔ Error AND smooth crossfade when account session changes.
            contentKey = { it::class to (if (it is HomeUiState.Content) accountSession?.cookie else null) },
            label = "homeStateTransition",
        ) { state ->
            when (state) {
                HomeUiState.Loading -> HomeLoadingSkeleton(modifier = Modifier.statusBarsPadding())
                is HomeUiState.Error -> ErrorState(
                    modifier = Modifier.statusBarsPadding(),
                    title = stringResource(Res.string.home_title),
                    message = state.message,
                    retryLabel = stringResource(Res.string.action_retry),
                    onRetry = { viewModel.refresh() },
                )
                is HomeUiState.Content -> {
                    val feed = state.feed
                    if (feed.shelves.isEmpty() && feed.suggestedPlaylists.isEmpty() && feed.recommendedSongs.isEmpty()) {
                        EmptyState(
                            modifier = Modifier.statusBarsPadding(),
                            title = stringResource(Res.string.home_empty_title),
                            subtitle = stringResource(Res.string.home_empty_subtitle),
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
                            moodSections = moodSections,
                            moodContinuation = moodContinuation,
                            isMoodLoadingMore = isMoodLoadingMore,
                            isMoodLoading = isMoodLoading,
                            onLoadMoreMood = viewModel::loadMoreMood,
                            homeContinuation = feed.continuation,
                            isHomeLoadingMore = isHomeLoadingMore,
                            onLoadMoreHome = viewModel::loadMoreHomeFeed,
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
                            accountSession = accountSession,
                            accountLibrary = accountLibrary,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    shelves: List<HomeShelf>,
    suggestedPlaylists: List<PlaylistSummary>,
    recommendedSongs: List<SongItem>,
    favoriteArtists: List<FavoriteArtist>,
    recentSongs: List<SongItem>,
    selectedMood: HomeMood?,
    moodChips: List<HomeMood>,
    moodSongs: List<SongItem>,
    moodPlaylists: List<PlaylistSummary>,
    moodSections: List<HomeShelf> = emptyList(),
    moodContinuation: String? = null,
    isMoodLoadingMore: Boolean = false,
    isMoodLoading: Boolean,
    onLoadMoreMood: () -> Unit = {},
    homeContinuation: String? = null,
    isHomeLoadingMore: Boolean = false,
    onLoadMoreHome: () -> Unit = {},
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
    accountSession: com.kyawzinlinn.sonora.data.auth.YouTubeAuthSession? = null,
    accountLibrary: com.kyawzinlinn.sonora.domain.model.AccountLibraryData? = null,
    modifier: Modifier = Modifier,
) {
    val fallbackTitle = stringResource(Res.string.home_browse_genres)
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
    var scrolledPx by rememberSaveable { mutableFloatStateOf(0f) }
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
    // A new mood replaces the content below; start it from the top (but don't reset on back navigation).
    var lastMoodKey by rememberSaveable { mutableStateOf(selectedMood?.key) }
    LaunchedEffect(selectedMood?.key) {
        if (lastMoodKey != selectedMood?.key) {
            lastMoodKey = selectedMood?.key
            if (listState.firstVisibleItemIndex > 0) listState.animateScrollToItem(0)
        }
    }
    LazyListPaginationEffect(
        listState = listState,
        hasMore = if (selectedMood != null) moodContinuation != null else homeContinuation != null,
        isLoadingMore = if (selectedMood != null) isMoodLoadingMore else isHomeLoadingMore,
        key = selectedMood?.key,
        onLoadMore = if (selectedMood != null) onLoadMoreMood else onLoadMoreHome,
    )
    var showAccountSheet by remember { mutableStateOf(false) }

    // Local blur source: the feed. The header blurs whatever scrolls under it.
    val headerHaze = rememberHazeState()
    // Height of the status-bar strip the glass header covers (0 while the offline banner shows).
    var statusBarStrip by remember { mutableStateOf(0.dp) }

    // Artwork-tinted wash at the top of the feed (like YouTube Music): the colour comes from the
    // first item on screen, so it changes softly with the selected mood.
    val heroArtwork = remember(selectedMood?.key, moodSongs, moodPlaylists, accountLibrary, recommendedSongs, shelves) {
        if (selectedMood != null) {
            moodSongs.firstOrNull()?.artworkUrl ?: moodPlaylists.firstOrNull()?.artworkUrl
        } else {
            accountLibrary?.historySongs?.firstOrNull()?.artworkUrl
                ?: accountLibrary?.likedSongs?.firstOrNull()?.artworkUrl
                ?: recommendedSongs.firstOrNull()?.artworkUrl
                ?: shelves.firstNotNullOfOrNull { shelf ->
                    shelf.songs.firstOrNull()?.artworkUrl ?: shelf.playlists.firstOrNull()?.artworkUrl
                }
        }
    }
    val heroTint = rememberArtworkAccentColor(heroArtwork, MaterialTheme.colorScheme.primary)
    val background = MaterialTheme.colorScheme.background
    val isLight = background.luminance() > 0.5f
    // Gentle luminous wash on light mode; gentler on pure black so it still reads as black.
    val washStrength = when {
        isLight -> 0.26f
        background == Color.Black -> 0.22f
        else -> 0.38f
    }

    // One holder for the song-row state and actions, remembered so rows can skip recomposing.
    val tracks = remember(
        currentPlayingTrackId, likedSongIds, downloadedSongIds,
        onSongClick, onToggleLike, onDownloadSong, onAddToQueue, onArtistClick, onPlaylistClick,
    ) {
        HomeTrackRowState(
            currentPlayingTrackId = currentPlayingTrackId,
            likedSongIds = likedSongIds,
            downloadedSongIds = downloadedSongIds,
            onSongClick = onSongClick,
            onToggleLike = onToggleLike,
            onDownloadSong = onDownloadSong,
            onAddToQueue = onAddToQueue,
            onArtistClick = onArtistClick,
            onPlaylistClick = onPlaylistClick,
        )
    }
    Box(modifier = modifier.fillMaxSize()) {
    // Album-art wash behind the feed: the hero cover blurred, tinted with its colour and faded out
    // with an eased gradient. It sits in the haze source, so the glass header blurs it too, and it
    // moves/fades with the scroll through a graphicsLayer (no recomposition while scrolling).
    HomeArtworkWash(
        artworkUrl = heroArtwork,
        tint = heroTint,
        strength = washStrength,
        heightDp = HomeTopWashHeight,
        scrolledPx = { scrolledPx },
        isLight = isLight,
        modifier = Modifier.hazeSource(state = headerHaze),
    )
    val navRailStart = LocalNavRailStartPadding.current
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollTracker)
            .hazeSource(state = headerHaze),
        contentPadding = PaddingValues(
            start = navRailStart,
            top = statusBarStrip + HomeHeaderExpandedHeight + SonoraSpacing.xs,
            bottom = SonoraSpacing.md + LocalMiniPlayerBottomPadding.current,
        ),
    ) {
        item(key = "home_top_anchor", contentType = "anchor") {
            Spacer(Modifier.height(0.dp))
        }
        homeMoodSection(
            selectedMood = selectedMood,
            isMoodLoading = isMoodLoading,
            moodSongs = moodSongs,
            moodPlaylists = moodPlaylists,
            tracks = tracks,
            onSeeAllClick = onSeeAllClick,
            hasSections = moodSections.isNotEmpty(),
        )
        if (selectedMood != null && moodSections.isNotEmpty()) {
            homeShelvesSection(moodSections, tracks, onSeeAllClick)
            paginatedFooter(
                key = "mood_load_more",
                isLoadingMore = isMoodLoadingMore,
                hasMore = moodContinuation != null,
                onLoadMore = onLoadMoreMood,
            )
        }
        if (selectedMood == null && accountSession != null) {
            val accountHistory = accountLibrary?.historySongs.orEmpty()
            val accountLiked = accountLibrary?.likedSongs.orEmpty()
            val accountPlaylists = accountLibrary?.playlists.orEmpty()
            val accountAlbums = accountLibrary?.albums.orEmpty()
            val accountArtists = accountLibrary?.artists.orEmpty()
            val accountShelves = buildList {
                if (accountHistory.isNotEmpty()) {
                    add(
                        HomeShelf(
                            id = "ytm_account_history",
                            title = "Listen again",
                            browseId = "FEmusic_history",
                            songs = accountHistory,
                        ),
                    )
                }
                if (accountLiked.isNotEmpty()) {
                    add(
                        HomeShelf(
                            id = "ytm_account_liked",
                            title = "Your Liked Songs",
                            browseId = "FEmusic_liked_videos",
                            songs = accountLiked,
                        ),
                    )
                }
                if (accountPlaylists.isNotEmpty()) {
                    add(
                        HomeShelf(
                            id = "ytm_account_playlists",
                            title = "Your YouTube Music Playlists",
                            browseId = "FEmusic_liked_playlists",
                            playlists = accountPlaylists,
                        ),
                    )
                }
                if (accountAlbums.isNotEmpty()) {
                    add(
                        HomeShelf(
                            id = "ytm_account_albums",
                            title = "Your Saved Albums",
                            browseId = "FEmusic_liked_albums",
                            playlists = accountAlbums,
                        ),
                    )
                }
            }
            if (accountShelves.isNotEmpty()) {
                homeShelvesSection(
                    shelves = accountShelves,
                    tracks = tracks,
                    onSeeAllClick = onSeeAllClick,
                )
            }
            if (accountArtists.isNotEmpty()) {
                homeFavoriteArtistsSection(
                    favoriteArtists = accountArtists.map { artist ->
                        FavoriteArtist(
                            id = artist.id,
                            name = artist.name,
                            artworkUrl = artist.artworkUrl,
                            subscriberCount = artist.subscriberCount,
                        )
                    },
                    onArtistClick = onArtistClick,
                    keyPrefix = "ytm_account_artists",
                    title = "Your YouTube Music Artists",
                )
            }
        }
        if (selectedMood == null) {
            homeRadioSection(radioStations, currentPlayingTrackId, onRadioClick, onStationClick)
            if (favoriteArtists.isNotEmpty()) homeFavoriteArtistsSection(favoriteArtists, onArtistClick)
        }
        if (recentSongs.isNotEmpty() && selectedMood == null) {
            homeSongCarouselSection(
                headerKey = "recent_songs_hdr",
                rowKey = "recent_songs_row",
                itemKeyPrefix = "recent",
                title = { stringResource(Res.string.home_recently_played) },
                songs = recentSongs,
                currentPlayingTrackId = currentPlayingTrackId,
                onSongClick = onRecentSongClick,
            )
        }
        if (becauseYouListened != null && selectedMood == null) {
            homeSongCarouselSection(
                headerKey = "because_hdr",
                rowKey = "because_row",
                itemKeyPrefix = "because",
                title = { stringResource(Res.string.home_because_you_listened, becauseYouListened.seedTitle) },
                songs = becauseYouListened.songs,
                currentPlayingTrackId = currentPlayingTrackId,
                onSongClick = onBecauseSongClick,
            )
        }
        if (selectedMood == null) {
            if (shelves.isNotEmpty()) {
                homeShelvesSection(shelves, tracks, onSeeAllClick)
            } else {
                homeFallbackSection(suggestedPlaylists, recommendedSongs, tracks)
            }
            homeBrowseSection(categoryRows, onGenreClick)
            paginatedFooter(
                key = "home_load_more",
                isLoadingMore = isHomeLoadingMore,
                hasMore = homeContinuation != null,
                onLoadMore = onLoadMoreHome,
            )
        }
    }

    HomeMotionHeader(
        progressProvider = collapseProgress,
        hazeState = headerHaze,
        selectedMood = selectedMood,
        moodChips = moodChips,
        accountSession = accountSession,
        onAccountClick = { showAccountSheet = true },
        onMoodSelected = onMoodSelected,
        onTitleClick = scrollToTop,
        onStatusBarStripMeasured = { statusBarStrip = it },
        modifier = Modifier.align(Alignment.TopCenter),
    )

    if (showAccountSheet) {
        com.kyawzinlinn.sonora.ui.components.SonoraGlassSheet(
            onDismiss = { showAccountSheet = false },
        ) {
            com.kyawzinlinn.sonora.feature.auth.GoogleAccountCard(
                showContainer = false,
                modifier = Modifier
                    .padding(horizontal = SonoraSpacing.md)
                    .padding(bottom = SonoraSpacing.lg),
            )
        }
    }
    }
}



data class MoodSectionState(
    val mood: HomeMood?,
    val loading: Boolean,
    val songs: List<SongItem>,
    val playlists: List<PlaylistSummary>,
)

data class HomeCategoryCard(
    val category: GenreCategory,
    val browseId: String?,
    val params: String?,
)

data class HomeCategoryRow(
    val title: String,
    val cards: List<HomeCategoryCard>,
)

/**
 * Turns YouTube Music's Moods & genres sections into card rows, using each tile's own colour
 * (darkened into a gradient so white text stays readable). Falls back to the built-in genre list
 * when nothing could be loaded, in which case tapping a card runs a search for its title.
 */
fun buildCategoryRows(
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
    // Top mood chips already cover "Moods & moments" and "For you", so keep only genre rows on Home.
    val genreSections = sections.filterNot { section ->
        val t = section.title.trim().lowercase()
        t == "for you" || t.contains("mood")
    }.ifEmpty {
        sections.filter { it.title.contains("genre", ignoreCase = true) }
    }
    var paletteIndex = 0
    return genreSections.map { section ->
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

val HomeHeaderExpandedHeight = 124.dp
/** How far down the artwork-tinted wash at the top of Home reaches. */
val HomeTopWashHeight = 380.dp

/** Smoothstep-eased stops so the gradient has no visible start/end edge (and less banding). */
fun easedWash(tint: Color, strength: Float): Array<Pair<Float, Color>> =
    Array(9) { i ->
        val t = i / 8f
        val eased = 1f - t * t * (3f - 2f * t)
        t to tint.copy(alpha = strength * eased)
    }

@Composable
fun HomeArtworkWash(
    artworkUrl: String?,
    tint: Color,
    strength: Float,
    heightDp: androidx.compose.ui.unit.Dp,
    scrolledPx: () -> Float,
    modifier: Modifier = Modifier,
    isLight: Boolean = false,
) {
    val fadeMask = remember {
        Brush.verticalGradient(
            colorStops = Array(9) { i ->
                val t = i / 8f
                t to Color.Black.copy(alpha = 1f - t * t * (3f - 2f * t))
            },
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp)
            .graphicsLayer {
                // Parallax at half the feed's speed, fading as the header collapses.
                val scrolled = scrolledPx()
                val h = size.height.coerceAtLeast(1f)
                translationY = -(scrolled * 0.5f).coerceAtMost(h)
                alpha = 1f - (scrolled / h).coerceIn(0f, 1f) * 0.7f
                compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
            }
            .drawWithContent {
                drawContent()
                // Fade the whole layer (blurred cover + tint) out toward the bottom.
                drawRect(brush = fadeMask, blendMode = androidx.compose.ui.graphics.BlendMode.DstIn)
            },
    ) {
        BlurredArtworkBackdrop(
            imageUrl = artworkUrl,
            alpha = if (isLight) 0.24f else 0.5f,
        )
        val washTint = tint
        val effectiveStrength = if (isLight) strength * 1.1f else strength * 1.15f
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(colorStops = easedWash(washTint, effectiveStrength))),
        )
    }
}
val HomeHeaderCollapsedHeight = 60.dp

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
fun HomeMotionHeader(
    progressProvider: () -> Float,
    hazeState: HazeState,
    selectedMood: HomeMood?,
    moodChips: List<HomeMood>,
    accountSession: com.kyawzinlinn.sonora.data.auth.YouTubeAuthSession? = null,
    onAccountClick: () -> Unit = {},
    onMoodSelected: (HomeMood?) -> Unit,
    onTitleClick: () -> Unit,
    onStatusBarStripMeasured: (Dp) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val hairline = MaterialTheme.colorScheme.outlineVariant
    // The glass covers the status bar too, fading progressively from full frosted blur at the
    // top to transparent at the bottom edge (iOS-style progressive blur).
    Column(
        modifier = modifier
            .fillMaxWidth()
            .sonoraTopBarGlass(
                hazeState = hazeState,
                scrollProgressProvider = progressProvider,
            )
            .padding(bottom = 12.dp),
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                // Measure the padded size (the whole status-bar strip), not the empty spacer inside it.
                .onSizeChanged { onStatusBarStripMeasured(with(density) { it.height.toDp() }) }
                .statusBarsPadding(),
        )
        HomeHeaderLayout(
            progressProvider = progressProvider,
            modifier = Modifier.padding(start = LocalNavRailStartPadding.current),
        ) {
            Text(
                text = stringResource(Res.string.home_title),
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
            run {
                val badgeLabel = when {
                    accountSession == null -> "Sign in"
                    accountSession.isPremium -> "Premium"
                    else -> accountSession.accountName.ifBlank { "Account" }
                }
                val isPrem = accountSession?.isPremium == true
                androidx.compose.material3.Surface(
                    onClick = onAccountClick,
                    shape = androidx.compose.foundation.shape.CircleShape,
                    color = if (isPrem) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f)
                    },
                    border = if (isPrem) {
                        BorderStroke(
                            width = 0.75.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        )
                    } else {
                        null
                    },
                    shadowElevation = if (isPrem) 2.dp else 0.dp,
                    modifier = Modifier.layoutId("home_account"),
                ) {
                    Layout(
                        content = {
                            if (accountSession != null) {
                                com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail(
                                    imageUrl = accountSession.avatarUrl,
                                    contentDescription = badgeLabel,
                                    size = 26.dp,
                                    shape = androidx.compose.foundation.shape.CircleShape,
                                    modifier = Modifier
                                        .layoutId("acct_avatar")
                                        .then(
                                            if (isPrem) {
                                                Modifier.border(
                                                    1.25.dp,
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                                    androidx.compose.foundation.shape.CircleShape,
                                                )
                                            } else {
                                                Modifier
                                            },
                                        ),
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .layoutId("acct_avatar")
                                        .size(26.dp)
                                        .clip(androidx.compose.foundation.shape.CircleShape)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = badgeLabel,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.layoutId("acct_label"),
                            ) {
                                if (isPrem) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                                Text(
                                    text = badgeLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isPrem) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                            }
                        },
                    ) { measurables, _ ->
                        val linear = progressProvider().coerceIn(0f, 1f)
                        val eased = linear * linear * (3f - 2f * linear)
                        val labelProgress = (1f - eased * 1.5f).coerceIn(0f, 1f)
                        val avatar = measurables.first { it.layoutId == "acct_avatar" }.measure(Constraints())
                        val label = measurables.first { it.layoutId == "acct_label" }.measure(Constraints())
                        val pad = 4.dp.roundToPx()
                        val gap = 6.dp.roundToPx()
                        val endPad = 11.dp.roundToPx()
                        val collapsedW = pad + avatar.width + pad
                        val expandedW = pad + avatar.width + gap + label.width + endPad
                        val w = androidx.compose.ui.util.lerp(
                            collapsedW.toFloat(),
                            expandedW.toFloat(),
                            labelProgress,
                        ).roundToInt()
                        val h = pad + avatar.height + pad
                        layout(w, h) {
                            avatar.place(pad, pad)
                            if (labelProgress > 0.01f) {
                                label.placeWithLayer(pad + avatar.width + gap, (h - label.height) / 2) {
                                    alpha = labelProgress
                                }
                            }
                        }
                    }
                }
            }
            Box(modifier = Modifier.layoutId("home_chips")) {
                MoodChipsRow(
                    selectedMood = selectedMood,
                    moodChips = moodChips,
                    onMoodSelected = onMoodSelected,
                )
            }
        }
    }
}

val HomeTitleExpandedSize = 36.sp
const val HomeTitleCollapsedScale = 22f / 36f

/** Lays out the title and the chips for the current scroll progress, entirely in the layout phase. */
@Composable
fun HomeHeaderLayout(
    progressProvider: () -> Float,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content = content, modifier = modifier.fillMaxWidth()) { measurables, constraints ->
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
        val accountMeasurable = measurables.firstOrNull { it.layoutId == "home_account" }
        val title = titleMeasurable.measure(Constraints())
        val account = accountMeasurable?.measure(Constraints())
        val scale = androidx.compose.ui.util.lerp(1f, HomeTitleCollapsedScale, eased)
        val scaledTitleWidth = title.width * scale

        // Chips start under the title and slide up beside it as the header collapses,
        // reserving room on the right for the account badge in the collapsed state.
        val chipsX = androidx.compose.ui.util.lerp(0f, marginStart + scaledTitleWidth + chipGap, eased).roundToInt()
        val accountReserve = account?.let { ((it.width + chipGap + marginStart) * eased).roundToInt() } ?: 0
        val chipsWidth = (width - chipsX - accountReserve).coerceAtLeast(0)
        val chips = chipsMeasurable.measure(Constraints(minWidth = chipsWidth, maxWidth = chipsWidth))

        val titleCenter = androidx.compose.ui.util.lerp(gap + title.height / 2f, height / 2f, eased)
        val chipsY = androidx.compose.ui.util.lerp(
            (gap + title.height + gap).toFloat(),
            (height - chips.height) / 2f,
            eased,
        )
        val accountY = androidx.compose.ui.util.lerp(
            titleCenter - (account?.height ?: 0) / 2f,
            (height - (account?.height ?: 0)) / 2f,
            eased,
        ).roundToInt()

        layout(width, height) {
            title.placeWithLayer(marginStart, (titleCenter - title.height / 2f).roundToInt()) {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
            account?.placeRelative(
                x = (width - marginStart - account.width).coerceAtLeast(0),
                y = accountY,
            )
            chips.place(chipsX, chipsY.roundToInt())
        }
    }
}

/** Mood chips (All + YouTube Music moods); keeps the selected chip in view. */
@Composable
fun MoodChipsRow(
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
        modifier = Modifier.horizontalFadingEdge(
            listState = chipsState,
            startEdgeLength = 16.dp,
            endEdgeLength = 28.dp,
        ),
    ) {
        item(key = "mood_all", contentType = "mood_chip") {
            SonoraPillTab(
                selected = selectedMood == null,
                onClick = { onMoodSelected(null) },
                label = stringResource(Res.string.home_mood_all),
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
