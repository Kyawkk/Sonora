package com.kyawzinlinn.sonora.feature.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.data.auth.YouTubeAuthManager
import com.kyawzinlinn.sonora.domain.model.AppResult
import com.kyawzinlinn.sonora.domain.repository.MusicDiscoveryRepository
import com.kyawzinlinn.sonora.ui.components.SonoraGlassSheet
import com.kyawzinlinn.sonora.ui.components.SonoraSheetHeader
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Unified Google / YouTube Music account card used across Settings (Android, iOS, Desktop).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoogleAccountCard(
    onShowMessage: (String) -> Unit = {},
    showContainer: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val authManager: YouTubeAuthManager = koinInject()
    val discoveryRepository: MusicDiscoveryRepository = koinInject()
    val session by authManager.session.collectAsState()
    val scope = rememberCoroutineScope()
    var showSyncSheet by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    val launchSignIn = rememberGoogleSignInLauncher(
        onCookieCaptured = { cookie ->
            if (authManager.saveCookie(cookie)) {
                onShowMessage("Signed in to Google / YouTube Music")
                scope.launch {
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
            } else {
                onShowMessage("Could not verify Google session cookie")
            }
        },
        onError = onShowMessage,
    )

    // Populate profile metadata if signed in from disk/sync without a name yet.
    LaunchedEffect(session?.cookie) {
        val current = session ?: return@LaunchedEffect
        if (current.accountName.isBlank()) {
            val profile = discoveryRepository.getAccountProfile()
            if (profile is AppResult.Success) {
                authManager.updateProfile(
                    accountName = profile.data.name,
                    accountHandle = profile.data.handle,
                    avatarUrl = profile.data.avatarUrl,
                )
            }
        }
    }

    Surface(
        shape = SonoraShapes.large,
        color = if (showContainer) MaterialTheme.colorScheme.surfaceContainerLow else androidx.compose.ui.graphics.Color.Transparent,
        border = if (showContainer) {
            BorderStroke(
                0.75.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )
        } else {
            null
        },
        modifier = modifier.fillMaxWidth(),
    ) {
        AnimatedContent(
            targetState = session,
            contentKey = { it?.cookie },
            transitionSpec = {
                fadeIn(tween(SonoraMotion.MEDIUM_DURATION_MS)) togetherWith
                    fadeOut(tween(SonoraMotion.FAST_DURATION_MS))
            },
            label = "googleAccountCardState",
        ) { active ->
            Column(
                modifier = Modifier.padding(SonoraSpacing.md),
                verticalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
                ) {
                    if (active?.avatarUrl != null) {
                        ArtworkThumbnail(
                            imageUrl = active.avatarUrl,
                            contentDescription = active.accountName,
                            size = 48.dp,
                            shape = CircleShape,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                        ) {
                            Text(
                                text = active?.accountName?.ifBlank { "YouTube Music Account" }
                                    ?: "Google / YouTube Music",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (active != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (active.isPremium) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    },
                                ) {
                                    Text(
                                        text = if (active.isPremium) "Premium" else "Synced",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (active.isPremium) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = active?.accountHandle
                                ?: if (active != null) "Synced playlists, albums, artists, liked & history"
                                else "Sign in to sync your saved playlists, artists, and music",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (active == null) {
                    Button(
                        onClick = launchSignIn,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().height(44.dp),
                    ) {
                        Text("Sign in with Google")
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                    ) {
                        FilledTonalButton(
                            onClick = { showSyncSheet = true },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(42.dp),
                        ) {
                            Icon(Icons.Rounded.Devices, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sync Device", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        FilledTonalButton(
                            onClick = { showLogoutConfirm = true },
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(42.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Sign Out", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    val currentSession = session
    if (showSyncSheet && currentSession != null) {
        GoogleAuthSyncSheet(
            session = currentSession,
            onShowMessage = onShowMessage,
            onDismiss = { showSyncSheet = false },
        )
    }

    if (showLogoutConfirm) {
        SonoraGlassSheet(onDismiss = { showLogoutConfirm = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SonoraSpacing.lg)
                    .padding(top = SonoraSpacing.xs, bottom = SonoraSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
            ) {
                SonoraSheetHeader(
                    icon = Icons.AutoMirrored.Rounded.Logout,
                    title = "Sign out of Google?",
                    subtitle = "Your synced playlists, artists, and liked songs will be cleared from this device.",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                ) {
                    FilledTonalButton(
                        onClick = { showLogoutConfirm = false },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(46.dp),
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            showLogoutConfirm = false
                            authManager.signOut()
                            onShowMessage("Signed out")
                        },
                        shape = CircleShape,
                        modifier = Modifier.weight(1f).height(46.dp),
                    ) {
                        Text("Sign Out")
                    }
                }
            }
        }
    }
}
