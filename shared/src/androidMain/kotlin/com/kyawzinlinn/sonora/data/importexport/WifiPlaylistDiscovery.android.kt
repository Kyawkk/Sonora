package com.kyawzinlinn.sonora.data.importexport

import android.content.Context
import android.net.wifi.WifiManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.koin.mp.KoinPlatform
import java.io.BufferedInputStream
import java.net.DatagramPacket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.MulticastSocket
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

actual class WifiPlaylistDiscovery actual constructor() {
    private val json = Json { ignoreUnknownKeys = true }
    private val _offers = MutableStateFlow<List<NearbyPlaylistOffer>>(emptyList())
    actual val offers: StateFlow<List<NearbyPlaylistOffer>> = _offers.asStateFlow()

    @Volatile
    private var socket: MulticastSocket? = null
    @Volatile
    private var pushServerSocket: ServerSocket? = null
    @Volatile
    private var multicastLock: WifiManager.MulticastLock? = null
    @Volatile
    private var running = false

    actual fun startListening() {
        if (running) return
        running = true
        val seenAt = ConcurrentHashMap<String, Pair<NearbyPlaylistOffer, Long>>()

        fun publishOffers() {
            val now = System.currentTimeMillis()
            seenAt.entries.removeIf { now - it.value.second > 12_000L }
            val merged = LinkedHashMap<String, NearbyPlaylistOffer>()
            seenAt.values.forEach { merged[it.first.url] = it.first }
            WifiNearbyHub.pushedOffers.value.forEach { merged[it.url] = it }
            _offers.value = merged.values.sortedBy { it.title.lowercase() }
        }

        WifiNearbyHub.ensureStarted()

        runCatching {
            val ctx = KoinPlatform.getKoin().getOrNull<Context>()
            val wifi = ctx?.applicationContext?.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            multicastLock = wifi?.createMulticastLock("SonoraWifiDiscovery")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        }

        // 1. UDP broadcast / multicast listener
        thread(isDaemon = true, name = "SonoraWifiDiscoveryUdp") {
            val sock = runCatching {
                MulticastSocket(null).apply {
                    reuseAddress = true
                    soTimeout = 1_500
                    bind(InetSocketAddress(NEARBY_WIFI_UDP_PORT))
                    val group = InetSocketAddress(InetAddress.getByName(NEARBY_WIFI_MULTICAST_GROUP), NEARBY_WIFI_UDP_PORT)
                    val interfaces = NetworkInterface.getNetworkInterfaces()
                    while (interfaces.hasMoreElements()) {
                        val nif = interfaces.nextElement()
                        if (!nif.isUp || nif.isLoopback) continue
                        if (nif.inetAddresses.toList().any { it is Inet4Address }) {
                            runCatching { joinGroup(group, nif) }
                        }
                    }
                }
            }.getOrNull()
            socket = sock
            val buf = ByteArray(2048)

            while (running && sock != null && !sock.isClosed) {
                val packet = DatagramPacket(buf, buf.size)
                runCatching { sock.receive(packet) }.onSuccess {
                    val text = String(packet.data, 0, packet.length, StandardCharsets.UTF_8)
                    val offer = runCatching { json.decodeFromString<NearbyPlaylistOffer>(text) }.getOrNull()
                    if (offer != null && offer.url.startsWith("http://")) {
                        seenAt[offer.url] = offer to System.currentTimeMillis()
                    }
                }
                publishOffers()
            }
        }

        // 2. Fast /24 TCP subnet probe on NEARBY_WIFI_TCP_PORT (works even if router blocks UDP)
        thread(isDaemon = true, name = "SonoraWifiDiscoveryTcp") {
            while (running) {
                val localIps = findLocalIpv4Addresses()
                if (localIps.isNotEmpty()) {
                    val pool = Executors.newFixedThreadPool(64)
                    if (localIps.any { it.startsWith("10.0.2.") }) {
                        pool.execute {
                            if (!running) return@execute
                            val offer = probeTcpOffer("10.0.2.2", NEARBY_WIFI_TCP_PORT)
                            if (offer != null) {
                                seenAt[offer.url] = offer to System.currentTimeMillis()
                                publishOffers()
                            }
                        }
                    }
                    for (localIp in localIps) {
                        val prefix = localIp.substringBeforeLast('.')
                        for (host in 1..254) {
                            if (!running) break
                            val candidateIp = "$prefix.$host"
                            if (candidateIp == localIp) continue
                            pool.execute {
                                if (!running) return@execute
                                val offer = probeTcpOffer(candidateIp, NEARBY_WIFI_TCP_PORT)
                                if (offer != null) {
                                    seenAt[offer.url] = offer to System.currentTimeMillis()
                                    publishOffers()
                                }
                            }
                        }
                    }
                    pool.shutdown()
                    runCatching { pool.awaitTermination(8, TimeUnit.SECONDS) }
                    pool.shutdownNow()
                }
                publishOffers()
                runCatching { Thread.sleep(2_500L) }
            }
        }
    }

    actual fun stopListening() {
        running = false
        runCatching { socket?.close() }
        socket = null
        runCatching { pushServerSocket?.close() }
        pushServerSocket = null
        runCatching {
            if (multicastLock?.isHeld == true) {
                multicastLock?.release()
            }
        }
        multicastLock = null
        _offers.value = emptyList()
    }

    private fun readHttpOfferBody(input: BufferedInputStream): String? {
        val raw = input.readBytesUntilCloseOrContentLength()
        val full = String(raw, StandardCharsets.UTF_8)
        return full.substringAfter("\r\n\r\n", "").takeIf { it.isNotBlank() }
    }

    private fun BufferedInputStream.readBytesUntilCloseOrContentLength(): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(4096)
        var headerEnd = -1
        var contentLength = -1
        while (true) {
            val n = read(buf)
            if (n <= 0) break
            out.write(buf, 0, n)
            val current = out.toByteArray()
            if (headerEnd < 0) {
                val text = String(current, StandardCharsets.ISO_8859_1)
                val idx = text.indexOf("\r\n\r\n")
                if (idx >= 0) {
                    headerEnd = idx + 4
                    val clMatch = Regex("""Content-Length:\s*(\d+)""", RegexOption.IGNORE_CASE).find(text.substring(0, idx))
                    contentLength = clMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: -1
                }
            }
            if (headerEnd >= 0 && contentLength >= 0 && current.size >= headerEnd + contentLength) {
                break
            }
            if (current.size > 512_000) break
        }
        return out.toByteArray()
    }

    private fun probeTcpOffer(ip: String, port: Int): NearbyPlaylistOffer? = runCatching {
        Socket().use { sock ->
            sock.connect(InetSocketAddress(ip, port), 500)
            sock.soTimeout = 450
            val req = "GET /offer HTTP/1.1\r\nHost: $ip:$port\r\nAccept: application/json\r\nConnection: close\r\n\r\n"
            sock.getOutputStream().write(req.toByteArray(StandardCharsets.US_ASCII))
            sock.getOutputStream().flush()
            val raw = BufferedInputStream(sock.getInputStream()).readBytes()
            val full = String(raw, StandardCharsets.UTF_8)
            val body = full.substringAfter("\r\n\r\n", "")
            if (body.isBlank()) return@runCatching null
            json.decodeFromString<NearbyPlaylistOffer>(body).takeIf { it.url.startsWith("http://") }
        }
    }.getOrNull()

    private fun findLocalIpv4Addresses(): List<String> {
        val out = ArrayList<String>()
        val interfaces = runCatching { NetworkInterface.getNetworkInterfaces() }.getOrNull() ?: return out
        while (interfaces.hasMoreElements()) {
            val nif = interfaces.nextElement()
            if (!nif.isUp || nif.isLoopback || nif.isVirtual) continue
            val addrs = nif.inetAddresses
            while (addrs.hasMoreElements()) {
                val addr = addrs.nextElement()
                if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                    addr.hostAddress?.let { out.add(it) }
                }
            }
        }
        return out
    }
}

actual suspend fun fetchLanHttpText(url: String): String? = withContext(Dispatchers.IO) {
    val uri = runCatching { java.net.URI(url) }.getOrNull() ?: return@withContext null
    if (!uri.scheme.equals("http", ignoreCase = true)) return@withContext null
    val host = uri.host ?: return@withContext null
    val port = if (uri.port > 0) uri.port else 80
    val path = uri.rawPath?.takeIf { it.isNotEmpty() } ?: "/"
    runCatching {
        Socket().use { sock ->
            sock.connect(InetSocketAddress(host, port), 4_000)
            sock.soTimeout = 6_000
            val req = "GET $path HTTP/1.1\r\nHost: $host:$port\r\nAccept: application/json\r\nConnection: close\r\n\r\n"
            sock.getOutputStream().write(req.toByteArray(StandardCharsets.US_ASCII))
            sock.getOutputStream().flush()
            val raw = BufferedInputStream(sock.getInputStream()).readBytes()
            val full = String(raw, StandardCharsets.UTF_8)
            val sep = full.indexOf("\r\n\r\n")
            if (sep >= 0) full.substring(sep + 4) else full
        }
    }.getOrNull()
}
