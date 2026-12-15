package com.kyawzinlinn.sonora.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.disclaimer_body
import com.kyawzinlinn.sonora.core.designsystem.resources.disclaimer_confirm
import com.kyawzinlinn.sonora.core.designsystem.resources.disclaimer_title
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * The "unofficial app" notice, shown as a frosted-glass bottom sheet.
 *
 * It slides up [showDelayMs] after it enters the composition, so the app can finish drawing first.
 * [onDismiss] is null on first launch, where the user has to tap "I understand" (swiping down,
 * back and outside taps do nothing); Settings → About passes a dismiss handler and no delay.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisclaimerDialog(
    onConfirm: () -> Unit,
    onDismiss: (() -> Unit)? = null,
    showDelayMs: Long = 0L,
) {
    var visible by remember { mutableStateOf(showDelayMs <= 0L) }
    LaunchedEffect(Unit) {
        if (!visible) {
            delay(showDelayMs)
            visible = true
        }
    }
    if (!visible) return

    val scope = rememberCoroutineScope()
    var allowHide by remember { mutableStateOf(onDismiss != null) }
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { target -> target != SheetValue.Hidden || allowHide },
    )

    fun close(after: () -> Unit) {
        allowHide = true
        scope.launch {
            sheetState.hide()
            after()
        }
    }

    SonoraGlassSheet(
        onDismiss = { onDismiss?.let { close(it) } },
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.lg, vertical = SonoraSpacing.sm),
        ) {
            Text(
                text = stringResource(Res.string.disclaimer_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(top = SonoraSpacing.sm)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = stringResource(Res.string.disclaimer_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = { close(onConfirm) },
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
            ) {
                Text(stringResource(Res.string.disclaimer_confirm))
            }
        }
    }
}
