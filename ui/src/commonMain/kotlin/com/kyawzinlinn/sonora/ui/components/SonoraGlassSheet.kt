package com.kyawzinlinn.sonora.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing

private val GlassSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/**
 * The app's one frosted-glass bottom sheet: translucent, blurs the screen behind it, with a
 * hairline border and a drag handle drawn inside the glass. Used by the song options sheet and the
 * Now Playing options sheet, so every sheet looks and behaves the same.
 *
 * Pass your own [sheetState] if the content needs to hide the sheet before running an action.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SonoraGlassSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit,
) {
    val hazeState = LocalHazeState.current
    val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val useWindowBlur = platformUsesSheetWindowBlur()
    val density = androidx.compose.ui.platform.LocalDensity.current
    val windowBlurPx = remember(density) { with(density) { 20.dp.roundToPx() } }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = GlassSheetShape,
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.30f),
        dragHandle = null,
        contentWindowInsets = { WindowInsets(0) },
    ) {
        if (useWindowBlur) {
            SheetWindowBlur(radiusPx = windowBlurPx)
        }
        val sheetTint = MaterialTheme.colorScheme.surfaceContainerLow.copy(
            alpha = if (useWindowBlur) {
                if (isLight) 0.90f else 0.86f
            } else {
                if (isLight) 0.76f else 0.68f
            },
        )
        Column(
            modifier = modifier
                .fillMaxWidth()
                .sonoraFrostedGlass(
                    hazeState = if (useWindowBlur) null else hazeState,
                    tintColor = sheetTint,
                )
                .border(
                    width = 0.75.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    shape = GlassSheetShape,
                )
                .navigationBarsPadding()
                .padding(bottom = SonoraSpacing.md),
        ) {
            Box(
                modifier = Modifier
                    .padding(top = SonoraSpacing.sm, bottom = SonoraSpacing.xs)
                    .align(Alignment.CenterHorizontally)
                    .size(width = 36.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
            )
            content()
        }
    }
}

/** Unified frosted-glass text-input sheet (used for New Playlist, Rename Playlist, etc.). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SonoraTextInputSheet(
    title: String,
    confirmLabel: String,
    cancelLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    initialValue: String = "",
    label: String? = null,
    requireNonBlank: Boolean = true,
) {
    var value by remember(initialValue) { mutableStateOf(initialValue) }
    SonoraGlassSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.lg, vertical = SonoraSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = label?.let { text -> { Text(text) } },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            SonoraSheetActionRow(
                confirmLabel = confirmLabel,
                cancelLabel = cancelLabel,
                confirmEnabled = !requireNonBlank || value.isNotBlank(),
                onConfirm = { onConfirm(value) },
                onCancel = onDismiss,
            )
            Spacer(modifier = Modifier.height(SonoraSpacing.xs))
        }
    }
}

/** Unified frosted-glass confirmation / info sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SonoraConfirmSheet(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    cancelLabel: String? = null,
) {
    SonoraGlassSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.lg, vertical = SonoraSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SonoraSheetActionRow(
                confirmLabel = confirmLabel,
                cancelLabel = cancelLabel,
                onConfirm = onConfirm,
                onCancel = onDismiss,
            )
            Spacer(modifier = Modifier.height(SonoraSpacing.xs))
        }
    }
}

/** Unified sheet header with a tinted icon badge, title, and subtitle. */
@Composable
fun SonoraSheetHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Unified pill-button action row for bottom sheets and dialogs. */
@Composable
fun SonoraSheetActionRow(
    confirmLabel: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    cancelLabel: String? = null,
    confirmEnabled: Boolean = true,
    confirmIcon: ImageVector? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(SonoraSpacing.sm),
    ) {
        if (cancelLabel != null) {
            FilledTonalButton(
                onClick = onCancel,
                shape = CircleShape,
                modifier = Modifier.weight(1f).height(46.dp),
            ) {
                Text(cancelLabel)
            }
        }
        Button(
            onClick = onConfirm,
            enabled = confirmEnabled,
            shape = CircleShape,
            modifier = Modifier.weight(1f).height(46.dp),
        ) {
            if (confirmIcon != null) {
                Icon(
                    imageVector = confirmIcon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(confirmLabel)
        }
    }
}

/** Android asks the system compositor to blur behind the sheet's window; other platforms do nothing. */
@Composable
expect fun SheetWindowBlur(radiusPx: Int)

/** True on platforms where sheets live in a separate OS window and use [SheetWindowBlur] instead of Haze. */
expect fun platformUsesSheetWindowBlur(): Boolean
