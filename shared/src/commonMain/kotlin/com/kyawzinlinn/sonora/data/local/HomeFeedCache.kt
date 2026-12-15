package com.kyawzinlinn.sonora.data.local

import com.kyawzinlinn.sonora.common.TextFileStore
import com.kyawzinlinn.sonora.common.runCatchingCancellable
import com.kyawzinlinn.sonora.domain.repository.BrowseCategorySection
import com.kyawzinlinn.sonora.domain.repository.HomeFeed
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * Last successful Home feed and Moods & genres, saved to disk so Home appears instantly on
 * launch and still shows something offline. Fresh content replaces it in the background.
 */
class HomeFeedCache(
    private val store: TextFileStore,
) {
    // Tolerant of model changes between app versions: unknown/missing fields never crash.
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    suspend fun loadFeed(): HomeFeed? = read(FEED_FILE) { json.decodeFromString(HomeFeed.serializer(), it) }

    suspend fun saveFeed(feed: HomeFeed) = write(FEED_FILE) { json.encodeToString(HomeFeed.serializer(), feed) }

    suspend fun loadSections(): List<BrowseCategorySection>? =
        read(SECTIONS_FILE) { json.decodeFromString(ListSerializer(BrowseCategorySection.serializer()), it) }

    suspend fun saveSections(sections: List<BrowseCategorySection>) =
        write(SECTIONS_FILE) { json.encodeToString(ListSerializer(BrowseCategorySection.serializer()), sections) }

    private suspend fun <T> read(name: String, decode: (String) -> T): T? =
        store.read(name)?.let { text -> runCatchingCancellable { decode(text) }.getOrNull() }

    private suspend fun write(name: String, encode: () -> String) {
        val text = runCatchingCancellable { encode() }.getOrNull() ?: return
        store.write(name, text)
    }

    private companion object {
        const val FEED_FILE = "feed.json"
        const val SECTIONS_FILE = "moods_genres.json"
    }
}
