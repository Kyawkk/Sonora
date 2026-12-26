package com.kyawzinlinn.sonora.feature.home

import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_see_all
import com.kyawzinlinn.sonora.core.designsystem.resources.home_favorite_artists
import com.kyawzinlinn.sonora.core.designsystem.resources.home_live_radio
import com.kyawzinlinn.sonora.core.designsystem.resources.home_mood_empty
import com.kyawzinlinn.sonora.core.designsystem.resources.home_recommended_songs
import com.kyawzinlinn.sonora.core.designsystem.resources.home_suggested_playlists
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import com.kyawzinlinn.sonora.core.designsystem.component.horizontalFadingEdge
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.component.EmptyState
import com.kyawzinlinn.sonora.core.designsystem.component.ErrorState
import com.kyawzinlinn.sonora.core.designsystem.component.GenreCategory
import com.kyawzinlinn.sonora.core.designsystem.component.GenreCategoryCard
import com.kyawzinlinn.sonora.core.designsystem.component.HomeLoadingSkeleton
import com.kyawzinlinn.sonora.core.designsystem.component.SectionHeader
import com.kyawzinlinn.sonora.core.designsystem.component.ShimmerBox
import com.kyawzinlinn.sonora.core.designsystem.component.SkeletonTrackRow
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraAnimatedListItem
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraGenreCategories
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraPillTab
import com.kyawzinlinn.sonora.core.designsystem.component.TrackRow
import com.kyawzinlinn.sonora.core.designsystem.component.rememberShimmerProgress
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraIconSize
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraTheme
import com.kyawzinlinn.sonora.domain.model.PlaylistSummary
import com.kyawzinlinn.sonora.domain.model.RadioStation
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.BrowseCategorySection
import com.kyawzinlinn.sonora.domain.repository.FavoriteArtist
import com.kyawzinlinn.sonora.domain.repository.HomeShelf
import com.kyawzinlinn.sonora.feature.player.formatDurationMs
import com.kyawzinlinn.sonora.feature.player.rememberArtworkAccentColor
import com.kyawzinlinn.sonora.feature.radio.RadioStationTile
import com.kyawzinlinn.sonora.ui.components.BlurredArtworkBackdrop
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import com.kyawzinlinn.sonora.ui.components.LocalNavRailStartPadding
import com.kyawzinlinn.sonora.ui.components.TrackOverflowMenuButton
import com.kyawzinlinn.sonora.ui.components.sonoraFrostedGlass
import com.kyawzinlinn.sonora.core.designsystem.theme.sonoraClickable
import com.kyawzinlinn.sonora.ui.motion.LocalArtworkHandoff
import com.kyawzinlinn.sonora.ui.motion.PendingArtwork
import com.kyawzinlinn.sonora.ui.motion.rememberSharedArtworkClick
import com.kyawzinlinn.sonora.ui.motion.sharedArtwork
import com.kyawzinlinn.sonora.ui.motion.sharedTitle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/*
 * The sections of the Home feed, each added to the LazyColumn by [HomeContent]. List keys and
 * content types are unchanged, so scroll position and item animations behave as before.
 */

/** What every song row on Home needs: which song is playing, liked and downloaded state, and the actions. */
@Immutable
class HomeTrackRowState(
    val currentPlayingTrackId: String?,
    val likedSongIds: Set<String>,
    val downloadedSongIds: Set<String>,
    val onSongClick: (SongItem) -> Unit,
    val onToggleLike: (SongItem) -> Unit,
    val onDownloadSong: (SongItem) -> Unit,
    val onAddToQueue: (SongItem) -> Unit,
    val onArtistClick: (String) -> Unit,
    val onPlaylistClick: (String) -> Unit,
)

/** A song row with its ⋮ menu, used by the mood, shelf and recommended lists. */
@Composable
fun HomeSongRow(
    song: SongItem,
    tracks: HomeTrackRowState,
    modifier: Modifier = Modifier,
) {
    val isDownloaded = song.id in tracks.downloadedSongIds
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackRow(
            title = song.title,
            artist = song.artist,
            artworkUrl = song.artworkUrl,
            durationText = song.durationMs.takeIf { it > 0L }?.let(::formatDurationMs),
            isPlaying = song.id == tracks.currentPlayingTrackId,
            isDownloaded = isDownloaded,
            onClick = { tracks.onSongClick(song) },
            modifier = Modifier.weight(1f),
        )
        TrackOverflowMenuButton(
            song = song,
            isLiked = song.id in tracks.likedSongIds,
            isDownloaded = isDownloaded,
            onToggleLike = { tracks.onToggleLike(song) },
            onDownloadClick = { tracks.onDownloadSong(song) },
            onAddToQueueClick = { tracks.onAddToQueue(song) },
            onGoToArtist = tracks.onArtistClick,
            onGoToAlbum = tracks.onPlaylistClick,
        )
    }
}

/** The selected mood's songs and playlists (empty when no mood is chosen). */
fun LazyListScope.homeMoodSection(
    selectedMood: HomeMood?,
    isMoodLoading: Boolean,
    moodSongs: List<SongItem>,
    moodPlaylists: List<PlaylistSummary>,
    tracks: HomeTrackRowState,
    onSeeAllClick: (HomeShelf) -> Unit,
    hasSections: Boolean = false,
) {
    val onPlaylistClick = tracks.onPlaylistClick
    if (selectedMood == null || hasSections) return
    item(key = "mood_section", contentType = "mood_section") {
        AnimatedContent(
            targetState = MoodSectionState(
                selectedMood,
                isMoodLoading,
                moodSongs,
                moodPlaylists,
            ),
            transitionSpec = {
                fadeIn(tween(200)) togetherWith fadeOut(tween(150))
            },
            modifier = Modifier.animateItem(
                fadeInSpec = tween(220),
                fadeOutSpec = tween(150),
                placementSpec = tween(240),
            ),
            label = "homeMoodTransition",
        ) { (activeMood, loading, moodTracks, playlists) ->
            if (activeMood != null) {
                val canSeeAll = moodTracks.size > 9 || !activeMood.browseId.isNullOrBlank()
                Column(modifier = Modifier.fillMaxWidth()) {
                    SectionHeader(
                        title = activeMood.title,
                        actionLabel = if (canSeeAll) stringResource(Res.string.action_see_all) else null,
                        onActionClick = if (canSeeAll) {
                            {
                                onSeeAllClick(
                                    HomeShelf(
                                        id = activeMood.key,
                                        title = activeMood.title,
                                        browseId = activeMood.browseId,
                                        browseParams = activeMood.params,
                                        songs = moodTracks,
                                        playlists = playlists,
                                    ),
                                )
                            }
                        } else {
                            null
                        },
                        modifier = Modifier.padding(start = LocalNavRailStartPadding.current),
                    )
                    if (loading && moodTracks.isEmpty() && playlists.isEmpty()) {
                        MoodLoadingSkeleton()
                        Spacer(modifier = Modifier.height(SonoraSpacing.md))
                    } else if (moodTracks.isNotEmpty()) {
                        val previewSongs = moodTracks.take(12)
                        val rowCount = previewSongs.size.coerceIn(1, 3)
                        val gridHeight = (rowCount * 68).dp
                        val gridState = rememberLazyGridState()
                        LazyHorizontalGrid(
                            state = gridState,
                            rows = GridCells.Fixed(rowCount),
                            contentPadding = PaddingValues(start = LocalNavRailStartPadding.current + SonoraSpacing.md, end = SonoraSpacing.md),
                            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xxs),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(gridHeight)
                                .horizontalFadingEdge(gridState),
                        ) {
                            gridItemsIndexed(
                                items = previewSongs,
                                key = { _, it -> "mood_song_${it.id}" },
                                contentType = { _, _ -> "grid_track_row" },
                            ) { index, song ->
                                SonoraAnimatedListItem(
                                    index = index / rowCount,
                                    modifier = Modifier.animateItem(),
                                ) {
                                    HomeSongRow(song = song, tracks = tracks, modifier = Modifier.width(316.dp))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(SonoraSpacing.md))
                    }
                    if (playlists.isNotEmpty()) {
                        val rowState = rememberLazyListState()
                        LazyRow(
                            state = rowState,
                            modifier = Modifier.horizontalFadingEdge(rowState),
                            contentPadding = PaddingValues(start = LocalNavRailStartPadding.current + SonoraSpacing.md, end = SonoraSpacing.md),
                            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                        ) {
                            itemsIndexed(
                                items = playlists,
                                key = { _, it -> "mood_pl_${it.id}" },
                                contentType = { _, _ -> "playlist_card" },
                            ) { index, playlist ->
                                SonoraAnimatedListItem(
                                    index = index,
                                    modifier = Modifier.animateItem(),
                                ) {
                                    PlaylistCarouselCard(
                                        playlist = playlist,
                                        onClick = { onPlaylistClick(playlist.id) },
                                        sharedKey = "pl:mood:${playlist.id}",
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(SonoraSpacing.md))
                    }
                    if (!loading && moodTracks.isEmpty() && playlists.isEmpty()) {
                        Text(
                            text = stringResource(Res.string.home_mood_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(
                                start = LocalNavRailStartPadding.current + SonoraSpacing.md,
                                end = SonoraSpacing.md,
                                top = SonoraSpacing.sm,
                                bottom = SonoraSpacing.sm,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodLoadingSkeleton() {
    val progress = rememberShimmerProgress()
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val songColumns = when {
            maxWidth >= 1000.dp -> 3
            maxWidth >= 640.dp -> 2
            else -> 1
        }
        val cardCount = ((maxWidth.value / 156f).toInt() + 1).coerceIn(3, 8)
        Column(modifier = Modifier.fillMaxWidth()) {
            // Track grid skeleton matching LazyHorizontalGrid
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        start = LocalNavRailStartPadding.current + SonoraSpacing.md,
                        end = SonoraSpacing.md,
                    ),
                verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
            ) {
                repeat(3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                    ) {
                        repeat(songColumns) {
                            SkeletonTrackRow(
                                progress = progress,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(SonoraSpacing.lg))

            // Two playlist/album shelf skeletons
            repeat(2) { sectionIndex ->
                ShimmerBox(
                    progress = progress,
                    shape = SonoraShapes.small,
                    modifier = Modifier
                        .padding(
                            start = LocalNavRailStartPadding.current + SonoraSpacing.md,
                            end = SonoraSpacing.md,
                        )
                        .width(if (sectionIndex == 0) 150.dp else 180.dp)
                        .height(22.dp),
                )
                Spacer(modifier = Modifier.height(SonoraSpacing.sm))
                val rowState = rememberLazyListState()
                LazyRow(
                    state = rowState,
                    userScrollEnabled = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalFadingEdge(rowState),
                    contentPadding = PaddingValues(start = LocalNavRailStartPadding.current + SonoraSpacing.md, end = SonoraSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                ) {
                    items(cardCount) {
                        Column(modifier = Modifier.width(144.dp)) {
                            ShimmerBox(
                                progress = progress,
                                shape = SonoraShapes.medium,
                                modifier = Modifier.size(144.dp),
                            )
                            Spacer(modifier = Modifier.height(SonoraSpacing.xs))
                            ShimmerBox(
                                progress = progress,
                                shape = SonoraShapes.small,
                                modifier = Modifier
                                    .fillMaxWidth(0.8f)
                                    .height(14.dp),
                            )
                            Spacer(modifier = Modifier.height(SonoraSpacing.xxs))
                            ShimmerBox(
                                progress = progress,
                                shape = SonoraShapes.small,
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(11.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(SonoraSpacing.lg))
            }
        }
    }
}

/** Live radio stations row, or a banner into the radio screen when there are none. */
fun LazyListScope.homeRadioSection(
    radioStations: List<RadioStation>?,
    currentPlayingTrackId: String?,
    onRadioClick: () -> Unit,
    onStationClick: (RadioStation) -> Unit,
) {
    if (radioStations != null && radioStations.isEmpty()) {
        item(key = "radio_banner", contentType = "radio_banner") {
            RadioQuickCard(
                onClick = onRadioClick,
                modifier = Modifier
                    .padding(start = LocalNavRailStartPadding.current)
                    .widthIn(max = SonoraSpacing.contentMaxWidth)
                    .padding(horizontal = SonoraSpacing.md),
            )
            Spacer(modifier = Modifier.height(SonoraSpacing.md))
        }
    } else {
        // Live radio: station logos you can start with one tap; "See all" opens the radio screen.
        item(key = "radio_hdr", contentType = "section_header") {
            SectionHeader(
                title = stringResource(Res.string.home_live_radio),
                actionLabel = stringResource(Res.string.action_see_all),
                onActionClick = onRadioClick,
                modifier = Modifier.padding(start = LocalNavRailStartPadding.current),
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
                        modifier = Modifier
                            .padding(start = LocalNavRailStartPadding.current + SonoraSpacing.md, end = SonoraSpacing.md),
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
                    val rowState = rememberLazyListState()
                    LazyRow(
                        state = rowState,
                        modifier = Modifier.horizontalFadingEdge(rowState),
                        contentPadding = PaddingValues(start = LocalNavRailStartPadding.current + SonoraSpacing.md, end = SonoraSpacing.md),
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
}

/** Browse rows: genres and moods from YouTube Music, or the built-in list. */
fun LazyListScope.homeBrowseSection(
    categoryRows: List<HomeCategoryRow>,
    onGenreClick: (title: String, browseId: String?, params: String?) -> Unit,
) {
    categoryRows.forEachIndexed { rowIndex, row ->
        item(key = "browse_hdr_$rowIndex", contentType = "section_header") {
            SectionHeader(title = row.title, modifier = Modifier.padding(start = LocalNavRailStartPadding.current))
        }
        item(key = "browse_row_$rowIndex", contentType = "genre_carousel") {
            val rowState = rememberLazyListState()
            LazyRow(
                state = rowState,
                modifier = Modifier.horizontalFadingEdge(rowState),
                contentPadding = PaddingValues(start = LocalNavRailStartPadding.current + SonoraSpacing.md, end = SonoraSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
            ) {
                itemsIndexed(
                    items = row.cards,
                    key = { _, it -> "browse_${rowIndex}_${it.category.title}" },
                    contentType = { _, _ -> "genre_card" },
                ) { index, card ->
                    SonoraAnimatedListItem(
                        index = index,
                        modifier = Modifier.animateItem(),
                    ) {
                        GenreCategoryCard(
                            category = card.category,
                            onClick = { onGenreClick(card.category.title, card.browseId, card.params) },
                            modifier = Modifier.width(164.dp),
                            height = 76.dp,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(SonoraSpacing.md))
        }
    }
}

/** Followed artists as round avatars. */
fun LazyListScope.homeFavoriteArtistsSection(
    favoriteArtists: List<FavoriteArtist>,
    onArtistClick: (String) -> Unit,
    keyPrefix: String = "fav_artists",
    title: String? = null,
) {
    item(key = "${keyPrefix}_hdr", contentType = "section_header") {
        SectionHeader(title = title ?: stringResource(Res.string.home_favorite_artists), modifier = Modifier.padding(start = LocalNavRailStartPadding.current))
    }
    item(key = "${keyPrefix}_row", contentType = "artist_carousel") {
        val rowState = rememberLazyListState()
        LazyRow(
            state = rowState,
            modifier = Modifier.horizontalFadingEdge(rowState),
            contentPadding = PaddingValues(start = LocalNavRailStartPadding.current + SonoraSpacing.md, end = SonoraSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
        ) {
            itemsIndexed(
                items = favoriteArtists,
                key = { _, it -> "${keyPrefix}_${it.id}" },
                contentType = { _, _ -> "favorite_artist_card" },
            ) { index, artist ->
                SonoraAnimatedListItem(
                    index = index,
                    modifier = Modifier.animateItem(),
                ) {
                    val sharedKey = "ar:$keyPrefix:${artist.id}"
                    val handleClick = rememberSharedArtworkClick(
                        targetId = artist.id,
                        sharedKey = sharedKey,
                        artworkUrl = artist.artworkUrl,
                        title = artist.name,
                        onClick = { onArtistClick(artist.id) },
                    )
                    Column(
                        modifier = Modifier
                            .width(88.dp)
                            .clip(SonoraShapes.medium)
                            .sonoraClickable(pressedScale = 0.96f, onClick = handleClick)
                            .padding(vertical = SonoraSpacing.xxs),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ArtworkThumbnail(
                            imageUrl = artist.artworkUrl,
                            contentDescription = artist.name,
                            size = 76.dp,
                            shape = CircleShape,
                            modifier = Modifier.sharedArtwork(sharedKey, CircleShape),
                        )
                        Spacer(modifier = Modifier.height(SonoraSpacing.xs))
                        Text(
                            text = artist.name,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.sharedTitle(sharedKey),
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(SonoraSpacing.md))
    }
}

/** A titled row of song cards ("Recently played", "Because you listened to…"). */
fun LazyListScope.homeSongCarouselSection(
    headerKey: String,
    rowKey: String,
    itemKeyPrefix: String,
    title: @Composable () -> String,
    songs: List<SongItem>,
    currentPlayingTrackId: String?,
    onSongClick: (SongItem) -> Unit,
) {
    item(key = headerKey, contentType = "section_header") {
        SectionHeader(title = title(), modifier = Modifier.padding(start = LocalNavRailStartPadding.current))
    }
    item(key = rowKey, contentType = "recent_carousel") {
        val rowState = rememberLazyListState()
        LazyRow(
            state = rowState,
            modifier = Modifier.horizontalFadingEdge(rowState),
            contentPadding = PaddingValues(start = LocalNavRailStartPadding.current + SonoraSpacing.md, end = SonoraSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
        ) {
            itemsIndexed(
                items = songs,
                key = { _, it -> "${itemKeyPrefix}_${it.id}" },
                contentType = { _, _ -> "recent_song_card" },
            ) { index, song ->
                SonoraAnimatedListItem(
                    index = index,
                    modifier = Modifier.animateItem(),
                ) {
                    SongCarouselCard(
                        song = song,
                        isCurrent = song.id == currentPlayingTrackId,
                        onClick = { onSongClick(song) },
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(SonoraSpacing.md))
    }
}

/** YouTube Music's home shelves: playlist rows and song grids. */
fun LazyListScope.homeShelvesSection(
    shelves: List<HomeShelf>,
    tracks: HomeTrackRowState,
    onSeeAllClick: (HomeShelf) -> Unit,
) {
    val onPlaylistClick = tracks.onPlaylistClick
    shelves.forEach { shelf ->
        if (shelf.playlists.isNotEmpty()) {
            item(key = "${shelf.id}_pl_hdr", contentType = "section_header") {
                SectionHeader(
                    title = shelf.title,
                    actionLabel = if (!shelf.browseId.isNullOrBlank() || shelf.playlists.size > 4) stringResource(Res.string.action_see_all) else null,
                    onActionClick = if (!shelf.browseId.isNullOrBlank() || shelf.playlists.size > 4) {
                        { onSeeAllClick(shelf) }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .padding(start = LocalNavRailStartPadding.current)
                        .animateItem(
                            fadeInSpec = tween(240),
                            fadeOutSpec = tween(160),
                            placementSpec = tween(240),
                        ),
                )
            }
            item(key = "${shelf.id}_pl_row", contentType = "carousel") {
                val rowState = rememberLazyListState()
                LazyRow(
                    state = rowState,
                    modifier = Modifier
                        .animateItem(
                            fadeInSpec = tween(240),
                            fadeOutSpec = tween(160),
                            placementSpec = tween(240),
                        )
                        .horizontalFadingEdge(rowState),
                    contentPadding = PaddingValues(start = LocalNavRailStartPadding.current + SonoraSpacing.md, end = SonoraSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                ) {
                    itemsIndexed(
                        items = shelf.playlists,
                        key = { _, it -> "${shelf.id}_${it.id}" },
                        contentType = { _, _ -> "playlist_card" },
                    ) { index, playlist ->
                        SonoraAnimatedListItem(
                            index = index,
                            modifier = Modifier.animateItem(),
                        ) {
                            PlaylistCarouselCard(
                                playlist = playlist,
                                onClick = { onPlaylistClick(playlist.id) },
                                sharedKey = "pl:${shelf.id}:${playlist.id}",
                            )
                        }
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
                    actionLabel = stringResource(Res.string.action_see_all),
                    onActionClick = { onSeeAllClick(shelf) },
                    modifier = Modifier
                        .padding(start = LocalNavRailStartPadding.current)
                        .animateItem(
                            fadeInSpec = tween(240),
                            fadeOutSpec = tween(160),
                            placementSpec = tween(240),
                        ),
                )
            }
            item(key = "${shelf.id}_songs_grid", contentType = "songs_grid") {
                val gridState = rememberLazyGridState()
                val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale.coerceAtLeast(1f)
                val scaledGridHeight = (rowCount * 68f * fontScale).dp
                LazyHorizontalGrid(
                    state = gridState,
                    rows = GridCells.Fixed(rowCount),
                    contentPadding = PaddingValues(start = LocalNavRailStartPadding.current + SonoraSpacing.md, end = SonoraSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xxs),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(scaledGridHeight)
                        .animateItem(
                            fadeInSpec = tween(240),
                            fadeOutSpec = tween(160),
                            placementSpec = tween(240),
                        )
                        .horizontalFadingEdge(gridState),
                ) {
                    gridItemsIndexed(
                        items = shelfSongs,
                        key = { _, it -> "${shelf.id}_${it.id}" },
                        contentType = { _, _ -> "grid_track_row" },
                    ) { index, song ->
                        SonoraAnimatedListItem(
                            index = index / rowCount,
                            modifier = Modifier.animateItem(),
                        ) {
                            HomeSongRow(song = song, tracks = tracks, modifier = Modifier.width(316.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(SonoraSpacing.md))
            }
        }
        if (shelf.artists.isNotEmpty()) {
            homeFavoriteArtistsSection(
                favoriteArtists = shelf.artists.map { artist ->
                    FavoriteArtist(
                        id = artist.id,
                        name = artist.name,
                        artworkUrl = artist.artworkUrl,
                        subscriberCount = artist.subscriberCount,
                    )
                },
                onArtistClick = tracks.onArtistClick,
                keyPrefix = "${shelf.id}_artists",
                title = shelf.title,
            )
        }
    }
}

/** Shown when there are no shelves: suggested playlists and recommended songs. */
fun LazyListScope.homeFallbackSection(
    suggestedPlaylists: List<PlaylistSummary>,
    recommendedSongs: List<SongItem>,
    tracks: HomeTrackRowState,
) {
    val onPlaylistClick = tracks.onPlaylistClick
    if (suggestedPlaylists.isNotEmpty()) {
        item(key = "playlists_header", contentType = "section_header") {
            SectionHeader(title = stringResource(Res.string.home_suggested_playlists), modifier = Modifier.padding(start = LocalNavRailStartPadding.current))
        }
        item(key = "playlists_row", contentType = "carousel") {
            val rowState = rememberLazyListState()
            LazyRow(
                state = rowState,
                modifier = Modifier.horizontalFadingEdge(rowState),
                contentPadding = PaddingValues(start = LocalNavRailStartPadding.current + SonoraSpacing.md, end = SonoraSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
            ) {
                itemsIndexed(
                    items = suggestedPlaylists,
                    key = { _, it -> it.id },
                    contentType = { _, _ -> "playlist_card" },
                ) { index, playlist ->
                    SonoraAnimatedListItem(
                        index = index,
                        modifier = Modifier.animateItem(),
                    ) {
                        PlaylistCarouselCard(
                            playlist = playlist,
                            onClick = { onPlaylistClick(playlist.id) },
                            sharedKey = "pl:suggested:${playlist.id}",
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(SonoraSpacing.md))
        }
    }

    if (recommendedSongs.isNotEmpty()) {
        val previewSongs = recommendedSongs.take(12)
        val rowCount = previewSongs.size.coerceIn(1, 3)
        val gridHeight = (rowCount * 68).dp
        item(key = "songs_header", contentType = "section_header") {
            SectionHeader(title = stringResource(Res.string.home_recommended_songs), modifier = Modifier.padding(start = LocalNavRailStartPadding.current))
        }
        item(key = "recommended_songs_grid", contentType = "songs_grid") {
            val gridState = rememberLazyGridState()
            LazyHorizontalGrid(
                state = gridState,
                rows = GridCells.Fixed(rowCount),
                contentPadding = PaddingValues(start = LocalNavRailStartPadding.current + SonoraSpacing.md, end = SonoraSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xxs),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridHeight)
                    .horizontalFadingEdge(gridState),
            ) {
                gridItemsIndexed(
                    items = previewSongs,
                    key = { _, it -> "rec_${it.id}" },
                    contentType = { _, _ -> "grid_track_row" },
                ) { index, song ->
                    SonoraAnimatedListItem(
                        index = index / rowCount,
                        modifier = Modifier.animateItem(),
                    ) {
                        HomeSongRow(song = song, tracks = tracks, modifier = Modifier.width(316.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(SonoraSpacing.md))
        }
    }
}
