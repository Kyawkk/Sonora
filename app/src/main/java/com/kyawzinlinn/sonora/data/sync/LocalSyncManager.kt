package com.kyawzinlinn.sonora.data.sync

import kotlin.coroutines.cancellation.CancellationException
import com.kyawzinlinn.sonora.common.runCatchingCancellable
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.common.AppText
import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Build
import com.kyawzinlinn.sonora.data.importexport.LibraryBackupManager
import com.kyawzinlinn.sonora.domain.model.AppResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.io.encoding.Base64
import javax.inject.Inject
import javax.inject.Singleton

data class DiscoveredSyncPeer(
    val serviceName: String,
    val host: String,
    val port: Int,
)

data class LocalSyncState(
    val isActive: Boolean = false,
    val pairingPin: String = "",
    val peers: List<DiscoveredSyncPeer> = emptyList(),
    val statusMessage: String? = null,
    val isSyncing: Boolean = false,
    /** Address of a device whose sync request (correct code) is waiting for the user to accept. */
    val incomingRequestFrom: String? = null,
)

@Singleton
class LocalSyncManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val backupManager: LibraryBackupManager,
    private val json: Json,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val nsdManager: NsdManager? = context.getSystemService(Context.NSD_SERVICE) as? NsdManager

    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null

    /** One incoming request at a time, so wrong codes can't be guessed in parallel. */
    private val incomingLock = Mutex()
    @Volatile private var failedAttempts = 0
    @Volatile private var pendingDecision: CompletableDeferred<Boolean>? = null

    private val _state = MutableStateFlow(LocalSyncState())
    val state: StateFlow<LocalSyncState> = _state.asStateFlow()

    fun startSyncSession() {
        if (_state.value.isActive) return
        val pin = SyncCrypto.generatePairingPin()
        failedAttempts = 0
        _state.update {
            it.copy(
                isActive = true,
                pairingPin = pin,
                peers = emptyList(),
                statusMessage = AppText.get(R.string.sync_waiting),
            )
        }

        serverJob = scope.launch {
            try {
                val server = ServerSocket(0)
                serverSocket = server
                registerNsdService(server.localPort)
                startDiscovery()

                while (isActive && !server.isClosed) {
                    val client = runCatchingCancellable { server.accept() }.getOrNull() ?: break
                    launch { handleIncomingPeer(client, pin) }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                _state.update { it.copy(statusMessage = AppText.get(R.string.sync_server_failed)) }
            }
        }
    }

    /** The user's answer to [LocalSyncState.incomingRequestFrom]. */
    fun answerIncomingRequest(accept: Boolean) {
        pendingDecision?.complete(accept)
    }

    fun stopSyncSession() {
        pendingDecision?.complete(false)
        serverJob?.cancel()
        serverJob = null
        runCatchingCancellable { serverSocket?.close() }
        serverSocket = null

        registrationListener?.let { listener ->
            runCatchingCancellable { nsdManager?.unregisterService(listener) }
        }
        registrationListener = null

        discoveryListener?.let { listener ->
            runCatchingCancellable { nsdManager?.stopServiceDiscovery(listener) }
        }
        discoveryListener = null

        _state.value = LocalSyncState()
    }

    fun syncWithPeer(peer: DiscoveredSyncPeer, pin: String) {
        val cleanPin = pin.trim()
        if (cleanPin.length != SyncCrypto.PIN_LENGTH) {
            _state.update { it.copy(statusMessage = AppText.get(R.string.sync_enter_pin)) }
            return
        }

        scope.launch {
            _state.update { it.copy(isSyncing = true, statusMessage = AppText.get(R.string.sync_exchanging)) }
            try {
                val backupRes = backupManager.exportJson()
                val backupJson = (backupRes as? AppResult.Success)?.data
                    ?: throw IllegalStateException("Failed to export local library")

                val salt = SyncCrypto.generateSalt()
                val key = SyncCrypto.deriveKeyFromPin(cleanPin, salt)
                val envelope = SyncCrypto.seal(
                    keyBytes = key,
                    plaintext = backupJson,
                    contextAad = SYNC_CONTEXT_AAD,
                    salt = salt,
                )
                val envelopeBytes = json.encodeToString(envelope).toByteArray(Charsets.UTF_8)

                val responseJson = withContext(Dispatchers.IO) {
                    Socket(InetAddress.getByName(peer.host), peer.port).use { socket ->
                        // The other device asks its user to accept first, so wait long enough for that.
                        socket.soTimeout = RESPONSE_TIMEOUT_MS
                        val output = DataOutputStream(socket.getOutputStream())
                        output.writeInt(envelopeBytes.size)
                        output.write(envelopeBytes)
                        output.flush()

                        val input = DataInputStream(socket.getInputStream())
                        val respLen = input.readInt()
                        require(respLen in 1..SyncCrypto.MAX_SYNC_BYTES) { "Invalid response size" }
                        val respBytes = ByteArray(respLen)
                        input.readFully(respBytes)
                        String(respBytes, Charsets.UTF_8)
                    }
                }

                val peerEnvelope = json.decodeFromString<EncryptedSyncEnvelope>(responseJson)
                val peerJson = SyncCrypto.open(key, peerEnvelope, SYNC_CONTEXT_AAD)
                val importRes = backupManager.importJson(peerJson)
                val status = when (importRes) {
                    is AppResult.Success -> AppText.get(R.string.sync_done_with, importRes.data, peer.serviceName)
                    is AppResult.Failure -> importRes.error.userMessage
                }
                _state.update { it.copy(isSyncing = false, statusMessage = status) }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                _state.update {
                    it.copy(
                        isSyncing = false,
                        statusMessage = AppText.get(R.string.sync_failed),
                    )
                }
            }
        }
    }

    private suspend fun handleIncomingPeer(socket: Socket, localPin: String) { incomingLock.withLock {
        if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
            runCatchingCancellable { socket.close() }
            return@withLock
        }
        try {
            socket.use { s ->
                s.soTimeout = SOCKET_TIMEOUT_MS
                val input = DataInputStream(s.getInputStream())
                val len = input.readInt()
                if (len !in 1..SyncCrypto.MAX_SYNC_BYTES) return
                val bytes = ByteArray(len)
                input.readFully(bytes)

                val envelope = json.decodeFromString<EncryptedSyncEnvelope>(String(bytes, Charsets.UTF_8))
                val saltB64 = envelope.saltBase64 ?: return
                val salt = Base64.decode(saltB64)
                val key = SyncCrypto.deriveKeyFromPin(localPin, salt)

                val incomingJson = try {
                    SyncCrypto.open(key, envelope, SYNC_CONTEXT_AAD)
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    // Wrong code. After a few, close pairing so it can't be guessed.
                    failedAttempts++
                    if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
                        scope.launch {
                            stopSyncSession()
                            _state.update { it.copy(statusMessage = AppText.get(R.string.sync_too_many_attempts)) }
                        }
                        return@withLock
                    }
                    throw SecurityException("wrong pairing code")
                }
                failedAttempts = 0
                // The code was right; still let the user decide before anything is exchanged.
                val decision = CompletableDeferred<Boolean>()
                pendingDecision = decision
                _state.update { it.copy(incomingRequestFrom = s.inetAddress?.hostAddress ?: "?") }
                val accepted = try {
                    withTimeoutOrNull(DECISION_TIMEOUT_MS) { decision.await() } == true
                } finally {
                    pendingDecision = null
                    _state.update { it.copy(incomingRequestFrom = null) }
                }
                if (!accepted) throw SecurityException("declined")
                val myBackup = (backupManager.exportJson() as? AppResult.Success)?.data ?: return@withLock
                backupManager.importJson(incomingJson)

                val responseEnvelope = SyncCrypto.seal(
                    keyBytes = key,
                    plaintext = myBackup,
                    contextAad = SYNC_CONTEXT_AAD,
                )
                val respBytes = json.encodeToString(responseEnvelope).toByteArray(Charsets.UTF_8)
                val output = DataOutputStream(s.getOutputStream())
                output.writeInt(respBytes.size)
                output.write(respBytes)
                output.flush()
            }
            _state.update { it.copy(statusMessage = AppText.get(R.string.sync_completed)) }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            _state.update { it.copy(statusMessage = AppText.get(R.string.sync_rejected)) }
        }
    } }

    private fun registerNsdService(port: Int) {
        val manager = nsdManager ?: return
        val info = NsdServiceInfo().apply {
            serviceName = "Sonora-${Build.MODEL.take(12)}"
            serviceType = SERVICE_TYPE
            setPort(port)
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) = Unit
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) = Unit
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
        }
        registrationListener = listener
        runCatchingCancellable { manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener) }
    }

    private fun startDiscovery() {
        val manager = nsdManager ?: return
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) = Unit
            override fun onServiceFound(service: NsdServiceInfo) {
                if (service.serviceType.contains("sonora-sync")) {
                    @Suppress("DEPRECATION")
                    manager.resolveService(
                        service,
                        object : NsdManager.ResolveListener {
                            override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) = Unit
                            override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                                @Suppress("DEPRECATION")
                                val host = serviceInfo.host?.hostAddress ?: return
                                val peer = DiscoveredSyncPeer(
                                    serviceName = serviceInfo.serviceName,
                                    host = host,
                                    port = serviceInfo.port,
                                )
                                _state.update { current ->
                                    val updated = (current.peers.filterNot { it.host == host && it.port == peer.port } + peer)
                                    current.copy(peers = updated)
                                }
                            }
                        },
                    )
                }
            }

            override fun onServiceLost(service: NsdServiceInfo) {
                _state.update { current ->
                    current.copy(peers = current.peers.filterNot { it.serviceName == service.serviceName })
                }
            }

            override fun onDiscoveryStopped(serviceType: String) = Unit
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        }
        discoveryListener = listener
        runCatchingCancellable { manager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener) }
    }

    private companion object {
        const val SERVICE_TYPE = "_sonora-sync._tcp."
        const val SYNC_CONTEXT_AAD = "sonora-sync-v1"
        const val SOCKET_TIMEOUT_MS = 15_000
        const val RESPONSE_TIMEOUT_MS = 75_000
        const val DECISION_TIMEOUT_MS = 60_000L
        const val MAX_FAILED_ATTEMPTS = 5
    }
}
