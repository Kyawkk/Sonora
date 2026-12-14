package com.kyawzinlinn.sonora.app

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import com.kyawzinlinn.sonora.core.designsystem.resources.Res
import com.kyawzinlinn.sonora.core.designsystem.resources.library_title
import com.kyawzinlinn.sonora.core.designsystem.resources.nav_home
import com.kyawzinlinn.sonora.core.designsystem.resources.nav_search
import com.kyawzinlinn.sonora.core.designsystem.resources.nav_settings
import com.kyawzinlinn.sonora.core.designsystem.resources.radio_title
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private data class BottomTab(val key: String, val label: StringResource, val icon: ImageVector)

private val BottomTabs = listOf(
    BottomTab("home", Res.string.nav_home, Icons.Filled.Home),
    BottomTab("search", Res.string.nav_search, Icons.Filled.Search),
    BottomTab("library", Res.string.library_title, Icons.Filled.LibraryMusic),
    BottomTab("radio", Res.string.radio_title, Icons.Filled.Radio),
    BottomTab("settings", Res.string.nav_settings, Icons.Filled.Settings),
)

/** Phone-width navigation: bottom bar with an icon and label per tab. */
@Composable
fun SonoraBottomBar(selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    NavigationBar(modifier = modifier) {
        BottomTabs.forEach { tab ->
            NavigationBarItem(
                selected = tab.key == selected,
                onClick = { onSelect(tab.key) },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = { Text(stringResource(tab.label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
        }
    }
}
