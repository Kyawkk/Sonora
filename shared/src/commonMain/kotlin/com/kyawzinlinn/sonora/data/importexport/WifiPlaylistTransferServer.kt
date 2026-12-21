package com.kyawzinlinn.sonora.data.importexport

/**
 * Lightweight temporary HTTP server for same-Wi-Fi playlist transfer between devices.
 * Serves the `.sonora` JSON payload at `http://<lan-ip>:<port>/playlist.sonora` and
 * broadcasts a LAN discovery beacon so nearby Sonora devices see it automatically.
 */
expect class WifiPlaylistTransferServer() {
    fun start(
        jsonContent: String,
        title: String = "Sonora Playlist",
        source: String? = null,
        trackCount: Int = 0,
    ): String?
    fun stop()
}
