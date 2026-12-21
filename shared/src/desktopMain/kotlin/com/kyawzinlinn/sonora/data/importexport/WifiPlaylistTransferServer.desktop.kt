package com.kyawzinlinn.sonora.data.importexport

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import kotlin.concurrent.thread

actual class WifiPlaylistTransferServer actual constructor() {
    private val json = Json { encodeDefaults = true }

    @Volatile
    private var serverSocket: ServerSocket? = null
    @Volatile
    private var running = false

    actual fun start(
        jsonContent: String,
        title: String,
        source: String?,
        trackCount: Int,
    ): String? {
        stop()
        val ip = findLanIpv4Address() ?: return null
        val socket = bindTransferSocket() ?: return null
        serverSocket = socket
        running = true
        val payloadBytes = jsonContent.toByteArray(StandardCharsets.UTF_8)
        val url = "http://$ip:${socket.localPort}/playlist.sonora"

        val deviceName = runCatching { InetAddress.getLocalHost().hostName }
            .getOrNull()
            ?.substringBefore('.')
            ?.takeIf { it.isNotBlank() }
            ?: "Desktop"
        val offerBytes = json.encodeToString(
            NearbyPlaylistOffer(
                title = title,
                source = source,
                trackCount = trackCount,
                deviceName = deviceName,
                url = url,
                senderId = WifiNearbyHub.instanceId,
                directPush = false,
            ),
        ).toByteArray(StandardCharsets.UTF_8)

        thread(isDaemon = true, name = "SonoraWifiTransfer") {
            while (running && !socket.isClosed) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                thread(isDaemon = true) { handleClient(client, payloadBytes, offerBytes) }
            }
        }

        return url
    }

    actual fun stop() {
        running = false
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    private fun bindTransferSocket(): ServerSocket? {
        for (port in NEARBY_WIFI_TCP_PORT..(NEARBY_WIFI_TCP_PORT + 4)) {
            val s = runCatching { ServerSocket(port) }.getOrNull()
            if (s != null) return s
        }
        return runCatching { ServerSocket(0) }.getOrNull()
    }

    private fun handleClient(client: Socket, payloadBytes: ByteArray, offerBytes: ByteArray) {
        client.use { sock ->
            runCatching {
                val reader = BufferedReader(InputStreamReader(sock.getInputStream()))
                val requestLine = reader.readLine().orEmpty()
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                }
                val body = if (requestLine.contains(" /offer")) offerBytes else payloadBytes
                val header = buildString {
                    append("HTTP/1.1 200 OK\r\n")
                    append("Content-Type: application/json; charset=utf-8\r\n")
                    append("Content-Length: ${body.size}\r\n")
                    append("Access-Control-Allow-Origin: *\r\n")
                    append("Connection: close\r\n\r\n")
                }.toByteArray(StandardCharsets.US_ASCII)
                val out = sock.getOutputStream()
                out.write(header)
                out.write(body)
                out.flush()
            }
        }
    }

    private fun findLanIpv4Address(): String? {
        val interfaces = runCatching { NetworkInterface.getNetworkInterfaces() }.getOrNull() ?: return null
        var fallbackSiteLocal: String? = null
        while (interfaces.hasMoreElements()) {
            val nif = interfaces.nextElement()
            if (!nif.isUp || nif.isLoopback || nif.isVirtual) continue
            val addrs = nif.inetAddresses
            while (addrs.hasMoreElements()) {
                val addr = addrs.nextElement()
                if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                    val host = addr.hostAddress ?: continue
                    if (host.startsWith("192.168.")) return host
                    if (fallbackSiteLocal == null) fallbackSiteLocal = host
                }
            }
        }
        return fallbackSiteLocal
    }
}
