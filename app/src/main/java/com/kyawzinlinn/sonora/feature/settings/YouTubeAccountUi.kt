package com.kyawzinlinn.sonora.feature.settings

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil3.compose.AsyncImage
import com.kyawzinlinn.sonora.R
import com.kyawzinlinn.sonora.core.designsystem.theme.SonoraSpacing
import com.kyawzinlinn.sonora.data.account.AccountState
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager

/** Settings page: sign in to / out of YouTube Music, with an honest note about what that means. */
@Composable
internal fun AccountPage(
    account: AccountState,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
) {
    val cardShape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SonoraSpacing.md),
        verticalArrangement = Arrangement.spacedBy(SonoraSpacing.md),
    ) {
        if (account.signedIn) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(SonoraSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    if (account.avatarUrl != null) {
                        AsyncImage(
                            model = account.avatarUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(SonoraSpacing.md))
                Column {
                    Text(
                        text = account.name ?: stringResource(R.string.settings_group_account),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    account.handle?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_account_signout))
            }
        } else {
            if (account.expired) {
                Text(
                    text = stringResource(R.string.settings_account_expired),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Text(
                text = stringResource(R.string.settings_account_intro),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(R.string.settings_account_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(cardShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(SonoraSpacing.md),
            )
            Button(onClick = onSignIn, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_account_signin))
            }
        }
    }
}

private const val SIGN_IN_URL =
    "https://accounts.google.com/ServiceLogin?ltmpl=music&service=youtube&passive=true" +
        "&continue=https%3A%2F%2Fwww.youtube.com%2Fsignin%3Faction_handle_signin%3Dtrue" +
        "%26next%3Dhttps%253A%252F%252Fmusic.youtube.com%252F"

/**
 * Full-screen Google sign-in on the real YouTube Music page. When the page lands on
 * music.youtube.com with a session, the cookies are handed to [onCookies] (returns true when they
 * were usable) and every trace of the page's own cookies and storage is wiped, so the only copy of
 * the session is the encrypted one the app keeps.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun YouTubeSignInScreen(
    onClose: () -> Unit,
    onCookies: (String) -> Boolean,
) {
    val currentOnClose by rememberUpdatedState(onClose)
    val currentOnCookies by rememberUpdatedState(onCookies)
    var finished by remember { mutableStateOf(false) }
    BackHandler(onBack = onClose)

    // Keep the sign-in page out of screenshots, screen recordings and the recent-apps preview.
    val activity = LocalContext.current.findActivity()
    DisposableEffect(activity) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SonoraSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.settings_account_close),
                )
            }
            Text(
                text = stringResource(R.string.settings_account_signin_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }
        AndroidView(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            factory = { context ->
                wipeWebData()
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    // Google refuses sign-in inside an embedded WebView; present a normal mobile browser.
                    settings.userAgentString = settings.userAgentString.replace("; wv", "").replace("Version/4.0 ", "")
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webViewClient = object : WebViewClient() {
                        // Only Google / YouTube pages over HTTPS may load; everything else is blocked.
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                            !isAllowedSignInUrl(request.url.scheme, request.url.host)

                        override fun onPageFinished(view: WebView, url: String?) {
                            if (finished || url == null) return
                            if (runCatching { Uri.parse(url).host }.getOrNull() != "music.youtube.com") return
                            val cookies = CookieManager.getInstance().getCookie("https://music.youtube.com") ?: return
                            if (currentOnCookies(cookies)) {
                                finished = true
                                wipeWebData()
                                currentOnClose()
                            }
                        }
                    }
                    loadUrl(SIGN_IN_URL)
                }
            },
            onRelease = { view ->
                view.stopLoading()
                view.clearCache(true)
                view.clearHistory()
                wipeWebData()
                view.destroy()
            },
        )
    }
}

private fun wipeWebData() {
    CookieManager.getInstance().removeAllCookies(null)
    CookieManager.getInstance().flush()
    WebStorage.getInstance().deleteAllData()
}

private val SIGN_IN_HOSTS = Regex(
    """^(?:.+\.)?(?:google\.(?:com|co\.[a-z]{2}|com\.[a-z]{2}|[a-z]{2,3})|youtube\.com|gstatic\.com|""" +
        """googleusercontent\.com|googleapis\.com|ggpht\.com)$""",
)

/** Google sign-in may move between Google domains, but never to another site or over plain HTTP. */
internal fun isAllowedSignInUrl(scheme: String?, host: String?): Boolean =
    scheme == "https" && host != null && SIGN_IN_HOSTS.matches(host.lowercase())

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
