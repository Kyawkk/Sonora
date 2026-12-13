package com.kyawzinlinn.sonora.data.network

import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.common.AppText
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

internal object InnerTubeParser {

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
                ?: AppText.get(R.string.fallback_featured)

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
        return if (loose.isEmpty()) emptyList() else listOf(BrowseCategorySection(AppText.get(R.string.moods_genres_title), loose))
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

    /** Playlists saved in the account's library (the "Playlists" grid), without likes and episodes. */
    fun parseLibraryPlaylists(root: JsonObject): List<PlaylistSummary> =
        collectObjectsByKey(root, "musicTwoRowItemRenderer")
            .mapNotNull { parseTwoRowPlaylistOrAlbum(it) }
            .map { it.copy(id = it.id.removePrefix("VL")) }
            .filter { it.id != "LM" && it.id != "SE" && it.id.isNotBlank() }
            .distinctBy { it.id }

    /** Artists the account subscribes to (rows of the library's artists page). */
    fun parseLibraryArtists(root: JsonObject): List<ArtistSummary> =
        collectObjectsByKey(root, "musicResponsiveListItemRenderer").mapNotNull { item ->
            val id = item["navigationEndpoint"]?.asObjectOrNull()?.get("browseEndpoint")?.asObjectOrNull()
                ?.get("browseId")?.asStringOrNull()
                ?: return@mapNotNull null
            if (!id.startsWith("UC")) return@mapNotNull null
            val name = extractFlexColumnText(item, 0) ?: return@mapNotNull null
            ArtistSummary(
                id = id,
                name = name,
                artworkUrl = extractThumbnailUrl(item),
                subscriberCount = extractFlexColumnText(item, 1),
            )
        }.distinctBy { it.id }

    /** Name, handle and picture of the signed-in account from the account menu answer. */
    fun parseAccountProfile(root: JsonObject): com.kyawzinlinn.sonora.domain.model.AccountProfile? {
        val header = collectObjectsByKey(root, "activeAccountHeaderRenderer").firstOrNull() ?: return null
        val avatar = header["accountPhoto"]?.asObjectOrNull()?.get("thumbnails")?.asArrayOrNull()
            ?.lastOrNull()?.asObjectOrNull()?.get("url")?.asStringOrNull()
        return com.kyawzinlinn.sonora.domain.model.AccountProfile(
            name = header["accountName"]?.extractRunsText(),
            handle = header["channelHandle"]?.extractRunsText(),
            avatarUrl = avatar?.let { if (it.startsWith("//")) "https:$it" else it },
        )
    }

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

    private fun extractContinuation(root: JsonObject): String? =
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

        val title = header?.get("title")?.extractRunsText() ?: AppText.get(R.string.fallback_playlist)
        val subtitle = header?.get("subtitle")?.extractRunsText()
            ?: header?.get("straplineTextOne")?.extractRunsText().orEmpty()
        val artwork = header?.let(::extractThumbnailUrl)

        val songs = collectObjectsByKey(root, "musicResponsiveListItemRenderer")
            .mapNotNull(::parseResponsiveSong)
            .distinctBy { it.id }

        return PlaylistDetail(
            id = playlistId,
            title = title,
            subtitle = subtitle,
            artworkUrl = artwork ?: songs.firstOrNull()?.artworkUrl,
            isAlbum = playlistId.startsWith("MPREb") || playlistId.startsWith("OLAK"),
            songs = songs,
            // Carousels only: the track list itself is a list shelf.
            sections = parseSectionsInOrder(root, kinds = setOf("musicCarouselShelfRenderer")),
        )
    }

    fun parseArtistDetail(artistId: String, root: JsonObject): ArtistDetail {
        val header = collectObjectsByKey(root, "musicImmersiveHeaderRenderer").firstOrNull()
            ?: collectObjectsByKey(root, "musicVisualHeaderRenderer").firstOrNull()
        val name = header?.get("title")?.extractRunsText() ?: AppText.get(R.string.fallback_artist)
        val artwork = header?.let(::extractThumbnailUrl)

        val topSongs = collectObjectsByKey(root, "musicResponsiveListItemRenderer")
            .mapNotNull(::parseResponsiveSong)
            .distinctBy { it.id }
            .take(10)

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

        val description = header?.get("description")?.extractRunsText()
            ?: collectObjectsByKey(root, "musicDescriptionShelfRenderer")
                .firstNotNullOfOrNull { it["description"]?.extractRunsText() }
        val subscribers = header?.get("subscriptionButton")?.asObjectOrNull()
            ?.get("subscribeButtonRenderer")?.asObjectOrNull()
            ?.get("subscriberCountText")?.extractRunsText()
        val monthlyListeners = header?.get("monthlyListenerCount")?.extractRunsText()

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
            allSongsPlaylistId = allSongsPlaylistId,
        )
    }

    fun extractBestAudioStreamUrl(root: JsonObject, quality: AudioQualityConfig): String? {
        val streamingData = root["streamingData"]?.asObjectOrNull() ?: return null
        val adaptive = streamingData["adaptiveFormats"]?.asArrayOrNull().orEmpty()
            .mapNotNull { it.asObjectOrNull() }
            .filter { format ->
                val mimeType = format["mimeType"]?.asStringOrNull().orEmpty()
                val url = format["url"]?.asStringOrNull()
                mimeType.startsWith("audio/") && !url.isNullOrBlank()
            }

        val compatibleAdaptive = adaptive.filter { audioCompatibilityScore(it) >= 2 }
        val pool = when {
            compatibleAdaptive.isNotEmpty() -> compatibleAdaptive
            adaptive.isNotEmpty() -> adaptive.filter { audioCompatibilityScore(it) > 0 }
            else -> streamingData["formats"]?.asArrayOrNull().orEmpty()
                .mapNotNull { it.asObjectOrNull() }
                .filter { !it["url"]?.asStringOrNull().isNullOrBlank() }
        }

        if (pool.isEmpty()) return null

        val sorted = pool.sortedBy { it["bitrate"]?.asIntOrNull() ?: 0 }
        val chosen = when (quality) {
            AudioQualityConfig.LOW -> sorted.first()
            AudioQualityConfig.MEDIUM -> sorted[sorted.lastIndex / 2]
            AudioQualityConfig.HIGH -> {
                val maxScore = sorted.maxOf { audioCompatibilityScore(it) }
                sorted.lastOrNull { audioCompatibilityScore(it) == maxScore } ?: sorted.last()
            }
        }
        return chosen["url"]?.asStringOrNull()
    }

    private fun audioCompatibilityScore(format: JsonObject): Int {
        val mime = format["mimeType"]?.asStringOrNull().orEmpty().lowercase()
        if (mime.contains("ec-3") ||
            mime.contains("ac-3") ||
            mime.contains("eac3") ||
            mime.contains("dolby") ||
            mime.contains("iamf")
        ) {
            return 0
        }
        if ((mime.contains("mp4a") || mime.contains("aac")) && mime.contains("mp4")) {
            return 3
        }
        if (mime.contains("opus") || mime.contains("vorbis")) {
            return 2
        }
        return 1
    }

    private fun parseResponsiveSong(renderer: JsonObject): SongItem? {
        val videoId = renderer["playlistItemData"]?.asObjectOrNull()
            ?.get("videoId")?.asStringOrNull()
            ?: renderer["navigationEndpoint"]?.asObjectOrNull()
                ?.get("watchEndpoint")?.asObjectOrNull()
                ?.get("videoId")?.asStringOrNull()
            ?: return null

        val title = extractFlexColumnText(renderer, 0) ?: return null
        val secondaryRuns = extractFlexColumnRuns(renderer, 1)
        val artist = artistFromRuns(secondaryRuns)
        val durationText = secondaryRuns.lastOrNull { it.isDuration }?.text
            ?: extractFixedColumnText(renderer)
        val linkedRuns = (1 until (renderer["flexColumns"]?.asArrayOrNull()?.size ?: 0))
            .flatMap { extractFlexColumnRuns(renderer, it) }
        val (artistId, albumId) = runBrowseIds(linkedRuns)

        return SongItem(
            id = videoId,
            title = title,
            artist = artist,
            artistId = artistId,
            albumId = albumId,
            artworkUrl = extractThumbnailUrl(renderer),
            durationMs = parseDurationTextToMs(durationText),
        )
    }

    private fun parseTwoRowSong(renderer: JsonObject): SongItem? {
        val videoId = renderer["navigationEndpoint"]?.asObjectOrNull()
            ?.get("watchEndpoint")?.asObjectOrNull()
            ?.get("videoId")?.asStringOrNull()
            ?: return null
        val title = renderer["title"]?.extractRunsText() ?: return null
        val subtitleRuns = renderer["subtitle"]?.asObjectOrNull()?.get("runs")?.asArrayOrNull()
            ?.mapNotNull { it.asObjectOrNull() }
            ?.map { RunSegment(it["text"]?.asStringOrNull().orEmpty(), extractRunBrowseId(it)) }
            .orEmpty()
        val artist = artistFromRuns(subtitleRuns).ifBlank { renderer["subtitle"]?.extractRunsText().orEmpty() }
        val (artistId, albumId) = runBrowseIds(subtitleRuns)
        return SongItem(
            id = videoId,
            title = title,
            artist = artist,
            artistId = artistId,
            albumId = albumId,
            artworkUrl = extractThumbnailUrl(renderer),
        )
    }

    private fun parseTwoRowPlaylistOrAlbum(renderer: JsonObject): PlaylistSummary? {
        val browseEndpoint = renderer["navigationEndpoint"]?.asObjectOrNull()
            ?.get("browseEndpoint")?.asObjectOrNull()
            ?: return null
        val browseId = browseEndpoint["browseId"]?.asStringOrNull() ?: return null
        if (browseId.startsWith("UC")) return null
        val title = renderer["title"]?.extractRunsText() ?: return null
        val subtitle = renderer["subtitle"]?.extractRunsText().orEmpty()
        val pageType = browseEndpoint["browseEndpointContextSupportedConfigs"]?.asObjectOrNull()
            ?.get("browseEndpointContextMusicConfig")?.asObjectOrNull()
            ?.get("pageType")?.asStringOrNull()
        val isAlbum = pageType == "MUSIC_PAGE_TYPE_ALBUM" || browseId.startsWith("MPREb")

        return PlaylistSummary(
            id = browseId,
            title = title,
            subtitle = subtitle,
            artworkUrl = extractThumbnailUrl(renderer),
            isAlbum = isAlbum,
        )
    }

    internal fun parseDurationTextToMs(text: String?): Long {
        if (text.isNullOrBlank()) return 0L
        val parts = text.trim().split(":").mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            2 -> (parts[0] * 60L + parts[1]) * 1_000L
            3 -> (parts[0] * 3_600L + parts[1] * 60L + parts[2]) * 1_000L
            else -> 0L
        }
    }

    private data class RunSegment(val text: String, val browseId: String? = null) {
        val isSeparator: Boolean get() = text.trim() == "•" || text.trim() == "·"
        val isDuration: Boolean get() = DURATION_REGEX.matches(text.trim())
    }

    private fun extractFlexColumnText(renderer: JsonObject, index: Int): String? {
        val runs = extractFlexColumnRuns(renderer, index)
        if (runs.isEmpty()) return null
        return runs.joinToString(separator = "") { it.text }.trim().takeIf { it.isNotEmpty() }
    }

    private fun extractFlexColumnRuns(renderer: JsonObject, index: Int): List<RunSegment> {
        val columns = renderer["flexColumns"]?.asArrayOrNull() ?: return emptyList()
        val column = columns.getOrNull(index)?.asObjectOrNull() ?: return emptyList()
        val runs = column["musicResponsiveListItemFlexColumnRenderer"]?.asObjectOrNull()
            ?.get("text")?.asObjectOrNull()
            ?.get("runs")?.asArrayOrNull()
            ?: return emptyList()
        return runs.mapNotNull { run ->
            val obj = run.asObjectOrNull() ?: return@mapNotNull null
            val text = obj["text"]?.asStringOrNull() ?: return@mapNotNull null
            RunSegment(text, extractRunBrowseId(obj))
        }
    }

    private fun extractRunBrowseId(run: JsonObject): String? =
        run["navigationEndpoint"]?.asObjectOrNull()
            ?.get("browseEndpoint")?.asObjectOrNull()
            ?.get("browseId")?.asStringOrNull()
            ?.takeIf { it.isNotBlank() }

    /**
     * The artist part of a song's subtitle runs. Search results put a type label first
     * ("Song • Artist • Album • 3:21", "Video • Channel • 2.7K views • 1:24:43"), other lists start
     * with the artist. Prefer the runs linked to artist pages (keeping "A, B & C" together), and
     * otherwise skip type labels, view counts and durations.
     */
    private fun artistFromRuns(runs: List<RunSegment>): String {
        val linked = runs.indices.filter { runs[it].browseId?.startsWith("UC") == true }
        if (linked.isNotEmpty()) {
            val first = linked.first()
            // Extend through the joining runs (", ", " & ") up to the last linked run before a "•".
            var last = first
            for (i in first + 1 until runs.size) {
                if (runs[i].isSeparator) break
                if (runs[i].browseId?.startsWith("UC") == true) last = i
            }
            return runs.subList(first, last + 1).joinToString("") { it.text }.trim()
        }
        val parts = runs.filterNot { it.isSeparator || it.isDuration }.map { it.text.trim() }.filter { it.isNotEmpty() }
        val candidates = parts.filterIndexed { index, text ->
            !(index == 0 && parts.size > 1 && text.lowercase() in TYPE_LABELS) && !VIEWS_REGEX.containsMatchIn(text)
        }
        return candidates.firstOrNull() ?: parts.firstOrNull().orEmpty()
    }

    /** Browse ids linked from a list of runs — used to find a song's artist (UC…) and album (MPREb…). */
    private fun runBrowseIds(runs: List<RunSegment>): Pair<String?, String?> {
        val ids = runs.mapNotNull { it.browseId }
        return ids.firstOrNull { it.startsWith("UC") } to ids.firstOrNull { it.startsWith("MPREb") }
    }

    private fun extractFixedColumnText(renderer: JsonObject): String? {
        val columns = renderer["fixedColumns"]?.asArrayOrNull() ?: return null
        val column = columns.firstOrNull()?.asObjectOrNull() ?: return null
        return column["musicResponsiveListItemFixedColumnRenderer"]?.asObjectOrNull()
            ?.get("text")?.extractRunsText()
    }

    private fun extractThumbnailUrl(renderer: JsonObject): String? {
        val thumbnails = collectObjectsByKey(renderer, "thumbnails")
            .firstOrNull()?.get("thumbnails")?.asArrayOrNull()
            ?: renderer["thumbnail"]?.asObjectOrNull()
                ?.get("musicThumbnailRenderer")?.asObjectOrNull()
                ?.get("thumbnail")?.asObjectOrNull()
                ?.get("thumbnails")?.asArrayOrNull()
            ?: renderer["thumbnailRenderer"]?.asObjectOrNull()
                ?.get("musicThumbnailRenderer")?.asObjectOrNull()
                ?.get("thumbnail")?.asObjectOrNull()
                ?.get("thumbnails")?.asArrayOrNull()
            // Queue / radio rows (playlistPanelVideoRenderer): thumbnail = { thumbnails: [...] }.
            ?: renderer["thumbnail"]?.asObjectOrNull()?.get("thumbnails")?.asArrayOrNull()
            ?: collectObjectsByKey(renderer, "thumbnail")
                .firstNotNullOfOrNull { it["thumbnails"]?.asArrayOrNull() }

        val lastUrl = thumbnails?.lastOrNull()?.asObjectOrNull()?.get("url")?.asStringOrNull()
        return lastUrl?.let { url ->
            if (url.startsWith("//")) "https:$url" else url
        }
    }

    private fun collectObjectsByKey(element: JsonElement, key: String): List<JsonObject> {
        val results = mutableListOf<JsonObject>()
        fun walk(node: JsonElement) {
            when (node) {
                is JsonObject -> {
                    val target = node[key]?.asObjectOrNull()
                    if (target != null) {
                        results.add(target)
                    }
                    for ((_, child) in node) {
                        walk(child)
                    }
                }
                is JsonArray -> node.forEach(::walk)
                else -> Unit
            }
        }
        walk(element)
        return results
    }

    private fun JsonElement.extractRunsText(): String? {
        val obj = asObjectOrNull() ?: return asStringOrNull()
        val runs = obj["runs"]?.asArrayOrNull()
        if (runs != null) {
            return runs.mapNotNull { it.asObjectOrNull()?.get("text")?.asStringOrNull() }
                .joinToString(separator = "")
                .trim()
                .takeIf { it.isNotEmpty() }
        }
        return obj["simpleText"]?.asStringOrNull()
    }

    private fun JsonElement.asObjectOrNull(): JsonObject? = this as? JsonObject
    private fun JsonElement.asArrayOrNull(): JsonArray? = this as? JsonArray
    private fun JsonElement.asStringOrNull(): String? = runCatching { jsonPrimitive.content }.getOrNull()
    private fun JsonElement.asLongOrNull(): Long? =
        runCatching { jsonPrimitive.longOrNull ?: jsonPrimitive.content.toLongOrNull() }.getOrNull()
    private fun JsonElement.asIntOrNull(): Int? = runCatching { jsonPrimitive.intOrNull ?: jsonPrimitive.longOrNull?.toInt() }.getOrNull()

    private val DURATION_REGEX = Regex("""^\d+:\d{2}(:\d{2})?$""")
    private val VIEWS_REGEX = Regex("""^[\d.,]+\s*[KMBkmb]?\s+(views|plays|lượt xem|回視聴|回再生|次观看|次觀看|조회수)""")

    private val VIDEO_LABELS = setOf("video", "동영상", "動画", "วิดีโอ", "视频", "影片", "ဗီဒီယို")

    /** Result-type labels YouTube Music puts first in search subtitles, in the app's languages. */
    private val TYPE_LABELS = setOf(
        "song", "video", "episode", "podcast", "single", "ep", "album",
        "bài hát", "video", "노래", "동영상", "曲", "動画", "เพลง", "วิดีโอ", "歌曲", "视频", "影片",
        "သီချင်း", "ဗီဒီယို",
    )
}
