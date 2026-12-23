package com.kyawzinlinn.sonora.domain.repository

import com.kyawzinlinn.sonora.domain.model.ArtistSummary
import com.kyawzinlinn.sonora.domain.model.PlaylistSummary
import com.kyawzinlinn.sonora.domain.model.SearchResults
import com.kyawzinlinn.sonora.domain.model.SongItem
import kotlinx.serialization.Serializable

/* Data returned by the music discovery repository; shared by every platform. */

data class PaginatedSearchResults(
    val results: SearchResults = SearchResults(),
    val continuation: String? = null,
)

@Serializable
data class HomeShelf(
    val id: String,
    val title: String,
    val playlists: List<PlaylistSummary> = emptyList(),
    val songs: List<SongItem> = emptyList(),
    val browseId: String? = null,
    val browseParams: String? = null,
    /** Artist cards, e.g. an artist page's "Fans might also like". */
    val artists: List<ArtistSummary> = emptyList(),
)

data class CategoryPage(
    val title: String,
    val songs: List<SongItem> = emptyList(),
    val playlists: List<PlaylistSummary> = emptyList(),
    val continuation: String? = null,
    /** The page's own titled sections, in page order (e.g. "Featured playlists", "Community playlists"). */
    val sections: List<HomeShelf> = emptyList(),
)

@Serializable
data class HomeFeed(
    val shelves: List<HomeShelf> = emptyList(),
    val suggestedPlaylists: List<PlaylistSummary> = emptyList(),
    val recommendedSongs: List<SongItem> = emptyList(),
    /** Mood chips from the top of YouTube Music's home page (Energize, Relax, Workout…). */
    val moodChips: List<BrowseCategory> = emptyList(),
    val continuation: String? = null,
)

/** A browsable YouTube Music category (a mood chip or a Moods & genres tile). */
@Serializable
data class BrowseCategory(
    val title: String,
    val browseId: String,
    val params: String? = null,
    /** ARGB colour YouTube Music shows for the tile, when it provides one. */
    val colorArgb: Long? = null,
)

@Serializable
data class BrowseCategorySection(
    val title: String,
    val categories: List<BrowseCategory>,
)

/** Lyrics from YouTube Music: [timedLines] (start ms, text) is empty when only plain text exists. */
data class YouTubeLyrics(
    val plainText: String,
    val timedLines: List<Pair<Long, String>>,
    val source: String?,
)
