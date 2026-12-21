package com.kyawzinlinn.sonora.data.auth

import com.kyawzinlinn.sonora.common.TextFileStore
import com.kyawzinlinn.sonora.common.runCatchingCancellable
import com.kyawzinlinn.sonora.domain.model.AccountLibraryData
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.model.PlaylistSummary
import com.kyawzinlinn.sonora.domain.model.SongItem
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Shared single source of truth for signed-in YouTube Music account data (playlists, albums,
 * artists, liked songs, cloud history), backed by an instant disk cache (stale-while-revalidate).
 */
class AccountLibraryRepository(
    private val authManager: YouTubeAuthManager,
    private val discoveryRepository: MusicDiscoveryRepository,
    private val store: TextFileStore,
    private val json: Json = Json { ignoreUnknownKeys = true; isLenient = true },
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val refreshMutex = Mutex()

    private val _accountLibrary = MutableStateFlow<AccountLibraryData?>(null)
    val accountLibrary: StateFlow<AccountLibraryData?> = _accountLibrary.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        scope.launch {
            authManager.session
                .distinctUntilChangedBy { it?.cookie }
                .collectLatest { session ->
                    if (session == null) {
                        _accountLibrary.value = null
                        runCatchingCancellable { store.write(CACHE_FILE, "") }
                        return@collectLatest
                    }
                    // Show cached account data immediately, then revalidate in the background.
                    if (_accountLibrary.value == null) {
                        loadFromDisk()?.let { _accountLibrary.value = it }
                    }
                    if (session.accountName.isBlank()) {
                        val profile = discoveryRepository.getAccountProfile()
                        if (profile is AppResult.Success) {
                            authManager.updateProfile(
                                accountName = profile.data.name,
                                accountHandle = profile.data.handle,
                                avatarUrl = profile.data.avatarUrl,
                                isPremium = profile.data.isPremium,
                            )
                        }
                    }
                    refresh()
                }
        }
    }

    suspend fun refresh(refreshProfile: Boolean = false) {
        if (!authManager.isSignedIn) return
        refreshMutex.withLock {
            _isLoading.value = true
            try {
                if (refreshProfile || authManager.session.value?.accountName.isNullOrBlank()) {
                    val profile = discoveryRepository.getAccountProfile()
                    if (profile is AppResult.Success) {
                        authManager.updateProfile(
                            accountName = profile.data.name,
                            accountHandle = profile.data.handle,
                            avatarUrl = profile.data.avatarUrl,
                            isPremium = profile.data.isPremium,
                        )
                    }
                }
                when (val result = discoveryRepository.getAccountLibrary()) {
                    is AppResult.Success -> {
                        _accountLibrary.value = result.data
                        saveToDisk(result.data)
                    }
                    is AppResult.Failure -> Unit
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun setSongLikedOptimistic(song: SongItem, liked: Boolean) {
        val current = _accountLibrary.value ?: return
        val updatedLiked = if (liked) {
            listOf(song) + current.likedSongs.filterNot { it.id == song.id }
        } else {
            current.likedSongs.filterNot { it.id == song.id }
        }
        val next = current.copy(likedSongs = updatedLiked)
        _accountLibrary.value = next
        scope.launch { saveToDisk(next) }
    }

    fun setPlaylistSavedOptimistic(playlist: PlaylistSummary, saved: Boolean) {
        val current = _accountLibrary.value ?: return
        val updatedPlaylists = if (saved) {
            listOf(playlist) + current.playlists.filterNot { it.id == playlist.id }
        } else {
            current.playlists.filterNot { it.id == playlist.id }
        }
        val next = current.copy(playlists = updatedPlaylists)
        _accountLibrary.value = next
        scope.launch { saveToDisk(next) }
    }

    private suspend fun loadFromDisk(): AccountLibraryData? = runCatchingCancellable {
        val raw = store.read(CACHE_FILE)?.takeIf { it.isNotBlank() } ?: return@runCatchingCancellable null
        json.decodeFromString<AccountLibraryData>(raw)
    }.getOrNull()

    private suspend fun saveToDisk(data: AccountLibraryData) {
        runCatchingCancellable {
            store.write(CACHE_FILE, json.encodeToString(data))
        }
    }

    private companion object {
        const val CACHE_FILE = "account_library_cache.json"
    }
}
