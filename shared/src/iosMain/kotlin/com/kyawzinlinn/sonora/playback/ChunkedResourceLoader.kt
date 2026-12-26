package com.kyawzinlinn.sonora.playback

import com.kyawzinlinn.sonora.common.SimpleLock
import com.kyawzinlinn.sonora.common.logWarn
import com.kyawzinlinn.sonora.data.network.createPlatformHttpClient
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.url
import io.ktor.client.statement.bodyAsBytes
import io.ktor.http.HttpMethod
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import platform.AVFoundation.AVAssetResourceLoader
import platform.AVFoundation.AVAssetResourceLoaderDelegateProtocol
import platform.AVFoundation.AVAssetResourceLoadingRequest
import platform.Foundation.NSData
import platform.Foundation.NSError
import platform.Foundation.create
import platform.darwin.NSObject

/**
 * The iOS counterpart of Android's `ChunkedRangeDataSource`. YouTube's CDN (googlevideo.com) rejects or
 * throttles open-ended requests, which AVPlayer makes for a whole file, so long or large songs stall
 * while loading. AVPlayer is pointed at a private URL instead, and this loader answers its requests by
 * fetching the real stream in bounded 1 MB byte ranges.
 */
private val sharedChunkedHttpClient by lazy { createPlatformHttpClient() }

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class ChunkedResourceLoader(
    private val realUrl: String,
    private val headers: Map<String, String>,
) : NSObject(), AVAssetResourceLoaderDelegateProtocol {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lock = SimpleLock()
    private val jobs = HashMap<AVAssetResourceLoadingRequest, Job>()
    private var totalLength = -1L
    private var contentType: String? = null

    fun close() {
        scope.cancel()
    }

    private val client: io.ktor.client.HttpClient get() = sharedChunkedHttpClient

    @ObjCSignatureOverride
    override fun resourceLoader(
        resourceLoader: AVAssetResourceLoader,
        shouldWaitForLoadingOfRequestedResource: AVAssetResourceLoadingRequest,
    ): Boolean {
        val request = shouldWaitForLoadingOfRequestedResource
        val job = scope.launch { handle(request) }
        lock.withLock { jobs[request] = job }
        return true
    }

    @ObjCSignatureOverride
    override fun resourceLoader(
        resourceLoader: AVAssetResourceLoader,
        didCancelLoadingRequest: AVAssetResourceLoadingRequest,
    ) {
        lock.withLock { jobs.remove(didCancelLoadingRequest) }?.cancel()
    }

    private suspend fun handle(request: AVAssetResourceLoadingRequest) {
        try {
            if (totalLength < 0L) fetchInfo()
            request.contentInformationRequest?.let { info ->
                info.contentType = uti(contentType)
                info.contentLength = totalLength
                info.byteRangeAccessSupported = true
            }
            val data = request.dataRequest
            if (data != null) {
                var offset = data.requestedOffset
                val end = if (data.requestsAllDataToEndOfResource) {
                    totalLength
                } else {
                    minOf(totalLength, offset + data.requestedLength)
                }
                while (offset < end && scope.isActive) {
                    val last = minOf(offset + CHUNK_BYTES - 1, end - 1)
                    val bytes = fetch(offset, last)
                    if (bytes.isEmpty()) break
                    data.respondWithData(bytes.toNSData())
                    offset += bytes.size
                }
            }
            request.finishLoading()
        } catch (e: CancellationException) {
            request.finishLoadingWithError(NSError.errorWithDomain("NSURLErrorDomain", -999L, null))
            throw e
        } catch (e: Throwable) {
            logWarn("Sonora.Playback", "Chunked load failed", e)
            request.finishLoadingWithError(NSError.errorWithDomain("Sonora", 1L, null))
        } finally {
            lock.withLock { jobs.remove(request) }
        }
    }

    /** A 2-byte request tells how long the file is (Content-Range) and what it is (Content-Type). */
    private suspend fun fetchInfo() {
        val response = client.request {
            url(realUrl)
            method = HttpMethod.Get
            this@ChunkedResourceLoader.headers.forEach { (k, v) -> header(k, v) }
            header("Range", "bytes=0-1")
        }
        val status = response.status.value
        check(status == 200 || status == 206) { "HTTP $status" }
        val range = response.headers["Content-Range"] // bytes 0-1/12345
        totalLength = range?.substringAfter('/', "")?.toLongOrNull()
            ?: response.headers["Content-Length"]?.toLongOrNull()
            ?: error("Unknown stream length")
        contentType = response.headers["Content-Type"]
    }

    private suspend fun fetch(first: Long, last: Long): ByteArray {
        val response = client.request {
            url(realUrl)
            method = HttpMethod.Get
            this@ChunkedResourceLoader.headers.forEach { (k, v) -> header(k, v) }
            header("Range", "bytes=$first-$last")
        }
        val status = response.status.value
        check(status == 200 || status == 206) { "HTTP $status" }
        return response.bodyAsBytes()
    }

    private fun uti(mime: String?): String = when {
        mime == null -> "public.mpeg-4-audio"
        mime.contains("mp4", ignoreCase = true) || mime.contains("m4a", ignoreCase = true) -> "com.apple.m4a-audio"
        mime.contains("mpeg", ignoreCase = true) -> "public.mp3"
        else -> "public.mpeg-4-audio"
    }

    private fun ByteArray.toNSData(): NSData =
        if (isEmpty()) NSData() else usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }
}

/** Bytes per request (a companion object isn't allowed inside an Objective-C subclass). */
private const val CHUNK_BYTES = 1_048_576L
