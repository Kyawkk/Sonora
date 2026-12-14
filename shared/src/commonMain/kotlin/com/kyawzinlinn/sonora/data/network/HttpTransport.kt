package com.kyawzinlinn.sonora.data.network

/**
 * The one way shared code talks to the network. Android uses OkHttp; iOS and Desktop use Ktor.
 * Implementations throw [NetworkIOException] when the request can't be completed at all
 * (offline, timeout, connection reset); an HTTP error status is returned, not thrown.
 */
interface HttpTransport {
    suspend fun execute(request: HttpRequest): HttpResponse
}

class HttpRequest(
    val url: String,
    /** "GET" or "POST". */
    val method: String = "GET",
    val headers: Map<String, String> = emptyMap(),
    /** JSON text sent as the body of a POST, as `application/json; charset=utf-8`. */
    val body: String? = null,
    /** Limit for the whole call in milliseconds; the transport's default applies when null. */
    val timeoutMs: Long? = null,
)

class HttpResponse(val code: Int, val body: String) {
    val isSuccessful: Boolean get() = code in 200..299
}

class NetworkIOException(message: String?, cause: Throwable? = null) : Exception(message, cause)

/** Where a stream URL's request headers are kept so the player can send the same ones. */
interface StreamHeaderSink {
    fun putHeaders(uri: String, headers: Map<String, String>)
}

/** The language (hl) and region (gl) sent to YouTube Music. */
interface ContentLocale {
    val hl: String
    val gl: String
}
