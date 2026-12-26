package com.kyawzinlinn.sonora.feature.detail

import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_back
import com.kyawzinlinn.sonora.core.designsystem.resources.action_play_all
import com.kyawzinlinn.sonora.core.designsystem.resources.action_retry
import com.kyawzinlinn.sonora.core.designsystem.resources.action_see_all
import com.kyawzinlinn.sonora.core.designsystem.resources.action_show_less
import com.kyawzinlinn.sonora.core.designsystem.resources.action_show_more
import com.kyawzinlinn.sonora.core.designsystem.resources.action_shuffle
import com.kyawzinlinn.sonora.core.designsystem.resources.artist_about
import com.kyawzinlinn.sonora.core.designsystem.resources.artist_albums
import com.kyawzinlinn.sonora.core.designsystem.resources.artist_follow
import com.kyawzinlinn.sonora.core.designsystem.resources.artist_following
import com.kyawzinlinn.sonora.core.designsystem.resources.artist_radio
import com.kyawzinlinn.sonora.core.designsystem.resources.artist_singles
import com.kyawzinlinn.sonora.core.designsystem.resources.artist_top_songs
import com.kyawzinlinn.sonora.core.designsystem.resources.search_section_artists
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.font.FontWeight
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.kyawzinlinn.sonora.core.designsystem.component.TrackRow
import com.kyawzinlinn.sonora.core.designsystem.component.horizontalFadingEdge
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.feature.home.PlaylistCarouselCard
import com.kyawzinlinn.sonora.feature.player.formatDurationMs
import com.kyawzinlinn.sonora.ui.components.LocalNavRailStartPadding
import com.kyawzinlinn.sonora.ui.components.TrackOverflowMenuButton
import androidx.compose.animation.animateContentSize
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.style.TextOverflow
import com.kyawzinlinn.sonora.domain.repository.HomeShelf
import com.kyawzinlinn.sonora.ui.components.browseSectionItems
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.takeOrElse
import com.kyawzinlinn.sonora.feature.player.contrastingContentColor
import com.kyawzinlinn.sonora.ui.components.contentColumn
import com.kyawzinlinn.sonora.ui.components.carouselColumn
import com.kyawzinlinn.sonora.ui.components.carouselPadding
import com.kyawzinlinn.sonora.ui.components.adaptiveTrackItems
import com.kyawzinlinn.sonora.ui.components.rememberTrackColumns
import com.kyawzinlinn.sonora.ui.motion.rememberArtworkHandoff
import androidx.compose.material.icons.rounded.Radio

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistDetailScreen(
    currentPlayingTrackId: String?,
    onBackClick: () -> Unit,
    onPlaylistClick: (String) -> Unit,
    onArtistClick: (String) -> Unit = {},
    onSeeAllClick: (HomeShelf) -> Unit = {},
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ArtistDetailViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedSongIds.collectAsStateWithLifecycle()
    val downloadedIds by viewModel.downloadedSongIds.collectAsStateWithLifecycle()
    val isFavoriteArtist by viewModel.isFavoriteArtist.collectAsStateWithLifecycle()
    val playbackMessage by viewModel.playbackMessage.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()

    LaunchedEffect(playbackMessage) {
        val msg = playbackMessage
        if (msg != null) {
            onShowMessage(msg)
            viewModel.clearPlaybackMessage()
        }
    }

    // Photo handed over by the artist circle that opened this page (shared-element transition).
    val handoff = rememberArtworkHandoff(viewModel.artistId)
    val contentArtworkUrl = (uiState as? ArtistDetailUiState.Content)?.detail?.artworkUrl
        ?: handoff?.artworkUrl

    DetailAtmosphericBackdrop(
        artworkUrl = contentArtworkUrl,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = LocalNavRailStartPadding.current),
        ) {
            if (uiState !is ArtistDetailUiState.Content && (handoff == null || uiState is ArtistDetailUiState.Error)) {
                TopAppBar(
                    title = { },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                    ),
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
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                AnimatedContent(
                    targetState = uiState,
                    transitionSpec = {
                        fadeIn(tween(SonoraMotion.MEDIUM_DURATION_MS)) togetherWith
                            fadeOut(tween(SonoraMotion.FAST_DURATION_MS))
                    },
                    // Animate only between Loading / Content / Error, so a refresh doesn't
                    // cross-fade the page or reset the scroll position.
                    // With a handoff, Loading → Content keeps the same header in place (no
                    // cross-fade), so the shared photo never has two targets.
                    contentKey = { if (handoff != null && it !is ArtistDetailUiState.Error) "page" else it::class },
                    label = "artistDetailTransition",
                ) { state ->
                    when (state) {
                        ArtistDetailUiState.Loading -> if (handoff != null) {
                            DetailHandoffLoading(
                                handoff = handoff,
                                artworkShape = CircleShape,
                                artworkSize = 184.dp,
                                onBackClick = onBackClick,
                                useTwoPane = false,
                                heroStyle = true,
                            )
                        } else {
                            DetailLoadingSkeleton(circularArtwork = true)
                        }
                        is ArtistDetailUiState.Error -> ErrorState(
                            title = stringResource(Res.string.search_section_artists),
                            message = state.message,
                            retryLabel = stringResource(Res.string.action_retry),
                            onRetry = viewModel::load,
                        )
                        is ArtistDetailUiState.Content -> {
                            val detail = state.detail
                            var showAllTopSongs by rememberSaveable(detail.id) { mutableStateOf(false) }
                            var showTikTokBrowser by rememberSaveable(detail.id) { mutableStateOf(false) }
                            val isTikTokCreator = detail.id.startsWith("tiktok_user:")
                            val aboutText = detail.description
                            val formattedSubscribers = detail.subscriberCount?.let {
                                if (it.contains("subscriber", ignoreCase = true) ||
                                    it.contains("follower", ignoreCase = true)
                                ) {
                                    it
                                } else {
                                    "$it subscribers"
                                }
                            }
                            val releaseSummary = listOfNotNull(
                                detail.albums.size.takeIf { it > 0 }?.let { "$it albums" },
                                detail.singles.size.takeIf { it > 0 }?.let { "$it singles" },
                            ).joinToString(" · ").takeIf { it.isNotEmpty() }
                            val stats = listOfNotNull(
                                detail.channelHandle,
                                detail.monthlyListeners,
                                formattedSubscribers,
                                detail.totalViews,
                                releaseSummary,
                            )
                            val headerSubtitle = listOfNotNull(
                                detail.channelHandle,
                                detail.monthlyListeners,
                                formattedSubscribers,
                                detail.totalViews,
                            ).joinToString(" · ").takeIf { it.isNotEmpty() }
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val trackColumns = rememberTrackColumns()
                                // Even number with two columns so the grid has no gap.
                                val topSongsPreview = if (trackColumns > 1) 6 else 5
                                val latestRelease = remember(detail.singles, detail.albums) {
                                    (detail.singles + detail.albums).firstOrNull {
                                        val sub = it.subtitle.orEmpty()
                                        sub.contains("Single", ignoreCase = true) ||
                                            sub.contains("Album", ignoreCase = true) ||
                                            sub.contains("EP", ignoreCase = true)
                                    } ?: detail.singles.firstOrNull() ?: detail.albums.firstOrNull()
                                }
                                val listBody: LazyListScope.() -> Unit = {
                                if (latestRelease != null) {
                                    item(key = "latest_release_spotlight") {
                                        Box(
                                            modifier = Modifier
                                                .contentColumn()
                                                .fillMaxWidth()
                                                .padding(horizontal = SonoraSpacing.md)
                                                .padding(bottom = SonoraSpacing.md),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            LatestReleaseSpotlightCard(
                                                release = latestRelease,
                                                onClick = { onPlaylistClick(latestRelease.id) },
                                                modifier = Modifier.widthIn(max = 480.dp),
                                            )
                                        }
                                    }
                                }
                                if (isTikTokCreator && supportsTikTokProfileBrowser) {
                                    item(key = "tiktok_load_videos") {
                                        Box(
                                            modifier = Modifier
                                                .contentColumn()
                                                .padding(bottom = SonoraSpacing.md),
                                        ) {
                                            androidx.compose.material3.FilledTonalButton(
                                                onClick = { showTikTokBrowser = true },
                                            ) {
                                                Text(
                                                    if (detail.topSongs.isEmpty()) {
                                                        "Load videos from TikTok"
                                                    } else {
                                                        "Load more from TikTok"
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                                if (detail.topSongs.isNotEmpty()) {
                                    item(key = "top_songs_header") {
                                        val allSongsId = detail.allSongsPlaylistId
                                        SectionHeader(
                                            title = stringResource(Res.string.artist_top_songs),
                                            actionLabel = if (allSongsId != null) stringResource(Res.string.action_see_all) else null,
                                            onActionClick = allSongsId?.let { id -> { onPlaylistClick(id) } },
                                            modifier = Modifier.contentColumn(),
                                        )
                                    }
                                    adaptiveTrackItems(
                                        songs = if (showAllTopSongs) detail.topSongs else detail.topSongs.take(topSongsPreview),
                                        keyPrefix = "top_song",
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
                                                    onGoToAlbum = onPlaylistClick,
                                                )
                                            }
                                        }
                                    }
                                    if (detail.topSongs.size > topSongsPreview) {
                                        item(key = "top_songs_toggle") {
                                            Box(modifier = Modifier.contentColumn()) {
                                                TextButton(
                                                    onClick = { showAllTopSongs = !showAllTopSongs },
                                                    modifier = Modifier.padding(horizontal = SonoraSpacing.xs),
                                                ) {
                                                    Text(
                                                        stringResource(
                                                            if (showAllTopSongs) Res.string.action_show_less else Res.string.action_show_more,
                                                        ),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    item(key = "top_songs_spacer") {
                                        Spacer(modifier = Modifier.height(SonoraSpacing.lg))
                                    }
                                }

                                if (detail.sections.isNotEmpty()) {
                                    // YouTube Music's own shelves: Albums, Singles, Videos, Featured on,
                                    // Fans might also like, Playlists…
                                    browseSectionItems(
                                        sections = detail.sections,
                                        keyPrefix = "artist_section",
                                        currentPlayingTrackId = currentPlayingTrackId,
                                        onPlaylistClick = onPlaylistClick,
                                        onArtistClick = onArtistClick,
                                        onSongClick = viewModel::playSongInList,
                                        onSeeAllClick = onSeeAllClick,
                                    )
                                } else {
                                    if (detail.albums.isNotEmpty()) {
                                        item(key = "albums_header") {
                                            SectionHeader(title = stringResource(Res.string.artist_albums), modifier = Modifier.contentColumn())
                                        }
                                        item(key = "albums_row") {
                                            val rowState = rememberLazyListState()
                                            LazyRow(
                                                state = rowState,
                                                modifier = Modifier
                                                    .carouselColumn()
                                                    .horizontalFadingEdge(rowState),
                                                contentPadding = carouselPadding(),
                                                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                                            ) {
                                                items(detail.albums.size, key = { detail.albums[it].id }, contentType = { "album" }) { index ->
                                                    val album = detail.albums[index]
                                                    SonoraAnimatedListItem(
                                                        index = index,
                                                        modifier = Modifier.animateItem(),
                                                    ) {
                                                        PlaylistCarouselCard(
                                                            playlist = album,
                                                            onClick = { onPlaylistClick(album.id) },
                                                            sharedKey = "pl:albums:${album.id}",
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (detail.singles.isNotEmpty()) {
                                        item(key = "singles_header") {
                                            SectionHeader(title = stringResource(Res.string.artist_singles), modifier = Modifier.contentColumn())
                                        }
                                        item(key = "singles_row") {
                                            val rowState = rememberLazyListState()
                                            LazyRow(
                                                state = rowState,
                                                modifier = Modifier
                                                    .carouselColumn()
                                                    .horizontalFadingEdge(rowState),
                                                contentPadding = carouselPadding(),
                                                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                                            ) {
                                                items(detail.singles.size, key = { detail.singles[it].id }, contentType = { "single" }) { index ->
                                                    val single = detail.singles[index]
                                                    SonoraAnimatedListItem(
                                                        index = index,
                                                        modifier = Modifier.animateItem(),
                                                    ) {
                                                        PlaylistCarouselCard(
                                                            playlist = single,
                                                            onClick = { onPlaylistClick(single.id) },
                                                            sharedKey = "pl:singles:${single.id}",
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (aboutText != null || stats.isNotEmpty()) {
                                    item(key = "artist_about") {
                                        ArtistAboutSection(description = aboutText, stats = stats)
                                    }
                                }
                                }
                                DetailMotionScaffold(
                                    title = detail.name,
                                    artworkUrl = detail.artworkUrl,
                                    artworkShape = CircleShape,
                                    artworkSize = 184.dp,
                                    sharedKey = handoff?.key,
                                    subtitle = headerSubtitle,
                                    onBackClick = onBackClick,
                                    isRefreshing = isRefreshing,
                                    onRefresh = viewModel::refresh,
                                    heroStyle = true,
                                    actionsContent = { progress ->
                                        ArtistHeaderActions(
                                            collapsed = progress > 0.6f,
                                            isFollowing = isFavoriteArtist,
                                            canPlay = detail.topSongs.isNotEmpty(),
                                            onPlay = { viewModel.playTopSongs(shuffled = false) },
                                            onShuffle = { viewModel.playTopSongs(shuffled = true) },
                                            onRadio = viewModel::startArtistRadio,
                                            onToggleFollow = viewModel::toggleFavoriteArtist,
                                        )
                                    },
                                ) { listBody() }
                            }
                            if (showTikTokBrowser) {
                                TikTokProfileBrowserDialog(
                                    handle = detail.channelHandle ?: detail.id.removePrefix("tiktok_user:"),
                                    artistName = detail.name,
                                    artistId = detail.id,
                                    onVideosCaptured = { videos ->
                                        showTikTokBrowser = false
                                        viewModel.applyTikTokVideos(videos)
                                    },
                                    onDismiss = { showTikTokBrowser = false },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LatestReleaseSpotlightCard(
    release: com.kyawzinlinn.sonora.domain.model.PlaylistSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = SonoraShapes.large,
        color = Color.White.copy(alpha = 0.07f),
        border = androidx.compose.foundation.BorderStroke(
            width = 0.75.dp,
            color = Color.White.copy(alpha = 0.12f),
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(SonoraSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
        ) {
            ArtworkThumbnail(
                imageUrl = release.artworkUrl,
                contentDescription = release.title,
                size = 72.dp,
                shape = SonoraShapes.medium,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = "LATEST RELEASE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = LocalDetailAccentColor.current.takeIf { it != Color.Unspecified }
                        ?: MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = release.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                release.subtitle?.takeIf { it.isNotBlank() }?.let { sub ->
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ArtistAboutSection(
    description: String?,
    stats: List<String>,
) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .contentColumn()
            .fillMaxWidth(),
    ) {
        SectionHeader(title = stringResource(Res.string.artist_about))
        Surface(
            shape = SonoraShapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.45f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.md)
                .padding(bottom = SonoraSpacing.lg),
        ) {
            Column(
                modifier = Modifier.padding(SonoraSpacing.md),
                verticalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
            ) {
                if (stats.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                    ) {
                        stats.forEach { stat ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f),
                            ) {
                                Text(
                                    text = stat,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
                if (description != null) {
                    val canExpand = description.length > 140 || description.count { it == '\n' } >= 3
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (expanded || !canExpand) Int.MAX_VALUE else 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.animateContentSize(),
                    )
                    if (canExpand) {
                        TextButton(
                            onClick = { expanded = !expanded },
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Text(stringResource(if (expanded) Res.string.action_show_less else Res.string.action_show_more))
                        }
                    }
                }
            }
        }
    }
}

/** Play (in the artwork's colour), Shuffle and Follow; compact icons once the header collapses. */
@Composable
private fun ArtistHeaderActions(
    collapsed: Boolean,
    isFollowing: Boolean,
    canPlay: Boolean,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onToggleFollow: () -> Unit,
    onRadio: () -> Unit = {},
) {
    val accent = LocalDetailAccentColor.current.takeOrElse { MaterialTheme.colorScheme.primary }
    val onAccent = contrastingContentColor(accent)
    val followIcon = if (isFollowing) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder
    val followLabel = stringResource(if (isFollowing) Res.string.artist_following else Res.string.artist_follow)

    if (collapsed) {
        Row(horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xxs)) {
            // Same circle as Play, as a translucent wash of the artwork colour, so the pair reads as
            // one set on the header instead of a bare icon next to a filled button.
            FilledIconButton(
                onClick = onToggleFollow,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = accent.copy(alpha = 0.22f),
                    contentColor = if (isFollowing) accent else MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                Icon(imageVector = followIcon, contentDescription = followLabel)
            }
            FilledIconButton(
                onClick = onPlay,
                enabled = canPlay,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = accent, contentColor = onAccent),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(Res.string.action_play_all))
            }
        }
        return
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(
            onClick = onToggleFollow,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
        ) {
            Icon(
                imageVector = followIcon,
                contentDescription = null,
                tint = if (isFollowing) accent else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = followLabel,
                modifier = Modifier.padding(start = SonoraSpacing.xxs),
            )
        }
        // Artist radio: endless mix starting from the artist's top song.
        FilledTonalIconButton(
            onClick = onRadio,
            enabled = canPlay,
            modifier = Modifier.size(44.dp),
        ) {
            Icon(Icons.Rounded.Radio, contentDescription = stringResource(Res.string.artist_radio))
        }
        FilledTonalIconButton(
            onClick = onShuffle,
            enabled = canPlay,
            modifier = Modifier.size(44.dp),
        ) {
            Icon(Icons.Rounded.Shuffle, contentDescription = stringResource(Res.string.action_shuffle))
        }
        FilledIconButton(
            onClick = onPlay,
            enabled = canPlay,
            colors = IconButtonDefaults.filledIconButtonColors(containerColor = accent, contentColor = onAccent),
            modifier = Modifier.size(52.dp),
        ) {
            Icon(
                Icons.Rounded.PlayArrow,
                contentDescription = stringResource(Res.string.action_play_all),
                modifier = Modifier.size(30.dp),
            )
        }
    }
}
