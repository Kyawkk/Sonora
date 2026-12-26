package com.kyawzinlinn.sonora.playback

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.TransferListener
import java.io.IOException
import kotlin.math.min

/**
 * Wraps an HTTP [DataSource] and splits unbounded or large requests for `googlevideo.com`
 * into bounded 512 KB byte-range chunks (`Range: bytes=start-end`), avoiding HTTP 403
 * responses returned by YouTube CDN nodes on unbounded GET requests.
 */
@OptIn(UnstableApi::class)
internal class ChunkedRangeDataSource(
    private val upstream: DataSource,
    private val chunkSizeBytes: Long = DEFAULT_CHUNK_SIZE_BYTES,
) : DataSource {

    private var baseDataSpec: DataSpec? = null
    private var isChunkedMode: Boolean = false
    private var currentPosition: Long = 0L
    private var requestedEndPosition: Long = C.LENGTH_UNSET.toLong()
    private var totalStreamLength: Long = C.LENGTH_UNSET.toLong()
    private var currentChunkRemaining: Long = 0L
    private var bytesReadInCurrentChunk: Long = 0L

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        val host = dataSpec.uri.host.orEmpty().lowercase()
        isChunkedMode = host.endsWith("googlevideo.com")
        if (!isChunkedMode) {
            return upstream.open(dataSpec)
        }

        baseDataSpec = dataSpec
        currentPosition = dataSpec.position
        requestedEndPosition = if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
            dataSpec.position + dataSpec.length
        } else {
            C.LENGTH_UNSET.toLong()
        }
        totalStreamLength = C.LENGTH_UNSET.toLong()

        openNextChunk()

        if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
            return dataSpec.length
        }
        return if (totalStreamLength != C.LENGTH_UNSET.toLong()) {
            (totalStreamLength - dataSpec.position).coerceAtLeast(0L)
        } else {
            C.LENGTH_UNSET.toLong()
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (!isChunkedMode) {
            return upstream.read(buffer, offset, length)
        }
        if (length == 0) return 0

        while (true) {
            if (currentChunkRemaining == 0L) {
                if (hasReachedEnd()) {
                    return C.RESULT_END_OF_INPUT
                }
                upstream.close()
                if (!openNextChunk()) {
                    return C.RESULT_END_OF_INPUT
                }
            }

            val toRead = if (currentChunkRemaining > 0L) {
                min(length.toLong(), currentChunkRemaining).toInt()
            } else {
                length
            }
            val bytesRead = upstream.read(buffer, offset, toRead)
            if (bytesRead == C.RESULT_END_OF_INPUT) {
                if (hasReachedEnd() || bytesReadInCurrentChunk == 0L) {
                    return C.RESULT_END_OF_INPUT
                }
                currentChunkRemaining = 0L
                continue
            }
            currentPosition += bytesRead
            bytesReadInCurrentChunk += bytesRead
            if (currentChunkRemaining > 0L) {
                currentChunkRemaining -= bytesRead
            }
            return bytesRead
        }
    }

    override fun getUri(): Uri? = upstream.uri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    override fun close() {
        baseDataSpec = null
        isChunkedMode = false
        currentChunkRemaining = 0L
        bytesReadInCurrentChunk = 0L
        upstream.close()
    }

    private fun hasReachedEnd(): Boolean {
        if (requestedEndPosition != C.LENGTH_UNSET.toLong() &&
            currentPosition >= requestedEndPosition
        ) {
            return true
        }
        if (totalStreamLength != C.LENGTH_UNSET.toLong() &&
            currentPosition >= totalStreamLength
        ) {
            return true
        }
        return false
    }

    @Throws(IOException::class)
    private fun openNextChunk(): Boolean {
        val spec = baseDataSpec ?: return false
        if (hasReachedEnd()) return false

        var nextLength = chunkSizeBytes
        if (requestedEndPosition != C.LENGTH_UNSET.toLong()) {
            nextLength = min(nextLength, requestedEndPosition - currentPosition)
        }
        if (totalStreamLength != C.LENGTH_UNSET.toLong()) {
            nextLength = min(nextLength, totalStreamLength - currentPosition)
        }
        if (nextLength <= 0L) return false

        val chunkSpec = spec.buildUpon()
            .setPosition(currentPosition)
            .setLength(nextLength)
            .build()

        var openedLength = C.LENGTH_UNSET.toLong()
        var lastError: IOException? = null
        for (attempt in 0 until MAX_CHUNK_RETRIES) {
            try {
                openedLength = upstream.open(chunkSpec)
                lastError = null
                break
            } catch (e: HttpDataSource.InvalidResponseCodeException) {
                runCatching { upstream.close() }
                if (e.responseCode == 416 && currentPosition > 0L) {
                    totalStreamLength = currentPosition
                    return false
                }
                // Deterministic auth/expiry/missing errors should trigger immediate URL refresh.
                if (e.responseCode == 401 || e.responseCode == 403 || e.responseCode == 404 || e.responseCode == 410) {
                    throw e
                }
                lastError = e
            } catch (e: IOException) {
                runCatching { upstream.close() }
                lastError = e
            }
            if (attempt < MAX_CHUNK_RETRIES - 1) {
                try {
                    Thread.sleep(250L * (attempt + 1))
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    break
                }
            }
        }
        if (lastError != null) throw lastError

        bytesReadInCurrentChunk = 0L
        val contentRangeTotal = parseTotalFromContentRange(upstream.responseHeaders)
        if (contentRangeTotal != C.LENGTH_UNSET.toLong()) {
            totalStreamLength = contentRangeTotal
        } else if (openedLength != C.LENGTH_UNSET.toLong() && openedLength < nextLength) {
            totalStreamLength = currentPosition + openedLength
        }

        currentChunkRemaining = if (openedLength != C.LENGTH_UNSET.toLong()) {
            openedLength
        } else {
            nextLength
        }
        return currentChunkRemaining > 0L
    }

    private fun parseTotalFromContentRange(headers: Map<String, List<String>>): Long {
        val header = headers.entries
            .firstOrNull { it.key.equals("Content-Range", ignoreCase = true) }
            ?.value
            ?.firstOrNull()
            ?: return C.LENGTH_UNSET.toLong()
        val slashIdx = header.lastIndexOf('/')
        if (slashIdx == -1 || slashIdx >= header.lastIndex) return C.LENGTH_UNSET.toLong()
        val totalStr = header.substring(slashIdx + 1).trim()
        return totalStr.toLongOrNull() ?: C.LENGTH_UNSET.toLong()
    }

    class Factory(
        private val upstreamFactory: DataSource.Factory,
        private val chunkSizeBytes: Long = DEFAULT_CHUNK_SIZE_BYTES,
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource =
            ChunkedRangeDataSource(upstreamFactory.createDataSource(), chunkSizeBytes)
    }

    companion object {
        const val DEFAULT_CHUNK_SIZE_BYTES = 2L * 1024L * 1024L
        private const val MAX_CHUNK_RETRIES = 3
    }
}
