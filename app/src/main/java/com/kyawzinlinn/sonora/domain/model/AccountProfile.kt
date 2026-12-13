package com.kyawzinlinn.sonora.domain.model

import kotlinx.serialization.Serializable

/** The signed-in YouTube Music account as YouTube describes it. */
data class AccountProfile(
    val name: String?,
    val handle: String?,
    val avatarUrl: String?,
)

/** What the signed-in YouTube Music account has saved: playlists, subscribed artists, likes, history. */
@Serializable
data class AccountLibrary(
    val playlists: List<PlaylistSummary> = emptyList(),
    val artists: List<ArtistSummary> = emptyList(),
    val likedSongs: List<SongItem> = emptyList(),
    val history: List<SongItem> = emptyList(),
) {
    val isEmpty: Boolean get() = playlists.isEmpty() && artists.isEmpty() && likedSongs.isEmpty() && history.isEmpty()
}
