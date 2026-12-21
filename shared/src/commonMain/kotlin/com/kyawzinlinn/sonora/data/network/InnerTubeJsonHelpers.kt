package com.kyawzinlinn.sonora.data.network

import com.kyawzinlinn.sonora.common.runCatchingCancellable
import com.kyawzinlinn.sonora.domain.model.PlaylistSummary
import com.kyawzinlinn.sonora.domain.model.SongItem
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

internal data class RunSegment(val text: String, val browseId: String? = null) {
    val isSeparator: Boolean get() = text.trim() == "•" || text.trim() == "·"
    val isDuration: Boolean get() = DURATION_REGEX.matches(text.trim())
}

internal fun parseResponsiveSong(renderer: JsonObject): SongItem? {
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
        durationMs = InnerTubeParser.parseDurationTextToMs(durationText),
    )
}

internal fun parseTwoRowSong(renderer: JsonObject): SongItem? {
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

internal fun parseTwoRowPlaylistOrAlbum(renderer: JsonObject): PlaylistSummary? {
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

internal fun extractFlexColumnText(renderer: JsonObject, index: Int): String? {
    val runs = extractFlexColumnRuns(renderer, index)
    if (runs.isEmpty()) return null
    return runs.joinToString(separator = "") { it.text }.trim().takeIf { it.isNotEmpty() }
}

internal fun extractFlexColumnRuns(renderer: JsonObject, index: Int): List<RunSegment> {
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

internal fun extractRunBrowseId(run: JsonObject): String? =
    run["navigationEndpoint"]?.asObjectOrNull()
        ?.get("browseEndpoint")?.asObjectOrNull()
        ?.get("browseId")?.asStringOrNull()
        ?.takeIf { it.isNotBlank() }

internal fun artistFromRuns(runs: List<RunSegment>): String {
    val linked = runs.indices.filter { runs[it].browseId?.startsWith("UC") == true }
    if (linked.isNotEmpty()) {
        val first = linked.first()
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

internal fun runBrowseIds(runs: List<RunSegment>): Pair<String?, String?> {
    val ids = runs.mapNotNull { it.browseId }
    return ids.firstOrNull { it.startsWith("UC") } to ids.firstOrNull { it.startsWith("MPREb") }
}

internal fun extractFixedColumnText(renderer: JsonObject): String? {
    val columns = renderer["fixedColumns"]?.asArrayOrNull() ?: return null
    val column = columns.firstOrNull()?.asObjectOrNull() ?: return null
    return column["musicResponsiveListItemFixedColumnRenderer"]?.asObjectOrNull()
        ?.get("text")?.extractRunsText()
}

internal fun extractThumbnailUrl(renderer: JsonObject): String? {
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
        ?: renderer["thumbnail"]?.asObjectOrNull()?.get("thumbnails")?.asArrayOrNull()
        ?: collectObjectsByKey(renderer, "thumbnail")
            .firstNotNullOfOrNull { it["thumbnails"]?.asArrayOrNull() }

    val lastUrl = thumbnails?.lastOrNull()?.asObjectOrNull()?.get("url")?.asStringOrNull()
    return lastUrl?.let { url ->
        if (url.startsWith("//")) "https:$url" else url
    }
}

internal fun collectObjectsByKey(element: JsonElement, key: String): List<JsonObject> {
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

internal fun JsonElement.extractRunsText(): String? {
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

internal fun JsonElement.asObjectOrNull(): JsonObject? = this as? JsonObject
internal fun JsonElement.asArrayOrNull(): JsonArray? = this as? JsonArray
internal fun JsonElement.asStringOrNull(): String? = runCatchingCancellable { jsonPrimitive.content }.getOrNull()
internal fun JsonElement.asLongOrNull(): Long? =
    runCatchingCancellable { jsonPrimitive.longOrNull ?: jsonPrimitive.content.toLongOrNull() }.getOrNull()
internal fun JsonElement.asIntOrNull(): Int? =
    runCatchingCancellable { jsonPrimitive.intOrNull ?: jsonPrimitive.longOrNull?.toInt() }.getOrNull()

internal val DURATION_REGEX = Regex("""^\d+:\d{2}(:\d{2})?$""")
internal val VIEWS_REGEX = Regex("""^[\d.,]+\s*[KMBkmb]?\s+(views|plays|lượt xem|回視聴|回再生|次观看|次觀看|조회수)""")
internal val VIDEO_LABELS = setOf("video", "동영상", "動画", "วิดีโอ", "视频", "影片", "ဗီဒီယို")
internal val TYPE_LABELS = setOf(
    "song", "video", "episode", "podcast", "single", "ep", "album",
    "bài hát", "video", "노래", "동영상", "曲", "動画", "เพลง", "วิดีโอ", "歌曲", "视频", "影片",
    "သီချင်း", "ဗီဒီယို",
)
