package com.kyawzinlinn.sonora.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing

/**
 * Triggers [onLoadMore] once when the user scrolls within [threshold] items of the end of
 * [listState], while [hasMore] is true and [isLoadingMore] is false.
 */
@Composable
fun LazyListPaginationEffect(
    listState: LazyListState,
    hasMore: Boolean,
    isLoadingMore: Boolean,
    key: Any? = Unit,
    threshold: Int = 3,
    onLoadMore: () -> Unit,
) {
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    val nearEnd by remember(listState, threshold) {
        derivedStateOf {
            val totalItems = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisible >= totalItems - threshold
        }
    }
    LaunchedEffect(nearEnd, key, hasMore, isLoadingMore) {
        if (nearEnd && hasMore && !isLoadingMore) {
            currentOnLoadMore()
        }
    }
}

/**
 * Shared footer item for paginated `LazyColumn` feeds: shows a subtle spinner while loading and
 * a "Show more" button when more pages are available.
 */
fun LazyListScope.paginatedFooter(
    key: String,
    isLoadingMore: Boolean,
    hasMore: Boolean,
    onLoadMore: () -> Unit,
) {
    if (!isLoadingMore && !hasMore) return
    item(key = key, contentType = "load_more") {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = SonoraSpacing.md),
            contentAlignment = Alignment.Center,
        ) {
            if (isLoadingMore) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                TextButton(onClick = onLoadMore) {
                    Text("Show more")
                }
            }
        }
    }
}
