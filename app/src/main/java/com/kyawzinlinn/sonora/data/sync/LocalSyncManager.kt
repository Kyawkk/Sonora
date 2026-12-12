package com.kyawzinlinn.sonora.data.sync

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
import kotlinx.coroutines.flow.MutableStateFlow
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

    private val _state = MutableStateFlow(LocalSyncState())
    val state: StateFlow<LocalSyncState> = _state.asStateFlow()

    fun startSyncSession() {
        if (_state.value.isActive) return
        val pin = SyncCrypto.generatePairingPin()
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
                    val client = runCatching { server.accept() }.getOrNull() ?: break
                    launch { handleIncomingPeer(client, pin) }
                }
            } catch (_: Exception) {
                _state.update { it.copy(statusMessage = AppText.get(R.string.sync_server_failed)) }
            }
        }
    }

    fun stopSyncSession() {
        serverJob?.cancel()
        serverJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null

        registrationListener?.let { listener ->
            runCatching { nsdManager?.unregisterService(listener) }
        }
        registrationListener = null

        discoveryListener?.let { listener ->
            runCatching { nsdManager?.stopServiceDiscovery(listener) }
        }
        discoveryListener = null

        _state.value = LocalSyncState()
    }

    fun syncWithPeer(peer: DiscoveredSyncPeer, pin: String) {
        val cleanPin = pin.trim()
        if (cleanPin.length != 6) {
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
                        socket.soTimeout = SOCKET_TIMEOUT_MS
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

    private suspend fun handleIncomingPeer(socket: Socket, localPin: String) {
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

                val incomingJson = SyncCrypto.open(key, envelope, SYNC_CONTEXT_AAD)
                val myBackup = (backupManager.exportJson() as? AppResult.Success)?.data ?: return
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
        } catch (_: Exception) {
            _state.update { it.copy(statusMessage = AppText.get(R.string.sync_rejected)) }
        }
    }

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
        runCatching { manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener) }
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
        runCatching { manager.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener) }
    }

    private companion object {
        const val SERVICE_TYPE = "_sonora-sync._tcp."
        const val SYNC_CONTEXT_AAD = "sonora-sync-v1"
        const val SOCKET_TIMEOUT_MS = 15_000
    }
}
