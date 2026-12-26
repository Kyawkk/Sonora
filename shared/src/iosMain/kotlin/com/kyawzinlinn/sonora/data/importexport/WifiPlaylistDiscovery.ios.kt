@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.kyawzinlinn.sonora.data.importexport

import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.IntVar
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
import kotlinx.cinterop.value
import kotlinx.coroutines.CoroutineScope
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.Json
import org.koin.mp.KoinPlatform
import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970
import platform.darwin.freeifaddrs
import platform.darwin.getifaddrs
import platform.darwin.ifaddrs
import platform.darwin.inet_ntop
import platform.posix.AF_INET
import platform.posix.F_SETFL
import platform.posix.INADDR_ANY
import platform.posix.INET_ADDRSTRLEN
import platform.posix.IPPROTO_UDP
import platform.posix.O_NONBLOCK
import platform.posix.SOCK_DGRAM
import platform.posix.SOL_SOCKET
import platform.posix.SO_REUSEADDR
import platform.posix.SO_REUSEPORT
import platform.posix.bind
import platform.posix.close
import platform.posix.fcntl
import platform.posix.memset
import platform.posix.recvfrom
import platform.posix.setsockopt
import platform.posix.sockaddr
import platform.posix.sockaddr_in
import platform.posix.socket
import kotlin.concurrent.Volatile

actual class WifiPlaylistDiscovery actual constructor() {
    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var listenJob: Job? = null
    private var tcpJob: Job? = null

    private val _offers = MutableStateFlow<List<NearbyPlaylistOffer>>(emptyList())
    actual val offers: StateFlow<List<NearbyPlaylistOffer>> = _offers.asStateFlow()

    @Volatile
    private var udpFd: Int = -1
    @Volatile
    private var running: Boolean = false

    actual fun startListening() {
        if (running) return
        running = true
        val seenLock = com.kyawzinlinn.sonora.common.SimpleLock()
        val seenAt = HashMap<String, Pair<NearbyPlaylistOffer, Double>>()

        fun publishOffers() {
            val sorted = seenLock.withLock {
                val now = NSDate().timeIntervalSince1970
                seenAt.entries.removeAll { now - it.value.second > 7.5 }
                val merged = LinkedHashMap<String, NearbyPlaylistOffer>()
                seenAt.values.forEach { merged[it.first.url] = it.first }
                WifiNearbyHub.pushedOffers.value.forEach { merged[it.url] = it }
                merged.values.sortedBy { it.title.lowercase() }
            }
            _offers.value = sorted
        }

        WifiNearbyHub.ensureStarted()

        // 1. UDP listener
        val fd = socket(AF_INET, SOCK_DGRAM, IPPROTO_UDP)
        if (fd >= 0) {
            val bound = memScoped {
                val opt = alloc<IntVar>()
                opt.value = 1
                setsockopt(fd, SOL_SOCKET, SO_REUSEADDR, opt.ptr, sizeOf<IntVar>().convert())
                setsockopt(fd, SOL_SOCKET, SO_REUSEPORT, opt.ptr, sizeOf<IntVar>().convert())
                fcntl(fd, F_SETFL, O_NONBLOCK)

                val addr = alloc<sockaddr_in>()
                memset(addr.ptr, 0, sizeOf<sockaddr_in>().convert())
                addr.sin_family = AF_INET.convert()
                addr.sin_addr.s_addr = INADDR_ANY
                val portNet = ((NEARBY_WIFI_UDP_PORT and 0xFF) shl 8) or ((NEARBY_WIFI_UDP_PORT shr 8) and 0xFF)
                addr.sin_port = portNet.toUShort()
                bind(fd, addr.ptr.reinterpret<sockaddr>(), sizeOf<sockaddr_in>().convert()) >= 0
            }
            if (bound) {
                udpFd = fd
                listenJob = scope.launch {
                    while (running && udpFd == fd) {
                        memScoped {
                            val buf = allocArray<ByteVar>(2048)
                            val len = recvfrom(fd, buf, 2047.convert(), 0, null, null).toInt()
                            if (len > 0) {
                                buf[len] = 0
                                val text = buf.toKString()
                                val offer = runCatching { json.decodeFromString<NearbyPlaylistOffer>(text) }.getOrNull()
                                if (offer != null && offer.url.startsWith("http://")) {
                                    seenLock.withLock {
                                        seenAt[offer.url] = offer to NSDate().timeIntervalSince1970
                                    }
                                }
                            }
                        }
                        publishOffers()
                        delay(350L)
                    }
                }
            } else {
                close(fd)
            }
        }

        // 2. Fast /24 TCP subnet probe on NEARBY_WIFI_TCP_PORT
        tcpJob = scope.launch {
            val client = KoinPlatform.getKoin().getOrNull<HttpClient>() ?: return@launch
            while (running) {
                val localIps = findLanIpv4Addresses()
                if (localIps.isNotEmpty()) {
                    val sem = Semaphore(24)
                    coroutineScope {
                        val jobs = localIps.flatMap { localIp ->
                            val prefix = localIp.substringBeforeLast('.')
                            (1..254).mapNotNull { host ->
                                val candidateIp = "$prefix.$host"
                                if (candidateIp == localIp) null
                                else async {
                                    sem.withPermit {
                                        if (!running) return@withPermit
                                        val offer = runCatching {
                                            val text = client.get("http://$candidateIp:$NEARBY_WIFI_TCP_PORT/offer") {
                                                timeout {
                                                    connectTimeoutMillis = 220
                                                    requestTimeoutMillis = 450
                                                }
                                            }.bodyAsText()
                                            json.decodeFromString<NearbyPlaylistOffer>(text)
                                                .takeIf { it.url.startsWith("http://") }
                                        }.getOrNull()
                                        if (offer != null) {
                                            seenLock.withLock {
                                                seenAt[offer.url] = offer to NSDate().timeIntervalSince1970
                                            }
                                            publishOffers()
                                        }
                                    }
                                }
                            }
                        }
                        jobs.awaitAll()
                    }
                }
                publishOffers()
                delay(2_500L)
            }
        }
    }

    actual fun stopListening() {
        running = false
        val fd = udpFd
        udpFd = -1
        if (fd >= 0) close(fd)
        listenJob?.cancel()
        listenJob = null
        tcpJob?.cancel()
        tcpJob = null
        _offers.value = emptyList()
    }

    private fun findLanIpv4Addresses(): List<String> = memScoped {
        val out = ArrayList<String>()
        val ifap = allocPointerTo<ifaddrs>()
        if (getifaddrs(ifap.ptr) != 0) return out
        try {
            var current = ifap.value
            val addrBuf = allocArray<ByteVar>(INET_ADDRSTRLEN)
            while (current != null) {
                val ifa = current.pointed
                val sa = ifa.ifa_addr
                if (sa != null && sa.pointed.sa_family.toInt() == AF_INET) {
                    val sin = sa.reinterpret<sockaddr_in>()
                    val ipStr = inet_ntop(AF_INET, sin.pointed.sin_addr.ptr, addrBuf, INET_ADDRSTRLEN.convert())?.toKString()
                    if (ipStr != null && ipStr != "127.0.0.1" && !ipStr.startsWith("169.254.")) {
                        out.add(ipStr)
                    }
                }
                current = ifa.ifa_next
            }
        } finally {
            freeifaddrs(ifap.value)
        }
        out
    }
}

actual suspend fun fetchLanHttpText(url: String): String? =
    runCatching {
        val client = HttpClient()
        try {
            val resp = client.get(url) {
                timeout {
                    connectTimeoutMillis = 1_500
                    requestTimeoutMillis = 3_000
                }
            }
            if (resp.status.value in 200..299) resp.bodyAsText() else null
        } finally {
            client.close()
        }
    }.getOrNull()
