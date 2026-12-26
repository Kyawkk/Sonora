@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.kyawzinlinn.sonora.data.importexport

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.allocPointerTo
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.pointed
import kotlinx.cinterop.ptr
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.set
import kotlinx.cinterop.sizeOf
import kotlinx.cinterop.toKString
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import platform.UIKit.UIDevice
import platform.darwin.freeifaddrs
import platform.darwin.getifaddrs
import platform.darwin.ifaddrs
import platform.darwin.inet_ntop
import platform.posix.AF_INET
import platform.posix.INET_ADDRSTRLEN
import platform.posix.INADDR_ANY
import platform.posix.IPPROTO_TCP
import platform.posix.SOCK_STREAM
import platform.posix.SOL_SOCKET
import platform.posix.SO_REUSEADDR
import platform.posix.accept
import platform.posix.bind
import platform.posix.close
import platform.posix.listen
import platform.posix.memset
import platform.posix.recv
import platform.posix.send
import platform.posix.setsockopt
import platform.posix.sockaddr
import platform.posix.sockaddr_in
import platform.posix.socket
import kotlin.concurrent.Volatile

actual object WifiNearbyHub {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    actual val instanceId: String = platform.Foundation.NSUUID().UUIDString()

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

    private val seenLock = com.kyawzinlinn.sonora.common.SimpleLock()
    private val seenByKey = LinkedHashMap<String, NearbyPlaylistOffer>()
    @Volatile
    private var pendingDecision: CompletableDeferred<Boolean>? = null
    @Volatile
    private var pendingPlaybackDecision: CompletableDeferred<Boolean>? = null
    @Volatile
    private var pendingAuthDecision: CompletableDeferred<Boolean>? = null

    @Volatile
    private var listenFd: Int = -1
    @Volatile
    private var localPlaybackState = RemotePlaybackState()

    actual fun updateLocalPlaybackState(state: RemotePlaybackState) {
        localPlaybackState = state
    }

    actual fun ensureStarted() {
        if (listenFd >= 0) return
        val fd = socket(AF_INET, SOCK_STREAM, IPPROTO_TCP)
        if (fd < 0) return

        val bound = memScoped {
            val opt = alloc<IntVar>()
            opt.value = 1
            setsockopt(fd, SOL_SOCKET, SO_REUSEADDR, opt.ptr, sizeOf<IntVar>().convert())
            val addr = alloc<sockaddr_in>()
            memset(addr.ptr, 0, sizeOf<sockaddr_in>().convert())
            addr.sin_family = AF_INET.convert()
            addr.sin_addr.s_addr = INADDR_ANY
            addr.sin_port = (((NEARBY_WIFI_PUSH_PORT and 0xFF) shl 8) or ((NEARBY_WIFI_PUSH_PORT shr 8) and 0xFF)).toUShort()
            bind(fd, addr.ptr.reinterpret<sockaddr>(), sizeOf<sockaddr_in>().convert()) >= 0
        }
        if (!bound || listen(fd, 8) < 0) {
            close(fd)
            return
        }
        listenFd = fd

        val deviceBytes = json.encodeToString(
            NearbyDeviceInfo(
                deviceName = UIDevice.currentDevice.name.ifBlank { "iPhone" },
                platform = "iOS",
                instanceId = instanceId,
            ),
        ).encodeToByteArray()

        scope.launch {
            try {
                while (listenFd == fd) {
                    val clientFd = accept(fd, null, null)
                    if (clientFd < 0) break
                    launch {
                        try {
                            val reqText = readAllRequest(clientFd)
                            val requestLine = reqText.substringBefore("\r\n", "")
                            if (requestLine.startsWith("GET /device")) {
                                val header = "HTTP/1.1 200 OK\r\nContent-Type: application/json; charset=utf-8\r\nContent-Length: ${deviceBytes.size}\r\nConnection: close\r\n\r\n".encodeToByteArray()
                                sendBytes(clientFd, header)
                                sendBytes(clientFd, deviceBytes)
                                return@launch
                            }
                            if (requestLine.startsWith("GET /playback-state")) {
                                val stateBytes = json.encodeToString(localPlaybackState).encodeToByteArray()
                                val header = "HTTP/1.1 200 OK\r\nContent-Type: application/json; charset=utf-8\r\nContent-Length: ${stateBytes.size}\r\nConnection: close\r\n\r\n".encodeToByteArray()
                                sendBytes(clientFd, header)
                                sendBytes(clientFd, stateBytes)
                                return@launch
                            }
                            val body = reqText.substringAfter("\r\n\r\n", "").trim()
                            var responseBody = "OK"
                            if (requestLine.startsWith("POST /auth-sync") && body.isNotEmpty()) {
                                runCatching {
                                    val offer = json.decodeFromString<NearbyAuthOffer>(body)
                                    if (offer.senderId != instanceId && offer.cookie.isNotBlank()) {
                                        val decision = CompletableDeferred<Boolean>()
                                        pendingAuthDecision?.complete(false)
                                        pendingAuthDecision = decision
                                        _incomingAuthOffer.value = offer
                                        val accepted = withTimeoutOrNull(60_000L) { decision.await() } ?: false
                                        if (pendingAuthDecision === decision) {
                                            pendingAuthDecision = null
                                            _incomingAuthOffer.value = null
                                        }
                                        responseBody = if (accepted) "ACCEPTED" else "DECLINED"
                                    }
                                }
                            } else if (requestLine.startsWith("POST /playback-command") && body.isNotEmpty()) {
                                runCatching {
                                    val cmd = json.decodeFromString<RemotePlaybackCommand>(body)
                                    if (cmd.senderId != instanceId) {
                                        _incomingRemoteCommands.tryEmit(cmd)
                                        responseBody = "ACCEPTED"
                                    }
                                }
                            } else if (requestLine.startsWith("POST /handoff") && body.isNotEmpty()) {
                                runCatching {
                                    val offer = json.decodeFromString<NearbyPlaybackOffer>(body)
                                    if (offer.senderId != instanceId && offer.tracks.isNotEmpty()) {
                                        val decision = CompletableDeferred<Boolean>()
                                        pendingPlaybackDecision?.complete(false)
                                        pendingPlaybackDecision = decision
                                        _incomingPlaybackOffer.value = offer
                                        val accepted = withTimeoutOrNull(60_000L) { decision.await() } ?: false
                                        if (pendingPlaybackDecision === decision) {
                                            pendingPlaybackDecision = null
                                            _incomingPlaybackOffer.value = null
                                        }
                                        responseBody = if (accepted) "ACCEPTED" else "DECLINED"
                                    }
                                }
                            } else if (body.isNotEmpty()) {
                                runCatching {
                                    val offer = json.decodeFromString<NearbyPlaylistOffer>(body)
                                    if (offer.senderId != instanceId) {
                                        val key = "${offer.deviceName}|${offer.title}|${offer.url}"
                                        _pushedOffers.value = seenLock.withLock {
                                            seenByKey[key] = offer
                                            seenByKey.values.toList()
                                        }
                                        if (offer.directPush) {
                                            val decision = CompletableDeferred<Boolean>()
                                            pendingDecision?.complete(false)
                                            pendingDecision = decision
                                            _incomingOffer.value = offer
                                            val accepted = withTimeoutOrNull(60_000L) { decision.await() } ?: false
                                            if (pendingDecision === decision) {
                                                pendingDecision = null
                                                _incomingOffer.value = null
                                            }
                                            responseBody = if (accepted) "ACCEPTED" else "DECLINED"
                                        }
                                    }
                                }
                            }
                            val respBytes = responseBody.encodeToByteArray()
                            val okHeader = "HTTP/1.1 200 OK\r\nContent-Length: ${respBytes.size}\r\nConnection: close\r\n\r\n".encodeToByteArray()
                            sendBytes(clientFd, okHeader)
                            sendBytes(clientFd, respBytes)
                        } finally {
                            close(clientFd)
                        }
                    }
                }
            } finally {
                close(fd)
                if (listenFd == fd) listenFd = -1
            }
        }
    }

    actual fun acceptIncomingOffer() {
        pendingDecision?.complete(true)
        pendingDecision = null
        _incomingOffer.value = null
    }

    actual fun declineIncomingOffer() {
        pendingDecision?.complete(false)
        pendingDecision = null
        _incomingOffer.value = null
    }

    actual fun dismissIncomingOffer() = declineIncomingOffer()

    actual fun acceptIncomingPlaybackOffer() {
        pendingPlaybackDecision?.complete(true)
        pendingPlaybackDecision = null
        _incomingPlaybackOffer.value = null
    }

    actual fun declineIncomingPlaybackOffer() {
        pendingPlaybackDecision?.complete(false)
        pendingPlaybackDecision = null
        _incomingPlaybackOffer.value = null
    }

    actual fun dismissIncomingPlaybackOffer() = declineIncomingPlaybackOffer()

    actual fun acceptIncomingAuthOffer() {
        pendingAuthDecision?.complete(true)
        pendingAuthDecision = null
        _incomingAuthOffer.value = null
    }

    actual fun declineIncomingAuthOffer() {
        pendingAuthDecision?.complete(false)
        pendingAuthDecision = null
        _incomingAuthOffer.value = null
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
        runCatching {
            val text = fetchLanHttpText("http://$ip:$NEARBY_WIFI_PUSH_PORT/playback-state") ?: return@runCatching null
            json.decodeFromString<RemotePlaybackState>(text)
        }.getOrNull()

    private suspend fun postJsonForDecision(ip: String, path: String, jsonBody: String): PushOfferStatus =
        runCatching {
            val client = HttpClient {
                install(HttpTimeout) {
                    connectTimeoutMillis = 1_500
                    requestTimeoutMillis = 65_000
                }
            }
            try {
                val resp = client.post("http://$ip:$NEARBY_WIFI_PUSH_PORT$path") {
                    contentType(ContentType.Application.Json)
                    setBody(jsonBody)
                }
                val respBody = resp.bodyAsText().trim()
                when {
                    respBody.equals("ACCEPTED", ignoreCase = true) -> PushOfferStatus.ACCEPTED
                    respBody.equals("DECLINED", ignoreCase = true) -> PushOfferStatus.DECLINED
                    resp.status.isSuccess() -> PushOfferStatus.ACCEPTED
                    else -> PushOfferStatus.FAILED
                }
            } finally {
                client.close()
            }
        }.getOrDefault(PushOfferStatus.FAILED)

    private fun readAllRequest(fd: Int): String {
        val raw = ArrayList<Byte>(4096)
        val chunk = ByteArray(4096)
        var headerEnd = -1
        var contentLength = -1
        chunk.usePinned { pinned ->
            while (true) {
                val n = recv(fd, pinned.addressOf(0), chunk.size.convert(), 0).toInt()
                if (n <= 0) break
                for (i in 0 until n) raw.add(chunk[i])
                if (headerEnd < 0) {
                    val headerScan = raw.toByteArray().decodeToString()
                    val idx = headerScan.indexOf("\r\n\r\n")
                    if (idx >= 0) {
                        headerEnd = idx + 4
                        val clMatch = Regex("""Content-Length:\s*(\d+)""", RegexOption.IGNORE_CASE)
                            .find(headerScan.substring(0, idx))
                        contentLength = clMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: -1
                        if (contentLength <= 0 && headerScan.startsWith("GET ")) break
                    }
                }
                if (headerEnd >= 0 && contentLength >= 0 && raw.size - headerEnd >= contentLength) break
            }
        }
        return raw.toByteArray().decodeToString()
    }

    private fun sendBytes(fd: Int, bytes: ByteArray) {
        if (bytes.isEmpty()) return
        bytes.usePinned { pinned ->
            var sent = 0
            while (sent < bytes.size) {
                val n = send(fd, pinned.addressOf(sent), (bytes.size - sent).convert(), 0).toInt()
                if (n <= 0) break
                sent += n
            }
        }
    }
}

actual class WifiDeviceScanner actual constructor() {
    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _devices = MutableStateFlow<List<NearbyDevice>>(emptyList())
    actual val devices: StateFlow<List<NearbyDevice>> = _devices.asStateFlow()

    private var scanJob: Job? = null
    private val rememberedIps = LinkedHashSet<String>()

    actual fun startScanning() {
        stopScanning()
        WifiNearbyHub.ensureStarted()
        scanJob = scope.launch {
            val client = HttpClient {
                install(HttpTimeout) {
                    connectTimeoutMillis = 350
                    requestTimeoutMillis = 600
                }
            }
            try {
                val sem = Semaphore(64)
                val foundMutex = Mutex()
                while (isActive) {
                    val found = LinkedHashMap<String, NearbyDevice>()
                    val localIps = findLanIpv4Addresses()
                    val localIpSet = localIps.toSet()

                    suspend fun probeAndRecord(candidateIp: String) {
                        val info = runCatching {
                            val text = client.get("http://$candidateIp:$NEARBY_WIFI_PUSH_PORT/device").bodyAsText()
                            json.decodeFromString<NearbyDeviceInfo>(text)
                        }.getOrNull()
                        if (info != null && info.instanceId != WifiNearbyHub.instanceId) {
                            val key = info.instanceId.ifBlank { candidateIp }
                            val device = NearbyDevice(
                                ip = candidateIp,
                                deviceName = info.deviceName,
                                platform = info.platform,
                                instanceId = info.instanceId,
                            )
                            val snapshot = foundMutex.withLock {
                                rememberedIps.add(candidateIp)
                                found[key] = device
                                found.values.sortedBy { it.deviceName }
                            }
                            _devices.value = snapshot
                        }
                    }

                    val priorityIps = foundMutex.withLock { rememberedIps.toList() }
                        .filter { it !in localIpSet }
                    val prioritySet = priorityIps.toSet()

                    coroutineScope {
                        val priorityJobs = priorityIps.map { ip ->
                            async { sem.withPermit { probeAndRecord(ip) } }
                        }
                        val jobs = ArrayList<Deferred<Unit>>()
                        val seenPrefixes = HashSet<String>()
                        for (localIp in localIps) {
                            val prefix = localIp.substringBeforeLast('.')
                            if (!seenPrefixes.add(prefix)) continue
                            for (host in 1..254) {
                                val candidateIp = "$prefix.$host"
                                if (candidateIp in localIpSet || candidateIp in prioritySet) continue
                                jobs += async {
                                    sem.withPermit { probeAndRecord(candidateIp) }
                                }
                            }
                        }
                        priorityJobs.awaitAll()
                        jobs.awaitAll()
                    }
                    _devices.value = foundMutex.withLock { found.values.sortedBy { it.deviceName } }
                    delay(2_500L)
                }
            } finally {
                client.close()
            }
        }
    }

    actual fun stopScanning() {
        scanJob?.cancel()
        scanJob = null
        _devices.value = emptyList()
    }

    private fun findLanIpv4Addresses(): List<String> = memScoped {
        val primary = ArrayList<String>()
        val secondary = ArrayList<String>()
        val ifap = allocPointerTo<ifaddrs>()
        if (getifaddrs(ifap.ptr) != 0) return primary
        try {
            var current = ifap.value
            val addrBuf = allocArray<ByteVar>(INET_ADDRSTRLEN)
            while (current != null) {
                val ifa = current.pointed
                val name = ifa.ifa_name?.toKString().orEmpty()
                val isLanInterface = name.startsWith("en") || name.startsWith("bridge")
                val sa = ifa.ifa_addr
                if (isLanInterface && sa != null && sa.pointed.sa_family.toInt() == AF_INET) {
                    val sin = sa.reinterpret<sockaddr_in>()
                    val ipStr = inet_ntop(AF_INET, sin.pointed.sin_addr.ptr, addrBuf, INET_ADDRSTRLEN.convert())?.toKString()
                    if (ipStr != null && ipStr != "127.0.0.1" && !ipStr.startsWith("169.254.")) {
                        if (name == "en0") primary.add(ipStr) else secondary.add(ipStr)
                    }
                }
                current = ifa.ifa_next
            }
        } finally {
            freeifaddrs(ifap.value)
        }
        (primary + secondary).distinct()
    }
}
