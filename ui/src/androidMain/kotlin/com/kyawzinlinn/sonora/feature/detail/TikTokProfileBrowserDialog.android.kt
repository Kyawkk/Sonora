package com.kyawzinlinn.sonora.feature.detail

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kyawzinlinn.sonora.domain.model.SongItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

actual val supportsTikTokProfileBrowser: Boolean = true

private val ttDialogJson = Json { ignoreUnknownKeys = true }

@SuppressLint("SetJavaScriptEnabled")
@Composable
actual fun TikTokProfileBrowserDialog(
    handle: String,
    artistName: String,
    artistId: String,
    onVideosCaptured: (List<SongItem>) -> Unit,
    onDismiss: () -> Unit,
) {
    val cleanHandle = handle.removePrefix("@").trim()
    val scope = rememberCoroutineScope()
    val collected = remember { linkedMapOf<String, SongItem>() }
    var capturedCount by remember { mutableIntStateOf(0) }
    var imported by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "@$cleanHandle",
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (capturedCount > 0) {
                                "Captured $capturedCount videos — tap Import when done"
                            } else {
                                "Solve puzzle if prompted — loading videos..."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (capturedCount > 0) {
                        Button(
                            onClick = {
                                if (!imported) {
                                    imported = true
                                    onVideosCaptured(collected.values.toList())
                                }
                            },
                        ) {
                            Text("Import ($capturedCount)")
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        val hookJs = """
                            (function() {
                                if (window.__sonoraHooked) return;
                                window.__sonoraHooked = true;
                                function isPostListUrl(url) {
                                    return url && url.indexOf('/api/post/item_list') !== -1;
                                }
                                function emitItems(items) {
                                    try {
                                        if (!Array.isArray(items) || items.length === 0) return;
                                        var compact = items.map(function(it) {
                                            var v = it.video || {};
                                            return {
                                                id: String(it.id || ''),
                                                desc: String(it.desc || ''),
                                                cover: String(v.cover || v.originCover || ''),
                                                duration: Number(v.duration || 0)
                                            };
                                        }).filter(function(x) { return x.id.length > 0; });
                                        if (compact.length > 0 && window.SonoraTT) {
                                            window.SonoraTT.onItems(JSON.stringify(compact));
                                        }
                                    } catch (e) {}
                                }
                                var origFetch = window.fetch;
                                if (origFetch) {
                                    window.fetch = function() {
                                        return origFetch.apply(this, arguments).then(function(resp) {
                                            try {
                                                var url = (typeof arguments[0] === 'string') ? arguments[0] : (arguments[0] && arguments[0].url) || '';
                                                if (isPostListUrl(url)) {
                                                    resp.clone().json().then(function(data) {
                                                        if (data && Array.isArray(data.itemList)) emitItems(data.itemList);
                                                    }).catch(function(){});
                                                }
                                            } catch (e) {}
                                            return resp;
                                        });
                                    };
                                }
                                var origOpen = XMLHttpRequest.prototype.open;
                                var origSend = XMLHttpRequest.prototype.send;
                                XMLHttpRequest.prototype.open = function(method, url) {
                                    this.__sonoraUrl = url || '';
                                    return origOpen.apply(this, arguments);
                                };
                                XMLHttpRequest.prototype.send = function() {
                                    this.addEventListener('load', function() {
                                        try {
                                            if (isPostListUrl(this.__sonoraUrl || '')) {
                                                var data = JSON.parse(this.responseText);
                                                if (data && Array.isArray(data.itemList)) emitItems(data.itemList);
                                            }
                                        } catch (e) {}
                                    });
                                    return origSend.apply(this, arguments);
                                };
                            })();
                        """.trimIndent()

                        val domScrapeJs = """
                            (function() {
                                try {
                                    var links = document.querySelectorAll('a[href*="/video/"]');
                                    var out = [];
                                    var seen = {};
                                    for (var i = 0; i < links.length; i++) {
                                        var a = links[i];
                                        var href = a.getAttribute('href') || '';
                                        var m = href.match(/\/video\/(\d+)/);
                                        if (!m) continue;
                                        var id = m[1];
                                        if (seen[id]) continue;
                                        seen[id] = true;
                                        var img = a.querySelector('img');
                                        var title = (img && img.getAttribute('alt')) || a.getAttribute('title') || a.innerText || '';
                                        var cover = (img && (img.getAttribute('src') || img.getAttribute('data-src'))) || '';
                                        out.push({ id: id, desc: String(title).trim(), cover: String(cover), duration: 0 });
                                    }
                                    if (out.length > 0 && window.SonoraTT) {
                                        window.SonoraTT.onItems(JSON.stringify(out));
                                    }
                                } catch (e) {}
                            })();
                        """.trimIndent()

                        val bridge = object {
                            @JavascriptInterface
                            fun onItems(jsonStr: String) {
                                val parsed = parseCapturedSongs(jsonStr, artistName, artistId)
                                if (parsed.isNotEmpty()) {
                                    scope.launch {
                                        parsed.forEach { song ->
                                            val existing = collected[song.id]
                                            if (existing == null || (existing.durationMs == 0L && song.durationMs > 0L)) {
                                                collected[song.id] = song
                                            }
                                        }
                                        capturedCount = collected.size
                                    }
                                }
                            }
                        }

                        WebView(context).apply {
                            CookieManager.getInstance().setAcceptCookie(true)
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                userAgentString = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
                            }
                            addJavascriptInterface(bridge, "SonoraTT")
                            var polling = false
                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                    view?.evaluateJavascript(hookJs, null)
                                }

                                override fun onLoadResource(view: WebView?, url: String?) {
                                    view?.evaluateJavascript(hookJs, null)
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    view?.evaluateJavascript(hookJs, null)
                                    if (polling) return
                                    polling = true
                                    scope.launch {
                                        while (!imported) {
                                            delay(1_100L)
                                            view?.evaluateJavascript(hookJs, null)
                                            view?.evaluateJavascript(domScrapeJs, null)
                                            if (capturedCount > 0) {
                                                view?.evaluateJavascript("window.scrollBy(0, 1400);", null)
                                            }
                                        }
                                    }
                                }
                            }
                            loadUrl("https://www.tiktok.com/@$cleanHandle")
                        }
                    },
                    onRelease = { wv ->
                        wv.stopLoading()
                        wv.removeJavascriptInterface("SonoraTT")
                        wv.destroy()
                    },
                )
            }
        }
    }
}

private fun parseCapturedSongs(
    jsonStr: String,
    artistName: String,
    artistId: String,
): List<SongItem> = runCatching {
    val arr = ttDialogJson.parseToJsonElement(jsonStr).jsonArray
    arr.mapNotNull { el ->
        val obj: JsonObject = el as? JsonObject ?: return@mapNotNull null
        val id = obj["id"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            ?: return@mapNotNull null
        val title = obj["desc"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            ?: "TikTok Video"
        val cover = obj["cover"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.startsWith("http") }
        val durationSec = obj["duration"]?.jsonPrimitive?.longOrNull ?: 0L
        SongItem(
            id = "tiktok_$id",
            title = title,
            artist = "TikTok • $artistName",
            artistId = artistId,
            artworkUrl = cover,
            durationMs = durationSec * 1000L,
        )
    }
}.getOrDefault(emptyList())
