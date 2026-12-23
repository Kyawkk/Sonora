package com.kyawzinlinn.sonora.data.importexport

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable

internal const val NEARBY_WIFI_UDP_PORT = 48912
internal const val NEARBY_WIFI_MULTICAST_GROUP = "239.255.42.99"
internal const val NEARBY_WIFI_TCP_PORT = 48915
internal const val NEARBY_WIFI_PUSH_PORT = 48918

@Serializable
data class NearbyPlaylistOffer(
    val title: String,
    val source: String? = null,
    val trackCount: Int = 0,
    val deviceName: String = "",
    val url: String,
    val inlineJson: String? = null,
    val senderId: String? = null,
    val directPush: Boolean = false,
)

@Serializable
data class NearbyDeviceInfo(
    val deviceName: String,
    val platform: String,
    val instanceId: String = "",
)

data class NearbyDevice(
    val ip: String,
    val deviceName: String,
    val platform: String,
    val instanceId: String = "",
)

@Serializable
data class NearbyHandoffTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    val mediaUri: String = "",
    val isLiveStream: Boolean = false,
    val artistId: String? = null,
)

@Serializable
data class NearbyPlaybackOffer(
    val tracks: List<NearbyHandoffTrack>,
    val currentIndex: Int = 0,
    val positionMs: Long = 0L,
    val isPlaying: Boolean = true,
    val shuffleEnabled: Boolean = false,
    val repeatMode: String = "OFF",
    val deviceName: String = "",
    val senderId: String? = null,
)

@Serializable
data class NearbyAuthOffer(
    val cookie: String,
    val accountName: String = "",
    val accountHandle: String? = null,
    val avatarUrl: String? = null,
    val deviceName: String = "",
    val senderId: String? = null,
)

enum class PushOfferStatus {
    SENDING,
    ACCEPTED,
    DECLINED,
    FAILED,
}

@Serializable
data class RemotePlaybackCommand(
    val action: String,
    val positionMs: Long = 0L,
    val senderId: String = "",
    val trackId: String? = null,
    val trackTitle: String? = null,
    val trackArtist: String? = null,
    val trackArtworkUrl: String? = null,
    val trackDurationMs: Long = 0L,
)

@Serializable
data class RemotePlaybackState(
    val trackTitle: String = "",
    val trackArtist: String = "",
    val artworkUrl: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
)

/**
 * Singleton receiver on [NEARBY_WIFI_PUSH_PORT] that advertises this device via `GET /device`,
 * accepts direct playlist pushes via `POST /push`, and accepts playback handoffs via `POST /handoff`.
 */
expect object WifiNearbyHub {
    val instanceId: String
    val incomingOffer: StateFlow<NearbyPlaylistOffer?>
    val incomingPlaybackOffer: StateFlow<NearbyPlaybackOffer?>
    val incomingAuthOffer: StateFlow<NearbyAuthOffer?>
    val incomingRemoteCommands: SharedFlow<RemotePlaybackCommand>
    val pushedOffers: StateFlow<List<NearbyPlaylistOffer>>
    fun ensureStarted()
    fun updateLocalPlaybackState(state: RemotePlaybackState)
    fun acceptIncomingOffer()
    fun declineIncomingOffer()
    fun dismissIncomingOffer()
    fun acceptIncomingPlaybackOffer()
    fun declineIncomingPlaybackOffer()
    fun dismissIncomingPlaybackOffer()
    fun acceptIncomingAuthOffer()
    fun declineIncomingAuthOffer()
    suspend fun sendOfferToDevice(ip: String, offer: NearbyPlaylistOffer): PushOfferStatus
    suspend fun sendPlaybackOfferToDevice(ip: String, offer: NearbyPlaybackOffer): PushOfferStatus
    suspend fun sendAuthOfferToDevice(ip: String, offer: NearbyAuthOffer): PushOfferStatus
    suspend fun sendRemoteCommandToDevice(ip: String, command: RemotePlaybackCommand): PushOfferStatus
    suspend fun fetchRemotePlaybackState(ip: String): RemotePlaybackState?
}

/**
 * Scans the local Wi-Fi `/24` subnet for open Sonora devices on [NEARBY_WIFI_PUSH_PORT].
 */
expect class WifiDeviceScanner() {
    val devices: StateFlow<List<NearbyDevice>>
    fun startScanning()
    fun stopScanning()
}

/**
 * Listens for playlists being shared on the same Wi-Fi network so users can import
 * with one tap without scanning a QR code or typing a URL.
 */
expect class WifiPlaylistDiscovery() {
    val offers: StateFlow<List<NearbyPlaylistOffer>>
    fun startListening()
    fun stopListening()
}

/**
 * Direct LAN HTTP GET for `http://<lan-ip>:<port>/playlist.sonora` so Android's
 * public-internet cleartext restriction (`network_security_config.xml`) does not block
 * local same-Wi-Fi transfers. Returns null when the platform should fall back to HttpTransport.
 */
expect suspend fun fetchLanHttpText(url: String): String?
