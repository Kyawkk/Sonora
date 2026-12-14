package com.kyawzinlinn.sonora.data.network

import io.ktor.client.HttpClient
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.request.timeout
import io.ktor.client.request.url
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException

/**
 * [HttpTransport] on Ktor, used by iOS and Desktop (Android uses OkHttp directly).
 * Anything that stops the request (offline, timeout, reset) becomes a [NetworkIOException];
 * an HTTP error status is returned, not thrown.
 */
class KtorHttpTransport(
    private val client: HttpClient = createPlatformHttpClient(),
) : HttpTransport {

    override suspend fun execute(request: HttpRequest): HttpResponse = try {
        val response = client.request {
            url(request.url)
            method = HttpMethod.parse(request.method.uppercase())
            request.headers.forEach { (name, value) -> header(name, value) }
            request.body?.let {
                contentType(ContentType.Application.Json)
                setBody(it)
            }
            timeout {
                requestTimeoutMillis = request.timeoutMs ?: DEFAULT_TIMEOUT_MS
                connectTimeoutMillis = CONNECT_TIMEOUT_MS
            }
        }
        HttpResponse(response.status.value, response.bodyAsText())
    } catch (ce: CancellationException) {
        throw ce
    } catch (e: Exception) {
        throw NetworkIOException(e.message ?: "Network error", e)
    }

    private companion object {
        const val DEFAULT_TIMEOUT_MS = 25_000L
        const val CONNECT_TIMEOUT_MS = 15_000L
    }
}

/** A Ktor client on the platform's own engine (Darwin on iOS, Java on Desktop). */
expect fun createPlatformHttpClient(): HttpClient
