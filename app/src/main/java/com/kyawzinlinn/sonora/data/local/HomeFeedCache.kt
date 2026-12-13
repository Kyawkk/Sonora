package com.kyawzinlinn.sonora.data.local

import android.content.Context
import com.kyawzinlinn.sonora.domain.repository.BrowseCategorySection
import com.kyawzinlinn.sonora.domain.repository.HomeFeed
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Last successful Home feed and Moods & genres, saved to disk so Home appears instantly on
 * launch and still shows something offline. Fresh content replaces it in the background.
 */
@Singleton
class HomeFeedCache @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    // Tolerant of model changes between app versions: unknown/missing fields never crash.
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }
    private val dir: File get() = File(context.filesDir, "home_cache").apply { mkdirs() }
    private val feedFile: File get() = File(dir, "feed.json")
    private val sectionsFile: File get() = File(dir, "moods_genres.json")

    /** Forgets the saved Home, e.g. after signing in or out, so another account's picks never linger. */
    suspend fun clear() = withContext(Dispatchers.IO) {
        runCatching {
            feedFile.delete()
            sectionsFile.delete()
        }
    }

    suspend fun loadFeed(): HomeFeed? = read(feedFile) { json.decodeFromString(HomeFeed.serializer(), it) }

    suspend fun saveFeed(feed: HomeFeed) = write(feedFile) { json.encodeToString(HomeFeed.serializer(), feed) }

    suspend fun loadSections(): List<BrowseCategorySection>? =
        read(sectionsFile) { json.decodeFromString(ListSerializer(BrowseCategorySection.serializer()), it) }

    suspend fun saveSections(sections: List<BrowseCategorySection>) =
        write(sectionsFile) { json.encodeToString(ListSerializer(BrowseCategorySection.serializer()), sections) }

    private suspend fun <T> read(file: File, decode: (String) -> T): T? = withContext(Dispatchers.IO) {
        runCatching { if (file.exists()) decode(file.readText()) else null }.getOrNull()
    }

    private suspend fun write(file: File, encode: () -> String) = withContext(Dispatchers.IO) {
        runCatching {
            // Write to a temp file first so a crash mid-write never leaves a broken cache.
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(encode())
            tmp.renameTo(file)
        }
        Unit
    }
}
