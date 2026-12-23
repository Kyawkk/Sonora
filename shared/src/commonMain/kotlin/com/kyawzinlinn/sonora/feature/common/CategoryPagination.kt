package com.kyawzinlinn.sonora.feature.common

import com.kyawzinlinn.sonora.domain.model.AppError
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.CategoryPage
import com.kyawzinlinn.sonora.domain.repository.HomeShelf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Shared section builder and merger for paginated [CategoryPage] feeds (Home moods & Category detail).
 */
object CategorySectionMerger {
    private const val PLAYLISTS_TITLE = "Playlists"
    private const val SONGS_TITLE = "Songs"

    /**
     * Converts [page] into uniquely keyed [HomeShelf]s starting at [offset], falling back to
     * "Playlists" and "Songs" shelves when [CategoryPage.sections] is empty.
     */
    fun buildShelves(
        page: CategoryPage,
        keyPrefix: String,
        offset: Int,
    ): List<HomeShelf> {
        val raw = page.sections.ifEmpty {
            listOfNotNull(
                page.playlists.takeIf { it.isNotEmpty() }?.let {
                    HomeShelf(id = "", title = PLAYLISTS_TITLE, playlists = it)
                },
                page.songs.takeIf { it.isNotEmpty() }?.let {
                    HomeShelf(id = "", title = SONGS_TITLE, songs = it)
                },
            )
        }
        return raw.mapIndexed { index, section ->
            section.copy(
                id = "${keyPrefix}_${offset + index}",
                songs = section.songs.distinctBy { it.id },
                playlists = section.playlists.distinctBy { it.id },
                artists = section.artists.distinctBy { it.id },
            )
        }
    }

    /**
     * Appends [incoming] shelves onto [existing], merging shelves with matching titles
     * (case-insensitive) so paginated "Songs" / "Playlists" / "Videos" pages extend existing
     * sections seamlessly without duplicate headers.
     */
    fun mergeShelves(
        existing: List<HomeShelf>,
        incoming: List<HomeShelf>,
    ): List<HomeShelf> {
        if (existing.isEmpty()) return incoming
        if (incoming.isEmpty()) return existing
        val result = existing.toMutableList()
        for (section in incoming) {
            val matchIndex = result.indexOfLast { it.title.equals(section.title, ignoreCase = true) }
            if (matchIndex >= 0) {
                val target = result[matchIndex]
                result[matchIndex] = target.copy(
                    songs = (target.songs + section.songs).distinctBy { it.id },
                    playlists = (target.playlists + section.playlists).distinctBy { it.id },
                    artists = (target.artists + section.artists).distinctBy { it.id },
                )
            } else {
                result.add(section)
            }
        }
        return result
    }

    fun collectSongs(
        sections: List<HomeShelf>,
        fallbackSongs: List<SongItem>,
    ): List<SongItem> = sections.flatMap { it.songs }.ifEmpty { fallbackSongs }.distinctBy { it.id }
}

/**
 * Thread-safe, generation-guarded pagination coordinator.
 *
 * Uses a [Mutex], job cancellation, and a monotonic [epoch] counter so concurrent `loadMore`
 * requests cannot double-fire and superseded responses never overwrite newer state.
 */
class CategoryPaginator(private val scope: CoroutineScope) {
    private val mutex = Mutex()
    private var epoch: Long = 0L
    private var activeJob: Job? = null
    private var isLoadingMore: Boolean = false

    fun reset() {
        scope.launch {
            mutex.withLock {
                epoch++
                isLoadingMore = false
                activeJob?.cancel()
                activeJob = null
            }
        }
    }

    fun launchLoad(
        onStart: () -> Unit,
        fetch: suspend () -> AppResult<CategoryPage>,
        onSuccess: (CategoryPage) -> Unit,
        onFailure: (AppError) -> Unit = {},
        onFinally: () -> Unit = {},
    ) {
        scope.launch {
            val myEpoch = mutex.withLock {
                epoch++
                isLoadingMore = false
                activeJob?.cancel()
                onStart()
                epoch
            }
            val job = scope.launch {
                try {
                    val result = fetch()
                    mutex.withLock {
                        if (myEpoch != epoch) return@withLock
                        when (result) {
                            is AppResult.Success -> onSuccess(result.data)
                            is AppResult.Failure -> onFailure(result.error)
                        }
                    }
                } finally {
                    mutex.withLock {
                        if (myEpoch == epoch) onFinally()
                    }
                }
            }
            mutex.withLock {
                if (myEpoch == epoch) {
                    activeJob = job
                } else {
                    job.cancel()
                }
            }
        }
    }

    fun launchLoadMore(
        canStart: () -> Boolean,
        onStart: () -> Unit,
        fetch: suspend () -> AppResult<CategoryPage>,
        onSuccess: (CategoryPage) -> Unit,
        onFailure: (AppError) -> Unit = {},
        onFinally: () -> Unit = {},
    ) {
        scope.launch {
            val myEpoch = mutex.withLock {
                if (isLoadingMore || !canStart()) return@launch
                isLoadingMore = true
                onStart()
                epoch
            }
            val job = scope.launch {
                try {
                    val result = fetch()
                    mutex.withLock {
                        if (myEpoch != epoch) return@withLock
                        when (result) {
                            is AppResult.Success -> onSuccess(result.data)
                            is AppResult.Failure -> onFailure(result.error)
                        }
                    }
                } finally {
                    mutex.withLock {
                        if (myEpoch == epoch) {
                            isLoadingMore = false
                            onFinally()
                        }
                    }
                }
            }
            mutex.withLock {
                if (myEpoch == epoch) {
                    activeJob = job
                } else {
                    job.cancel()
                }
            }
        }
    }
}
