package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.MediaCatalog
import com.example.data.SystemActionsHelper
import com.example.data.TvChannelItem
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.MetroSectionHeading
import com.example.ui.components.contentColorFor
import com.example.ui.theme.LocalMetroExtras
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

private fun parseCustomTvChannels(raw: String): List<TvChannelItem> = runCatching {
    val arr = JSONArray(raw)
    buildList {
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                TvChannelItem(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    category = "Custom",
                    streamOrPageUrl = o.optString("url"),
                    isDirectStream = o.optBoolean("direct", true),
                    badge = "USER",
                    description = "Custom HTTPS stream",
                ),
            )
        }
    }
}.getOrDefault(emptyList())

private fun serializeCustomTvChannels(list: List<TvChannelItem>): String {
    val arr = JSONArray()
    list.forEach { ch ->
        arr.put(
            JSONObject()
                .put("id", ch.id)
                .put("name", ch.name)
                .put("url", ch.streamOrPageUrl)
                .put("direct", ch.isDirectStream),
        )
    }
    return arr.toString()
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TvPlayerScreen(
    hubColor: Color,
    customChannelsJson: String,
    showBatteryPercent: Boolean = false,
    onSaveCustomChannelsJson: (String) -> Unit,
    onMediaChromeHiddenChanged: (Boolean) -> Unit = {},
    onOpenHubSettings: () -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val audioManager = remember { context.getSystemService(AudioManager::class.java) }

    var selectedTab by remember { mutableIntStateOf(0) } // 0=channels, 1=add stream
    var selectedCategory by remember { mutableStateOf("All") }
    var activeChannel by remember { mutableStateOf<TvChannelItem?>(null) }
    var customChannels by remember(customChannelsJson) { mutableStateOf(parseCustomTvChannels(customChannelsJson)) }
    var customName by remember { mutableStateOf("") }
    var customUrl by remember { mutableStateOf("") }
    var addError by remember { mutableStateOf<String?>(null) }

    var isFullscreen by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }
    var showAdjustPanel by remember { mutableStateOf(false) }
    var lastTouchMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var pageProgress by remember { mutableIntStateOf(0) }
    var isPageLoading by remember { mutableStateOf(false) }
    var volumeRatio by remember {
        val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
        val cur = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 7
        mutableFloatStateOf((cur / max.toFloat()).coerceIn(0f, 1f))
    }
    var contrastValue by remember { mutableFloatStateOf(1.0f) } // 0.5..1.8
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var customFsView by remember { mutableStateOf<View?>(null) }

    fun markActive() {
        controlsVisible = true
        lastTouchMs = System.currentTimeMillis()
        onMediaChromeHiddenChanged(false)
    }

    fun applyWebContrast(wv: WebView?, value: Float) {
        wv ?: return
        val pct = (value * 100f).toInt()
        wv.evaluateJavascript(
            "(function(){var css='video,html{filter:contrast($pct%) !important;}';var s=document.getElementById('wp1020-contrast');if(!s){s=document.createElement('style');s.id='wp1020-contrast';document.head.appendChild(s);}s.textContent=css;})();",
            null,
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            onMediaChromeHiddenChanged(false)
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    // 2-second auto-fade of ALL bars, icons, and text when watching TV
    LaunchedEffect(activeChannel, controlsVisible, showAdjustPanel, lastTouchMs) {
        if (activeChannel != null && controlsVisible && !showAdjustPanel) {
            delay(2000L)
            if (System.currentTimeMillis() - lastTouchMs >= 1950L) {
                controlsVisible = false
                onMediaChromeHiddenChanged(true)
            }
        }
    }

    BackHandler {
        when {
            customFsView != null -> customFsView = null
            activeChannel != null -> {
                activeChannel = null
                isFullscreen = false
                isLandscape = false
                controlsVisible = true
                onMediaChromeHiddenChanged(false)
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
            else -> onBack()
        }
    }

    val current = activeChannel
    if (current != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTapGestures {
                        if (controlsVisible) {
                            controlsVisible = false
                            showAdjustPanel = false
                            onMediaChromeHiddenChanged(true)
                        } else {
                            markActive()
                        }
                    }
                },
        ) {
            if (customFsView != null) {
                AndroidView(
                    factory = { FrameLayout(it).apply { addView(customFsView, ViewGroup.LayoutParams(-1, -1)) } },
                    modifier = Modifier.fillMaxSize().background(Color.Black),
                )
            } else if (current.isDirectStream) {
                VideoViewContrastBox(
                    uri = Uri.parse(current.streamOrPageUrl),
                    contrast = contrastValue,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                mediaPlaybackRequiresUserGesture = false
                                useWideViewPort = true
                                loadWithOverviewMode = true
                                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                    val scheme = request?.url?.scheme?.lowercase().orEmpty()
                                    return scheme != "http" && scheme != "https"
                                }
                                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                    isPageLoading = true
                                }
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    isPageLoading = false
                                    applyWebContrast(view, contrastValue)
                                }
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    pageProgress = newProgress
                                }
                                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                    customFsView = view
                                }
                                override fun onHideCustomView() {
                                    customFsView = null
                                }
                            }
                            loadUrl(current.streamOrPageUrl)
                            webViewRef = this
                        }
                    },
                    update = {
                        webViewRef = it
                        applyWebContrast(it, contrastValue)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            if (isPageLoading && !current.isDirectStream) {
                LinearProgressIndicator(
                    progress = { pageProgress / 100f },
                    modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().height(3.dp),
                    color = hubColor,
                    trackColor = Color.Black,
                )
            }

            // Subtle contrast simulation overlay for direct VideoView streams
            if (current.isDirectStream && contrastValue != 1.0f) {
                val overlayColor = if (contrastValue < 1.0f) {
                    Color.Gray.copy(alpha = ((1.0f - contrastValue) * 0.55f).coerceIn(0f, 0.45f))
                } else {
                    Color.Black.copy(alpha = ((contrastValue - 1.0f) * 0.25f).coerceIn(0f, 0.28f))
                }
                Box(modifier = Modifier.fillMaxSize().background(overlayColor))
            }

            // Auto-fading top bar (fades after 2 seconds)
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.78f))
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = {
                        activeChannel = null
                        onMediaChromeHiddenChanged(false)
                        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to channels", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(current.name, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${current.badge} · Official feed", style = MaterialTheme.typography.labelSmall, color = hubColor)
                    }
                    IconButton(onClick = { markActive(); showAdjustPanel = !showAdjustPanel }) {
                        Icon(Icons.Default.Tune, contentDescription = "Volume and contrast", tint = if (showAdjustPanel) hubColor else Color.White)
                    }
                    IconButton(onClick = {
                        markActive()
                        isLandscape = !isLandscape
                        activity?.requestedOrientation = if (isLandscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    }) {
                        Icon(Icons.Default.ScreenRotation, contentDescription = "Rotate", tint = Color.White)
                    }
                    IconButton(onClick = { SystemActionsHelper.openExternalUrl(context, current.streamOrPageUrl) }) {
                        Icon(Icons.Default.OpenInNew, contentDescription = "Open externally", tint = Color.White)
                    }
                }
            }

            // Volume + Contrast controls panel
            AnimatedVisibility(
                visible = controlsVisible && showAdjustPanel,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.88f))
                        .border(1.dp, hubColor)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = hubColor)
                        Text("Volume ${(volumeRatio * 100).toInt()}%", color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(96.dp))
                        Slider(
                            value = volumeRatio,
                            onValueChange = { r ->
                                markActive()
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
                        Icon(Icons.Default.Contrast, contentDescription = null, tint = hubColor)
                        Text("Contrast ${(contrastValue * 100).toInt()}%", color = Color.White, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(96.dp))
                        Slider(
                            value = contrastValue,
                            valueRange = 0.5f..1.8f,
                            onValueChange = { c ->
                                markActive()
                                contrastValue = c
                                applyWebContrast(webViewRef, c)
                            },
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = hubColor, activeTrackColor = hubColor),
                        )
                    }
                }
            }
        }
        return
    }

    val allChannels = remember(customChannels) { MediaCatalog.builtInTvChannels + customChannels }
    val shownChannels = remember(allChannels, selectedCategory) {
        if (selectedCategory == "All") allChannels else allChannels.filter { it.category == selectedCategory }
    }

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "live tv",
            tabs = listOf("channels", "add stream"),
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            onBack = onBack,
            accentOverride = hubColor,
            showBatteryPercent = showBatteryPercent,
            onOpenHubSettings = onOpenHubSettings,
        )

        if (selectedTab == 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MediaCatalog.tvCategories.forEach { cat ->
                    val active = cat == selectedCategory
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .background(if (active) hubColor else cs.surfaceVariant)
                            .border(1.dp, if (active) hubColor else extras.borderColor)
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(cat, style = MaterialTheme.typography.labelMedium, color = if (active) contentColorFor(hubColor) else cs.onBackground)
                    }
                }
            }
            Text(
                text = "Plays official free broadcaster live pages & your own legal HTTPS streams. Controls fade automatically after 2 seconds.",
                style = MaterialTheme.typography.bodySmall,
                color = extras.subtleText,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(shownChannels, key = { it.id }) { ch ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                activeChannel = ch
                                markActive()
                            }
                            .testTag("tv_channel_${ch.id}")
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(52.dp).background(hubColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.LiveTv, contentDescription = null, tint = contentColorFor(hubColor), modifier = Modifier.size(22.dp))
                                Text(ch.badge, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = contentColorFor(hubColor))
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ch.name, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                            Text(ch.description.ifBlank { ch.category }, style = MaterialTheme.typography.bodySmall, color = extras.subtleText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        if (ch.category == "Custom") {
                            IconButton(onClick = {
                                val next = customChannels.filterNot { it.id == ch.id }
                                customChannels = next
                                onSaveCustomChannelsJson(serializeCustomTvChannels(next))
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove channel", tint = extras.subtleText)
                            }
                        }
                    }
                    HorizontalDivider(color = extras.borderColor)
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MetroSectionHeading("Add legal HTTPS stream")
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Channel name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = customUrl,
                    onValueChange = { customUrl = it },
                    label = { Text("HTTPS URL (.m3u8, .mp4, or live page)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!addError.isNullOrBlank()) {
                    Text(addError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = hubColor)
                }
                MetroPrimaryButton(
                    text = "Save channel",
                    icon = Icons.Default.Add,
                    accentColor = hubColor,
                    onClick = {
                        val n = customName.trim()
                        val u = customUrl.trim()
                        if (n.isBlank() || !u.startsWith("https://")) {
                            addError = "Enter a name and a valid https:// URL."
                        } else {
                            val isDirect = u.contains(".m3u8", ignoreCase = true) || u.endsWith(".mp4", ignoreCase = true)
                            val item = TvChannelItem("custom_${System.currentTimeMillis()}", n, "Custom", u, isDirect, "USER", "Custom HTTPS feed")
                            val next = customChannels + item
                            customChannels = next
                            onSaveCustomChannelsJson(serializeCustomTvChannels(next))
                            customName = ""
                            customUrl = ""
                            addError = null
                            selectedTab = 0
                            selectedCategory = "All"
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun VideoViewContrastBox(
    uri: Uri,
    contrast: Float,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.background(Color.Black)) {
        AndroidView(
            factory = { ctx ->
                VideoView(ctx).apply {
                    setOnPreparedListener { mp ->
                        mp.isLooping = false
                        start()
                    }
                    setVideoURI(uri)
                }
            },
            update = { vv ->
                if (vv.tag != uri.toString()) {
                    vv.tag = uri.toString()
                    vv.setVideoURI(uri)
                }
            },
            modifier = Modifier.fillMaxSize().align(Alignment.Center),
        )
        if (contrast != 1.0f) {
            val alphaOverlay = if (contrast < 1.0f) Color.Gray.copy(alpha = ((1f - contrast) * 0.5f).coerceIn(0f, 0.45f))
            else Color.Black.copy(alpha = ((contrast - 1f) * 0.25f).coerceIn(0f, 0.28f))
            Box(modifier = Modifier.fillMaxSize().background(alphaOverlay))
        }
    }
}
