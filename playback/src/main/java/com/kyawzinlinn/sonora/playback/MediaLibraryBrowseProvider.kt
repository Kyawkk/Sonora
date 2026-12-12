package com.kyawzinlinn.sonora.playback

import com.kyawzinlinn.sonora.playback.model.PlaybackTrack
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

data class BrowseMediaNode(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val artworkUrl: String? = null,
    val isBrowsable: Boolean,
    val isPlayable: Boolean,
)

interface MediaLibraryBrowseProvider {
    suspend fun getChildren(parentId: String): List<BrowseMediaNode>
    suspend fun getItem(mediaId: String): BrowseMediaNode?
    suspend fun search(query: String): List<BrowseMediaNode>
    suspend fun resolvePlayableTracks(mediaIds: List<String>): List<PlaybackTrack>
    suspend fun toggleLikeTrack(
        trackId: String,
        title: String,
        artist: String,
        artworkUrl: String?,
    ): Boolean = false

    /** Ids of liked tracks, so the media controls can show a filled heart. */
    fun observeLikedTrackIds(): Flow<Set<String>> = flowOf(emptySet())

    companion object {
        const val ROOT_ID = "sonora_root"
        const val LIKED_SONGS_ID = "liked_songs"
        const val DOWNLOADS_ID = "downloads"
        const val RECENTLY_PLAYED_ID = "recently_played"
        const val PLAYLISTS_ID = "playlists"
    }
}
