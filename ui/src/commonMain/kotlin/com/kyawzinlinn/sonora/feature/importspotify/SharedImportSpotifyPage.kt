package com.kyawzinlinn.sonora.feature.importspotify

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.ui.components.sonoraTopBarGlass
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraAnimatedListItem
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraPillTab
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.action_back
import com.kyawzinlinn.sonora.core.designsystem.resources.import_spotify_choose_csv
import com.kyawzinlinn.sonora.core.designsystem.resources.import_spotify_paste_hint
import com.kyawzinlinn.sonora.core.designsystem.resources.import_spotify_progress
import com.kyawzinlinn.sonora.core.designsystem.resources.import_spotify_start
import com.kyawzinlinn.sonora.core.designsystem.resources.import_spotify_title
import com.kyawzinlinn.sonora.core.designsystem.resources.library_playlist_name_hint
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraMotion
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.core.designsystem.theme.tabularNums
import com.kyawzinlinn.sonora.data.importexport.PlaylistImportManager
import com.kyawzinlinn.sonora.data.importexport.WifiPlaylistDiscovery
import com.kyawzinlinn.sonora.domain.repository.PlaylistSource
import org.koin.mp.KoinPlatform
import com.kyawzinlinn.sonora.ui.components.LocalMiniPlayerBottomPadding
import com.kyawzinlinn.sonora.ui.components.NearbyRadarPulse
import com.kyawzinlinn.sonora.ui.components.NearbyRadarSearchingRow
import com.kyawzinlinn.sonora.ui.components.PlaylistSourceBadge
import com.kyawzinlinn.sonora.ui.components.rememberReadClipboard
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private enum class SpotifyImportMode {
    URL,
    CSV,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedImportSpotifyScreen(
    onBackClick: () -> Unit,
    viewModel: ImportSpotifyViewModel,
    modifier: Modifier = Modifier,
    onPickCsvClick: (() -> Unit)? = null,
    onImported: (playlistId: String) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.importedPlaylistId) {
        val playlistId = state.importedPlaylistId ?: return@LaunchedEffect
        viewModel.consumeImportedPlaylist()
        onImported(playlistId)
    }
    val readClipboard = rememberReadClipboard()
    val defaultFilePicker = rememberPlaylistFilePicker { fileName, content ->
        viewModel.onFileSelected(fileName, content)
    }
    val pickFileClick = onPickCsvClick ?: defaultFilePicker
    val isDeezer = state.playlistUrl.contains("deezer", ignoreCase = true)
    val isSpotify = state.playlistUrl.contains("spotify", ignoreCase = true)
    val screenTitle = when {
        isDeezer -> "Import Deezer Playlist"
        isSpotify -> stringResource(Res.string.import_spotify_title)
        else -> "Import Playlist"
    }
    var mode by remember {
        mutableStateOf(
            if (state.csvContent.isNotBlank() && state.playlistUrl.isBlank()) {
                SpotifyImportMode.CSV
            } else {
                SpotifyImportMode.URL
            },
        )
    }

    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.6f),
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
    )

    val headerHazeState = rememberHazeState()
    val density = LocalDensity.current
    var headerHeightPx by remember { mutableStateOf(0) }
    val headerHeightDp = with(density) { headerHeightPx.toDp() }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = headerHazeState),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = SonoraSpacing.contentMaxWidth)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        start = SonoraSpacing.md,
                        end = SonoraSpacing.md,
                        top = headerHeightDp + SonoraSpacing.xs,
                        bottom = SonoraSpacing.lg + LocalMiniPlayerBottomPadding.current,
                    ),
                verticalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
            ) {
                // Hero card with subtle primary tint gradient
                SonoraAnimatedListItem(index = 0) {
                Surface(
                    shape = SonoraShapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        MaterialTheme.colorScheme.surfaceContainerLow,
                                    ),
                                ),
                            )
                            .padding(SonoraSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LibraryMusic,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Bring your playlists to Sonora",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Paste a Spotify, Deezer, Sonora, or Wi-Fi transfer link, or import a .sonora / CSV file.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val detectedSource = when {
                                isDeezer -> PlaylistSource.DEEZER
                                isSpotify -> PlaylistSource.SPOTIFY
                                else -> null
                            }
                            if (detectedSource != null) {
                                PlaylistSourceBadge(source = detectedSource)
                            } else {
                                PlaylistSourceBadge(source = PlaylistSource.SPOTIFY)
                                PlaylistSourceBadge(source = PlaylistSource.DEEZER)
                            }
                        }
                    }
                }
                }

                // Mode switcher
                SonoraAnimatedListItem(index = 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SonoraPillTab(
                        selected = mode == SpotifyImportMode.URL,
                        onClick = {
                            if (!state.isImporting) {
                                mode = SpotifyImportMode.URL
                                if (state.csvContent.isNotBlank() || state.selectedFileName != null) {
                                    viewModel.clearSelectedFile()
                                }
                            }
                        },
                        label = "Playlist URL",
                    )
                    SonoraPillTab(
                        selected = mode == SpotifyImportMode.CSV,
                        onClick = {
                            if (!state.isImporting) {
                                mode = SpotifyImportMode.CSV
                                if (state.playlistUrl.isNotBlank()) viewModel.onPlaylistUrlChange("")
                            }
                        },
                        label = "File / Text",
                    )
                }
                }

                // Borderless tonal inputs matching SonoraSearchBar / Settings style
                SonoraAnimatedListItem(index = 2) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(
                            spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                        ),
                    verticalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                ) {
                    AnimatedContent(
                        targetState = mode,
                        transitionSpec = {
                            (fadeIn(tween(SonoraMotion.MEDIUM_DURATION_MS)) +
                                expandVertically(tween(SonoraMotion.MEDIUM_DURATION_MS))) togetherWith
                                (fadeOut(tween(SonoraMotion.FAST_DURATION_MS)) +
                                    shrinkVertically(tween(SonoraMotion.FAST_DURATION_MS)))
                        },
                        label = "spotifyImportMode",
                    ) { activeMode ->
                        Column(verticalArrangement = Arrangement.spacedBy(SonoraSpacing.sm)) {
                            if (activeMode == SpotifyImportMode.URL) {
                                TextField(
                                    value = state.playlistUrl,
                                    onValueChange = viewModel::onPlaylistUrlChange,
                                    placeholder = {
                                        Text(
                                            text = "Paste Spotify, Deezer, or Sonora URL",
                                            maxLines = 1,
                                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Link,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    },
                                    trailingIcon = {
                                        if (state.playlistUrl.isNotBlank()) {
                                            IconButton(
                                                onClick = { viewModel.onPlaylistUrlChange("") },
                                                enabled = !state.isImporting,
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Clear")
                                            }
                                        } else {
                                            IconButton(
                                                onClick = {
                                                    readClipboard()?.trim()?.takeIf { it.isNotEmpty() }
                                                        ?.let(viewModel::onPlaylistUrlChange)
                                                },
                                                enabled = !state.isImporting,
                                            ) {
                                                Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    enabled = !state.isImporting,
                                    shape = SonoraShapes.large,
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                FilledTonalButton(
                                    onClick = pickFileClick,
                                    enabled = !state.isImporting,
                                    shape = CircleShape,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.UploadFile,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(SonoraSpacing.xs))
                                    Text("Choose .sonora / CSV File")
                                }
                                val selectedFile = state.selectedFileName
                                if (selectedFile != null) {
                                    Surface(
                                        shape = SonoraShapes.large,
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = SonoraSpacing.md, vertical = SonoraSpacing.sm),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.UploadFile,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = selectedFile,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                val trackCount = state.selectedFileTrackCount
                                                if (trackCount != null) {
                                                    Text(
                                                        text = "$trackCount tracks ready to import",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = viewModel::clearSelectedFile,
                                                enabled = !state.isImporting,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = "Remove file",
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    TextField(
                                        value = state.csvContent,
                                        onValueChange = viewModel::onCsvContentChange,
                                        placeholder = { Text(stringResource(Res.string.import_spotify_paste_hint)) },
                                        enabled = !state.isImporting,
                                        minLines = 4,
                                        maxLines = 8,
                                        shape = SonoraShapes.large,
                                        colors = fieldColors,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }

                    TextField(
                        value = state.playlistName,
                        onValueChange = viewModel::onPlaylistNameChange,
                        placeholder = {
                            Text(
                                if (mode == SpotifyImportMode.URL) {
                                    "${stringResource(Res.string.library_playlist_name_hint)} (optional)"
                                } else {
                                    stringResource(Res.string.library_playlist_name_hint)
                                },
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        singleLine = true,
                        enabled = !state.isImporting,
                        shape = SonoraShapes.large,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                }

                // Live progress card
                AnimatedVisibility(
                    visible = state.isImporting,
                    enter = fadeIn(tween(SonoraMotion.MEDIUM_DURATION_MS)) + expandVertically(),
                    exit = fadeOut(tween(SonoraMotion.FAST_DURATION_MS)) + shrinkVertically(),
                ) {
                    val targetProgress = if (state.totalCount > 0) {
                        (state.processedCount.toFloat() / state.totalCount.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    val animatedProgress by animateFloatAsState(
                        targetValue = targetProgress,
                        animationSpec = tween(180),
                        label = "spotifyImportProgress",
                    )
                    Surface(
                        shape = SonoraShapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(SonoraSpacing.md),
                            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (state.totalCount > 0) {
                                        stringResource(
                                            Res.string.import_spotify_progress,
                                            state.processedCount,
                                            state.totalCount,
                                        )
                                    } else {
                                        when {
                                            isDeezer -> "Fetching Deezer playlist..."
                                            isSpotify -> "Fetching Spotify playlist..."
                                            else -> "Fetching playlist..."
                                        }
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                )
                                if (state.totalCount > 0) {
                                    Text(
                                        text = "${(targetProgress * 100f).roundToInt()}%",
                                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            if (state.totalCount > 0) {
                                LinearProgressIndicator(
                                    progress = { animatedProgress },
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier.fillMaxWidth().height(6.dp),
                                )
                            } else {
                                LinearProgressIndicator(
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier.fillMaxWidth().height(6.dp),
                                )
                            }
                            Text(
                                text = "Runs in the background — you can safely leave this screen.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Error banner
                AnimatedVisibility(
                    visible = state.errorMessage != null,
                    enter = fadeIn(tween(SonoraMotion.MEDIUM_DURATION_MS)) + expandVertically(),
                    exit = fadeOut(tween(SonoraMotion.FAST_DURATION_MS)) + shrinkVertically(),
                ) {
                    state.errorMessage?.let { err ->
                        Surface(
                            shape = SonoraShapes.large,
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(SonoraSpacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Text(
                                    text = err,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }

                // Success banner
                AnimatedVisibility(
                    visible = state.completedMessage != null,
                    enter = fadeIn(tween(SonoraMotion.MEDIUM_DURATION_MS)) + expandVertically(),
                    exit = fadeOut(tween(SonoraMotion.FAST_DURATION_MS)) + shrinkVertically(),
                ) {
                    state.completedMessage?.let { done ->
                        Surface(
                            shape = SonoraShapes.large,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(SonoraSpacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = done,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                )
                            }
                        }
                    }
                }

                val canStart = if (mode == SpotifyImportMode.URL) {
                    state.playlistUrl.isNotBlank()
                } else {
                    state.playlistName.isNotBlank() && state.csvContent.isNotBlank()
                }
                SonoraAnimatedListItem(index = 3) {
                Button(
                    onClick = viewModel::startImport,
                    enabled = !state.isImporting && canStart,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    if (state.isImporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(SonoraSpacing.sm))
                        Text(
                            text = "Importing...",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                    } else {
                        Text(
                            text = stringResource(Res.string.import_spotify_start),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onSizeChanged { headerHeightPx = it.height }
                .sonoraTopBarGlass(hazeState = headerHazeState)
                .statusBarsPadding()
                .padding(bottom = 12.dp),
        ) {
            TopAppBar(
                windowInsets = WindowInsets(0),
                title = {
                    Text(
                        text = screenTitle,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(Res.string.action_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        }
    }
}
