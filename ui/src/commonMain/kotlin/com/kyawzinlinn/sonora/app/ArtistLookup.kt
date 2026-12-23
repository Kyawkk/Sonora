package com.kyawzinlinn.sonora.app

import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository

private val VIDEO_ID = Regex("^[A-Za-z0-9_-]{11}$")
private val NAME_SPLIT = Regex("""\s*(,|&|;|\bfeat\.?\b|\bft\.?\b|\bx\b)\s*""", RegexOption.IGNORE_CASE)

/**
 * Finds the artist page for the playing song: the song's own artist id when it has one, else the
 * id from YouTube Music's info on the song, else a search by the (first) artist name.
 */
suspend fun resolveArtistId(
    repo: MusicDiscoveryRepository,
    trackId: String,
    artistName: String,
    artistId: String?,
): String? {
    artistId?.takeIf { it.isNotBlank() }?.let { return it }
    if (trackId.startsWith("tiktok_") && !trackId.startsWith("tiktok_user:")) {
        return "tiktok_video:${trackId.removePrefix("tiktok_")}"
    }
    if (VIDEO_ID.matches(trackId)) {
        val fromSong = (repo.getRadio(trackId) as? AppResult.Success)?.data
            ?.firstOrNull { it.id == trackId }?.artistId
        if (!fromSong.isNullOrBlank()) return fromSong
    }
    val full = artistName.trim()
    if (full.isEmpty()) return null
    val primary = full.split(NAME_SPLIT).firstOrNull { it.isNotBlank() }?.trim() ?: full
    for (name in listOf(full, primary).distinct()) {
        val artists = (repo.search(name) as? AppResult.Success)?.data?.artists.orEmpty()
        artists.firstOrNull { it.name.equals(name, ignoreCase = true) }?.let { return it.id }
    }
    return null
}
