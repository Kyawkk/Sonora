package com.kyawzinlinn.sonora.data.account

import android.content.Context
import com.kyawzinlinn.sonora.domain.model.AccountLibrary
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The signed-in account's saved playlists, subscribed artists, liked songs and history, kept in
 * memory and in a small file so Library opens instantly (and offline) and refreshes in the
 * background. Nothing here is written into the local library: the Library screen merges the two
 * for display, and signing out simply makes this side empty again.
 */
@Singleton
class AccountLibraryRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val discovery: MusicDiscoveryRepository,
    private val session: YouTubeMusicSession,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
    }
    private val file: File get() = File(context.filesDir, "account_library.json")

    private val _library = MutableStateFlow(AccountLibrary())
    val library: StateFlow<AccountLibrary> = _library.asStateFlow()

    @Volatile
    private var lastFetchMs = 0L

    init {
        scope.launch {
            session.state.map { it.signedIn }.distinctUntilChanged().collect { signedIn ->
                if (signedIn) loadSaved() else clear()
            }
        }
    }

    /** Fetches the account's library, at most every [MIN_INTERVAL_MS] unless [force]. */
    suspend fun refresh(force: Boolean = false) = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!session.isSignedIn) return@withLock
            val fresh = System.currentTimeMillis() - lastFetchMs < MIN_INTERVAL_MS && !_library.value.isEmpty
            if (!force && fresh) return@withLock
            val result = discovery.getAccountLibrary()
            // On failure (offline, expired) keep what we already show.
            if (result is AppResult.Success && session.isSignedIn) {
                _library.value = result.data
                lastFetchMs = System.currentTimeMillis()
                save(result.data)
            }
        }
    }

    private suspend fun loadSaved() = mutex.withLock {
        if (!_library.value.isEmpty) return@withLock
        runCatching {
            if (file.exists()) json.decodeFromString(AccountLibrary.serializer(), file.readText()) else null
        }.getOrNull()?.let { if (session.isSignedIn) _library.value = it }
    }

    private suspend fun clear() = mutex.withLock {
        _library.value = AccountLibrary()
        lastFetchMs = 0L
        runCatching { file.delete() }
    }

    private fun save(library: AccountLibrary) {
        runCatching {
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(json.encodeToString(AccountLibrary.serializer(), library))
            if (!tmp.renameTo(file)) {
                file.writeText(tmp.readText())
                tmp.delete()
            }
        }
    }

    private companion object {
        const val MIN_INTERVAL_MS = 5 * 60 * 1000L
    }
}
