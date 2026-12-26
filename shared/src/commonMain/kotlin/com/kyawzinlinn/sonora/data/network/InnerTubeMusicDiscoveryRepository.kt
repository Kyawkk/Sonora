package com.kyawzinlinn.sonora.data.network

import com.kyawzinlinn.sonora.common.BoundedCache
import com.kyawzinlinn.sonora.common.SharedText
import com.kyawzinlinn.sonora.common.SharedTexts
import com.kyawzinlinn.sonora.common.currentTimeMillis
import com.kyawzinlinn.sonora.common.logWarn
import com.kyawzinlinn.sonora.common.runCatchingCancellable
import kotlin.concurrent.Volatile
import com.kyawzinlinn.sonora.domain.model.AppError
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.ArtistDetail
import com.kyawzinlinn.sonora.domain.model.AudioQualityConfig
import com.kyawzinlinn.sonora.domain.model.PlaylistDetail
import com.kyawzinlinn.sonora.data.auth.YouTubeAuthManager
import com.kyawzinlinn.sonora.domain.model.AccountLibraryData
import com.kyawzinlinn.sonora.domain.model.AccountProfile
import com.kyawzinlinn.sonora.domain.model.SearchResults
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.BrowseCategorySection
import com.kyawzinlinn.sonora.domain.repository.CategoryPage
import com.kyawzinlinn.sonora.domain.repository.HomeFeed
import com.kyawzinlinn.sonora.domain.repository.HomeShelf
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import com.kyawzinlinn.sonora.domain.repository.YouTubeLyrics
import com.kyawzinlinn.sonora.domain.repository.PaginatedSearchResults
import com.kyawzinlinn.sonora.domain.repository.SearchFilter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

class InnerTubeMusicDiscoveryRepository(
    private val transport: HttpTransport,
    private val json: Json,
    private val streamHeaders: StreamHeaderSink? = null,
    private val clientLocale: ContentLocale? = null,
    private val authManager: YouTubeAuthManager? = null,
) : MusicDiscoveryRepository {

    /** Listener's language / region, so YouTube Music returns local charts, moods and picks. */
    private val clientHl: String get() = clientLocale?.hl ?: "en"
    private val clientGl: String get() = clientLocale?.gl ?: "US"

    /** Date-based WEB_REMIX version, so the client never goes stale. */
    private val webRemixVersion: String by lazy { webRemixClientVersion(currentTimeMillis()) }


    override suspend fun getHomeFeed(): AppResult<HomeFeed> = safeCall {
        coroutineScope {
            val homeDeferred = async {
                runCatchingCancellable {
                    val root = postInnerTube("browse", webRemixContext(browseId = "FEmusic_home"))
                    InnerTubeParser.parseHomeFeed(root)
                }
            }
            val exploreDeferred = async {
                runCatchingCancellable {
                    val root = postInnerTube("browse", webRemixContext(browseId = "FEmusic_explore"))
                    InnerTubeParser.parseHomeFeed(root)
                }
            }
            val chartsDeferred = async {
                runCatchingCancellable {
                    val root = postInnerTube("browse", webRemixContext(browseId = "FEmusic_charts"))
                    InnerTubeParser.parseHomeFeed(root)
                }
            }
            val newReleasesDeferred = async {
                runCatchingCancellable {
                    val root = postInnerTube("browse", webRemixContext(browseId = "FEmusic_new_releases"))
                    InnerTubeParser.parseHomeFeed(root)
                }
            }

            val homeResult = homeDeferred.await()
            val exploreResult = exploreDeferred.await()
            val chartsResult = chartsDeferred.await()
            val newReleasesResult = newReleasesDeferred.await()

            val homeFeed = homeResult.getOrNull()
            val exploreFeed = exploreResult.getOrNull()
            val chartsFeed = chartsResult.getOrNull()
            val newReleasesFeed = newReleasesResult.getOrNull()

            if (homeFeed == null && exploreFeed == null && chartsFeed == null && newReleasesFeed == null) {
                throw (homeResult.exceptionOrNull()
                    ?: exploreResult.exceptionOrNull()
                    ?: chartsResult.exceptionOrNull()
                    ?: NetworkIOException("Failed to load home feed"))
            }

            val combinedShelves = buildList {
                val seenTitles = mutableSetOf<String>()
                val allShelves = homeFeed?.shelves.orEmpty() +
                    newReleasesFeed?.shelves.orEmpty() +
                    exploreFeed?.shelves.orEmpty() +
                    chartsFeed?.shelves.orEmpty()
                for (shelf in allShelves) {
                    if (seenTitles.add(shelf.title.lowercase())) {
                        add(shelf)
                    }
                }
            }

            HomeFeed(
                shelves = combinedShelves,
                suggestedPlaylists = (homeFeed?.suggestedPlaylists.orEmpty() +
                    newReleasesFeed?.suggestedPlaylists.orEmpty() +
                    exploreFeed?.suggestedPlaylists.orEmpty() +
                    chartsFeed?.suggestedPlaylists.orEmpty())
                    .distinctBy { it.id }
                    .take(40),
                recommendedSongs = (homeFeed?.recommendedSongs.orEmpty() +
                    newReleasesFeed?.recommendedSongs.orEmpty() +
                    exploreFeed?.recommendedSongs.orEmpty() +
                    chartsFeed?.recommendedSongs.orEmpty())
                    .distinctBy { it.id }
                    .take(40),
                moodChips = homeFeed?.moodChips.orEmpty(),
                continuation = homeFeed?.continuation,
            )
        }
    }

    override suspend fun getHomeFeedPage(continuation: String): AppResult<HomeFeed> = safeCall {
        val body = buildJsonObject {
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", "WEB_REMIX")
                    put("clientVersion", webRemixVersion)
                    put("hl", clientHl)
                    put("gl", clientGl)
                }
            }
            put("continuation", continuation)
        }
        val token = percentEncode(continuation)
        val root = postInnerTube(
            "browse",
            body,
            extraQuery = "&ctoken=$token&continuation=$token&type=next",
        )
        InnerTubeParser.parseHomeFeed(root)
    }

    override suspend fun getRadio(videoId: String): AppResult<List<SongItem>> = safeCall {
        val body = buildJsonObject {
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", "WEB_REMIX")
                    put("clientVersion", webRemixVersion)
                    put("hl", clientHl)
                    put("gl", clientGl)
                }
            }
            put("videoId", videoId)
            put("playlistId", "RDAMVM$videoId")
            put("isAudioOnly", true)
            put("enablePersistentPlaylistPanel", true)
            put("tunerSettingValue", "AUTOMIX_SETTING_NORMAL")
        }
        InnerTubeParser.parseRadio(postInnerTube("next", body))
    }

    /** The player's "next" panel for a playlist: its songs in order (regular YouTube playlists included). */
    private suspend fun fetchPlaylistPanel(playlistId: String, videoId: String?): JsonObject {
        val body = buildJsonObject {
            putJsonObject("context") {
                putJsonObject("client") {
                    put("clientName", "WEB_REMIX")
                    put("clientVersion", webRemixVersion)
                    put("hl", clientHl)
                    put("gl", clientGl)
                }
            }
            put("playlistId", playlistId)
            if (!videoId.isNullOrBlank()) put("videoId", videoId)
            put("enablePersistentPlaylistPanel", true)
        }
        return postInnerTube("next", body)
    }

    override suspend fun getTrackLyrics(videoId: String): AppResult<YouTubeLyrics?> = safeCall {
        val next = postInnerTube(
            "next",
            buildJsonObject {
                putJsonObject("context") {
                    putJsonObject("client") {
                        put("clientName", "WEB_REMIX")
                        put("clientVersion", webRemixVersion)
                        put("hl", clientHl)
                        put("gl", clientGl)
                    }
                }
                put("videoId", videoId)
            },
        )
        val lyricsId = InnerTubeParser.parseLyricsBrowseId(next) ?: return@safeCall null

        // Fetch timed (ANDROID_MUSIC) and plain (WEB_REMIX) lyrics in parallel.
        val (timed, plain) = kotlinx.coroutines.coroutineScope {
            val timedDeferred = async {
                runCatchingCancellable {
                    val root = postInnerTube(
                        "browse",
                        buildJsonObject {
                            putJsonObject("context") {
                                putJsonObject("client") {
                                    put("clientName", "ANDROID_MUSIC")
                                    put("clientVersion", "7.21.50")
                                    put("hl", clientHl)
                                    put("gl", clientGl)
                                }
                            }
                            put("browseId", lyricsId)
                        },
                        userAgentOverride = "com.google.android.apps.youtube.music/7.21.50 (Linux; U; Android 11) gzip",
                    )
                    InnerTubeParser.parseTimedLyrics(root)
                }.getOrDefault(emptyList())
            }
            val plainDeferred = async {
                runCatchingCancellable {
                    InnerTubeParser.parsePlainLyrics(postInnerTube("browse", webRemixContext(browseId = lyricsId)))
                }.getOrNull()
            }
            timedDeferred.await() to plainDeferred.await()
        }

        when {
            timed.isNotEmpty() -> YouTubeLyrics(
                plainText = plain?.first ?: timed.joinToString("\n") { it.second },
                timedLines = timed,
                source = plain?.second,
            )
            plain != null -> YouTubeLyrics(plain.first, emptyList(), plain.second)
            else -> null
        }
    }

    private val sharedSongs = BoundedCache<String, List<SongItem>>(maxSize = 8)

    override fun rememberPlaylistSongs(playlistId: String, songs: List<SongItem>) {
        if (songs.isNotEmpty()) sharedSongs[playlistId.removePrefix("VL")] = songs
    }

    private val MAX_WEB_PLAYLIST_PAGES = 30

    private val sharedStartVideo = BoundedCache<String, String>(maxSize = 32)

    override fun rememberPlaylistStart(playlistId: String, videoId: String) {
        sharedStartVideo[playlistId.removePrefix("VL")] = videoId
    }

    private fun webContext() = buildJsonObject {
        putJsonObject("client") {
            put("clientName", "WEB")
            put("clientVersion", "2.20250101.00.00")
            put("hl", clientHl)
            put("gl", clientGl)
        }
    }

    private suspend fun postWeb(body: JsonObject): JsonObject = postJsonUrl(
        url = "https://www.youtube.com/youtubei/v1/browse?prettyPrint=false",
        payload = body,
        origin = "https://www.youtube.com",
    )

    /** Whole regular YouTube playlist: first page plus every "next page" (100 songs each). */
    private suspend fun fetchWebPlaylistAll(playlistId: String): Pair<List<SongItem>, String?> {
        val first = postWeb(
            buildJsonObject {
                put("context", webContext())
                put("browseId", "VL" + playlistId)
            },
        )
        val title = InnerTubeParser.parseWebPlaylistTitle(first)
        val songs = LinkedHashMap<String, SongItem>()
        InnerTubeParser.parseWebPlaylistSongs(first).forEach { songs[it.id] = it }
        var token = InnerTubeParser.parseWebContinuationToken(first)
        var pages = 0
        while (token != null && pages < MAX_WEB_PLAYLIST_PAGES) {
            val current: String = token
            val next = runCatchingCancellable {
                postWeb(
                    buildJsonObject {
                        put("context", webContext())
                        put("continuation", current)
                    },
                )
            }.getOrNull() ?: break
            val before = songs.size
            InnerTubeParser.parseWebPlaylistSongs(next).forEach { if (it.id !in songs) songs[it.id] = it }
            if (songs.size == before) break
            token = InnerTubeParser.parseWebContinuationToken(next)
            pages++
        }
        return songs.values.toList() to title
    }

    override suspend fun getPlaylistQueue(playlistId: String, videoId: String?): AppResult<List<SongItem>> = safeCall {
        InnerTubeParser.parseRadio(fetchPlaylistPanel(playlistId, videoId))
    }

    override suspend fun getMoodsAndGenres(): AppResult<List<BrowseCategorySection>> = safeCall {
        val root = postInnerTube("browse", webRemixContext(browseId = "FEmusic_moods_and_genres"))
        InnerTubeParser.parseMoodsAndGenres(root)
    }

    override suspend fun getCategoryPage(
        browseId: String?,
        params: String?,
        title: String,
        continuation: String?,
    ): AppResult<CategoryPage> {
        return safeCall {
            when {
                !continuation.isNullOrBlank() && continuation.startsWith(SEARCH_MULTI_CONT_PREFIX) -> {
                    val parts = continuation.removePrefix(SEARCH_MULTI_CONT_PREFIX).split('|')
                    val query = parts.getOrNull(0)?.let(::percentDecode)?.ifBlank { title } ?: title
                    fun decodeCursor(raw: String?): Pair<Boolean, String?> = when (raw) {
                        null, "" -> false to null
                        "_" -> true to null
                        else -> true to raw
                    }
                    val (fetchSongs, songsTok) = decodeCursor(parts.getOrNull(1))
                    val (fetchPlaylists, playlistsTok) = decodeCursor(parts.getOrNull(2))
                    val (fetchVideos, videosTok) = decodeCursor(parts.getOrNull(3))
                    val (fetchAlbums, albumsTok) = decodeCursor(parts.getOrNull(4))

                    coroutineScope {
                        val songsDef = if (fetchSongs) async { searchCategory(query, SearchFilter.SONGS, songsTok) } else null
                        val playlistsDef = if (fetchPlaylists) async { searchCategory(query, SearchFilter.PLAYLISTS, playlistsTok) } else null
                        val videosDef = if (fetchVideos) async { searchCategory(query, SearchFilter.VIDEOS, videosTok) } else null
                        val albumsDef = if (fetchAlbums) async { searchCategory(query, SearchFilter.ALBUMS, albumsTok) } else null

                        val songsRes = songsDef?.await()
                        val playlistsRes = playlistsDef?.await()
                        val videosRes = videosDef?.await()
                        val albumsRes = albumsDef?.await()

                        val songs = (songsRes as? AppResult.Success)?.data?.results?.songs.orEmpty()
                        val playlists = ((playlistsRes as? AppResult.Success)?.data?.results?.playlists.orEmpty() +
                            (albumsRes as? AppResult.Success)?.data?.results?.albums.orEmpty()).distinctBy { it.id }
                        val videos = (videosRes as? AppResult.Success)?.data?.results?.videos.orEmpty()

                        fun nextCursor(res: AppResult<PaginatedSearchResults>?, prevTok: String?, attempted: Boolean): String = when (res) {
                            is AppResult.Success -> res.data.continuation?.takeIf { it != prevTok }.orEmpty()
                            is AppResult.Failure -> if (attempted) prevTok ?: "_" else ""
                            null -> ""
                        }
                        val nextSongs = nextCursor(songsRes, songsTok, fetchSongs)
                        val nextPlaylists = nextCursor(playlistsRes, playlistsTok, fetchPlaylists)
                        val nextVideos = nextCursor(videosRes, videosTok, fetchVideos)
                        val nextAlbums = nextCursor(albumsRes, albumsTok, fetchAlbums)
                        val hasMore = nextSongs.isNotBlank() || nextPlaylists.isNotBlank() ||
                            nextVideos.isNotBlank() || nextAlbums.isNotBlank()

                        CategoryPage(
                            title = title,
                            songs = (songs + videos).distinctBy { it.id },
                            playlists = playlists,
                            continuation = if (hasMore) {
                                "$SEARCH_MULTI_CONT_PREFIX${percentEncode(query)}|$nextSongs|$nextPlaylists|$nextVideos|$nextAlbums"
                            } else {
                                null
                            },
                            sections = buildCategoryShelves(playlists, songs, videos),
                        )
                    }
                }
                !continuation.isNullOrBlank() -> {
                    val body = buildJsonObject {
                        putJsonObject("context") {
                            putJsonObject("client") {
                                put("clientName", "WEB_REMIX")
                                put("clientVersion", webRemixVersion)
                                put("hl", clientHl)
                                put("gl", clientGl)
                            }
                        }
                        put("continuation", continuation)
                    }
                    val token = percentEncode(continuation)
                    val root = postInnerTube(
                        "browse",
                        body,
                        extraQuery = "&ctoken=$token&continuation=$token&type=next",
                    )
                    InnerTubeParser.parseCategoryPage(root, title)
                }
                !browseId.isNullOrBlank() -> {
                    val body = buildJsonObject {
                        putJsonObject("context") {
                            putJsonObject("client") {
                                put("clientName", "WEB_REMIX")
                                put("clientVersion", webRemixVersion)
                                put("hl", clientHl)
                                put("gl", clientGl)
                            }
                        }
                        put("browseId", browseId)
                        if (!params.isNullOrBlank()) {
                            put("params", params)
                        }
                    }
                    val root = postInnerTube("browse", body)
                    when (browseId) {
                        "FEmusic_history", "FEmusic_liked_videos" -> CategoryPage(
                            title = title,
                            songs = InnerTubeParser.parseLibrarySongs(root),
                            playlists = emptyList(),
                            continuation = null,
                        )
                        "FEmusic_liked_playlists", "FEmusic_liked_albums" -> CategoryPage(
                            title = title,
                            songs = emptyList(),
                            playlists = InnerTubeParser.parseLibraryPlaylists(root),
                            continuation = null,
                        )
                        else -> {
                            val parsed = InnerTubeParser.parseCategoryPage(root, title)
                            if (parsed.songs.isNotEmpty() || parsed.playlists.isNotEmpty()) {
                                parsed
                            } else {
                                val fallbackQuery = "$title music"
                                val fallback = search(fallbackQuery)
                                when (fallback) {
                                    is AppResult.Success -> searchFallbackCategoryPage(title, fallbackQuery, fallback.data)
                                    is AppResult.Failure -> parsed
                                }
                            }
                        }
                    }
                }
                else -> {
                    when (val fallback = search(title)) {
                        is AppResult.Success -> searchFallbackCategoryPage(title, title, fallback.data)
                        is AppResult.Failure -> throw NetworkIOException(fallback.error.userMessage)
                    }
                }
            }
        }
    }

    override suspend fun search(query: String): AppResult<SearchResults> {
        val normalized = query.trim()
        if (normalized.isEmpty()) {
            return AppResult.Failure(AppError.InvalidInput(SharedTexts.get(SharedText.ERROR_EMPTY_QUERY)))
        }
        return safeCall {
            val body = buildJsonObject {
                putJsonObject("context") {
                    putJsonObject("client") {
                        put("clientName", "WEB_REMIX")
                        put("clientVersion", webRemixVersion)
                        put("hl", clientHl)
                        put("gl", clientGl)
                    }
                }
                put("query", normalized)
            }
            val root = postInnerTube("search", body)
            InnerTubeParser.parseSearchResults(root)
        }
    }

    override suspend fun searchCategory(
        query: String,
        filter: SearchFilter,
        continuation: String?,
    ): AppResult<PaginatedSearchResults> {
        val normalized = query.trim()
        if (normalized.isEmpty() && continuation.isNullOrBlank()) {
            return AppResult.Failure(AppError.InvalidInput(SharedTexts.get(SharedText.ERROR_EMPTY_QUERY)))
        }
        return safeCall {
            val body = buildJsonObject {
                putJsonObject("context") {
                    putJsonObject("client") {
                        put("clientName", "WEB_REMIX")
                        put("clientVersion", webRemixVersion)
                        put("hl", clientHl)
                        put("gl", clientGl)
                    }
                }
                if (!continuation.isNullOrBlank()) {
                    put("continuation", continuation)
                } else {
                    put("query", normalized)
                    put("params", filter.params)
                }
            }
            // Next pages: the web client also sends the token as ctoken/continuation query
            // parameters; the search endpoint ignores a page request without them.
            val extraQuery = if (!continuation.isNullOrBlank()) {
                val token = percentEncode(continuation)
                "&ctoken=$token&continuation=$token&type=next"
            } else {
                ""
            }
            val root = postInnerTube("search", body, extraQuery = extraQuery)
            InnerTubeParser.parseSearchResultsPage(root, limitResults = false, filter = filter)
        }
    }

    override suspend fun getSearchSuggestions(query: String): AppResult<List<String>> {
        val normalized = query.trim()
        if (normalized.isEmpty()) return AppResult.Success(emptyList())
        return safeCall {
            val url = buildUrl(
                "https://suggestqueries.google.com/complete/search",
                listOf("client" to "firefox", "ds" to "yt", "q" to normalized),
            )
            val responseBody = executeRequest(HttpRequest(url))
            val rootArray = json.parseToJsonElement(responseBody).jsonArray
            val suggestionsArray = rootArray.getOrNull(1)?.jsonArray ?: return@safeCall emptyList()
            suggestionsArray.mapNotNull { element ->
                runCatchingCancellable { element.jsonPrimitive.content }.getOrNull()?.takeIf { it.isNotBlank() }
            }
        }
    }

    override suspend fun getPlaylistDetail(playlistId: String): AppResult<PlaylistDetail> {
        val normalized = playlistId.trim()
        if (normalized.isEmpty()) {
            return AppResult.Failure(AppError.InvalidInput(SharedTexts.get(SharedText.ERROR_INVALID_PLAYLIST)))
        }
        val browseId = if (normalized.startsWith("VL") ||
            normalized.startsWith("MPREb") ||
            normalized.startsWith("OLAK")
        ) {
            normalized
        } else {
            "VL$normalized"
        }
        val primary = safeCall {
            val root = postInnerTube("browse", webRemixContext(browseId = browseId))
            val first = InnerTubeParser.parsePlaylistDetail(normalized, root)
            var token = InnerTubeParser.extractContinuation(root)
            if (token == null || first.songs.isEmpty()) {
                first
            } else {
                val allSongs = first.songs.toMutableList()
                val seenIds = first.songs.mapTo(HashSet()) { it.id }
                var pages = 0
                while (token != null && pages < 12) {
                    pages++
                    val contBody = buildJsonObject {
                        putJsonObject("context") {
                            putJsonObject("client") {
                                put("clientName", "WEB_REMIX")
                                put("clientVersion", webRemixVersion)
                                put("hl", clientHl)
                                put("gl", clientGl)
                            }
                        }
                        put("continuation", token)
                    }
                    val encoded = percentEncode(token)
                    val nextRoot = postInnerTube(
                        "browse",
                        contBody,
                        extraQuery = "&ctoken=$encoded&continuation=$encoded&type=next",
                    )
                    val nextPage = InnerTubeParser.parsePlaylistDetail(normalized, nextRoot)
                    var added = 0
                    for (song in nextPage.songs) {
                        if (seenIds.add(song.id)) {
                            allSongs.add(song)
                            added++
                        }
                    }
                    val nextToken = InnerTubeParser.extractContinuation(nextRoot)
                    token = if (added > 0 && nextToken != null && nextToken != token) nextToken else null
                }
                first.copy(songs = allSongs)
            }
        }
        if ((primary as? AppResult.Success)?.data?.songs?.isNotEmpty() == true) return primary
        if (normalized.startsWith("MPREb")) return primary

        // A regular YouTube playlist (or a mix) often has no YouTube Music page: the browse
        // answer is empty. Build the page from other sources instead of an empty "Playlist".
        val listId = normalized.removePrefix("VL")
        // 1. The regular YouTube playlist page lists every song (paged), so prefer it.
        var songs: List<SongItem> = emptyList()
        var panelTitle: String? = null
        runCatchingCancellable { fetchWebPlaylistAll(listId) }.getOrNull()?.let { (webSongs, webTitle) ->
            songs = webSongs
            panelTitle = webTitle
        }
        // 2. Mixes and other lists with no page: the player queue (needs a starting song).
        if (songs.isEmpty()) {
            val panel = runCatchingCancellable { fetchPlaylistPanel(listId, sharedStartVideo[listId]) }.getOrNull()
            songs = panel?.let { InnerTubeParser.parseRadio(it) }.orEmpty()
            panelTitle = panel?.let { InnerTubeParser.parsePlaylistPanelTitle(it) }
        }
        // 3. Whatever playback already found for this shared link.
        if (songs.isEmpty()) songs = sharedSongs[listId].orEmpty()
        if (songs.isEmpty()) return primary
        val title = (primary as? AppResult.Success)?.data?.title
            ?.takeIf { it != SharedTexts.get(SharedText.FALLBACK_PLAYLIST) }
            ?: panelTitle
            ?: SharedTexts.get(SharedText.FALLBACK_PLAYLIST)
        return AppResult.Success(
            PlaylistDetail(
                id = normalized,
                title = title,
                artworkUrl = songs.firstOrNull()?.artworkUrl,
                songs = songs,
            ),
        )
    }

    override fun rememberTikTokCreatorVideos(artistId: String, videos: List<SongItem>) {
        val handle = artistId.removePrefix(TIKTOK_USER_PREFIX).removePrefix("@").trim()
        if (handle.isEmpty() || videos.isEmpty()) return
        videos.forEach { song ->
            val vid = song.id.removePrefix(TIKTOK_ID_PREFIX)
            if (vid.isNotBlank()) {
                tiktokShareUrls[song.id] = "https://www.tiktok.com/@$handle/video/$vid"
            }
        }
        val key = handle.lowercase()
        tiktokCreatorTracks[key] = (videos + tiktokCreatorTracks[key].orEmpty())
            .distinctBy { it.id }
            .take(500)
    }

    override suspend fun getArtistDetail(artistId: String): AppResult<ArtistDetail> {
        val normalized = artistId.trim()
        if (normalized.isEmpty()) {
            return AppResult.Failure(AppError.InvalidInput(SharedTexts.get(SharedText.ERROR_INVALID_ARTIST)))
        }
        if (normalized.startsWith(TIKTOK_USER_PREFIX)) {
            return safeCall { fetchTikTokArtistDetail(normalized) }
        }
        if (normalized.startsWith(TIKTOK_VIDEO_PREFIX)) {
            return safeCall {
                val vid = normalized.removePrefix(TIKTOK_VIDEO_PREFIX)
                val resolved = resolveTikTokViaTikWm("https://www.tiktok.com/@_/video/$vid", TIKTOK_USER_AGENT)
                    ?: throw SourceUnavailableException()
                val resolvedArtistId = resolved.artistId ?: throw SourceUnavailableException()
                recordTikTokCreatorTrack(resolvedArtistId, resolved)
                fetchTikTokArtistDetail(resolvedArtistId)
            }
        }
        return safeCall {
            val root = postInnerTube("browse", webRemixContext(browseId = normalized))
            InnerTubeParser.parseArtistDetail(normalized, root)
        }
    }

    @Volatile
    private var cachedVisitorData: String? = null

    /** Resolved stream links, kept briefly so replays and skips back don't ask YouTube again. */
    private val streamCache = BoundedCache<String, CachedStream>(maxSize = 200)
    private val lastClientByVideo = BoundedCache<String, String>(maxSize = 200)
    private val failedClientsByVideo = BoundedCache<String, Set<String>>(maxSize = 200)
    private val tiktokShareUrls = BoundedCache<String, String>(maxSize = 100)
    private val tiktokCreatorTracks = BoundedCache<String, List<SongItem>>(maxSize = 50)

    override suspend fun resolveTikTokTrack(url: String): AppResult<SongItem> = safeCall {
        val normalizedUrl = url.trim()
        if (normalizedUrl.isEmpty()) throw IllegalArgumentException("Empty TikTok URL")

        val ua = TIKTOK_USER_AGENT
        val html = runCatchingCancellable {
            executeRequest(
                HttpRequest(
                    url = normalizedUrl,
                    headers = mapOf(
                        "User-Agent" to ua,
                        "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
                    ),
                ),
            )
        }.getOrNull()

        val fromHtml = html?.let { parseTikTokFromHtml(it) }
        val resolved = fromHtml ?: resolveTikTokViaTikWm(normalizedUrl, ua)
            ?: throw SourceUnavailableException()

        val trackId = "$TIKTOK_ID_PREFIX${resolved.id}"
        tiktokShareUrls[trackId] = normalizedUrl
        val expiresAt = currentTimeMillis() + STREAM_CACHE_MS
        AudioQualityConfig.entries.forEach { quality ->
            streamCache["$trackId|${quality.name}"] = CachedStream(resolved.streamUrl, ua, expiresAt)
        }
        streamHeaders?.putHeaders(
            resolved.streamUrl,
            mapOf("User-Agent" to ua, "Referer" to "https://www.tiktok.com/"),
        )
        val songItem = SongItem(
            id = trackId,
            title = resolved.title,
            artist = resolved.artist,
            artistId = resolved.artistId,
            artworkUrl = resolved.artworkUrl,
            durationMs = resolved.durationMs,
        )
        resolved.artistId?.let { recordTikTokCreatorTrack(it, resolved, songItem) }
        songItem
    }

    private data class ResolvedTikTok(
        val id: String,
        val title: String,
        val artist: String,
        val artistId: String?,
        val artworkUrl: String?,
        val durationMs: Long,
        val streamUrl: String,
    )

    private fun parseTikTokFromHtml(html: String): ResolvedTikTok? {
        val marker = """<script id="__UNIVERSAL_DATA_FOR_REHYDRATION__" type="application/json">"""
        val start = html.indexOf(marker)
        if (start < 0) return null
        val jsonStart = start + marker.length
        val jsonEnd = html.indexOf("</script>", jsonStart)
        if (jsonEnd <= jsonStart) return null
        val root = runCatchingCancellable {
            json.parseToJsonElement(html.substring(jsonStart, jsonEnd)).jsonObject
        }.getOrNull() ?: return null
        val itemStruct = collectObjectsByKey(root, "itemStruct").firstOrNull()
            ?: return null
        val id = itemStruct["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return null
        val video = itemStruct["video"]?.jsonObject
        val music = itemStruct["music"]?.jsonObject
        val author = itemStruct["author"]?.jsonObject
        val streamUrl = video?.get("playAddr")?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }
            ?: music?.get("playUrl")?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }
            ?: return null
        val rawDesc = itemStruct["desc"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val musicTitle = music?.get("title")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val title = when {
            rawDesc != null -> rawDesc
            musicTitle != null -> musicTitle
            else -> "TikTok Video"
        }
        val uniqueId = author?.get("uniqueId")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val creator = author?.get("nickname")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            ?: uniqueId?.let { "@$it" }
            ?: music?.get("authorName")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val artist = if (creator != null && !creator.equals("TikTok", ignoreCase = true)) {
            "TikTok • $creator"
        } else {
            "TikTok"
        }
        val artwork = video?.get("cover")?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }
            ?: music?.get("coverLarge")?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }
        val durationSec = video?.get("duration")?.jsonPrimitive?.longOrNull ?: 0L
        return ResolvedTikTok(
            id = id,
            title = title,
            artist = artist,
            artistId = uniqueId?.let { "$TIKTOK_USER_PREFIX$it" },
            artworkUrl = artwork,
            durationMs = durationSec * 1000L,
            streamUrl = streamUrl,
        )
    }

    private suspend fun resolveTikTokViaTikWm(url: String, ua: String): ResolvedTikTok? {
        val apiBody = runCatchingCancellable {
            executeRequest(
                HttpRequest(
                    url = "https://www.tikwm.com/api/?url=${percentEncode(url)}",
                    headers = mapOf("User-Agent" to ua),
                ),
            )
        }.getOrNull() ?: return null
        val root = runCatchingCancellable { json.parseToJsonElement(apiBody).jsonObject }.getOrNull() ?: return null
        val data = root["data"]?.jsonObject ?: return null
        val id = data["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: url.hashCode().toString()
        val streamUrl = data["play"]?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }
            ?: data["music"]?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }
            ?: return null
        val title = data["title"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            ?: data["music_info"]?.jsonObject?.get("title")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            ?: "TikTok Video"
        val authorObj = data["author"]?.jsonObject
        val uniqueId = authorObj?.get("unique_id")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val creator = authorObj?.get("nickname")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            ?: uniqueId?.let { "@$it" }
            ?: data["music_info"]?.jsonObject?.get("author")?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val artist = if (creator != null && !creator.equals("TikTok", ignoreCase = true)) {
            "TikTok • $creator"
        } else {
            "TikTok"
        }
        val artwork = data["cover"]?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }
        val durationSec = data["duration"]?.jsonPrimitive?.longOrNull ?: 0L
        return ResolvedTikTok(
            id = id,
            title = title,
            artist = artist,
            artistId = uniqueId?.let { "$TIKTOK_USER_PREFIX$it" },
            artworkUrl = artwork,
            durationMs = durationSec * 1000L,
            streamUrl = streamUrl,
        )
    }

    private fun recordTikTokCreatorTrack(
        artistId: String,
        resolved: ResolvedTikTok,
        existing: SongItem? = null,
    ) {
        val handle = artistId.removePrefix(TIKTOK_USER_PREFIX).removePrefix("@").trim().lowercase()
        if (handle.isEmpty()) return
        val trackId = "$TIKTOK_ID_PREFIX${resolved.id}"
        val item = existing ?: SongItem(
            id = trackId,
            title = resolved.title,
            artist = resolved.artist,
            artistId = artistId,
            artworkUrl = resolved.artworkUrl,
            durationMs = resolved.durationMs,
        )
        val current = tiktokCreatorTracks[handle].orEmpty()
        tiktokCreatorTracks[handle] = (listOf(item) + current).distinctBy { it.id }.take(500)
    }

    private suspend fun fetchTikTokArtistDetail(artistId: String): ArtistDetail = coroutineScope {
        val handle = artistId.removePrefix(TIKTOK_USER_PREFIX).removePrefix("@").trim()
        val ua = TIKTOK_USER_AGENT
        val mobileDef = async {
            runCatchingCancellable {
                val html = executeRequest(
                    HttpRequest(
                        url = "https://www.tiktok.com/@${percentEncode(handle)}",
                        headers = mapOf(
                            "User-Agent" to TIKTOK_MOBILE_USER_AGENT,
                            "Accept" to "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
                        ),
                    ),
                )
                parseTikTokProfileFromMobileHtml(html)
            }.getOrNull()
        }
        val postsDef = async {
            runCatchingCancellable {
                val body = executeRequest(
                    HttpRequest(
                        url = "https://www.tikwm.com/api/user/posts?unique_id=${percentEncode(handle)}&count=30",
                        headers = mapOf("User-Agent" to ua),
                    ),
                )
                if (!body.trimStart().startsWith("{")) return@runCatchingCancellable null
                json.parseToJsonElement(body).jsonObject["data"]?.jsonObject
            }.getOrNull()
        }

        val mobileProfile = mobileDef.await()
        val botMeta = if (mobileProfile == null) {
            runCatchingCancellable {
                val html = executeRequest(
                    HttpRequest(
                        url = "https://www.tiktok.com/@${percentEncode(handle)}",
                        headers = mapOf("User-Agent" to "facebookexternalhit/1.1"),
                    ),
                )
                parseTikTokProfileFromBotMeta(html)
            }.getOrNull()
        } else {
            null
        }
        val oembedName = if (mobileProfile == null && botMeta?.nickname == null) {
            runCatchingCancellable {
                val body = executeRequest(
                    HttpRequest(
                        url = "https://www.tiktok.com/oembed?url=${percentEncode("https://www.tiktok.com/@$handle")}",
                        headers = mapOf("User-Agent" to ua),
                    ),
                )
                json.parseToJsonElement(body).jsonObject["author_name"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            }.getOrNull()
        } else {
            null
        }

        val postsData = postsDef.await()
        val nickname = mobileProfile?.nickname ?: botMeta?.nickname ?: oembedName ?: "@$handle"
        val avatar = mobileProfile?.avatar ?: botMeta?.avatar
        val signature = mobileProfile?.signature

        val tikWmVideos = postsData?.get("videos")?.jsonArray.orEmpty().mapNotNull { el ->
            val v = el as? JsonObject ?: return@mapNotNull null
            val vid = v["video_id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val playUrl = v["play"]?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }
                ?: v["music"]?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }
            val trackId = "$TIKTOK_ID_PREFIX$vid"
            if (playUrl != null) {
                val expiresAt = currentTimeMillis() + STREAM_CACHE_MS
                AudioQualityConfig.entries.forEach { quality ->
                    streamCache["$trackId|${quality.name}"] = CachedStream(playUrl, ua, expiresAt)
                }
                tiktokShareUrls[trackId] = "https://www.tiktok.com/@$handle/video/$vid"
                streamHeaders?.putHeaders(playUrl, mapOf("User-Agent" to ua, "Referer" to "https://www.tiktok.com/"))
            }
            SongItem(
                id = trackId,
                title = v["title"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() } ?: "TikTok Video",
                artist = "TikTok • $nickname",
                artistId = artistId,
                artworkUrl = v["cover"]?.jsonPrimitive?.contentOrNull,
                durationMs = (v["duration"]?.jsonPrimitive?.longOrNull ?: 0L) * 1000L,
            )
        }
        val cachedVideos = tiktokCreatorTracks[handle.lowercase()].orEmpty()
        val videos = (tikWmVideos + (mobileProfile?.videos.orEmpty()) + cachedVideos).distinctBy { it.id }

        if (mobileProfile == null && botMeta == null && oembedName == null && videos.isEmpty()) {
            throw SourceUnavailableException()
        }

        ArtistDetail(
            id = artistId,
            name = nickname,
            artworkUrl = avatar ?: videos.firstOrNull()?.artworkUrl,
            topSongs = videos,
            sections = if (videos.isNotEmpty()) {
                listOf(HomeShelf(id = "tiktok_videos", title = "Videos", songs = videos))
            } else {
                emptyList()
            },
            description = signature,
            subscriberCount = mobileProfile?.followers?.let { "${formatCompactCount(it)} followers" } ?: botMeta?.followersText,
            monthlyListeners = mobileProfile?.hearts?.let { "${formatCompactCount(it)} likes" } ?: botMeta?.likesText,
            totalViews = mobileProfile?.videoCount?.let { "${formatCompactCount(it)} videos" },
            channelHandle = "@$handle",
        )
    }

    private data class TikTokProfileInfo(
        val nickname: String?,
        val avatar: String?,
        val signature: String?,
        val followers: Long? = null,
        val hearts: Long? = null,
        val videoCount: Long? = null,
        val followersText: String? = null,
        val likesText: String? = null,
        val videos: List<SongItem> = emptyList(),
    )

    private fun parseTikTokProfileFromMobileHtml(html: String): TikTokProfileInfo? {
        val marker = """<script id="__UNIVERSAL_DATA_FOR_REHYDRATION__" type="application/json">"""
        val start = html.indexOf(marker)
        if (start < 0) return null
        val jsonStart = start + marker.length
        val jsonEnd = html.indexOf("</script>", jsonStart)
        if (jsonEnd <= jsonStart) return null
        val root = runCatchingCancellable {
            json.parseToJsonElement(html.substring(jsonStart, jsonEnd)).jsonObject
        }.getOrNull() ?: return null
        val userDetail = root["__DEFAULT_SCOPE__"]?.jsonObject?.get("webapp.user-detail")?.jsonObject ?: return null
        val userInfo = userDetail["userInfo"]?.jsonObject ?: return null
        val userObj = userInfo["user"]?.jsonObject ?: return null
        val statsObj = userInfo["stats"]?.jsonObject
        val uniqueId = userObj["uniqueId"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val nickname = userObj["nickname"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val avatar = userObj["avatarLarger"]?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }
            ?: userObj["avatarMedium"]?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }
        val signature = userObj["signature"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
        val followers = statsObj?.get("followerCount")?.jsonPrimitive?.longOrNull
        val hearts = statsObj?.get("heartCount")?.jsonPrimitive?.longOrNull
        val videoCount = statsObj?.get("videoCount")?.jsonPrimitive?.longOrNull
        val artistId = uniqueId?.let { "$TIKTOK_USER_PREFIX$it" }
        val itemVideos = userInfo["itemList"]?.jsonArray.orEmpty().mapNotNull { el ->
            val v = el as? JsonObject ?: return@mapNotNull null
            val vid = v["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val videoObj = v["video"]?.jsonObject
            val playAddr = videoObj?.get("playAddr")?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") }
            val trackId = "$TIKTOK_ID_PREFIX$vid"
            if (playAddr != null) {
                val expiresAt = currentTimeMillis() + STREAM_CACHE_MS
                AudioQualityConfig.entries.forEach { quality ->
                    streamCache["$trackId|${quality.name}"] = CachedStream(playAddr, TIKTOK_MOBILE_USER_AGENT, expiresAt)
                }
                streamHeaders?.putHeaders(playAddr, mapOf("User-Agent" to TIKTOK_MOBILE_USER_AGENT, "Referer" to "https://www.tiktok.com/"))
            }
            SongItem(
                id = trackId,
                title = v["desc"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() } ?: "TikTok Video",
                artist = if (nickname != null) "TikTok • $nickname" else "TikTok",
                artistId = artistId,
                artworkUrl = videoObj?.get("cover")?.jsonPrimitive?.contentOrNull?.takeIf { it.startsWith("http") },
                durationMs = (videoObj?.get("duration")?.jsonPrimitive?.longOrNull ?: 0L) * 1000L,
            )
        }
        return TikTokProfileInfo(
            nickname = nickname,
            avatar = avatar,
            signature = signature,
            followers = followers,
            hearts = hearts,
            videoCount = videoCount,
            videos = itemVideos,
        )
    }

    private fun parseTikTokProfileFromBotMeta(html: String): TikTokProfileInfo? {
        fun extractMeta(attrName: String): String? {
            val regex = Regex("""<meta[^>]+(?:property|name)=["']${Regex.escape(attrName)}["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            return regex.find(html)?.groupValues?.getOrNull(1)?.replace("&amp;", "&")?.trim()?.takeIf { it.isNotBlank() }
        }
        val title = extractMeta("og:title")?.removeSuffix(" on TikTok")?.trim()?.takeIf { it.isNotBlank() }
        val avatar = extractMeta("og:image")?.takeIf { it.startsWith("http") }
        val desc = extractMeta("og:description")
        if (title == null && avatar == null && desc == null) return null
        val followersMatch = desc?.let { Regex("""([\d.,]+[KMBkmb]?)\s+Followers""").find(it)?.groupValues?.getOrNull(1) }
        val likesMatch = desc?.let { Regex("""([\d.,]+[KMBkmb]?)\s+Likes""").find(it)?.groupValues?.getOrNull(1) }
        return TikTokProfileInfo(
            nickname = title,
            avatar = avatar,
            signature = null,
            followersText = followersMatch?.let { "$it followers" },
            likesText = likesMatch?.let { "$it likes" },
        )
    }

    private fun formatCompactCount(count: Long): String = when {
        count >= 1_000_000_000L -> "${(count / 100_000_000L) / 10.0}B".removeSuffix(".0")
        count >= 1_000_000L -> "${(count / 100_000L) / 10.0}M".removeSuffix(".0")
        count >= 1_000L -> "${(count / 100L) / 10.0}K".removeSuffix(".0")
        else -> count.toString()
    }

    override fun invalidateStream(videoId: String) {
        val normalized = videoId.trim()
        if (normalized.isEmpty()) return
        AudioQualityConfig.entries.forEach { quality ->
            streamCache.remove("$normalized|${quality.name}")
        }
        val lastClient = lastClientByVideo[normalized]
        if (!lastClient.isNullOrBlank()) {
            val prev = failedClientsByVideo[normalized].orEmpty()
            failedClientsByVideo[normalized] = prev + lastClient
        }
    }

    override suspend fun resolveStreamUrl(
        videoId: String,
        quality: AudioQualityConfig,
    ): AppResult<String> {
        val normalized = videoId.trim()
        if (normalized.isEmpty()) {
            return AppResult.Failure(AppError.InvalidInput(SharedTexts.get(SharedText.ERROR_INVALID_TRACK)))
        }
        val cacheKey = "$normalized|${quality.name}"
        streamCache[cacheKey]?.let { hit ->
            if (hit.expiresAtMs > currentTimeMillis()) {
                streamHeaders?.putHeaders(hit.url, mapOf("User-Agent" to hit.userAgent))
                return AppResult.Success(hit.url)
            }
            streamCache.remove(cacheKey)
        }
        if (normalized.startsWith(TIKTOK_ID_PREFIX)) {
            val shareUrl = tiktokShareUrls[normalized]
                ?: return AppResult.Failure(AppError.NetworkFailure("TikTok stream expired"))
            when (val resolved = resolveTikTokTrack(shareUrl)) {
                is AppResult.Failure -> return resolved
                is AppResult.Success -> {
                    streamCache[cacheKey]?.let { hit ->
                        streamHeaders?.putHeaders(hit.url, mapOf("User-Agent" to hit.userAgent))
                        return AppResult.Success(hit.url)
                    }
                    return AppResult.Failure(AppError.NetworkFailure("TikTok stream unavailable"))
                }
            }
        }
        return safeCall {
            var botChecked = false
            val visitorData = cachedVisitorData ?: runCatchingCancellable {
                fetchVisitorData()
            }.getOrNull()?.also { cachedVisitorData = it }

            val skippedClients = failedClientsByVideo[normalized].orEmpty()
            val allClients = playerClients()
            val orderedClients = allClients.filter {
                val name = it.clientJson["clientName"]?.toString()?.trim('"') ?: ""
                name !in skippedClients
            }.ifEmpty {
                failedClientsByVideo.remove(normalized)
                allClients
            }

            for (client in orderedClients) {
                val clientWithVisitor = if (visitorData != null) {
                    buildJsonObject {
                        client.clientJson.forEach { (k, v) -> put(k, v) }
                        put("visitorData", visitorData)
                    }
                } else {
                    client.clientJson
                }
                val payload = buildJsonObject {
                    putJsonObject("context") {
                        put("client", clientWithVisitor)
                    }
                    put("videoId", normalized)
                    put("contentCheckOk", true)
                    put("racyCheckOk", true)
                }
                val root = runCatchingCancellable {
                    postJsonUrl(
                        url = client.endpointUrl,
                        payload = payload,
                        origin = "https://www.youtube.com",
                        userAgent = client.userAgent,
                        visitorData = visitorData,
                    )
                }.onFailure {
                    logWarn("Sonora.Net", "player ${client.clientJson["clientName"]} failed for $normalized: ${it::class.simpleName} ${it.message.orEmpty().take(80)}")
                }.getOrNull() ?: continue

                val url = InnerTubeParser.extractBestAudioStreamUrl(root, quality)
                if (url.isNullOrBlank()) {
                    val status = (root["playabilityStatus"] as? JsonObject)
                    if (status?.get("reason").toString().contains("not a bot", ignoreCase = true)) botChecked = true
                    logWarn(
                        "Sonora.Net",
                        "player ${client.clientJson["clientName"]} no stream for $normalized: " +
                            "${status?.get("status")} ${status?.get("reason")}",
                    )
                }
                if (!url.isNullOrBlank()) {
                    val probeCode = runCatchingCancellable {
                        transport.execute(
                            HttpRequest(
                                url = url,
                                method = "GET",
                                headers = mapOf(
                                    "User-Agent" to client.userAgent,
                                    "Range" to "bytes=0-32767",
                                ),
                            ),
                        ).code
                    }.getOrNull()
                    if (probeCode == 401 || probeCode == 403 || probeCode == 410) {
                        logWarn(
                            "Sonora.Net",
                            "stream probe HTTP $probeCode for ${client.clientJson["clientName"]} ($normalized); trying next client",
                        )
                        continue
                    }
                    streamHeaders?.putHeaders(
                        url,
                        mapOf("User-Agent" to client.userAgent),
                    )
                    val now = currentTimeMillis()
                    streamCache.removeWhere { it.expiresAtMs <= now }
                    streamCache[cacheKey] = CachedStream(url, client.userAgent, currentTimeMillis() + STREAM_CACHE_MS)
                    val clientName = client.clientJson["clientName"]?.toString()?.trim('"')
                    if (!clientName.isNullOrBlank()) {
                        lastClientByVideo[normalized] = clientName
                    }
                    return@safeCall url
                }
            }
            if (botChecked) throw BotCheckException()
            throw SourceUnavailableException()
        }
    }

    private suspend fun fetchVisitorData(): String? {
        val request = HttpRequest(
            url = "https://www.youtube.com/sw.js_data",
            headers = mapOf(
                "User-Agent" to
                    "Mozilla/5.0 (Macintosh; Intel Mac OS X 15_7_3) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Safari/605.1.15",
                "Content-Type" to "application/json",
            ),
        )
        val raw = executeRequest(request)
        val cleaned = if (raw.startsWith(")]}'")) raw.substring(4) else raw
        val root = json.parseToJsonElement(cleaned)
        return (root as? kotlinx.serialization.json.JsonArray)
            ?.getOrNull(0)?.let { it as? kotlinx.serialization.json.JsonArray }
            ?.getOrNull(2)?.let { it as? kotlinx.serialization.json.JsonArray }
            ?.getOrNull(0)?.let { it as? kotlinx.serialization.json.JsonArray }
            ?.getOrNull(0)?.let { it as? kotlinx.serialization.json.JsonArray }
            ?.getOrNull(13)?.let { it as? kotlinx.serialization.json.JsonPrimitive }
            ?.takeIf { it.isString }
            ?.content
    }

    private data class PlayerClientSpec(
        val endpointUrl: String,
        val userAgent: String,
        val clientJson: JsonObject,
    )

    private fun playerClients(): List<PlayerClientSpec> = listOf(
        PlayerClientSpec(
            endpointUrl = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
            userAgent = "Mozilla/5.0 (Macintosh; Intel Mac OS X 15_7_3) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Safari/605.1.15",
            clientJson = buildJsonObject {
                put("clientName", "VISIONOS")
                put("clientVersion", "1.02")
                put("deviceMake", "Apple")
                put("deviceModel", "RealityDevice17,1")
                put(
                    "userAgent",
                    "Mozilla/5.0 (Macintosh; Intel Mac OS X 15_7_3) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/26.0 Safari/605.1.15",
                )
                put("osName", "visionOS")
                put("osVersion", "26.5.23O471")
                put("hl", "en")
                put("timeZone", "UTC")
                put("utcOffsetMinutes", 0)
            },
        ),
        PlayerClientSpec(
            endpointUrl = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
            userAgent = "com.google.android.youtube/21.26.364 (Linux; U; Android 11) gzip",
            clientJson = buildJsonObject {
                put("clientName", "ANDROID")
                put("clientVersion", "21.26.364")
                put("androidSdkVersion", 30)
                put(
                    "userAgent",
                    "com.google.android.youtube/21.26.364 (Linux; U; Android 11) gzip",
                )
                put("hl", "en")
                put("timeZone", "UTC")
                put("utcOffsetMinutes", 0)
                put("osName", "Android")
                put("osVersion", "11")
            },
        ),
        PlayerClientSpec(
            endpointUrl = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
            userAgent = "com.google.android.apps.youtube.vr.oculus/1.62.27 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
            clientJson = buildJsonObject {
                put("clientName", "ANDROID_VR")
                put("clientVersion", "1.62.27")
                put("deviceMake", "Oculus")
                put("deviceModel", "Quest 3")
                put("androidSdkVersion", 32)
                put(
                    "userAgent",
                    "com.google.android.apps.youtube.vr.oculus/1.62.27 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip",
                )
                put("osName", "Android")
                put("osVersion", "12L")
                put("hl", "en")
                put("timeZone", "UTC")
                put("utcOffsetMinutes", 0)
            },
        ),
        PlayerClientSpec(
            endpointUrl = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
            userAgent = "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
            clientJson = buildJsonObject {
                put("clientName", "IOS")
                put("clientVersion", "20.10.4")
                put("deviceMake", "Apple")
                put("deviceModel", "iPhone16,2")
                put(
                    "userAgent",
                    "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
                )
                put("osName", "iPhone")
                put("osVersion", "18.3.2.22D82")
                put("hl", "en")
                put("timeZone", "UTC")
                put("utcOffsetMinutes", 0)
            },
        ),
    )

    private fun webRemixContext(browseId: String? = null): JsonObject = buildJsonObject {
        putJsonObject("context") {
            putJsonObject("client") {
                put("clientName", "WEB_REMIX")
                put("clientVersion", webRemixVersion)
                put("hl", clientHl)
                put("gl", clientGl)
            }
        }
        if (browseId != null) put("browseId", browseId)
    }

    private suspend fun postInnerTube(
        endpoint: String,
        payload: JsonObject,
        userAgentOverride: String? = null,
        extraQuery: String = "",
    ): JsonObject {
        val url = "https://music.youtube.com/youtubei/v1/$endpoint?prettyPrint=false$extraQuery"
        suspend fun post(body: JsonObject) = postJsonUrl(
            url = url,
            payload = body,
            origin = "https://music.youtube.com",
            userAgent = userAgentOverride,
        )
        return try {
            post(payload)
        } catch (first: HttpStatusException) {
            if (first.code != 400) throw first
            // A 400 means YouTube rejected something in the request context, usually the language /
            // region code or the client version. Retry with values it always accepts.
            var last = first
            val attempts = listOf(
                payload.withClient(hl = "en", gl = "US"),
                payload.withClient(hl = "en", gl = "US", version = FALLBACK_CLIENT_VERSION),
            )
            for (attempt in attempts) {
                try {
                    return post(attempt).also { logWarn("Sonora.Net", "Recovered from HTTP 400 with fallback client context") }
                } catch (e: HttpStatusException) {
                    if (e.code != 400) throw e
                    last = e
                }
            }
            throw last
        }
    }

    /** Copy of this InnerTube payload with the `context.client` language / region (and optionally version) replaced. */
    private fun JsonObject.withClient(hl: String, gl: String, version: String? = null): JsonObject {
        val context = this["context"] as? JsonObject ?: return this
        val client = context["client"] as? JsonObject ?: return this
        val updated = buildMap<String, kotlinx.serialization.json.JsonElement> {
            putAll(client)
            put("hl", kotlinx.serialization.json.JsonPrimitive(hl))
            put("gl", kotlinx.serialization.json.JsonPrimitive(gl))
            if (version != null) put("clientVersion", kotlinx.serialization.json.JsonPrimitive(version))
        }
        val newContext = JsonObject(context + ("client" to JsonObject(updated)))
        return JsonObject(this + ("context" to newContext))
    }

    private suspend fun postJsonUrl(
        url: String,
        payload: JsonObject,
        origin: String,
        userAgent: String? = null,
        visitorData: String? = null,
    ): JsonObject {
        val headers = buildMap {
            put("Content-Type", "application/json")
            put("Origin", origin)
            if (origin == YouTubeAuthManager.YOUTUBE_MUSIC_ORIGIN) {
                val auth = authManager?.authHeaders(origin).orEmpty()
                if (auth.isNotEmpty()) {
                    putAll(auth)
                    put("X-YouTube-Client-Name", "67")
                    put("X-YouTube-Client-Version", webRemixVersion)
                    if (userAgent == null) {
                        put(
                            "User-Agent",
                            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
                        )
                    }
                }
            }
            if (userAgent != null) put("User-Agent", userAgent)
            if (!visitorData.isNullOrBlank()) put("X-Goog-Visitor-Id", visitorData)
        }
        val responseText = executeRequest(
            HttpRequest(url = url, method = "POST", headers = headers, body = payload.toString()),
        )
        return json.parseToJsonElement(responseText) as? JsonObject
            ?: throw NetworkIOException("Unexpected response format")
    }

    override suspend fun getAccountProfile(): AppResult<AccountProfile> = safeCall {
        val root = postInnerTube("account/account_menu", webRemixContext())
        InnerTubeParser.parseAccountProfile(root) ?: throw SourceUnavailableException()
    }

    override suspend fun getAccountLibrary(): AppResult<AccountLibraryData> = safeCall {
        coroutineScope {
            val playlistsD = async {
                val primary = runCatchingCancellable { postInnerTube("browse", webRemixContext(browseId = "FEmusic_liked_playlists")) }
                    .onFailure { logWarn("Sonora.Auth", "Failed to load FEmusic_liked_playlists: ${it.message}") }
                    .getOrNull()?.let(InnerTubeParser::parseLibraryPlaylists).orEmpty()
                if (primary.isNotEmpty()) primary
                else {
                    runCatchingCancellable { postInnerTube("browse", webRemixContext(browseId = "FEmusic_library_landing")) }
                        .onFailure { logWarn("Sonora.Auth", "Failed to load FEmusic_library_landing: ${it.message}") }
                        .getOrNull()?.let(InnerTubeParser::parseLibraryPlaylists).orEmpty()
                }
            }
            val artistsD = async {
                runCatchingCancellable { postInnerTube("browse", webRemixContext(browseId = "FEmusic_library_corpus_artists")) }
                    .onFailure { logWarn("Sonora.Auth", "Failed to load FEmusic_library_corpus_artists: ${it.message}") }
                    .getOrNull()?.let(InnerTubeParser::parseLibraryArtists).orEmpty()
            }
            val albumsD = async {
                runCatchingCancellable { postInnerTube("browse", webRemixContext(browseId = "FEmusic_liked_albums")) }
                    .onFailure { logWarn("Sonora.Auth", "Failed to load FEmusic_liked_albums: ${it.message}") }
                    .getOrNull()?.let(InnerTubeParser::parseLibraryPlaylists).orEmpty()
            }
            val likedD = async {
                runCatchingCancellable { postInnerTube("browse", webRemixContext(browseId = "FEmusic_liked_videos")) }
                    .onFailure { logWarn("Sonora.Auth", "Failed to load FEmusic_liked_videos: ${it.message}") }
                    .getOrNull()?.let(InnerTubeParser::parseLibrarySongs).orEmpty()
            }
            val historyD = async {
                runCatchingCancellable { postInnerTube("browse", webRemixContext(browseId = "FEmusic_history")) }
                    .onFailure { logWarn("Sonora.Auth", "Failed to load FEmusic_history: ${it.message}") }
                    .getOrNull()?.let(InnerTubeParser::parseLibrarySongs).orEmpty()
            }
            AccountLibraryData(
                playlists = playlistsD.await(),
                artists = artistsD.await(),
                albums = albumsD.await(),
                likedSongs = likedD.await(),
                historySongs = historyD.await(),
            )
        }
    }

    override suspend fun setSongLikeStatus(videoId: String, liked: Boolean): AppResult<Unit> = safeCall {
        if (authManager?.isSignedIn != true) return@safeCall
        val endpoint = if (liked) "like/like" else "like/removelike"
        val body = buildJsonObject {
            put("context", webRemixContext()["context"]!!)
            putJsonObject("target") { put("videoId", videoId) }
        }
        postInnerTube(endpoint, body)
    }

    override suspend fun setPlaylistSavedStatus(playlistId: String, saved: Boolean): AppResult<Unit> = safeCall {
        if (authManager?.isSignedIn != true) return@safeCall
        val cleanId = playlistId.removePrefix("VL")
        val endpoint = if (saved) "like/like" else "like/removelike"
        val body = buildJsonObject {
            put("context", webRemixContext()["context"]!!)
            putJsonObject("target") { put("playlistId", cleanId) }
        }
        postInnerTube(endpoint, body)
    }

    override suspend fun createRemotePlaylist(title: String, videoIds: List<String>): AppResult<String?> = safeCall {
        if (authManager?.isSignedIn != true) return@safeCall null
        val body = buildJsonObject {
            put("context", webRemixContext()["context"]!!)
            put("title", title)
            put("privacyStatus", "PRIVATE")
            if (videoIds.isNotEmpty()) {
                putJsonArray("videoIds") {
                    videoIds.forEach { add(JsonPrimitive(it)) }
                }
            }
        }
        val response = postInnerTube("playlist/create", body)
        response["playlistId"]?.jsonPrimitive?.contentOrNull
    }

    override suspend fun addSongsToRemotePlaylist(playlistId: String, videoIds: List<String>): AppResult<Unit> = safeCall {
        if (authManager?.isSignedIn != true || videoIds.isEmpty()) return@safeCall
        val cleanId = playlistId.removePrefix("VL")
        val body = buildJsonObject {
            put("context", webRemixContext()["context"]!!)
            put("playlistId", cleanId)
            putJsonArray("actions") {
                videoIds.forEach { videoId ->
                    add(
                        buildJsonObject {
                            put("action", "ACTION_ADD_VIDEO")
                            put("addedVideoId", videoId)
                        },
                    )
                }
            }
        }
        postInnerTube("browse/edit_playlist", body)
    }

    override suspend fun renameRemotePlaylist(playlistId: String, newTitle: String): AppResult<Unit> = safeCall {
        if (authManager?.isSignedIn != true) return@safeCall
        val cleanId = playlistId.removePrefix("VL")
        val body = buildJsonObject {
            put("context", webRemixContext()["context"]!!)
            put("playlistId", cleanId)
            putJsonArray("actions") {
                add(
                    buildJsonObject {
                        put("action", "ACTION_SET_PLAYLIST_NAME")
                        put("playlistName", newTitle)
                    },
                )
            }
        }
        postInnerTube("browse/edit_playlist", body)
    }

    private suspend fun executeRequest(request: HttpRequest): String {
        val response = transport.execute(request)
        if (response.code == 429) throw RateLimitedException()
        if (!response.isSuccessful) {
            val message = Regex("\"message\"\\s*:\\s*\"([^\"]{1,120})").find(response.body)?.groupValues?.get(1).orEmpty()
            throw HttpStatusException(response.code, message)
        }
        return response.body
    }

    private suspend inline fun <T> safeCall(crossinline block: suspend () -> T): AppResult<T> =
        withContext(Dispatchers.Default) {
            try {
                AppResult.Success(block())
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: BotCheckException) {
                AppResult.Failure(AppError.BlockedByYouTube())
            } catch (_: SourceUnavailableException) {
                AppResult.Failure(AppError.UnavailableSource())
            } catch (_: RateLimitedException) {
                AppResult.Failure(AppError.RateLimited())
            } catch (e: HttpStatusException) {
                // Log.w is kept in release builds (only v/d/i are stripped), so `adb logcat -s Sonora.Net` shows why.
                logWarn("Sonora.Net", "HTTP ${e.code} ${e.detail}")
                AppResult.Failure(AppError.NetworkFailure(failureText("HTTP ${e.code} ${e.detail}".trim())))
            } catch (e: NetworkIOException) {
                logWarn("Sonora.Net", "I/O failure", e)
                AppResult.Failure(AppError.NetworkFailure(failureText(e)))
            } catch (e: Exception) {
                logWarn("Sonora.Net", "Unexpected failure", e)
                AppResult.Failure(AppError.Unknown(failureText(e)))
            }
        }

    /** Error text plus a short technical hint (HTTP code or exception), so a failing release build is diagnosable on the device. */
    private fun failureText(detail: String): String = "${SharedTexts.get(SharedText.ERROR_NETWORK)} ($detail)"

    private fun failureText(e: Throwable): String =
        failureText("${e::class.simpleName}: ${e.message.orEmpty().take(80)}")

    private class SourceUnavailableException : Exception()
    private class BotCheckException : Exception()

    private class CachedStream(val url: String, val userAgent: String, val expiresAtMs: Long)
    private class RateLimitedException : Exception()
    private class HttpStatusException(val code: Int, val detail: String = "") : Exception()

    private companion object {
        /** Stream links stay valid for hours; 20 minutes keeps replays instant and stays well inside that. */
        const val STREAM_CACHE_MS = 20 * 60 * 1000L

        /** A WEB_REMIX version YouTube Music is known to accept, used only if the date-based one gets a 400. */
        const val FALLBACK_CLIENT_VERSION = "1.20250310.01.00"
        const val SEARCH_MULTI_CONT_PREFIX = "search_multi:"
        const val TIKTOK_ID_PREFIX = "tiktok_"
        const val TIKTOK_USER_PREFIX = "tiktok_user:"
        const val TIKTOK_VIDEO_PREFIX = "tiktok_video:"
        const val TIKTOK_USER_AGENT = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        const val TIKTOK_MOBILE_USER_AGENT = "Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Mobile/15E148 Safari/604.1"
    }

    private fun buildCategoryShelves(
        playlists: List<com.kyawzinlinn.sonora.domain.model.PlaylistSummary>,
        songs: List<SongItem>,
        videos: List<SongItem>,
    ): List<HomeShelf> = buildList {
        if (playlists.isNotEmpty()) {
            add(HomeShelf(id = "", title = "Playlists", playlists = playlists))
        }
        if (songs.isNotEmpty()) {
            add(HomeShelf(id = "", title = "Songs", songs = songs))
        }
        if (videos.isNotEmpty()) {
            add(HomeShelf(id = "", title = "Videos", songs = videos))
        }
    }

    private fun searchFallbackCategoryPage(
        title: String,
        query: String,
        data: SearchResults,
    ): CategoryPage {
        val playlists = (data.playlists + data.albums).distinctBy { it.id }
        val songs = data.songs.distinctBy { it.id }
        val videos = data.videos.distinctBy { it.id }
        return CategoryPage(
            title = title,
            songs = (songs + videos).distinctBy { it.id },
            playlists = playlists,
            continuation = "$SEARCH_MULTI_CONT_PREFIX${percentEncode(query)}|_|_|_|_",
            sections = buildCategoryShelves(playlists, songs, videos),
        )
    }

    private fun percentDecode(value: String): String =
        value.replace("+", " ").let { s ->
            val out = StringBuilder(s.length)
            var i = 0
            while (i < s.length) {
                if (s[i] == '%' && i + 2 < s.length) {
                    val code = s.substring(i + 1, i + 3).toIntOrNull(16)
                    if (code != null) {
                        out.append(code.toChar())
                        i += 3
                        continue
                    }
                }
                out.append(s[i])
                i++
            }
            out.toString()
        }
}
