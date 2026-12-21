package com.kyawzinlinn.sonora.data.importexport

import android.os.Build
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.nio.charset.StandardCharsets
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

actual object WifiNearbyHub {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    actual val instanceId: String = java.util.UUID.randomUUID().toString()

    private val _incomingOffer = MutableStateFlow<NearbyPlaylistOffer?>(null)
    actual val incomingOffer: StateFlow<NearbyPlaylistOffer?> = _incomingOffer.asStateFlow()

    private val _incomingPlaybackOffer = MutableStateFlow<NearbyPlaybackOffer?>(null)
    actual val incomingPlaybackOffer: StateFlow<NearbyPlaybackOffer?> = _incomingPlaybackOffer.asStateFlow()

    private val _incomingAuthOffer = MutableStateFlow<NearbyAuthOffer?>(null)
    actual val incomingAuthOffer: StateFlow<NearbyAuthOffer?> = _incomingAuthOffer.asStateFlow()

    private val _incomingRemoteCommands = kotlinx.coroutines.flow.MutableSharedFlow<RemotePlaybackCommand>(extraBufferCapacity = 16)
    actual val incomingRemoteCommands: kotlinx.coroutines.flow.SharedFlow<RemotePlaybackCommand> = _incomingRemoteCommands

    private val _pushedOffers = MutableStateFlow<List<NearbyPlaylistOffer>>(emptyList())
    actual val pushedOffers: StateFlow<List<NearbyPlaylistOffer>> = _pushedOffers.asStateFlow()

    private val seenByKey = ConcurrentHashMap<String, NearbyPlaylistOffer>()
    private val decisionLock = Any()
    @Volatile
    private var pendingDecision: CompletableFuture<Boolean>? = null
    private val playbackDecisionLock = Any()
    @Volatile
    private var pendingPlaybackDecision: CompletableFuture<Boolean>? = null
    private val authDecisionLock = Any()
    @Volatile
    private var pendingAuthDecision: CompletableFuture<Boolean>? = null

    @Volatile
    private var started = false
    @Volatile
    private var serverSocket: ServerSocket? = null
    @Volatile
    private var localPlaybackState = RemotePlaybackState()

    actual fun updateLocalPlaybackState(state: RemotePlaybackState) {
        localPlaybackState = state
    }

    actual fun ensureStarted() {
        if (started) return
        synchronized(this) {
            if (started) return
            started = true
        }
        val deviceInfo = NearbyDeviceInfo(
            deviceName = Build.MODEL?.takeIf { it.isNotBlank() } ?: "Android",
            platform = "Android",
            instanceId = instanceId,
        )
        val deviceJsonBytes = json.encodeToString(deviceInfo).toByteArray(StandardCharsets.UTF_8)

        thread(isDaemon = true, name = "SonoraNearbyHub") {
            val srv = runCatching { ServerSocket(NEARBY_WIFI_PUSH_PORT) }
                .onFailure { Log.w("Sonora.Nearby", "Failed to bind hub port $NEARBY_WIFI_PUSH_PORT", it) }
                .getOrNull()
            if (srv == null) {
                started = false
                return@thread
            }
            serverSocket = srv
            while (!srv.isClosed) {
                val client = runCatching { srv.accept() }.getOrNull() ?: break
                thread(isDaemon = true) {
                    client.use { sock ->
                        runCatching {
                            sock.soTimeout = 3_000
                            val input = BufferedInputStream(sock.getInputStream())
                            val (requestLine, body) = readHttpRequest(input) ?: return@runCatching
                            if (requestLine.startsWith("GET /device")) {
                                val header = buildString {
                                    append("HTTP/1.1 200 OK\r\n")
                                    append("Content-Type: application/json; charset=utf-8\r\n")
                                    append("Content-Length: ${deviceJsonBytes.size}\r\n")
                                    append("Connection: close\r\n\r\n")
                                }.toByteArray(StandardCharsets.US_ASCII)
                                sock.getOutputStream().write(header)
                                sock.getOutputStream().write(deviceJsonBytes)
                                sock.getOutputStream().flush()
                                return@runCatching
                            }
                            if (requestLine.startsWith("GET /playback-state")) {
                                val stateBytes = json.encodeToString(localPlaybackState).toByteArray(StandardCharsets.UTF_8)
                                val header = buildString {
                                    append("HTTP/1.1 200 OK\r\n")
                                    append("Content-Type: application/json; charset=utf-8\r\n")
                                    append("Content-Length: ${stateBytes.size}\r\n")
                                    append("Connection: close\r\n\r\n")
                                }.toByteArray(StandardCharsets.US_ASCII)
                                sock.getOutputStream().write(header)
                                sock.getOutputStream().write(stateBytes)
                                sock.getOutputStream().flush()
                                return@runCatching
                            }
                            var responseBody = "OK"
                            if (requestLine.startsWith("POST /auth-sync") && body.isNotBlank()) {
                                val offer = json.decodeFromString<NearbyAuthOffer>(body)
                                if (offer.senderId != instanceId && offer.cookie.isNotBlank()) {
                                    val decision = CompletableFuture<Boolean>()
                                    synchronized(authDecisionLock) {
                                        pendingAuthDecision?.complete(false)
                                        pendingAuthDecision = decision
                                        _incomingAuthOffer.value = offer
                                    }
                                    val accepted = runCatching {
                                        decision.get(60, TimeUnit.SECONDS)
                                    }.getOrDefault(false)
                                    synchronized(authDecisionLock) {
                                        if (pendingAuthDecision === decision) {
                                            pendingAuthDecision = null
                                            _incomingAuthOffer.value = null
                                        }
                                    }
                                    responseBody = if (accepted) "ACCEPTED" else "DECLINED"
                                }
                            } else if (requestLine.startsWith("POST /playback-command") && body.isNotBlank()) {
                                val cmd = json.decodeFromString<RemotePlaybackCommand>(body)
                                if (cmd.senderId != instanceId) {
                                    _incomingRemoteCommands.tryEmit(cmd)
                                    responseBody = "ACCEPTED"
                                }
                            } else if (requestLine.startsWith("POST /handoff") && body.isNotBlank()) {
                                val offer = json.decodeFromString<NearbyPlaybackOffer>(body)
                                if (offer.senderId != instanceId && offer.tracks.isNotEmpty()) {
                                    val decision = CompletableFuture<Boolean>()
                                    synchronized(playbackDecisionLock) {
                                        pendingPlaybackDecision?.complete(false)
                                        pendingPlaybackDecision = decision
                                        _incomingPlaybackOffer.value = offer
                                    }
                                    val accepted = runCatching {
                                        decision.get(60, TimeUnit.SECONDS)
                                    }.getOrDefault(false)
                                    synchronized(playbackDecisionLock) {
                                        if (pendingPlaybackDecision === decision) {
                                            pendingPlaybackDecision = null
                                            _incomingPlaybackOffer.value = null
                                        }
                                    }
                                    responseBody = if (accepted) "ACCEPTED" else "DECLINED"
                                }
                            } else if (body.isNotBlank()) {
                                val offer = json.decodeFromString<NearbyPlaylistOffer>(body)
                                if (offer.senderId != instanceId) {
                                    val key = "${offer.deviceName}|${offer.title}|${offer.url}"
                                    seenByKey[key] = offer
                                    _pushedOffers.value = seenByKey.values.toList()
                                    if (offer.directPush) {
                                        val decision = CompletableFuture<Boolean>()
                                        synchronized(decisionLock) {
                                            pendingDecision?.complete(false)
                                            pendingDecision = decision
                                            _incomingOffer.value = offer
                                        }
                                        val accepted = runCatching {
                                            decision.get(60, TimeUnit.SECONDS)
                                        }.getOrDefault(false)
                                        synchronized(decisionLock) {
                                            if (pendingDecision === decision) {
                                                pendingDecision = null
                                                _incomingOffer.value = null
                                            }
                                        }
                                        responseBody = if (accepted) "ACCEPTED" else "DECLINED"
                                    }
                                }
                            }
                            val respBytes = responseBody.toByteArray(StandardCharsets.US_ASCII)
                            sock.getOutputStream().write(
                                "HTTP/1.1 200 OK\r\nContent-Length: ${respBytes.size}\r\nConnection: close\r\n\r\n".toByteArray(StandardCharsets.US_ASCII),
                            )
                            sock.getOutputStream().write(respBytes)
                            sock.getOutputStream().flush()
                        }.onFailure {
                            Log.w("Sonora.Nearby", "Hub client error", it)
                        }
                    }
                }
            }
            started = false
        }
    }

    actual fun acceptIncomingOffer() {
        synchronized(decisionLock) {
            pendingDecision?.complete(true)
            pendingDecision = null
            _incomingOffer.value = null
        }
    }

    actual fun declineIncomingOffer() {
        synchronized(decisionLock) {
            pendingDecision?.complete(false)
            pendingDecision = null
            _incomingOffer.value = null
        }
    }

    actual fun dismissIncomingOffer() = declineIncomingOffer()

    actual fun acceptIncomingPlaybackOffer() {
        synchronized(playbackDecisionLock) {
            pendingPlaybackDecision?.complete(true)
            pendingPlaybackDecision = null
            _incomingPlaybackOffer.value = null
        }
    }

    actual fun declineIncomingPlaybackOffer() {
        synchronized(playbackDecisionLock) {
            pendingPlaybackDecision?.complete(false)
            pendingPlaybackDecision = null
            _incomingPlaybackOffer.value = null
        }
    }

    actual fun dismissIncomingPlaybackOffer() = declineIncomingPlaybackOffer()

    actual fun acceptIncomingAuthOffer() {
        synchronized(authDecisionLock) {
            pendingAuthDecision?.complete(true)
            pendingAuthDecision = null
            _incomingAuthOffer.value = null
        }
    }

    actual fun declineIncomingAuthOffer() {
        synchronized(authDecisionLock) {
            pendingAuthDecision?.complete(false)
            pendingAuthDecision = null
            _incomingAuthOffer.value = null
        }
    }

    actual suspend fun sendOfferToDevice(ip: String, offer: NearbyPlaylistOffer): PushOfferStatus =
        postJsonForDecision(ip, "/push", json.encodeToString(offer))

    actual suspend fun sendPlaybackOfferToDevice(ip: String, offer: NearbyPlaybackOffer): PushOfferStatus =
        postJsonForDecision(ip, "/handoff", json.encodeToString(offer))

    actual suspend fun sendAuthOfferToDevice(ip: String, offer: NearbyAuthOffer): PushOfferStatus =
        postJsonForDecision(ip, "/auth-sync", json.encodeToString(offer))

    actual suspend fun sendRemoteCommandToDevice(ip: String, command: RemotePlaybackCommand): PushOfferStatus =
        postJsonForDecision(ip, "/playback-command", json.encodeToString(command))

    actual suspend fun fetchRemotePlaybackState(ip: String): RemotePlaybackState? =
        withContext(Dispatchers.IO) {
            runCatching {
                val text = fetchLanHttpText("http://$ip:$NEARBY_WIFI_PUSH_PORT/playback-state") ?: return@runCatching null
                json.decodeFromString<RemotePlaybackState>(text)
            }.getOrNull()
        }

    private suspend fun postJsonForDecision(ip: String, path: String, jsonBody: String): PushOfferStatus =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = jsonBody.toByteArray(StandardCharsets.UTF_8)
                Socket().use { s ->
                    s.connect(InetSocketAddress(ip, NEARBY_WIFI_PUSH_PORT), 1_500)
                    s.soTimeout = 65_000
                    val header = buildString {
                        append("POST $path HTTP/1.1\r\n")
                        append("Host: $ip:$NEARBY_WIFI_PUSH_PORT\r\n")
                        append("Content-Type: application/json; charset=utf-8\r\n")
                        append("Content-Length: ${body.size}\r\n")
                        append("Connection: close\r\n\r\n")
                    }.toByteArray(StandardCharsets.US_ASCII)
                    val out = s.getOutputStream()
                    out.write(header)
                    out.write(body)
                    out.flush()
                    val resp = BufferedInputStream(s.getInputStream()).readBytes().toString(StandardCharsets.US_ASCII)
                    val respBody = resp.substringAfter("\r\n\r\n", "").trim()
                    when {
                        respBody.equals("ACCEPTED", ignoreCase = true) -> PushOfferStatus.ACCEPTED
                        respBody.equals("DECLINED", ignoreCase = true) -> PushOfferStatus.DECLINED
                        resp.contains("200 OK") -> PushOfferStatus.ACCEPTED
                        else -> PushOfferStatus.FAILED
                    }
                }
            }.onFailure { err ->
                Log.w("Sonora.Nearby", "postJsonForDecision($ip, $path) failed: ${err.javaClass.simpleName}: ${err.message}")
            }.getOrDefault(PushOfferStatus.FAILED)
        }

    private fun readHttpRequest(input: BufferedInputStream): Pair<String, String>? {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        var headerEnd = -1
        var contentLength = -1
        while (true) {
            val n = input.read(buf)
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
                    if (contentLength <= 0 && text.startsWith("GET ")) break
                }
            }
            if (headerEnd >= 0 && contentLength >= 0 && current.size - headerEnd >= contentLength) break
        }
        val full = String(out.toByteArray(), StandardCharsets.UTF_8)
        val requestLine = full.substringBefore("\r\n", "")
        val body = full.substringAfter("\r\n\r\n", "")
        return requestLine to body
    }
}

actual class WifiDeviceScanner actual constructor() {
    private val json = Json { ignoreUnknownKeys = true }
    private val _devices = MutableStateFlow<List<NearbyDevice>>(emptyList())
    actual val devices: StateFlow<List<NearbyDevice>> = _devices.asStateFlow()

    @Volatile
    private var scanning = false

    actual fun startScanning() {
        if (scanning) return
        scanning = true
        WifiNearbyHub.ensureStarted()

        thread(isDaemon = true, name = "SonoraDeviceScan") {
            while (scanning) {
                val found = ConcurrentHashMap<String, NearbyDevice>()
                val localIps = findLanIpv4Addresses()
                if (localIps.isNotEmpty()) {
                    val pool = Executors.newFixedThreadPool(48)
                    if (localIps.any { it.startsWith("10.0.2.") }) {
                        pool.execute {
                            if (!scanning) return@execute
                            val info = probeDevice("10.0.2.2")
                            if (info != null && info.instanceId != WifiNearbyHub.instanceId) {
                                val key = info.instanceId.ifBlank { "10.0.2.2" }
                                found[key] = NearbyDevice(
                                    ip = "10.0.2.2",
                                    deviceName = info.deviceName,
                                    platform = info.platform,
                                    instanceId = info.instanceId,
                                )
                                _devices.value = found.values.sortedBy { it.deviceName }
                            }
                        }
                    }
                    for (localIp in localIps) {
                        val prefix = localIp.substringBeforeLast('.')
                        for (host in 1..254) {
                            if (!scanning) break
                            val candidateIp = "$prefix.$host"
                            if (candidateIp in localIps) continue
                            pool.execute {
                                if (!scanning) return@execute
                                val info = probeDevice(candidateIp)
                                if (info != null && info.instanceId != WifiNearbyHub.instanceId) {
                                    val key = info.instanceId.ifBlank { candidateIp }
                                    found[key] = NearbyDevice(
                                        ip = candidateIp,
                                        deviceName = info.deviceName,
                                        platform = info.platform,
                                        instanceId = info.instanceId,
                                    )
                                    _devices.value = found.values.sortedBy { it.deviceName }
                                }
                            }
                        }
                    }
                    pool.shutdown()
                    runCatching { pool.awaitTermination(8, TimeUnit.SECONDS) }
                    pool.shutdownNow()
                }
                _devices.value = found.values.sortedBy { it.deviceName }
                runCatching { Thread.sleep(2_500L) }
            }
        }
    }

    actual fun stopScanning() {
        scanning = false
        _devices.value = emptyList()
    }

    private fun probeDevice(ip: String): NearbyDeviceInfo? = runCatching {
        Socket().use { s ->
            s.connect(InetSocketAddress(ip, NEARBY_WIFI_PUSH_PORT), 500)
            s.soTimeout = 1_200
            val req = "GET /device HTTP/1.1\r\nHost: $ip:$NEARBY_WIFI_PUSH_PORT\r\nConnection: close\r\n\r\n"
            s.getOutputStream().write(req.toByteArray(StandardCharsets.US_ASCII))
            s.getOutputStream().flush()
            val body = readHttpResponseBody(BufferedInputStream(s.getInputStream()))
            if (body.isEmpty()) return@runCatching null
            json.decodeFromString<NearbyDeviceInfo>(body)
        }
    }.onFailure { err ->
        if (err !is java.net.ConnectException && err !is java.net.SocketTimeoutException) {
            Log.w("Sonora.Nearby", "probeDevice($ip) error: ${err.javaClass.simpleName}: ${err.message}")
        }
    }.getOrNull()

    private fun readHttpResponseBody(input: BufferedInputStream): String {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(1024)
        var headerEnd = -1
        var contentLength = -1
        while (true) {
            val n = input.read(buf)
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
            if (headerEnd >= 0 && contentLength >= 0 && current.size - headerEnd >= contentLength) break
        }
        val full = String(out.toByteArray(), StandardCharsets.UTF_8)
        return full.substringAfter("\r\n\r\n", "").trim()
    }

    private fun findLanIpv4Addresses(): List<String> {
        val out = ArrayList<String>()
        val interfaces = runCatching { NetworkInterface.getNetworkInterfaces() }.getOrNull() ?: return out
        while (interfaces.hasMoreElements()) {
            val nif = interfaces.nextElement()
            if (!nif.isUp || nif.isLoopback || nif.isVirtual) continue
            val addrs = nif.inetAddresses
            while (addrs.hasMoreElements()) {
                val addr = addrs.nextElement()
                if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                    addr.hostAddress?.let(out::add)
                }
            }
        }
        return out
    }
}
