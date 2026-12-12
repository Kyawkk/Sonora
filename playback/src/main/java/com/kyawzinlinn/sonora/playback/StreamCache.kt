package com.kyawzinlinn.sonora.playback

import android.content.Context
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import java.io.File

/**
 * Optional on-disk cache for streamed audio, capped by an LRU size limit chosen in Settings.
 * The limit is stored in SharedPreferences (not DataStore) because the playback service reads it
 * synchronously when it starts. 0 (the default) means no caching, so playback behaves exactly as
 * before. A new limit applies the next time the playback service starts.
 */
@OptIn(UnstableApi::class)
object StreamCache {
    private const val PREFS = "sonora_stream_cache"
    private const val KEY_MAX_MB = "max_mb"
    private const val DIR_NAME = "stream_cache"

    @Volatile
    private var cache: SimpleCache? = null

    fun maxMb(context: Context): Int =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt(KEY_MAX_MB, 0)

    fun setMaxMb(context: Context, megabytes: Int) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putInt(KEY_MAX_MB, megabytes.coerceAtLeast(0)).apply()
    }

    /** The shared cache, or null when caching is off. */
    @Synchronized
    fun get(context: Context): SimpleCache? {
        val app = context.applicationContext
        val limitMb = maxMb(app)
        if (limitMb <= 0) return null
        cache?.let { return it }
        return runCatching {
            SimpleCache(
                File(app.filesDir, DIR_NAME),
                LeastRecentlyUsedCacheEvictor(limitMb * 1024L * 1024L),
                StandaloneDatabaseProvider(app),
            )
        }.getOrNull().also { cache = it }
    }

    /** Bytes currently stored on disk. */
    fun usedBytes(context: Context): Long =
        File(context.applicationContext.filesDir, DIR_NAME).walkTopDown().filter { it.isFile }.sumOf { it.length() }

    /** Releases the cache and deletes everything in it. */
    @Synchronized
    fun clear(context: Context) {
        runCatching { cache?.release() }
        cache = null
        runCatching { File(context.applicationContext.filesDir, DIR_NAME).deleteRecursively() }
    }

    /**
     * Signed stream URLs change on every resolve, so key the cache on the stable part of the
     * URL (the media id and format) instead of the full address.
     */
    fun cacheKey(spec: DataSpec): String {
        spec.key?.let { return it }
        val uri = spec.uri
        val stable = runCatching {
            val id = uri.getQueryParameter("id")
            val itag = uri.getQueryParameter("itag")
            if (id != null && itag != null) "yt_${id}_$itag" else null
        }.getOrNull()
        return stable ?: uri.toString()
    }
}
