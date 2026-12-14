package com.kyawzinlinn.sonora.data.network

import io.ktor.client.HttpClient

actual fun createPlatformHttpClient(): HttpClient =
    error("Android uses OkHttpTransport; KtorHttpTransport is for iOS and Desktop.")
