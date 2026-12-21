package com.kyawzinlinn.sonora.feature.auth

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.viewinterop.UIKitView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.data.auth.extractSapisid
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.delay
import platform.Foundation.NSHTTPCookie
import platform.Foundation.NSURL
import platform.Foundation.NSURLRequest
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.WebKit.WKWebsiteDataStore

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberGoogleSignInLauncher(
    onCookieCaptured: (String) -> Unit,
    onError: (String) -> Unit,
): () -> Unit {
    var open by remember { mutableStateOf(false) }

    if (open) {
        var webViewRef by remember { mutableStateOf<WKWebView?>(null) }

        LaunchedEffect(open) {
            while (open) {
                delay(900L)
                val currentUrl = webViewRef?.URL?.absoluteString.orEmpty()
                if (currentUrl.startsWith("https://music.youtube.com")) {
                    WKWebsiteDataStore.defaultDataStore().httpCookieStore.getAllCookies { cookies ->
                        val list = cookies?.filterIsInstance<NSHTTPCookie>().orEmpty()
                        val ytCookies = list.filter { c ->
                            c.domain.contains("youtube.com", ignoreCase = true) ||
                                c.domain.contains("google.com", ignoreCase = true)
                        }
                        val header = ytCookies.joinToString("; ") { "${it.name}=${it.value}" }
                        if (extractSapisid(header) != null) {
                            open = false
                            onCookieCaptured(header)
                        }
                    }
                }
            }
        }

        Dialog(
            onDismissRequest = { open = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = SonoraSpacing.sm, vertical = SonoraSpacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { open = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                        Text(
                            text = "Sign in with Google",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    UIKitView(
                        modifier = Modifier.fillMaxSize(),
                        factory = {
                            val config = WKWebViewConfiguration()
                            WKWebView(frame = kotlinx.cinterop.cValue { }, configuration = config).apply {
                                NSURL.URLWithString(YOUTUBE_MUSIC_LOGIN_URL)?.let { url ->
                                    loadRequest(NSURLRequest.requestWithURL(url))
                                }
                                webViewRef = this
                            }
                        },
                    )
                }
            }
        }
    }

    return { open = true }
}
