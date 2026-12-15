package com.kyawzinlinn.sonora.data.network

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Android's [HttpTransport]: OkHttp, with cancellation wired through to the call. */
@Singleton
class OkHttpTransport @Inject constructor(
    private val okHttpClient: OkHttpClient,
) : HttpTransport {

    override suspend fun execute(request: HttpRequest): HttpResponse {
        val builder = Request.Builder().url(request.url)
        request.headers.forEach { (name, value) -> builder.header(name, value) }
        if (request.method.equals("GET", ignoreCase = true)) {
            builder.get()
        } else {
            builder.method(
                request.method.uppercase(),
                (request.body ?: "").toRequestBody(JSON_MEDIA_TYPE),
            )
        }
        val client = request.timeoutMs?.let {
            okHttpClient.newBuilder().callTimeout(it, TimeUnit.MILLISECONDS).build()
        } ?: okHttpClient
        val call = client.newCall(builder.build())
        return suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (continuation.isActive) {
                        continuation.resumeWithException(NetworkIOException(e.message ?: "Network error", e))
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use {
                        val text = try {
                            it.body?.string().orEmpty()
                        } catch (e: IOException) {
                            if (continuation.isActive) {
                                continuation.resumeWithException(NetworkIOException(e.message ?: "Network error", e))
                            }
                            return
                        }
                        if (continuation.isActive) continuation.resume(HttpResponse(it.code, text))
                    }
                }
            })
        }
    }

    private companion object {
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
