package com.kyawzinlinn.sonora.feature.sync

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.core.designsystem.component.EmptyState
import com.kyawzinlinn.sonora.core.designsystem.component.SectionHeader
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.core.designsystem.theme.tabularNums
import com.kyawzinlinn.sonora.data.sync.DiscoveredSyncPeer
import com.kyawzinlinn.sonora.data.sync.LocalSyncManager
import com.kyawzinlinn.sonora.data.sync.LocalSyncState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class LocalSyncViewModel @Inject constructor(
    private val syncManager: LocalSyncManager,
) : ViewModel() {

    val uiState: StateFlow<LocalSyncState> = syncManager.state

    fun startSync() = syncManager.startSyncSession()
    fun stopSync() = syncManager.stopSyncSession()
    fun syncWithPeer(peer: DiscoveredSyncPeer, pin: String) = syncManager.syncWithPeer(peer, pin)
    fun answerIncomingRequest(accept: Boolean) = syncManager.answerIncomingRequest(accept)

    override fun onCleared() {
        syncManager.stopSyncSession()
        super.onCleared()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalSyncScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LocalSyncViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pinInput by remember { mutableStateOf("") }
    val pinLength = com.kyawzinlinn.sonora.data.sync.SyncCrypto.PIN_LENGTH

    state.incomingRequestFrom?.let { from ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { viewModel.answerIncomingRequest(false) },
            title = { Text(stringResource(R.string.sync_incoming_title)) },
            text = { Text(stringResource(R.string.sync_incoming_body, from)) },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { viewModel.answerIncomingRequest(true) }) {
                    Text(stringResource(R.string.sync_accept))
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { viewModel.answerIncomingRequest(false) }) {
                    Text(stringResource(R.string.sync_decline))
                }
            },
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.sync_title)) },
            colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                containerColor = androidx.compose.ui.graphics.Color.Transparent,
            ),
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                    )
                }
            },
        )
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = SonoraSpacing.contentMaxWidth)
                    .fillMaxSize()
                    .padding(SonoraSpacing.md),
                verticalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm)) {
                    if (!state.isActive) {
                        Button(onClick = viewModel::startSync) {
                            Text(stringResource(R.string.sync_start_discovery))
                        }
                    } else {
                        FilledTonalButton(onClick = viewModel::stopSync) {
                            Text(stringResource(R.string.sync_stop))
                        }
                    }
                }

                if (!state.isActive) {
                    state.statusMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (state.isActive && state.pairingPin.isNotEmpty()) {
                    Surface(
                        shape = SonoraShapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(SonoraSpacing.md)) {
                            Text(
                                text = stringResource(R.string.sync_pin_label, state.pairingPin),
                                style = MaterialTheme.typography.headlineSmall.tabularNums(),
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            state.statusMessage?.let { msg ->
                                Spacer(modifier = Modifier.height(SonoraSpacing.xxs))
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= pinLength) pinInput = it.filter(Char::isDigit) },
                        label = { Text(stringResource(R.string.sync_enter_pin)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                SectionHeader(title = stringResource(R.string.sync_discovered_devices))

                if (state.peers.isEmpty()) {
                    EmptyState(
                        title = stringResource(R.string.sync_discovered_devices),
                        subtitle = stringResource(R.string.sync_no_devices),
                        icon = Icons.Rounded.Sync,
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs)) {
                        items(state.peers, key = { "${it.host}:${it.port}" }) { peer ->
                            Surface(
                                shape = SonoraShapes.medium,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(SonoraSpacing.md),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(peer.serviceName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${peer.host}:${peer.port}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Button(
                                        onClick = { viewModel.syncWithPeer(peer, pinInput) },
                                        enabled = !state.isSyncing && pinInput.length == pinLength,
                                    ) {
                                        Text(stringResource(R.string.sync_pair_and_sync))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
