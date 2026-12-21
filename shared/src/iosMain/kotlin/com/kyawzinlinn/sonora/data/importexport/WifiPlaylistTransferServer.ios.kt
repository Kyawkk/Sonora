@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.kyawzinlinn.sonora.data.importexport

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.IntVar
import kotlinx.cinterop.UIntVar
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import platform.UIKit.UIDevice
import platform.darwin.freeifaddrs
import platform.darwin.getifaddrs
import platform.darwin.ifaddrs
import platform.darwin.inet_addr
import platform.darwin.inet_ntop
import platform.posix.AF_INET
import platform.posix.INADDR_ANY
import platform.posix.INET_ADDRSTRLEN
import platform.posix.IPPROTO_TCP
import platform.posix.IPPROTO_UDP
import platform.posix.SOCK_DGRAM
import platform.posix.SOCK_STREAM
import platform.posix.SOL_SOCKET
import platform.posix.SO_BROADCAST
import platform.posix.SO_REUSEADDR
import platform.posix.accept
import platform.posix.bind
import platform.posix.close
import platform.posix.getsockname
import platform.posix.listen
import platform.posix.memset
import platform.posix.recv
import platform.posix.send
import platform.posix.sendto
import platform.posix.setsockopt
import platform.posix.sockaddr
import platform.posix.sockaddr_in
import platform.posix.socket
import kotlin.concurrent.Volatile

actual class WifiPlaylistTransferServer actual constructor() {
    private val json = Json { encodeDefaults = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var acceptJob: Job? = null
    private var beaconJob: Job? = null

    @Volatile
    private var listenFd: Int = -1

    actual fun start(
        jsonContent: String,
        title: String,
        source: String?,
        trackCount: Int,
    ): String? {
        stop()
        val ip = findLanIpv4Address() ?: return null
        val fd = socket(AF_INET, SOCK_STREAM, IPPROTO_TCP)
        if (fd < 0) return null

        val port = memScoped {
            val opt = alloc<IntVar>()
            opt.value = 1
            setsockopt(fd, SOL_SOCKET, SO_REUSEADDR, opt.ptr, sizeOf<IntVar>().convert())

            val addr = alloc<sockaddr_in>()
            var boundPort = -1
            for (candidatePort in (NEARBY_WIFI_TCP_PORT..(NEARBY_WIFI_TCP_PORT + 4)).toList() + 0) {
                memset(addr.ptr, 0, sizeOf<sockaddr_in>().convert())
                addr.sin_family = AF_INET.convert()
                addr.sin_addr.s_addr = INADDR_ANY
                addr.sin_port = if (candidatePort == 0) 0u else (((candidatePort and 0xFF) shl 8) or ((candidatePort shr 8) and 0xFF)).toUShort()
                if (bind(fd, addr.ptr.reinterpret<sockaddr>(), sizeOf<sockaddr_in>().convert()) >= 0) {
                    boundPort = candidatePort
                    break
                }
            }
            if (boundPort < 0) {
                close(fd)
                return null
            }
            if (listen(fd, 8) < 0) {
                close(fd)
                return null
            }
            val boundAddr = alloc<sockaddr_in>()
            val len = alloc<UIntVar>()
            len.value = sizeOf<sockaddr_in>().convert()
            if (getsockname(fd, boundAddr.ptr.reinterpret<sockaddr>(), len.ptr) < 0) {
                close(fd)
                return null
            }
            val rawPort = boundAddr.sin_port.toInt() and 0xFFFF
            ((rawPort and 0xFF) shl 8) or ((rawPort shr 8) and 0xFF)
        }

        listenFd = fd
        val url = "http://$ip:$port/playlist.sonora"
        val payloadBytes = jsonContent.encodeToByteArray()
        val offerBytes = json.encodeToString(
            NearbyPlaylistOffer(
                title = title,
                source = source,
                trackCount = trackCount,
                deviceName = UIDevice.currentDevice.name.ifBlank { "iPhone" },
                url = url,
                senderId = WifiNearbyHub.instanceId,
                directPush = false,
            ),
        ).encodeToByteArray()

        acceptJob = scope.launch {
            while (listenFd == fd) {
                val clientFd = accept(fd, null, null)
                if (clientFd < 0) break
                launch {
                    try {
                        val reqText = memScoped {
                            val buf = allocArray<ByteVar>(1024)
                            val n = recv(clientFd, buf, 1023.convert(), 0).toInt()
                            if (n > 0) {
                                buf[n] = 0
                                buf.toKString()
                            } else {
                                ""
                            }
                        }
                        val body = if (reqText.contains(" /offer")) offerBytes else payloadBytes
                        val headerBytes = buildString {
                            append("HTTP/1.1 200 OK\r\n")
                            append("Content-Type: application/json; charset=utf-8\r\n")
                            append("Content-Length: ${body.size}\r\n")
                            append("Access-Control-Allow-Origin: *\r\n")
                            append("Connection: close\r\n\r\n")
                        }.encodeToByteArray()
                        sendAll(clientFd, headerBytes)
                        sendAll(clientFd, body)
                    } finally {
                        close(clientFd)
                    }
                }
            }
        }

        return url
    }

    actual fun stop() {
        val fd = listenFd
        listenFd = -1
        if (fd >= 0) close(fd)
        acceptJob?.cancel()
        acceptJob = null
        beaconJob?.cancel()
        beaconJob = null
    }

    private fun sendUdp(udpFd: Int, bytes: ByteArray, host: String) = memScoped {
        val dest = alloc<sockaddr_in>()
        memset(dest.ptr, 0, sizeOf<sockaddr_in>().convert())
        dest.sin_family = AF_INET.convert()
        dest.sin_addr.s_addr = inet_addr(host).toUInt()
        val portNet = ((NEARBY_WIFI_UDP_PORT and 0xFF) shl 8) or ((NEARBY_WIFI_UDP_PORT shr 8) and 0xFF)
        dest.sin_port = portNet.toUShort()
        bytes.usePinned { pinned ->
            sendto(
                udpFd,
                pinned.addressOf(0),
                bytes.size.convert(),
                0,
                dest.ptr.reinterpret<sockaddr>(),
                sizeOf<sockaddr_in>().convert(),
            )
        }
    }

    private fun sendAll(fd: Int, bytes: ByteArray) {
        if (bytes.isEmpty()) return
        bytes.usePinned { pinned ->
            var offset = 0
            while (offset < bytes.size) {
                val sent = send(fd, pinned.addressOf(offset), (bytes.size - offset).convert(), 0).toInt()
                if (sent <= 0) break
                offset += sent
            }
        }
    }

    private fun findLanIpv4Address(): String? = memScoped {
        val ifap = allocPointerTo<ifaddrs>()
        if (getifaddrs(ifap.ptr) != 0) return null
        try {
            var current = ifap.value
            var fallback: String? = null
            val addrBuf = allocArray<ByteVar>(INET_ADDRSTRLEN)
            while (current != null) {
                val ifa = current.pointed
                val sa = ifa.ifa_addr
                if (sa != null && sa.pointed.sa_family.toInt() == AF_INET) {
                    val sin = sa.reinterpret<sockaddr_in>()
                    val ipStr = inet_ntop(AF_INET, sin.pointed.sin_addr.ptr, addrBuf, INET_ADDRSTRLEN.convert())?.toKString()
                    if (ipStr != null && ipStr != "127.0.0.1" && !ipStr.startsWith("169.254.")) {
                        val name = ifa.ifa_name?.toKString().orEmpty()
                        if (name.startsWith("en") || ipStr.startsWith("192.168.")) return ipStr
                        if (fallback == null) fallback = ipStr
                    }
                }
                current = ifa.ifa_next
            }
            fallback
        } finally {
            freeifaddrs(ifap.value)
        }
    }
}
