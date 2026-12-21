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
import kotlinx.serialization.json.jsonPrimitive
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
            )
        }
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

        // Timed lyrics are only offered to the mobile client; failure just means "no timing".
        val timed = runCatchingCancellable {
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

        val plain = runCatchingCancellable {
            InnerTubeParser.parsePlainLyrics(postInnerTube("browse", webRemixContext(browseId = lyricsId)))
        }.getOrNull()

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
                    val root = postInnerTube("browse", body)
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
                                val fallback = search("$title music")
                                when (fallback) {
                                    is AppResult.Success -> CategoryPage(
                                        title = title,
                                        songs = fallback.data.songs,
                                        playlists = fallback.data.playlists + fallback.data.albums,
                                        continuation = null,
                                    )
                                    is AppResult.Failure -> parsed
                                }
                            }
                        }
                    }
                }
                else -> {
                    when (val fallback = search(title)) {
                        is AppResult.Success -> CategoryPage(
                            title = title,
                            songs = fallback.data.songs,
                            playlists = fallback.data.playlists + fallback.data.albums,
                            continuation = null,
                        )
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
            InnerTubeParser.parsePlaylistDetail(normalized, root)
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

    override suspend fun getArtistDetail(artistId: String): AppResult<ArtistDetail> {
        val normalized = artistId.trim()
        if (normalized.isEmpty()) {
            return AppResult.Failure(AppError.InvalidInput(SharedTexts.get(SharedText.ERROR_INVALID_ARTIST)))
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
    }
}
