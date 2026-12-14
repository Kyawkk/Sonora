package com.kyawzinlinn.sonora.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import com.kyawzinlinn.sonora.ui.components.SonoraGlassSheet
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.component.ArtworkThumbnail
import com.kyawzinlinn.sonora.core.designsystem.component.PlayingEqualizerBars
import com.kyawzinlinn.sonora.core.designsystem.component.SonoraPillTab
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraShapes
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import kotlinx.coroutines.launch
import com.kyawzinlinn.sonora.R
import androidx.compose.ui.res.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AndroidShareLyricCardSheet(
    allLines: List<String>,
    initialIndex: Int,
    trackTitle: String,
    trackArtist: String,
    artworkUrl: String?,
    accentColor: Color,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val safeStart = initialIndex.coerceIn(0, (allLines.size - 1).coerceAtLeast(0))
    var selectedIndices by remember(allLines, safeStart) {
        val initialEnd = (safeStart + 1).coerceAtMost((allLines.size - 1).coerceAtLeast(0))
        mutableStateOf((safeStart..initialEnd).toSet())
    }
    var selectedTheme by remember { mutableStateOf(LyricCardTheme.ACCENT) }
    var isSharing by remember { mutableStateOf(false) }

    val selectedLines = remember(allLines, selectedIndices) {
        selectedIndices.sorted().mapNotNull { allLines.getOrNull(it) }
    }

    SonoraGlassSheet(onDismiss = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.md)
                .padding(bottom = SonoraSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
        ) {
            Text(
                text = stringResource(R.string.lyrics_share_card_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )

            // Live Card Preview
            val (bgColors, fgPrimary, fgSecondary) = when (selectedTheme) {
                LyricCardTheme.ACCENT -> Triple(
                    listOf(
                        accentColor.copy(alpha = 0.85f),
                        Color(0xFF101018),
                    ),
                    Color.White,
                    Color.White.copy(alpha = 0.78f),
                )
                LyricCardTheme.DARK -> Triple(
                    listOf(Color(0xFF181822), Color(0xFF0A0A10)),
                    Color.White,
                    Color.White.copy(alpha = 0.72f),
                )
                LyricCardTheme.LIGHT -> Triple(
                    listOf(accentColor.copy(alpha = 0.16f), Color(0xFFF6F7FB)),
                    Color(0xFF101118),
                    Color(0xFF555A6E),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SonoraShapes.large)
                    .background(Brush.linearGradient(bgColors))
                    .border(
                        width = 1.dp,
                        color = fgPrimary.copy(alpha = 0.14f),
                        shape = SonoraShapes.large,
                    )
                    .padding(SonoraSpacing.md),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(SonoraSpacing.sm)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
                    ) {
                        ArtworkThumbnail(
                            imageUrl = artworkUrl,
                            contentDescription = trackTitle,
                            size = 44.dp,
                            shape = SonoraShapes.small,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = trackTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = fgPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = trackArtist,
                                style = MaterialTheme.typography.bodySmall,
                                color = fgSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Text(
                        text = selectedLines.joinToString("\n").ifBlank { trackTitle },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = fgPrimary,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PlayingEqualizerBars(
                            color = if (selectedTheme == LyricCardTheme.LIGHT) accentColor else fgPrimary,
                        )
                        Text(
                            text = "SONORA",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = fgSecondary,
                        )
                    }
                }
            }

            // Theme Picker
            Row(
                horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.xs),
            ) {
                LyricCardTheme.entries.forEach { theme ->
                    SonoraPillTab(
                        selected = selectedTheme == theme,
                        onClick = { selectedTheme = theme },
                        label = stringResource(theme.labelRes),
                    )
                }
            }

            Text(
                text = stringResource(R.string.lyrics_select_lines),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 180.dp),
                contentPadding = PaddingValues(vertical = SonoraSpacing.xxs),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                itemsIndexed(allLines, key = { index, _ -> index }) { index, line ->
                    val isSelected = index in selectedIndices
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                selectedIndices = if (isSelected && selectedIndices.size > 1) {
                                    selectedIndices - index
                                } else if (!isSelected && selectedIndices.size < 4) {
                                    selectedIndices + index
                                } else {
                                    selectedIndices
                                }
                            }
                            .padding(horizontal = SonoraSpacing.xs, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isSelected) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.RadioButtonUnchecked
                            },
                            contentDescription = null,
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(SonoraSpacing.xs))
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }

            Button(
                onClick = {
                    if (!isSharing && selectedLines.isNotEmpty()) {
                        isSharing = true
                        scope.launch {
                            ShareUtils.shareLyricCard(
                                context = context,
                                lyricLines = selectedLines,
                                title = trackTitle,
                                artist = trackArtist,
                                artworkUrl = artworkUrl,
                                accentColorInt = accentColor.toArgb(),
                                theme = selectedTheme,
                            )
                            isSharing = false
                            onDismiss()
                        }
                    }
                },
                enabled = !isSharing && selectedLines.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null)
                Spacer(modifier = Modifier.width(SonoraSpacing.xs))
                Text(if (isSharing) stringResource(R.string.share_preparing) else stringResource(R.string.share_to_social))
            }
        }
    }
}

/** Plugs the Android lyric share card into the shared player through [LocalShareLyricCardSheet]. */
val AndroidShareLyricCardSheetSlot: @Composable (ShareLyricCardParams) -> Unit = { p ->
    AndroidShareLyricCardSheet(
        allLines = p.allLines,
        initialIndex = p.initialIndex,
        trackTitle = p.trackTitle,
        trackArtist = p.trackArtist,
        artworkUrl = p.artworkUrl,
        accentColor = p.accentColor,
        onDismiss = p.onDismiss,
    )
}
