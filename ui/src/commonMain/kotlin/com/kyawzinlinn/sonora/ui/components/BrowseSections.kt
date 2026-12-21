package com.kyawzinlinn.sonora.ui.components

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_see_all
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraAnimatedListItem
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.component.SectionHeader
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraIconSize
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.domain.model.ArtistSummary
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.HomeShelf
import com.kyawzinlinn.sonora.feature.home.PlaylistCarouselCard
import com.kyawzinlinn.sonora.ui.components.contentColumn
import com.kyawzinlinn.sonora.ui.components.carouselPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.animation.animateColorAsState
import com.kyawzinlinn.sonora.ui.motion.LocalArtworkHandoff
import com.kyawzinlinn.sonora.ui.motion.PendingArtwork
import com.kyawzinlinn.sonora.ui.motion.sharedArtwork

/**
 * Renders YouTube Music shelves (albums, videos, "Fans might also like", "Other versions"…)
 * as titled horizontal carousels. Shared by the artist and playlist/album detail screens.
 */
fun LazyListScope.browseSectionItems(
    sections: List<HomeShelf>,
    keyPrefix: String,
    currentPlayingTrackId: String?,
    onPlaylistClick: (String) -> Unit,
    onArtistClick: (String) -> Unit,
    onSongClick: (song: SongItem, sectionSongs: List<SongItem>) -> Unit,
    onSeeAllClick: ((HomeShelf) -> Unit)? = null,
) {
    sections.forEachIndexed { index, section ->
        val key = "${keyPrefix}_${index}"
        val canSeeAll = onSeeAllClick != null && !section.browseId.isNullOrBlank()
        item(key = "${key}_hdr", contentType = "section_header") {
            SectionHeader(
                title = section.title,
                actionLabel = if (canSeeAll) stringResource(Res.string.action_see_all) else null,
                onActionClick = if (canSeeAll) {
                    { onSeeAllClick?.invoke(section) }
                } else {
                    null
                },
                modifier = Modifier.contentColumn().animateItem(),
            )
        }
        if (section.playlists.isNotEmpty()) {
            item(key = "${key}_playlists", contentType = "carousel") {
                LazyRow(
                    modifier = Modifier.carouselColumn(),
                    contentPadding = carouselPadding(),
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                ) {
                    itemsIndexed(section.playlists, key = { _, it -> "${key}_pl_${it.id}" }, contentType = { _, _ -> "playlist_card" }) { index, playlist ->
                        SonoraAnimatedListItem(
                            index = index,
                            modifier = Modifier.animateItem(),
                        ) {
                            PlaylistCarouselCard(
                                playlist = playlist,
                                onClick = { onPlaylistClick(playlist.id) },
                                sharedKey = "pl:$key:${playlist.id}",
                            )
                        }
                    }
                }
                Spacer(Modifier.height(SonoraSpacing.md))
            }
        }
        if (section.artists.isNotEmpty()) {
            item(key = "${key}_artists", contentType = "artist_carousel") {
                LazyRow(
                    modifier = Modifier.carouselColumn(),
                    contentPadding = carouselPadding(),
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
                ) {
                    itemsIndexed(section.artists, key = { _, it -> "${key}_ar_${it.id}" }, contentType = { _, _ -> "artist_card" }) { index, artist ->
                        SonoraAnimatedListItem(
                            index = index,
                            modifier = Modifier.animateItem(),
                        ) {
                            ArtistCircleCard(
                                artist = artist,
                                onClick = { onArtistClick(artist.id) },
                                sharedKey = "ar:$key:${artist.id}",
                            )
                        }
                    }
                }
                Spacer(Modifier.height(SonoraSpacing.md))
            }
        }
        if (section.songs.isNotEmpty()) {
            item(key = "${key}_songs", contentType = "song_carousel") {
                LazyRow(
                    modifier = Modifier.carouselColumn(),
                    contentPadding = carouselPadding(),
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                ) {
                    itemsIndexed(section.songs, key = { _, it -> "${key}_s_${it.id}" }, contentType = { _, _ -> "song_card" }) { index, song ->
                        SonoraAnimatedListItem(
                            index = index,
                            modifier = Modifier.animateItem(),
                        ) {
                            BrowseSongCard(
                                song = song,
                                isPlaying = song.id == currentPlayingTrackId,
                                onClick = { onSongClick(song, section.songs) },
                            )
                        }
                    }
                }
                Spacer(Modifier.height(SonoraSpacing.md))
            }
        }
    }
}

@Composable
private fun ArtistCircleCard(
    artist: ArtistSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sharedKey: String? = null,
) {
    val handoff = LocalArtworkHandoff.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(120.dp)
            .clickable {
                if (sharedKey != null) {
                    handoff?.prepare(PendingArtwork(artist.id, sharedKey, artist.artworkUrl, artist.name))
                }
                onClick()
            },
    ) {
        ArtworkThumbnail(
            imageUrl = artist.artworkUrl,
            contentDescription = artist.name,
            size = 120.dp,
            shape = CircleShape,
            // Photo flies into the artist page's round header.
            modifier = Modifier.sharedArtwork(sharedKey, CircleShape),
        )
        Spacer(Modifier.height(SonoraSpacing.xs))
        Text(
            text = artist.name,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        artist.subscriberCount?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Square card for a song or video in a horizontal row (used for video-style shelves). */
@Composable
fun BrowseSongCard(
    song: SongItem,
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(SonoraIconSize.artworkLarge)
            .clickable(onClick = onClick),
    ) {
        ArtworkThumbnail(
            imageUrl = song.artworkUrl,
            contentDescription = song.title,
            size = SonoraIconSize.artworkLarge,
            shape = SonoraShapes.medium,
        )
        Spacer(Modifier.height(SonoraSpacing.xs))
        Text(
            text = song.title,
            style = MaterialTheme.typography.titleSmall,
            color = animateColorAsState(
                if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                label = "songCardTitle",
            ).value,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (song.artist.isNotBlank()) {
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Number of song columns for the current screen: 2 on tablets / landscape (≥ 720 dp wide),
 * so rows don't stretch with the ⋮ button far from the title; 1 on phones.
 */
@Composable
fun rememberTrackColumns(): Int {
    val widthDp = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() }
    return if (widthDp >= 720.dp) 2 else 1
}

/**
 * Song rows laid out in [columns] columns inside the centred content column. [row] draws one
 * song; give its root the modifier it receives.
 */
fun LazyListScope.adaptiveTrackItems(
    songs: List<SongItem>,
    keyPrefix: String,
    columns: Int,
    row: @Composable (index: Int, song: SongItem, modifier: Modifier) -> Unit,
) {
    if (columns <= 1) {
        itemsIndexed(songs, key = { _, song -> "${keyPrefix}_${song.id}" }, contentType = { _, _ -> "track_row" }) { index, song ->
            row(index, song, Modifier.contentColumn().animateItem())
        }
        return
    }
    val rows = songs.chunked(columns)
    itemsIndexed(rows, key = { i, _ -> "${keyPrefix}_row_$i" }, contentType = { _, _ -> "track_grid_row" }) { rowIndex, chunk ->
        Row(
            modifier = Modifier.contentColumn().animateItem(),
            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
        ) {
            chunk.forEachIndexed { j, song ->
                row(rowIndex * columns + j, song, Modifier.weight(1f))
            }
            repeat(columns - chunk.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** Shelves of songs without durations come from YouTube Music carousels (videos, singles…). */
fun List<SongItem>.looksLikeCarousel(): Boolean = isNotEmpty() && all { it.durationMs <= 0L }
