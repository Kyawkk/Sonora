package com.kyawzinlinn.sonora.data.network

import com.kyawzinlinn.sonora.common.runCatchingCancellable
import com.kyawzinlinn.sonora.common.SharedText
import com.kyawzinlinn.sonora.common.SharedTexts
import com.kyawzinlinn.sonora.domain.model.ArtistDetail
import com.kyawzinlinn.sonora.domain.model.ArtistSummary
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import com.kyawzinlinn.sonora.domain.model.PlaylistDetail
import com.kyawzinlinn.sonora.domain.model.PlaylistSummary
import com.kyawzinlinn.sonora.domain.model.SearchResults
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.BrowseCategory
import com.kyawzinlinn.sonora.domain.repository.BrowseCategorySection
import com.kyawzinlinn.sonora.domain.repository.CategoryPage
import com.kyawzinlinn.sonora.domain.repository.HomeFeed
import com.kyawzinlinn.sonora.domain.repository.HomeShelf
import com.kyawzinlinn.sonora.domain.repository.PaginatedSearchResults
import com.kyawzinlinn.sonora.domain.repository.SearchFilter
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlin.math.abs

object InnerTubeParser {

    fun parseHomeFeed(root: JsonObject): HomeFeed {
        val parsedShelves = mutableListOf<HomeShelf>()
        val allPlaylists = mutableListOf<PlaylistSummary>()
        val allSongs = mutableListOf<SongItem>()
        val seenPlaylistIds = mutableSetOf<String>()
        val seenSongIds = mutableSetOf<String>()

        val shelves = collectObjectsByKey(root, "musicCarouselShelfRenderer") +
            collectObjectsByKey(root, "musicShelfRenderer")
        shelves.forEachIndexed { index, shelf ->
            val title = shelf["header"]?.asObjectOrNull()
                ?.get("musicCarouselShelfBasicHeaderRenderer")?.asObjectOrNull()
                ?.get("title")?.extractRunsText()
                ?: shelf["title"]?.extractRunsText()
                ?.takeIf { it.isNotBlank() }
                ?: SharedTexts.get(SharedText.FALLBACK_FEATURED)

            val shelfPlaylists = mutableListOf<PlaylistSummary>()
            val shelfSongs = mutableListOf<SongItem>()

            val contents = shelf["contents"]?.asArrayOrNull().orEmpty()
            for (entry in contents) {
                val obj = entry.asObjectOrNull() ?: continue
                val twoRow = obj["musicTwoRowItemRenderer"]?.asObjectOrNull()
                if (twoRow != null) {
                    parseTwoRowPlaylistOrAlbum(twoRow)?.let { summary ->
                        shelfPlaylists.add(summary)
                        if (seenPlaylistIds.add(summary.id)) allPlaylists.add(summary)
                    }
                    parseTwoRowSong(twoRow)?.let { song ->
                        shelfSongs.add(song)
                        if (seenSongIds.add(song.id)) allSongs.add(song)
                    }
                }
                val responsive = obj["musicResponsiveListItemRenderer"]?.asObjectOrNull()
                if (responsive != null) {
                    parseResponsiveSong(responsive)?.let { song ->
                        shelfSongs.add(song)
                        if (seenSongIds.add(song.id)) allSongs.add(song)
                    }
                }
            }

            val headerBrowseEndpoint = shelf["header"]?.asObjectOrNull()
                ?.get("musicCarouselShelfBasicHeaderRenderer")?.asObjectOrNull()
                ?.get("moreContentButton")?.asObjectOrNull()
                ?.get("buttonRenderer")?.asObjectOrNull()
                ?.get("navigationEndpoint")?.asObjectOrNull()
                ?.get("browseEndpoint")?.asObjectOrNull()
                ?: shelf["bottomEndpoint"]?.asObjectOrNull()
                    ?.get("browseEndpoint")?.asObjectOrNull()
            val browseId = headerBrowseEndpoint?.get("browseId")?.asStringOrNull()
            val browseParams = headerBrowseEndpoint?.get("params")?.asStringOrNull()

            if (shelfPlaylists.isNotEmpty() || shelfSongs.isNotEmpty()) {
                parsedShelves.add(
                    HomeShelf(
                        id = "shelf_${index}_${title.lowercase().replace(" ", "_")}",
                        title = title,
                        playlists = shelfPlaylists.distinctBy { it.id },
                        songs = shelfSongs.distinctBy { it.id },
                        browseId = browseId,
                        browseParams = browseParams,
                    ),
                )
            }
        }

        return HomeFeed(
            shelves = parsedShelves,
            suggestedPlaylists = allPlaylists.take(20),
            recommendedSongs = allSongs.take(25),
            moodChips = parseHomeChips(root),
            continuation = extractContinuation(root),
        )
    }

    /**
     * Mood chips at the top of FEmusic_home:
     * sectionListRenderer.header.chipCloudRenderer.chips[].chipCloudChipRenderer
     *   { text.runs, navigationEndpoint.browseEndpoint { browseId, params } }
     */
    fun parseHomeChips(root: JsonObject): List<BrowseCategory> =
        collectObjectsByKey(root, "chipCloudChipRenderer")
            .mapNotNull { chip ->
                val title = chip["text"]?.extractRunsText()?.trim()?.takeIf { it.isNotEmpty() }
                    ?: return@mapNotNull null
                val endpoint = chip["navigationEndpoint"]?.asObjectOrNull()
                    ?.get("browseEndpoint")?.asObjectOrNull()
                    ?: return@mapNotNull null
                val browseId = endpoint["browseId"]?.asStringOrNull() ?: return@mapNotNull null
                val params = endpoint["params"]?.asStringOrNull()
                // A chip without params is just "All" (the unfiltered home page).
                if (params.isNullOrBlank()) return@mapNotNull null
                BrowseCategory(title = title, browseId = browseId, params = params)
            }
            .distinctBy { it.title.lowercase() }

    /**
     * FEmusic_moods_and_genres: each gridRenderer is a section ("Moods & moments", "Genres", …)
     * whose items are musicNavigationButtonRenderer tiles
     *   { buttonText.runs, solid.leftStripeColor, clickCommand.browseEndpoint { browseId, params } }
     */
    fun parseMoodsAndGenres(root: JsonObject): List<BrowseCategorySection> {
        val sections = collectObjectsByKey(root, "gridRenderer")
            .mapNotNull { grid ->
                val title = grid["header"]?.asObjectOrNull()
                    ?.get("gridHeaderRenderer")?.asObjectOrNull()
                    ?.get("title")?.extractRunsText()
                    ?.trim()
                    .orEmpty()
                val categories = grid["items"]?.asArrayOrNull().orEmpty()
                    .mapNotNull { it.asObjectOrNull()?.get("musicNavigationButtonRenderer")?.asObjectOrNull() }
                    .mapNotNull(::parseNavigationButton)
                    .distinctBy { it.title.lowercase() }
                if (categories.isEmpty()) null else BrowseCategorySection(title, categories)
            }
        if (sections.isNotEmpty()) return sections

        // Layout changed? Fall back to every navigation button on the page as one section.
        val loose = collectObjectsByKey(root, "musicNavigationButtonRenderer")
            .mapNotNull(::parseNavigationButton)
            .distinctBy { it.title.lowercase() }
        return if (loose.isEmpty()) emptyList() else listOf(BrowseCategorySection(SharedTexts.get(SharedText.MOODS_GENRES_TITLE), loose))
    }

    private fun parseNavigationButton(button: JsonObject): BrowseCategory? {
        val title = button["buttonText"]?.extractRunsText()?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val endpoint = button["clickCommand"]?.asObjectOrNull()
            ?.get("browseEndpoint")?.asObjectOrNull()
            ?: return null
        val browseId = endpoint["browseId"]?.asStringOrNull() ?: return null
        val color = button["solid"]?.asObjectOrNull()?.get("leftStripeColor")?.asLongOrNull()
        return BrowseCategory(
            title = title,
            browseId = browseId,
            params = endpoint["params"]?.asStringOrNull(),
            colorArgb = color,
        )
    }

    fun parseCategoryPage(root: JsonObject, fallbackTitle: String): CategoryPage {
        val songs = mutableListOf<SongItem>()
        val playlists = mutableListOf<PlaylistSummary>()

        collectObjectsByKey(root, "musicResponsiveListItemRenderer").forEach { item ->
            parseResponsiveSong(item)?.let(songs::add)
        }
        collectObjectsByKey(root, "musicTwoRowItemRenderer").forEach { item ->
            parseTwoRowSong(item)?.let(songs::add)
            parseTwoRowPlaylistOrAlbum(item)?.let(playlists::add)
        }

        val continuation = extractContinuation(root)

        val title = collectObjectsByKey(root, "musicHeaderRenderer")
            .firstNotNullOfOrNull { it["title"]?.extractRunsText() }
            ?.takeIf { it.isNotBlank() }
            ?: fallbackTitle

        return CategoryPage(
            title = title,
            songs = songs.distinctBy { it.id },
            playlists = playlists.distinctBy { it.id },
            continuation = continuation,
            sections = parseSectionsInOrder(root),
        )
    }

    private val SECTION_KEYS = setOf("musicCarouselShelfRenderer", "gridRenderer", "musicShelfRenderer")

    /**
     * Walks the page in document order and turns every carousel / grid / list shelf into a titled
     * section, so a category page can be shown the way YouTube Music lays it out.
     */
    private fun parseSectionsInOrder(
        root: JsonObject,
        kinds: Set<String> = SECTION_KEYS,
    ): List<HomeShelf> {
        val found = mutableListOf<Pair<String, JsonObject>>()
        fun walk(node: JsonElement) {
            when (node) {
                is JsonObject -> for ((key, child) in node) {
                    val obj = child.asObjectOrNull()
                    if (key in SECTION_KEYS && obj != null) {
                        if (key in kinds) found.add(key to obj)
                    } else {
                        walk(child)
                    }
                }
                is JsonArray -> node.forEach(::walk)
                else -> Unit
            }
        }
        walk(root)
        return found.mapIndexedNotNull { index, (kind, shelf) -> parseSection(kind, shelf, index) }
    }

    private fun parseSection(kind: String, shelf: JsonObject, index: Int): HomeShelf? {
        val header = shelf["header"]?.asObjectOrNull()
        val title = when (kind) {
            "musicCarouselShelfRenderer" -> header?.get("musicCarouselShelfBasicHeaderRenderer")?.asObjectOrNull()
                ?.get("title")?.extractRunsText()
            "gridRenderer" -> header?.get("gridHeaderRenderer")?.asObjectOrNull()
                ?.get("title")?.extractRunsText()
            else -> shelf["title"]?.extractRunsText()
        }?.trim().orEmpty()

        val songs = mutableListOf<SongItem>()
        val playlists = mutableListOf<PlaylistSummary>()
        val artists = mutableListOf<ArtistSummary>()
        collectObjectsByKey(shelf, "musicTwoRowItemRenderer").forEach { item ->
            parseTwoRowSong(item)?.let(songs::add)
            parseTwoRowPlaylistOrAlbum(item)?.let(playlists::add)
            parseTwoRowArtist(item)?.let(artists::add)
        }
        collectObjectsByKey(shelf, "musicResponsiveListItemRenderer").forEach { item ->
            parseResponsiveSong(item)?.let(songs::add)
        }
        if (songs.isEmpty() && playlists.isEmpty() && artists.isEmpty()) return null

        val more = header?.get("musicCarouselShelfBasicHeaderRenderer")?.asObjectOrNull()
            ?.get("moreContentButton")?.asObjectOrNull()
            ?.get("buttonRenderer")?.asObjectOrNull()
            ?.get("navigationEndpoint")?.asObjectOrNull()
            ?.get("browseEndpoint")?.asObjectOrNull()
            ?: shelf["bottomEndpoint"]?.asObjectOrNull()?.get("browseEndpoint")?.asObjectOrNull()

        return HomeShelf(
            id = "section_$index",
            title = title,
            playlists = playlists.distinctBy { it.id },
            songs = songs.distinctBy { it.id },
            browseId = more?.get("browseId")?.asStringOrNull(),
            browseParams = more?.get("params")?.asStringOrNull(),
            artists = artists.distinctBy { it.id },
        )
    }

    /**
     * Radio / up-next list from the "next" endpoint: playlistPanelVideoRenderer items
     *   { videoId, title, longBylineText (artist • album • year, with browse links), lengthText }
     */
    fun parseRadio(root: JsonObject): List<SongItem> =
        collectObjectsByKey(root, "playlistPanelVideoRenderer").mapNotNull { item ->
            val id = item["videoId"]?.asStringOrNull() ?: return@mapNotNull null
            val title = item["title"]?.extractRunsText()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val byline = item["longBylineText"]?.asObjectOrNull()?.get("runs")?.asArrayOrNull()
                ?.mapNotNull { it.asObjectOrNull() }
                ?.map { RunSegment(it["text"]?.asStringOrNull().orEmpty(), extractRunBrowseId(it)) }
                .orEmpty()
            val artist = artistFromRuns(byline)
            val (artistId, albumId) = runBrowseIds(byline)
            SongItem(
                id = id,
                title = title,
                artist = artist,
                artistId = artistId,
                albumId = albumId,
                artworkUrl = extractThumbnailUrl(item) ?: "https://i.ytimg.com/vi/$id/hqdefault.jpg",
                durationMs = parseDurationTextToMs(item["lengthText"]?.extractRunsText()),
            )
        }.distinctBy { it.id }

    /** Title of the playlist shown in the player's "next" panel, e.g. a regular YouTube playlist. */
    fun parsePlaylistPanelTitle(root: JsonObject): String? =
        collectObjectsByKey(root, "playlistPanelRenderer").firstOrNull()?.let { panel ->
            panel["title"]?.asStringOrNull()
                ?: panel["titleText"]?.extractRunsText()
                ?: panel["title"]?.extractRunsText()
        }?.trim()?.takeIf { it.isNotEmpty() }

    /** Lyrics page id (MPLYt…) from a song's `next` answer, or null when it has no lyrics tab. */
    fun parseLyricsBrowseId(root: JsonObject): String? =
        collectObjectsByKey(root, "browseEndpoint").firstNotNullOfOrNull { endpoint ->
            endpoint["browseId"]?.asStringOrNull()?.takeIf { it.startsWith("MPLYt") }
        }

    /** Plain lyrics text and its "Source: …" credit from a lyrics page. */
    fun parsePlainLyrics(root: JsonObject): Pair<String, String?>? {
        val shelf = collectObjectsByKey(root, "musicDescriptionShelfRenderer").firstOrNull() ?: return null
        val text = shelf["description"]?.extractRunsText()?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val source = shelf["footer"]?.extractRunsText()?.trim()?.takeIf { it.isNotEmpty() }
        return text to source
    }

    /** Timed lyrics (start time in ms, line text) from the mobile client's lyrics page. */
    fun parseTimedLyrics(root: JsonObject): List<Pair<Long, String>> {
        val data = collectObjectsByKey(root, "lyricsData").firstNotNullOfOrNull { it["timedLyricsData"]?.asArrayOrNull() }
            ?: return emptyList()
        return data.mapNotNull { element ->
            val line = element.asObjectOrNull() ?: return@mapNotNull null
            val text = line["lyricLine"]?.asStringOrNull()?.trim().orEmpty()
            val start = line["cueRange"]?.asObjectOrNull()?.get("startTimeMilliseconds")?.asLongOrNull()
                ?: return@mapNotNull null
            (start to text).takeIf { text.isNotEmpty() }
        }.sortedBy { it.first }
    }

    /** Songs of a regular YouTube playlist page (WEB client browse: playlistVideoRenderer rows). */
    fun parseWebPlaylistSongs(root: JsonObject): List<SongItem> =
        collectObjectsByKey(root, "playlistVideoRenderer").mapNotNull { item ->
            val id = item["videoId"]?.asStringOrNull() ?: return@mapNotNull null
            val title = item["title"]?.extractRunsText()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val artist = item["shortBylineText"]?.extractRunsText()
                ?.removeSuffix(" - Topic")?.trim().orEmpty()
            val seconds = item["lengthSeconds"]?.asLongOrNull() ?: 0L
            SongItem(
                id = id,
                title = title,
                artist = artist,
                artworkUrl = "https://i.ytimg.com/vi/$id/hqdefault.jpg",
                durationMs = seconds * 1000L,
            )
        }.distinctBy { it.id }

    /** Token for the next page of a regular YouTube playlist, or null on the last page. */
    fun parseWebContinuationToken(root: JsonObject): String? =
        collectObjectsByKey(root, "continuationCommand").firstNotNullOfOrNull { it["token"]?.asStringOrNull() }

    /** Title of a regular YouTube playlist page. */
    fun parseWebPlaylistTitle(root: JsonObject): String? =
        collectObjectsByKey(root, "playlistMetadataRenderer").firstOrNull()?.get("title")?.asStringOrNull()
            ?: collectObjectsByKey(root, "playlistHeaderRenderer").firstOrNull()?.get("title")?.extractRunsText()

    /** A two-row card that links to an artist channel (UC…), e.g. in "Fans might also like". */
    private fun parseTwoRowArtist(renderer: JsonObject): ArtistSummary? {
        val browseId = renderer["navigationEndpoint"]?.asObjectOrNull()
            ?.get("browseEndpoint")?.asObjectOrNull()
            ?.get("browseId")?.asStringOrNull()
            ?: return null
        if (!browseId.startsWith("UC")) return null
        val name = renderer["title"]?.extractRunsText()?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return ArtistSummary(
            id = browseId,
            name = name,
            artworkUrl = extractThumbnailUrl(renderer),
            subscriberCount = renderer["subtitle"]?.extractRunsText()?.trim()?.takeIf { it.isNotEmpty() },
        )
    }

    fun extractContinuation(root: JsonObject): String? =
        collectObjectsByKey(root, "nextContinuationData")
            .firstNotNullOfOrNull { it["continuation"]?.asStringOrNull() }
            ?: collectObjectsByKey(root, "continuationCommand")
                .firstNotNullOfOrNull { it["token"]?.asStringOrNull() }

    fun parseSearchResults(root: JsonObject): SearchResults =
        parseSearchResultsPage(root, limitResults = true).results

    fun parseSearchResultsPage(
        root: JsonObject,
        limitResults: Boolean = false,
        filter: SearchFilter? = null,
    ): PaginatedSearchResults {
        val songs = mutableListOf<SongItem>()
        val videos = mutableListOf<SongItem>()
        val artists = mutableListOf<ArtistSummary>()
        val albums = mutableListOf<PlaylistSummary>()
        val playlists = mutableListOf<PlaylistSummary>()

        // 1. Parse Top Result card ("musicCardShelfRenderer") so exact artist/album/song queries appear first
        for (card in collectObjectsByKey(root, "musicCardShelfRenderer")) {
            val titleRun = card["title"]?.asObjectOrNull()
                ?.get("runs")?.asArrayOrNull()?.firstOrNull()?.asObjectOrNull()
            val title = titleRun?.get("text")?.asStringOrNull() ?: continue
            val subtitle = card["subtitle"]?.extractRunsText().orEmpty()
            val artwork = extractThumbnailUrl(card)
            val nav = titleRun["navigationEndpoint"]?.asObjectOrNull()
                ?: card["onTap"]?.asObjectOrNull()
            val videoId = nav?.get("watchEndpoint")?.asObjectOrNull()?.get("videoId")?.asStringOrNull()
            if (!videoId.isNullOrBlank()) {
                val subtitleRuns = card["subtitle"]?.asObjectOrNull()?.get("runs")?.asArrayOrNull()
                    ?.mapNotNull { it.asObjectOrNull() }
                    ?.map { RunSegment(it["text"]?.asStringOrNull().orEmpty(), extractRunBrowseId(it)) }
                    .orEmpty()
                val (cardArtistId, cardAlbumId) = runBrowseIds(subtitleRuns)
                songs.add(
                    SongItem(
                        id = videoId,
                        title = title,
                        artist = artistFromRuns(subtitleRuns).ifBlank { subtitle },
                        artistId = cardArtistId,
                        albumId = cardAlbumId,
                        artworkUrl = artwork,
                        durationMs = parseDurationTextToMs(subtitleRuns.lastOrNull { it.isDuration }?.text),
                    ),
                )
                continue
            }
            val browseEndpoint = nav?.get("browseEndpoint")?.asObjectOrNull()
            val browseId = browseEndpoint?.get("browseId")?.asStringOrNull() ?: continue
            val pageType = browseEndpoint["browseEndpointContextSupportedConfigs"]?.asObjectOrNull()
                ?.get("browseEndpointContextMusicConfig")?.asObjectOrNull()
                ?.get("pageType")?.asStringOrNull()
            when {
                pageType == "MUSIC_PAGE_TYPE_ARTIST" || (pageType == null && browseId.startsWith("UC")) -> {
                    artists.add(
                        ArtistSummary(
                            id = browseId,
                            name = title,
                            artworkUrl = artwork,
                            subscriberCount = subtitle.takeIf { it.isNotBlank() },
                        ),
                    )
                }
                pageType == "MUSIC_PAGE_TYPE_ALBUM" || browseId.startsWith("MPREb") -> {
                    albums.add(
                        PlaylistSummary(
                            id = browseId,
                            title = title,
                            subtitle = subtitle,
                            artworkUrl = artwork,
                            isAlbum = true,
                        ),
                    )
                }
                else -> {
                    playlists.add(
                        PlaylistSummary(
                            id = browseId,
                            title = title,
                            subtitle = subtitle,
                            artworkUrl = artwork,
                            isAlbum = false,
                        ),
                    )
                }
            }
        }

        val items = collectObjectsByKey(root, "musicResponsiveListItemRenderer")
        for (item in items) {
            val videoId = item["playlistItemData"]?.asObjectOrNull()
                ?.get("videoId")?.asStringOrNull()
                ?: item["navigationEndpoint"]?.asObjectOrNull()
                    ?.get("watchEndpoint")?.asObjectOrNull()
                    ?.get("videoId")?.asStringOrNull()

            if (!videoId.isNullOrBlank()) {
                parseResponsiveSong(item)?.let { parsed ->
                    val routeAsVideo = when (filter) {
                        SearchFilter.VIDEOS -> true
                        SearchFilter.SONGS -> false
                        else -> isVideoSearchItem(item, parsed)
                    }
                    if (routeAsVideo) videos.add(parsed) else songs.add(parsed)
                }
                continue
            }

            val browseEndpoint = item["navigationEndpoint"]?.asObjectOrNull()
                ?.get("browseEndpoint")?.asObjectOrNull()
            val browseId = browseEndpoint?.get("browseId")?.asStringOrNull() ?: continue
            val pageType = browseEndpoint["browseEndpointContextSupportedConfigs"]?.asObjectOrNull()
                ?.get("browseEndpointContextMusicConfig")?.asObjectOrNull()
                ?.get("pageType")?.asStringOrNull()

            val title = extractFlexColumnText(item, 0) ?: continue
            val subtitle = extractFlexColumnText(item, 1).orEmpty()
            val artwork = extractThumbnailUrl(item)

            // In a filtered search ("See all"), every browse result belongs to that filter. Artist
            // results include user channels and items without a pageType; routing them by guessing
            // dropped them into the wrong list, so a page could add nothing visible and paging
            // looked broken.
            val isArtist = when (filter) {
                SearchFilter.ARTISTS -> true
                SearchFilter.ALBUMS, SearchFilter.PLAYLISTS -> false
                else -> pageType == "MUSIC_PAGE_TYPE_ARTIST" ||
                    pageType == "MUSIC_PAGE_TYPE_USER_CHANNEL" ||
                    (pageType == null && browseId.startsWith("UC"))
            }
            val isAlbum = when (filter) {
                SearchFilter.ALBUMS -> true
                SearchFilter.ARTISTS, SearchFilter.PLAYLISTS -> false
                else -> pageType == "MUSIC_PAGE_TYPE_ALBUM" || browseId.startsWith("MPREb")
            }

            when {
                isArtist -> {
                    artists.add(
                        ArtistSummary(
                            id = browseId,
                            name = title,
                            artworkUrl = artwork,
                            subscriberCount = subtitle.takeIf { it.isNotBlank() },
                        ),
                    )
                }
                isAlbum -> {
                    albums.add(
                        PlaylistSummary(
                            id = browseId,
                            title = title,
                            subtitle = subtitle,
                            artworkUrl = artwork,
                            isAlbum = true,
                        ),
                    )
                }
                else -> {
                    playlists.add(
                        PlaylistSummary(
                            id = browseId,
                            title = title,
                            subtitle = subtitle,
                            artworkUrl = artwork,
                            isAlbum = false,
                        ),
                    )
                }
            }
        }

        val results = SearchResults(
            songs = songs.distinctBy { it.id }.let { if (limitResults) it.take(15) else it },
            videos = videos.distinctBy { it.id }.let { if (limitResults) it.take(15) else it },
            artists = artists.distinctBy { it.id }.let { if (limitResults) it.take(5) else it },
            albums = albums.distinctBy { it.id }.let { if (limitResults) it.take(15) else it },
            playlists = playlists.distinctBy { it.id }.let { if (limitResults) it.take(15) else it },
        )
        return PaginatedSearchResults(
            results = results,
            continuation = extractContinuation(root),
        )
    }

    private fun isVideoSearchItem(item: JsonObject, song: SongItem): Boolean {
        val videoType = item["navigationEndpoint"]?.asObjectOrNull()
            ?.get("watchEndpoint")?.asObjectOrNull()
            ?.get("watchEndpointMusicSupportedConfigs")?.asObjectOrNull()
            ?.get("watchEndpointMusicConfig")?.asObjectOrNull()
            ?.get("musicVideoType")?.asStringOrNull()
            ?: item["overlay"]?.asObjectOrNull()
                ?.let { collectObjectsByKey(it, "watchEndpointMusicConfig").firstOrNull() }
                ?.get("musicVideoType")?.asStringOrNull()
        if (videoType == "MUSIC_VIDEO_TYPE_OMV" || videoType == "MUSIC_VIDEO_TYPE_UGC") return true
        if (videoType == "MUSIC_VIDEO_TYPE_ATV") return false
        // The type label is the first subtitle run ("Video • Channel • …"); song.artist no longer
        // carries it, so read the runs directly.
        val runs = extractFlexColumnRuns(item, 1)
        val label = runs.firstOrNull { !it.isSeparator }?.text?.trim()?.lowercase()
        val text = runs.joinToString("") { it.text }.lowercase()
        return label in VIDEO_LABELS || text.contains(" views") || song.artist.lowercase() == "video"
    }

    fun parsePlaylistDetail(playlistId: String, root: JsonObject): PlaylistDetail {
        val header = collectObjectsByKey(root, "musicResponsiveHeaderRenderer").firstOrNull()
            ?: collectObjectsByKey(root, "musicDetailHeaderRenderer").firstOrNull()

        val title = header?.get("title")?.extractRunsText() ?: SharedTexts.get(SharedText.FALLBACK_PLAYLIST)
        val subtitle = header?.get("subtitle")?.extractRunsText()
            ?: header?.get("straplineTextOne")?.extractRunsText().orEmpty()
        val artwork = header?.let(::extractThumbnailUrl)

        val rawSongs = collectObjectsByKey(root, "musicResponsiveListItemRenderer")
            .mapNotNull(::parseResponsiveSong)
            .distinctBy { it.id }
        val resolvedArtwork = artwork ?: rawSongs.firstOrNull()?.artworkUrl
        val songs = if (!resolvedArtwork.isNullOrBlank()) {
            rawSongs.map { if (it.artworkUrl.isNullOrBlank()) it.copy(artworkUrl = resolvedArtwork) else it }
        } else {
            rawSongs
        }

        return PlaylistDetail(
            id = playlistId,
            title = title,
            subtitle = subtitle,
            artworkUrl = resolvedArtwork,
            isAlbum = playlistId.startsWith("MPREb") || playlistId.startsWith("OLAK"),
            songs = songs,
            // Carousels only: the track list itself is a list shelf.
            sections = parseSectionsInOrder(root, kinds = setOf("musicCarouselShelfRenderer")),
        )
    }

    fun parseArtistDetail(artistId: String, root: JsonObject): ArtistDetail {
        val header = collectObjectsByKey(root, "musicImmersiveHeaderRenderer").firstOrNull()
            ?: collectObjectsByKey(root, "musicVisualHeaderRenderer").firstOrNull()
        val name = header?.get("title")?.extractRunsText() ?: SharedTexts.get(SharedText.FALLBACK_ARTIST)
        val artwork = header?.let(::extractThumbnailUrl)

        val topSongs = collectObjectsByKey(root, "musicResponsiveListItemRenderer")
            .mapNotNull(::parseResponsiveSong)
            .distinctBy { it.id }

        val releases = collectObjectsByKey(root, "musicTwoRowItemRenderer")
            .mapNotNull(::parseTwoRowPlaylistOrAlbum)
            .distinctBy { it.id }

        // Everything after Top songs, in page order: Albums, Singles, Videos, Featured on,
        // Fans might also like, Playlists, Live performances…
        val sections = parseSectionsInOrder(
            root,
            kinds = setOf("musicCarouselShelfRenderer", "gridRenderer"),
        )

        val topSongsShelf = collectObjectsByKey(root, "musicShelfRenderer").firstOrNull()
        val allSongsPlaylistId = (
            topSongsShelf?.get("bottomEndpoint")?.asObjectOrNull()
                ?: topSongsShelf?.get("title")?.asObjectOrNull()
                    ?.get("runs")?.asArrayOrNull()?.firstOrNull()?.asObjectOrNull()
                    ?.get("navigationEndpoint")?.asObjectOrNull()
            )
            ?.get("browseEndpoint")?.asObjectOrNull()
            ?.get("browseId")?.asStringOrNull()

        val descShelf = collectObjectsByKey(root, "musicDescriptionShelfRenderer").firstOrNull()
        val description = header?.get("description")?.extractRunsText()
            ?: descShelf?.get("description")?.extractRunsText()
        val subButton = header?.get("subscriptionButton")?.asObjectOrNull()
            ?.get("subscribeButtonRenderer")?.asObjectOrNull()
        val subscribers = subButton?.get("longSubscriberCountText")?.extractRunsText()
            ?: subButton?.get("subscriberCountText")?.extractRunsText()
            ?: header?.get("subtitle")?.extractRunsText()
                ?.takeIf { it.contains("subscriber", ignoreCase = true) }
        val monthlyListeners = header?.get("monthlyListenerCount")?.extractRunsText()
        val totalViews = descShelf?.get("subheader")?.extractRunsText()
            ?.trim()?.takeIf { it.isNotEmpty() }
        val channelHandle = header?.get("subtitle")?.extractRunsText()
            ?.trim()?.takeIf { it.startsWith("@") }

        return ArtistDetail(
            id = artistId,
            name = name,
            artworkUrl = artwork,
            topSongs = topSongs,
            albums = releases.filter { it.isAlbum },
            singles = releases.filterNot { it.isAlbum },
            sections = sections,
            description = description?.trim()?.takeIf { it.isNotEmpty() },
            subscriberCount = subscribers?.trim()?.takeIf { it.isNotEmpty() },
            monthlyListeners = monthlyListeners?.trim()?.takeIf { it.isNotEmpty() },
            totalViews = totalViews,
            channelHandle = channelHandle,
            allSongsPlaylistId = allSongsPlaylistId,
        )
    }

    fun extractBestAudioStreamUrl(root: JsonObject, quality: AudioQualityConfig): String? =
        selectBestAudioStreamUrl(root, quality)

    fun parseDurationTextToMs(text: String?): Long {
        if (text.isNullOrBlank()) return 0L
        val parts = text.trim().split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> (parts[0] * 60L + parts[1]) * 1_000L
            3 -> (parts[0] * 3_600L + parts[1] * 60L + parts[2]) * 1_000L
            else -> 0L
        }
    }

    fun parseAccountProfile(root: JsonObject): com.kyawzinlinn.sonora.domain.model.AccountProfile? {
        val header = collectObjectsByKey(root, "activeAccountHeaderRenderer").firstOrNull() ?: return null
        val name = header["accountName"]?.extractRunsText()?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val handle = header["channelHandle"]?.extractRunsText()?.trim()?.takeIf { it.isNotEmpty() }
            ?: header["email"]?.extractRunsText()?.trim()?.takeIf { it.isNotEmpty() }
        val avatar = header["accountPhoto"]?.let { extractThumbnailUrl(JsonObject(mapOf("thumbnail" to it))) }
        val rawText = root.toString()
        val isPremium = rawText.contains("Music Premium", ignoreCase = true) ||
            rawText.contains("YouTube Premium", ignoreCase = true)
        return com.kyawzinlinn.sonora.domain.model.AccountProfile(
            name = name,
            handle = handle,
            avatarUrl = avatar,
            isPremium = isPremium,
        )
    }

    fun parseLibraryPlaylists(root: JsonObject): List<PlaylistSummary> =
        collectObjectsByKey(root, "musicTwoRowItemRenderer")
            .mapNotNull(::parseTwoRowPlaylistOrAlbum)
            .filter { it.id != "LM" && it.id != "VLLM" && it.id != "SE" && it.id != "VLSE" }
            .distinctBy { it.id }

    fun parseLibraryArtists(root: JsonObject): List<ArtistSummary> {
        val twoRow = collectObjectsByKey(root, "musicTwoRowItemRenderer").mapNotNull(::parseTwoRowArtist)
        val responsive = collectObjectsByKey(root, "musicResponsiveListItemRenderer").mapNotNull { r ->
            val browseId = r["navigationEndpoint"]?.asObjectOrNull()
                ?.get("browseEndpoint")?.asObjectOrNull()
                ?.get("browseId")?.asStringOrNull()
                ?.takeIf { it.startsWith("UC") }
                ?: return@mapNotNull null
            val cols = r["flexColumns"]?.asArrayOrNull() ?: return@mapNotNull null
            val title = cols.getOrNull(0)?.asObjectOrNull()
                ?.get("musicResponsiveListItemFlexColumnRenderer")?.asObjectOrNull()
                ?.get("text")?.extractRunsText()?.trim()?.takeIf { it.isNotEmpty() }
                ?: return@mapNotNull null
            val sub = cols.getOrNull(1)?.asObjectOrNull()
                ?.get("musicResponsiveListItemFlexColumnRenderer")?.asObjectOrNull()
                ?.get("text")?.extractRunsText()?.trim()?.takeIf { it.isNotEmpty() }
            ArtistSummary(
                id = browseId,
                name = title,
                artworkUrl = extractThumbnailUrl(r),
                subscriberCount = sub,
            )
        }
        return (twoRow + responsive).distinctBy { it.id }
    }

    fun parseLibrarySongs(root: JsonObject): List<SongItem> =
        collectObjectsByKey(root, "musicResponsiveListItemRenderer")
            .mapNotNull(::parseResponsiveSong)
            .distinctBy { it.id }
}
