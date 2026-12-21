package com.kyawzinlinn.sonora.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.domain.repository.PlaylistSource

fun playlistSourceLabel(source: PlaylistSource): String = when (source) {
    PlaylistSource.SPOTIFY -> "Spotify"
    PlaylistSource.DEEZER -> "Deezer"
    PlaylistSource.YOUTUBE_MUSIC -> "YouTube Music"
    PlaylistSource.LOCAL -> "Sonora"
    PlaylistSource.SMART_MIX -> "Smart Mix"
}

private fun playlistSourceVisual(source: PlaylistSource): Pair<androidx.compose.ui.graphics.vector.ImageVector, Color> =
    when (source) {
        PlaylistSource.SPOTIFY -> Icons.Rounded.GraphicEq to Color(0xFF1DB954)
        PlaylistSource.DEEZER -> Icons.Rounded.GraphicEq to Color(0xFFA238FF)
        PlaylistSource.YOUTUBE_MUSIC -> Icons.Rounded.PlayCircle to Color(0xFFFF4E45)
        PlaylistSource.LOCAL -> Icons.Rounded.LibraryMusic to Color(0xFF7C8BFF)
        PlaylistSource.SMART_MIX -> Icons.Rounded.AutoAwesome to Color(0xFFB388FF)
    }

@Composable
fun PlaylistSourceIcon(
    source: PlaylistSource,
    modifier: Modifier = Modifier,
) {
    val (icon, tint) = playlistSourceVisual(source)
    Icon(
        imageVector = icon,
        contentDescription = playlistSourceLabel(source),
        tint = tint.copy(alpha = 0.85f),
        modifier = modifier.size(14.dp),
    )
}

@Composable
fun PlaylistSourceBadge(
    source: PlaylistSource,
    modifier: Modifier = Modifier,
) {
    val (icon, baseTint) = playlistSourceVisual(source)
    val tint = when (source) {
        PlaylistSource.LOCAL -> MaterialTheme.colorScheme.primary
        PlaylistSource.SMART_MIX -> MaterialTheme.colorScheme.tertiary
        else -> baseTint
    }
    val label = playlistSourceLabel(source)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(tint.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(12.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
