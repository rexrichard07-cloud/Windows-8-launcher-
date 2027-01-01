package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.media.AudioManager
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.BrowserBookmark
import com.example.data.BrowserHistoryEntry
import com.example.data.SystemActionsHelper
import com.example.ui.components.MetroEmptyState
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.MetroSectionHeading
import com.example.ui.components.contentColorFor
import com.example.ui.theme.BrandExplorerBlue
import com.example.ui.theme.BrandFacebookBlue
import com.example.ui.theme.BrandYouTubeRed
import com.example.ui.theme.LocalMetroExtras

private const val MOBILE_UA =
    "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
private const val DESKTOP_UA =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

private fun normalizeBrowserUrl(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return "https://duckduckgo.com"
    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) return trimmed
    return if (trimmed.contains('.') && !trimmed.contains(' ')) {
        "https://$trimmed"
    } else {
        "https://duckduckgo.com/?q=${android.net.Uri.encode(trimmed)}"
    }
}

private data class BrowserTabState(
    val id: Int,
    var title: String = "Speed Dial",
    var url: String = "",
)

private fun applyWebViewContrast(webView: WebView?, contrast: Float) {
    webView ?: return
    val pct = (contrast * 100f).toInt().coerceIn(50, 180)
    webView.evaluateJavascript(
        "(function(){var s=document.getElementById('wp1020-video-contrast');if(!s){s=document.createElement('style');s.id='wp1020-video-contrast';document.head.appendChild(s);}s.textContent='video{filter:contrast($pct%) !important;}';})();",
        null,
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ExplorerBrowserScreen(
    bookmarks: List<BrowserBookmark>,
    history: List<BrowserHistoryEntry>,
    desktopUserAgent: Boolean,
    hubColor: Color = BrandExplorerBlue,
    enableJs: Boolean = true,
    showProgressBar: Boolean = true,
    showBatteryPercent: Boolean = false,
    onOpenHubSettings: () -> Unit = {},
    pendingUrl: String?,
    onConsumePendingUrl: () -> Unit,
    onAddBookmark: (title: String, url: String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onRecordHistory: (title: String, url: String) -> Unit,
    onClearHistory: () -> Unit,
    onToggleDesktopUa: (Boolean) -> Unit,
    onPlayInVideoPlayer: (String) -> Unit = {},
    onMediaChromeHiddenChanged: (Boolean) -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current

    val tabs = remember { mutableStateListOf(BrowserTabState(id = 1, title = "Speed Dial", url = "")) }
    var activeTabIndex by remember { mutableIntStateOf(0) }
    var nextTabId by remember { mutableIntStateOf(2) }
    var overlayMode by remember { mutableStateOf("none") } // "none", "bookmarks", "history", "tabs"

    val activeTab = tabs.getOrElse(activeTabIndex) { tabs.first() }
    var currentUrl by remember { mutableStateOf(activeTab.url) }
    var addressText by remember { mutableStateOf(activeTab.url) }
    var currentTitle by remember { mutableStateOf(activeTab.title) }
    var progress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var hasError by remember { mutableStateOf(false) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var fileUploadCallback by remember { mutableStateOf<android.webkit.ValueCallback<Array<android.net.Uri>>?>(null) }
    val audioManager = remember { context.getSystemService(AudioManager::class.java) }
    var showMediaAdjust by remember { mutableStateOf(false) }
    var volumeRatio by remember {
        val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
        val cur = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 8
        mutableFloatStateOf((cur / max.toFloat()).coerceIn(0f, 1f))
    }
    var contrastValue by remember { mutableFloatStateOf(1.0f) }

    val fileChooserLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetMultipleContents(),
    ) { uris ->
        fileUploadCallback?.onReceiveValue(if (uris.isNullOrEmpty()) null else uris.toTypedArray())
        fileUploadCallback = null
    }

    val isDirectVideoUrl = remember(currentUrl) {
        val clean = currentUrl.lowercase().substringBefore('?')
        clean.endsWith(".mp4") || clean.endsWith(".webm") || clean.endsWith(".m3u8") || clean.endsWith(".mov") || clean.endsWith(".mkv")
    }

    fun navigateToUrl(raw: String) {
        val target = normalizeBrowserUrl(raw)
        currentUrl = target
        addressText = target
        tabs[activeTabIndex] = activeTab.copy(url = target)
        overlayMode = "none"
        hasError = false
        webViewRef?.loadUrl(target)
    }

    LaunchedEffect(pendingUrl) {
        if (!pendingUrl.isNullOrBlank()) {
            navigateToUrl(pendingUrl)
            onConsumePendingUrl()
        }
    }

    LaunchedEffect(desktopUserAgent) {
        webViewRef?.settings?.userAgentString = if (desktopUserAgent) DESKTOP_UA else MOBILE_UA
        if (currentUrl.isNotBlank()) webViewRef?.reload()
    }

    BackHandler {
        when {
            customFullscreenView != null -> customFullscreenView = null
            overlayMode != "none" -> overlayMode = "none"
            canGoBack -> webViewRef?.goBack()
            currentUrl.isNotBlank() -> {
                currentUrl = ""
                addressText = ""
                tabs[activeTabIndex] = activeTab.copy(url = "", title = "Speed Dial")
            }
            else -> onBack()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onMediaChromeHiddenChanged(false)
            runCatching { android.webkit.CookieManager.getInstance().flush() }
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    LaunchedEffect(customFullscreenView != null) {
        onMediaChromeHiddenChanged(customFullscreenView != null)
    }

    if (customFullscreenView != null) {
        AndroidView(
            factory = { FrameLayout(it).apply { addView(customFullscreenView, ViewGroup.LayoutParams(-1, -1)) } },
            modifier = Modifier.fillMaxSize().background(Color.Black),
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = if (overlayMode == "none") "explorer" else "explorer · $overlayMode",
            onBack = {
                if (overlayMode != "none") overlayMode = "none" else onBack()
            },
            accentOverride = hubColor,
            showBatteryPercent = showBatteryPercent,
            onOpenHubSettings = onOpenHubSettings,
            trailing = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { overlayMode = if (overlayMode == "tabs") "none" else "tabs" }
                        .semantics { contentDescription = "Browser tabs (${tabs.size})" },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .border(2.dp, cs.onBackground),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(tabs.size.toString(), style = MaterialTheme.typography.labelSmall, color = cs.onBackground)
                    }
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { overlayMode = if (overlayMode == "bookmarks") "none" else "bookmarks" }
                        .semantics { contentDescription = "Bookmarks" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Bookmark, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(22.dp))
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { overlayMode = if (overlayMode == "history") "none" else "history" }
                        .semantics { contentDescription = "History" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.History, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(22.dp))
                }
                if (currentUrl.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable { showMediaAdjust = !showMediaAdjust }
                            .semantics { contentDescription = "Video volume and contrast" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = if (showMediaAdjust) hubColor else cs.onBackground, modifier = Modifier.size(20.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable { SystemActionsHelper.openExternalUrl(context, currentUrl) }
                            .semantics { contentDescription = "Open page externally" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(19.dp))
                    }
                }
            },
        )

        if (showMediaAdjust && currentUrl.isNotBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(extras.appBarBg)
                    .border(0.5.dp, hubColor)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = hubColor, modifier = Modifier.size(18.dp))
                    Text("Vol ${(volumeRatio * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = cs.onBackground, modifier = Modifier.width(64.dp))
                    Slider(
                        value = volumeRatio,
                        onValueChange = { r ->
                            volumeRatio = r
                            audioManager?.let { am ->
                                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                am.setStreamVolume(AudioManager.STREAM_MUSIC, (r * max).toInt(), 0)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = hubColor, activeTrackColor = hubColor),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Contrast, contentDescription = null, tint = hubColor, modifier = Modifier.size(18.dp))
                    Text("Con ${(contrastValue * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = cs.onBackground, modifier = Modifier.width(64.dp))
                    Slider(
                        value = contrastValue,
                        valueRange = 0.5f..1.8f,
                        onValueChange = { c ->
                            contrastValue = c
                            applyWebViewContrast(webViewRef, c)
                        },
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = hubColor, activeTrackColor = hubColor),
                    )
                }
            }
        }

        if (isLoading && showProgressBar && overlayMode == "none" && currentUrl.isNotBlank()) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = hubColor,
                trackColor = cs.surfaceVariant,
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (overlayMode) {
                "bookmarks" -> {
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                        MetroSectionHeading("Favorites")
                        if (currentUrl.isNotBlank()) {
                            MetroPrimaryButton(
                                text = "pin current page to favorites",
                                onClick = {
                                    onAddBookmark(currentTitle.ifBlank { currentUrl }, currentUrl)
                                },
                                accentColor = hubColor,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            )
                        }
                        if (bookmarks.isEmpty()) {
                            MetroEmptyState(Icons.Default.Bookmark, "No favorites", "Bookmark your favorite sites to access them here.")
                        } else {
                            LazyColumn {
                                items(bookmarks, key = { it.id }) { bm ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { navigateToUrl(bm.url) }
                                            .padding(vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier.size(40.dp).background(hubColor),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(bm.title.take(1).uppercase(), color = contentColorFor(hubColor), style = MaterialTheme.typography.titleMedium)
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(bm.title, style = MaterialTheme.typography.titleMedium, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(bm.url, style = MaterialTheme.typography.bodySmall, color = extras.subtleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Box(
                                            modifier = Modifier.size(48.dp).clickable { onDeleteBookmark(bm.id) }
                                                .semantics { contentDescription = "Remove bookmark ${bm.title}" },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = null, tint = extras.subtleText)
                                        }
                                    }
                                    HorizontalDivider(color = extras.borderColor)
                                }
                            }
                        }
                    }
                }

                "history" -> {
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            MetroSectionHeading("History")
                            if (history.isNotEmpty()) {
                                Text(
                                    text = "CLEAR",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = hubColor,
                                    modifier = Modifier.clickable(onClick = onClearHistory).padding(12.dp),
                                )
                            }
                        }
                        if (history.isEmpty()) {
                            MetroEmptyState(Icons.Default.History, "No history", "Pages you visit appear here.")
                        } else {
                            LazyColumn {
                                items(history, key = { it.id }) { item ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { navigateToUrl(item.url) }
                                            .padding(vertical = 12.dp),
                                    ) {
                                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(item.url, style = MaterialTheme.typography.bodySmall, color = extras.subtleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    HorizontalDivider(color = extras.borderColor)
                                }
                            }
                        }
                    }
                }

                "tabs" -> {
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MetroSectionHeading("Open tabs (${tabs.size})")
                            MetroPrimaryButton(
                                text = "new tab",
                                onClick = {
                                    tabs.add(BrowserTabState(id = nextTabId++, title = "Speed Dial", url = ""))
                                    activeTabIndex = tabs.lastIndex
                                    currentUrl = ""
                                    addressText = ""
                                    overlayMode = "none"
                                },
                                accentColor = hubColor,
                            )
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(tabs.indices.toList()) { idx ->
                                val t = tabs[idx]
                                val isActive = idx == activeTabIndex
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isActive) hubColor else cs.surfaceVariant)
                                        .clickable {
                                            activeTabIndex = idx
                                            currentUrl = t.url
                                            addressText = t.url
                                            overlayMode = "none"
                                            hasError = false
                                            if (t.url.isNotBlank()) webViewRef?.loadUrl(t.url)
                                        }
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Default.Tab,
                                        contentDescription = null,
                                        tint = if (isActive) contentColorFor(hubColor) else cs.onBackground,
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(t.title, style = MaterialTheme.typography.titleMedium, color = if (isActive) contentColorFor(hubColor) else cs.onBackground, maxLines = 1)
                                        Text(t.url.ifBlank { "Speed Dial" }, style = MaterialTheme.typography.bodySmall, color = if (isActive) contentColorFor(hubColor).copy(alpha = 0.8f) else extras.subtleText, maxLines = 1)
                                    }
                                    if (tabs.size > 1) {
                                        Box(
                                            modifier = Modifier.size(48.dp).clickable {
                                                tabs.removeAt(idx)
                                                activeTabIndex = activeTabIndex.coerceAtMost(tabs.lastIndex)
                                                val now = tabs[activeTabIndex]
                                                currentUrl = now.url
                                                addressText = now.url
                                            },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Close tab", tint = if (isActive) Color.White else cs.onBackground)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (currentUrl.isBlank()) {
                        // Authentic WP8 Speed Dial Tiles Home Page
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Text(
                                text = "speed dial",
                                style = MaterialTheme.typography.displaySmall,
                                color = cs.onBackground,
                                modifier = Modifier.padding(bottom = 16.dp),
                            )
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(bookmarks, key = { it.id }) { bm ->
                                    Box(
                                        modifier = Modifier
                                            .height(104.dp)
                                            .background(hubColor)
                                            .clickable { navigateToUrl(bm.url) }
                                            .padding(12.dp),
                                    ) {
                                        Icon(
                                            Icons.Default.Public,
                                            contentDescription = null,
                                            tint = contentColorFor(hubColor).copy(alpha = 0.3f),
                                            modifier = Modifier.size(40.dp).align(Alignment.TopEnd),
                                        )
                                        Column(modifier = Modifier.align(Alignment.BottomStart)) {
                                            Text(bm.title, style = MaterialTheme.typography.titleMedium, color = contentColorFor(hubColor), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                bm.url.removePrefix("https://").removePrefix("http://").substringBefore("/"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = contentColorFor(hubColor).copy(alpha = 0.8f),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleDesktopUa(!desktopUserAgent) }
                                    .border(1.dp, extras.borderColor)
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Site preference", style = MaterialTheme.typography.bodyMedium, color = cs.onBackground)
                                Text(
                                    if (desktopUserAgent) "DESKTOP" else "MOBILE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = hubColor,
                                )
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        val cm = android.webkit.CookieManager.getInstance()
                                        cm.setAcceptCookie(true)
                                        cm.setAcceptThirdPartyCookies(this, true)
                                        settings.apply {
                                            javaScriptEnabled = enableJs
                                            domStorageEnabled = true
                                            databaseEnabled = true
                                            mediaPlaybackRequiresUserGesture = false
                                            useWideViewPort = true
                                            loadWithOverviewMode = true
                                            builtInZoomControls = true
                                            displayZoomControls = false
                                            cacheMode = WebSettings.LOAD_DEFAULT
                                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                            userAgentString = if (desktopUserAgent) DESKTOP_UA else MOBILE_UA
                                        }
                                        webViewClient = object : WebViewClient() {
                                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                                val uri = request?.url ?: return false
                                                val scheme = uri.scheme?.lowercase().orEmpty()
                                                // Stay inside built-in Explorer mode; block external scheme redirects
                                                if (scheme == "http" || scheme == "https") return false
                                                return true
                                            }

                                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                                isLoading = true
                                                hasError = false
                                                url?.let {
                                                    currentUrl = it
                                                    addressText = it
                                                }
                                            }

                                            override fun onPageFinished(view: WebView?, url: String?) {
                                                isLoading = false
                                                canGoBack = view?.canGoBack() == true
                                                canGoForward = view?.canGoForward() == true
                                                val title = view?.title.orEmpty()
                                                currentTitle = title
                                                if (!url.isNullOrBlank()) {
                                                    tabs[activeTabIndex] = tabs[activeTabIndex].copy(title = title.ifBlank { url }, url = url)
                                                    onRecordHistory(title, url)
                                                }
                                                applyWebViewContrast(view, contrastValue)
                                                runCatching { android.webkit.CookieManager.getInstance().flush() }
                                            }

                                            override fun onReceivedError(
                                                view: WebView?,
                                                request: WebResourceRequest?,
                                                error: android.webkit.WebResourceError?,
                                            ) {
                                                if (request?.isForMainFrame == true) {
                                                    hasError = true
                                                    isLoading = false
                                                }
                                            }
                                        }
                                        webChromeClient = object : WebChromeClient() {
                                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                                progress = newProgress
                                            }

                                            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                                customFullscreenView = view
                                            }

                                            override fun onHideCustomView() {
                                                customFullscreenView = null
                                            }

                                            override fun onShowFileChooser(
                                                webView: WebView?,
                                                filePathCallback: android.webkit.ValueCallback<Array<android.net.Uri>>?,
                                                fileChooserParams: FileChooserParams?,
                                            ): Boolean {
                                                fileUploadCallback?.onReceiveValue(null)
                                                fileUploadCallback = filePathCallback
                                                runCatching { fileChooserLauncher.launch("*/*") }
                                                    .onFailure {
                                                        fileUploadCallback?.onReceiveValue(null)
                                                        fileUploadCallback = null
                                                    }
                                                return true
                                            }
                                        }
                                        loadUrl(currentUrl)
                                        webViewRef = this
                                    }
                                },
                                update = { webViewRef = it },
                            )

                            if (isDirectVideoUrl && !hasError) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(12.dp)
                                        .background(hubColor)
                                        .clickable { onPlayInVideoPlayer(currentUrl) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                ) {
                                    Text(
                                        text = "PLAY IN VIDEO PLAYER",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = contentColorFor(hubColor),
                                    )
                                }
                            }

                            if (hasError) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(cs.background)
                                        .padding(24.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text("Unable to load page", style = MaterialTheme.typography.headlineSmall, color = cs.onBackground)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        "Check your Wi-Fi or 4G connection and tap retry to continue in built-in Explorer mode.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = extras.subtleText,
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    MetroPrimaryButton(
                                        text = "retry",
                                        accentColor = hubColor,
                                        onClick = {
                                            hasError = false
                                            webViewRef?.loadUrl(currentUrl)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // WP8 Bottom Address Bar + Nav Controls (navigationBars inset handled by Wp8CapacitiveNavBar)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(extras.appBarBg)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Box(
                    modifier = Modifier.size(48.dp).clickable(enabled = canGoBack) { webViewRef?.goBack() }
                        .semantics { contentDescription = "Browser back" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = if (canGoBack) cs.onBackground else extras.subtleText.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .background(cs.background)
                        .border(1.5.dp, extras.borderColor)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (currentUrl.startsWith("https://")) {
                        Icon(Icons.Default.Lock, contentDescription = "Secure", tint = hubColor, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        if (addressText.isEmpty()) {
                            Text("built-in · search or address", style = MaterialTheme.typography.bodyMedium, color = extras.subtleText, maxLines = 1)
                        }
                        BasicTextField(
                            value = addressText,
                            onValueChange = { addressText = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.onBackground),
                            cursorBrush = SolidColor(hubColor),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = { navigateToUrl(addressText) }),
                            modifier = Modifier.fillMaxWidth().testTag("browser_address_input"),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable {
                                if (currentUrl.isNotBlank()) {
                                    hasError = false
                                    webViewRef?.reload()
                                } else {
                                    navigateToUrl(addressText)
                                }
                            }
                            .semantics { contentDescription = "Refresh or go" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(18.dp))
                    }
                }
                Box(
                    modifier = Modifier.size(48.dp).clickable {
                        currentUrl = ""
                        addressText = ""
                        hasError = false
                        overlayMode = "none"
                    }.semantics { contentDescription = "Speed dial home" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Home, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(20.dp))
                }
                Box(
                    modifier = Modifier.size(48.dp).clickable {
                        if (currentUrl.isNotBlank()) onAddBookmark(currentTitle.ifBlank { currentUrl }, currentUrl)
                    }.semantics { contentDescription = "Add bookmark" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.BookmarkAdd, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(20.dp))
                }
                Box(
                    modifier = Modifier.size(48.dp).clickable {
                        if (currentUrl.isNotBlank()) SystemActionsHelper.shareText(context, currentTitle, currentUrl)
                    }.semantics { contentDescription = "Share link" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun DedicatedWebHubScreen(
    title: String,
    homeUrl: String,
    brandColor: Color,
    showNavBar: Boolean = true,
    showBatteryPercent: Boolean = false,
    enableVideoTools: Boolean = false,
    onMediaChromeHiddenChanged: (Boolean) -> Unit = {},
    onOpenHubSettings: () -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val audioManager = remember { context.getSystemService(AudioManager::class.java) }

    var currentUrl by remember { mutableStateOf(homeUrl) }
    var progress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var showMediaAdjust by remember { mutableStateOf(false) }
    var chromeHidden by remember { mutableStateOf(false) }
    var lastTouchMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var volumeRatio by remember {
        val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
        val cur = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 8
        mutableFloatStateOf((cur / max.toFloat()).coerceIn(0f, 1f))
    }
    var contrastValue by remember { mutableFloatStateOf(1.0f) }

    val isWatchingVideo = enableVideoTools && (currentUrl.contains("/watch") || currentUrl.contains("/shorts") || customFullscreenView != null)

    BackHandler {
        when {
            customFullscreenView != null -> customFullscreenView = null
            chromeHidden -> {
                chromeHidden = false
                onMediaChromeHiddenChanged(false)
            }
            canGoBack -> webViewRef?.goBack()
            else -> onBack()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onMediaChromeHiddenChanged(false)
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    LaunchedEffect(isWatchingVideo, chromeHidden, showMediaAdjust, lastTouchMs) {
        if (!isWatchingVideo) {
            chromeHidden = false
            onMediaChromeHiddenChanged(false)
        } else if (!chromeHidden && !showMediaAdjust) {
            delay(2000L)
            if (System.currentTimeMillis() - lastTouchMs >= 1950L && isWatchingVideo) {
                chromeHidden = true
                onMediaChromeHiddenChanged(true)
            }
        }
    }

    if (customFullscreenView != null) {
        AndroidView(
            factory = { FrameLayout(it).apply { addView(customFullscreenView, ViewGroup.LayoutParams(-1, -1)) } },
            modifier = Modifier.fillMaxSize().background(Color.Black),
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize().background(if (chromeHidden) Color.Black else cs.background)) {
        if (!chromeHidden) {
            MetroHubHeader(
                appTitle = title,
                onBack = onBack,
                accentOverride = brandColor,
                showBatteryPercent = showBatteryPercent,
                onOpenHubSettings = onOpenHubSettings,
                trailing = {
                    if (enableVideoTools) {
                        Box(
                            modifier = Modifier.size(48.dp).clickable {
                                lastTouchMs = System.currentTimeMillis()
                                showMediaAdjust = !showMediaAdjust
                            }.semantics { contentDescription = "Volume and contrast" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, tint = if (showMediaAdjust) brandColor else cs.onBackground, modifier = Modifier.size(20.dp))
                        }
                    }
                    Box(
                        modifier = Modifier.size(48.dp).clickable { webViewRef?.loadUrl(homeUrl) }
                            .semantics { contentDescription = "$title home" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Home, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(22.dp))
                    }
                    Box(
                        modifier = Modifier.size(48.dp).clickable { webViewRef?.reload() }
                            .semantics { contentDescription = "Refresh $title" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(22.dp))
                    }
                    Box(
                        modifier = Modifier.size(48.dp).clickable { SystemActionsHelper.openExternalUrl(context, currentUrl) }
                            .semantics { contentDescription = "Open $title in external app" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(20.dp))
                    }
                },
            )
        }

        if (showMediaAdjust && enableVideoTools && !chromeHidden) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(extras.appBarBg)
                    .border(0.5.dp, brandColor)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = brandColor, modifier = Modifier.size(18.dp))
                    Text("Vol ${(volumeRatio * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = cs.onBackground, modifier = Modifier.width(64.dp))
                    Slider(
                        value = volumeRatio,
                        onValueChange = { r ->
                            lastTouchMs = System.currentTimeMillis()
                            volumeRatio = r
                            audioManager?.let { am ->
                                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                am.setStreamVolume(AudioManager.STREAM_MUSIC, (r * max).toInt(), 0)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = brandColor, activeTrackColor = brandColor),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.Contrast, contentDescription = null, tint = brandColor, modifier = Modifier.size(18.dp))
                    Text("Con ${(contrastValue * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = cs.onBackground, modifier = Modifier.width(64.dp))
                    Slider(
                        value = contrastValue,
                        valueRange = 0.5f..1.8f,
                        onValueChange = { c ->
                            lastTouchMs = System.currentTimeMillis()
                            contrastValue = c
                            applyWebViewContrast(webViewRef, c)
                        },
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = brandColor, activeTrackColor = brandColor),
                    )
                }
            }
        }

        if (isLoading && !chromeHidden) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = brandColor,
                trackColor = cs.surfaceVariant,
            )
        }

        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        builtInZoomControls = true
                        displayZoomControls = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        userAgentString = MOBILE_UA
                    }
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            isLoading = true
                            url?.let { currentUrl = it }
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            isLoading = false
                            canGoBack = view?.canGoBack() == true
                            canGoForward = view?.canGoForward() == true
                            if (enableVideoTools) applyWebViewContrast(view, contrastValue)
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                        }

                        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                            customFullscreenView = view
                            if (enableVideoTools) onMediaChromeHiddenChanged(true)
                        }

                        override fun onHideCustomView() {
                            customFullscreenView = null
                            if (enableVideoTools) onMediaChromeHiddenChanged(false)
                        }
                    }
                    if (enableVideoTools) {
                        setOnTouchListener { _, _ ->
                            lastTouchMs = System.currentTimeMillis()
                            if (chromeHidden) {
                                chromeHidden = false
                                onMediaChromeHiddenChanged(false)
                            }
                            false
                        }
                    }
                    loadUrl(homeUrl)
                    webViewRef = this
                }
            },
            update = { webViewRef = it },
        )

        if (showNavBar && !chromeHidden) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(extras.appBarBg)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(52.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                Box(
                    modifier = Modifier.size(48.dp).clickable(enabled = canGoBack) { webViewRef?.goBack() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = if (canGoBack) cs.onBackground else extras.subtleText.copy(alpha = 0.4f))
                }
                Text(
                    text = currentUrl.removePrefix("https://").substringBefore("/"),
                    style = MaterialTheme.typography.bodySmall,
                    color = extras.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier.size(48.dp).clickable(enabled = canGoForward) { webViewRef?.goForward() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward", tint = if (canGoForward) cs.onBackground else extras.subtleText.copy(alpha = 0.4f))
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun FacebookHubScreen(
    hubColor: Color = BrandFacebookBlue,
    showNavBar: Boolean = true,
    showBatteryPercent: Boolean = false,
    onOpenHubSettings: () -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current

    val fbTabs = remember {
        listOf(
            "feed" to "https://m.facebook.com/",
            "log in" to "https://m.facebook.com/login/",
            "friends" to "https://m.facebook.com/friends/",
            "messages" to "https://m.facebook.com/messages/",
            "alerts" to "https://m.facebook.com/notifications.php",
            "search" to "https://m.facebook.com/search/",
        )
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var useDesktopUa by remember { mutableStateOf(false) }
    var currentUrl by remember { mutableStateOf(fbTabs.first().second) }
    var progress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var statusNotice by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var fileUploadCallback by remember { mutableStateOf<android.webkit.ValueCallback<Array<android.net.Uri>>?>(null) }

    val fileChooserLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetMultipleContents(),
    ) { uris ->
        fileUploadCallback?.onReceiveValue(if (uris.isNullOrEmpty()) null else uris.toTypedArray())
        fileUploadCallback = null
    }

    fun openFbUrl(url: String, tabIdx: Int? = null) {
        if (tabIdx != null) selectedTab = tabIdx
        hasError = false
        currentUrl = url
        webViewRef?.loadUrl(url)
    }

    BackHandler {
        if (canGoBack) {
            webViewRef?.goBack()
        } else {
            onBack()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { android.webkit.CookieManager.getInstance().flush() }
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "facebook · built-in",
            tabs = fbTabs.map { it.first },
            selectedTab = selectedTab,
            onTabSelected = { idx ->
                openFbUrl(fbTabs[idx].second, idx)
            },
            onBack = onBack,
            accentOverride = hubColor,
            showBatteryPercent = showBatteryPercent,
            onOpenHubSettings = onOpenHubSettings,
            trailing = {
                Box(
                    modifier = Modifier.size(48.dp).clickable {
                        hasError = false
                        webViewRef?.reload()
                    }.semantics { contentDescription = "Refresh Facebook" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(20.dp))
                }
                Box(
                    modifier = Modifier.size(48.dp).clickable {
                        SystemActionsHelper.openExternalUrl(context, currentUrl)
                    }.semantics { contentDescription = "Pop out Facebook externally" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(18.dp))
                }
            },
        )

        // Login options strip for easier sign-in / account switching
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(extras.appBarBg)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .background(hubColor)
                    .clickable { openFbUrl("https://m.facebook.com/login/", 1) }
                    .testTag("facebook_login_button"),
                contentAlignment = Alignment.Center,
            ) {
                Text("LOG IN", style = MaterialTheme.typography.labelSmall, color = contentColorFor(hubColor), maxLines = 1)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .background(cs.surfaceVariant)
                    .border(1.dp, extras.borderColor)
                    .clickable { openFbUrl("https://m.facebook.com/reg/", 1) }
                    .testTag("facebook_signup_button"),
                contentAlignment = Alignment.Center,
            ) {
                Text("SIGN UP", style = MaterialTheme.typography.labelSmall, color = cs.onBackground, maxLines = 1)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .background(cs.surfaceVariant)
                    .border(1.dp, if (useDesktopUa) hubColor else extras.borderColor)
                    .clickable {
                        useDesktopUa = !useDesktopUa
                        webViewRef?.settings?.userAgentString = if (useDesktopUa) DESKTOP_UA else MOBILE_UA
                        val target = if (useDesktopUa) "https://www.facebook.com/login/" else "https://m.facebook.com/login/"
                        openFbUrl(target, 1)
                        statusNotice = if (useDesktopUa) "Switched to Desktop login mode." else "Switched to Mobile login mode."
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(if (useDesktopUa) "DESKTOP" else "MOBILE", style = MaterialTheme.typography.labelSmall, color = if (useDesktopUa) hubColor else cs.onBackground, maxLines = 1)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .background(cs.surfaceVariant)
                    .border(1.dp, extras.borderColor)
                    .clickable {
                        runCatching {
                            val cm = android.webkit.CookieManager.getInstance()
                            cm.removeAllCookies { cm.flush() }
                            webViewRef?.clearCache(true)
                            webViewRef?.clearHistory()
                        }
                        openFbUrl("https://m.facebook.com/login/", 1)
                        statusNotice = "Cleared session. Ready to sign in to another account."
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text("SWITCH", style = MaterialTheme.typography.labelSmall, color = cs.onBackground, maxLines = 1)
            }
        }

        if (!statusNotice.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(hubColor.copy(alpha = 0.16f))
                    .border(0.5.dp, hubColor)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(statusNotice.orEmpty(), style = MaterialTheme.typography.bodySmall, color = cs.onBackground, modifier = Modifier.weight(1f))
                Text(
                    "OK",
                    style = MaterialTheme.typography.labelMedium,
                    color = hubColor,
                    modifier = Modifier.clickable { statusNotice = null }.padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        }

        if (isLoading) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = hubColor,
                trackColor = cs.surfaceVariant,
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        val cm = android.webkit.CookieManager.getInstance()
                        cm.setAcceptCookie(true)
                        cm.setAcceptThirdPartyCookies(this, true)

                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            mediaPlaybackRequiresUserGesture = false
                            javaScriptCanOpenWindowsAutomatically = true
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            builtInZoomControls = true
                            displayZoomControls = false
                            cacheMode = WebSettings.LOAD_DEFAULT
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            userAgentString = if (useDesktopUa) DESKTOP_UA else MOBILE_UA
                        }

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val uri = request?.url ?: return false
                                val scheme = uri.scheme?.lowercase().orEmpty()
                                if (scheme == "http" || scheme == "https") {
                                    return false
                                }
                                return true
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                isLoading = true
                                hasError = false
                                url?.let { currentUrl = it }
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                                canGoBack = view?.canGoBack() == true
                                canGoForward = view?.canGoForward() == true
                                runCatching { android.webkit.CookieManager.getInstance().flush() }
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: android.webkit.WebResourceError?,
                            ) {
                                if (request?.isForMainFrame == true) {
                                    hasError = true
                                    isLoading = false
                                }
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                progress = newProgress
                            }

                            override fun onShowFileChooser(
                                webView: WebView?,
                                filePathCallback: android.webkit.ValueCallback<Array<android.net.Uri>>?,
                                fileChooserParams: FileChooserParams?,
                            ): Boolean {
                                fileUploadCallback?.onReceiveValue(null)
                                fileUploadCallback = filePathCallback
                                runCatching { fileChooserLauncher.launch("image/*") }
                                    .onFailure {
                                        fileUploadCallback?.onReceiveValue(null)
                                        fileUploadCallback = null
                                    }
                                return true
                            }
                        }

                        loadUrl(fbTabs.first().second)
                        webViewRef = this
                    }
                },
                update = { webViewRef = it },
            )

            if (hasError) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(cs.background)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Unable to reach Facebook", style = MaterialTheme.typography.headlineSmall, color = cs.onBackground)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Check your Wi-Fi or 4G connection and tap retry to continue in built-in Facebook mode.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extras.subtleText,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    MetroPrimaryButton(
                        text = "retry",
                        accentColor = hubColor,
                        onClick = {
                            hasError = false
                            webViewRef?.loadUrl(currentUrl)
                        },
                    )
                }
            }
        }

        if (showNavBar) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(extras.appBarBg)
                    .height(48.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier.size(48.dp).clickable(enabled = canGoBack) { webViewRef?.goBack() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Facebook back", tint = if (canGoBack) cs.onBackground else extras.subtleText.copy(alpha = 0.4f), modifier = Modifier.size(18.dp))
                }
                Text(
                    text = "forgot?",
                    style = MaterialTheme.typography.labelSmall,
                    color = hubColor,
                    modifier = Modifier.clickable { openFbUrl("https://m.facebook.com/login/identify/", 1) }.padding(horizontal = 10.dp, vertical = 12.dp),
                )
                Text(
                    text = "built-in · ${currentUrl.removePrefix("https://").substringBefore("/")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier.size(48.dp).clickable(enabled = canGoForward) { webViewRef?.goForward() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Facebook forward", tint = if (canGoForward) cs.onBackground else extras.subtleText.copy(alpha = 0.4f), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun YouTubeHubScreen(
    hubColor: Color = BrandYouTubeRed,
    showNavBar: Boolean = true,
    showBatteryPercent: Boolean = false,
    onMediaChromeHiddenChanged: (Boolean) -> Unit = {},
    onOpenHubSettings: () -> Unit = {},
    onBack: () -> Unit,
) {
    DedicatedWebHubScreen(
        title = "youtube",
        homeUrl = "https://m.youtube.com",
        brandColor = hubColor,
        showNavBar = showNavBar,
        showBatteryPercent = showBatteryPercent,
        enableVideoTools = true,
        onMediaChromeHiddenChanged = onMediaChromeHiddenChanged,
        onOpenHubSettings = onOpenHubSettings,
        onBack = onBack,
    )
}
