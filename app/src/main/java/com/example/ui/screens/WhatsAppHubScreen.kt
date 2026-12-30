package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.data.SystemActionsHelper
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.contentColorFor
import com.example.ui.theme.LocalMetroExtras

private const val WA_DESKTOP_UA =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
private const val WA_MOBILE_UA =
    "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

private const val WA_WEB_URL = "https://web.whatsapp.com/"

/**
 * Built-in WhatsApp hub powered by official HTTPS WhatsApp Web inside Metro Phone.
 * Defaults to Desktop Chrome User-Agent so QR code and phone-number linking login work directly,
 * with quick chat launcher, persistent cookie session, file/photo upload, and voice-note mic access.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WhatsAppHubScreen(
    hubColor: Color,
    showNavBar: Boolean = true,
    defaultDesktopMode: Boolean = true,
    showBatteryPercent: Boolean = false,
    onOpenHubSettings: () -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current

    var useDesktopUa by remember { mutableStateOf(defaultDesktopMode) }
    var currentUrl by remember { mutableStateOf(WA_WEB_URL) }
    var progress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var hasError by remember { mutableStateOf(false) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    var showNewChatDialog by remember { mutableStateOf(false) }
    var chatPhone by remember { mutableStateOf("") }
    var chatMessage by remember { mutableStateOf("") }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    var fileUploadCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var pendingWebPermRequest by remember { mutableStateOf<PermissionRequest?>(null) }

    val fileChooserLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents(),
    ) { uris ->
        fileUploadCallback?.onReceiveValue(if (uris.isNullOrEmpty()) null else uris.toTypedArray())
        fileUploadCallback = null
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val req = pendingWebPermRequest
        pendingWebPermRequest = null
        if (granted && req != null) {
            runCatching { req.grant(req.resources) }
        } else {
            runCatching { req?.deny() }
            statusNotice = "Microphone permission denied — voice notes disabled."
        }
    }

    fun loadWaUrl(url: String) {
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
            runCatching { CookieManager.getInstance().flush() }
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "whatsapp · built-in",
            onBack = onBack,
            accentOverride = hubColor,
            showBatteryPercent = showBatteryPercent,
            onOpenHubSettings = onOpenHubSettings,
            trailing = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable {
                            hasError = false
                            webViewRef?.reload()
                        }
                        .semantics { contentDescription = "Refresh WhatsApp" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(20.dp))
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { SystemActionsHelper.openExternalUrl(context, currentUrl) }
                        .semantics { contentDescription = "Open WhatsApp externally" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(18.dp))
                }
            },
        )

        // Login & quick action bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(extras.appBarBg)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WaActionChip(
                icon = Icons.Default.QrCode2,
                label = "Log in / QR",
                accent = hubColor,
                highlighted = true,
                onClick = {
                    if (!useDesktopUa) {
                        useDesktopUa = true
                        webViewRef?.settings?.userAgentString = WA_DESKTOP_UA
                    }
                    loadWaUrl(WA_WEB_URL)
                    statusNotice = "Sign in using QR code or 'Link with phone number' on screen."
                },
                testTag = "whatsapp_login_button",
            )
            WaActionChip(
                icon = Icons.Default.AddComment,
                label = "New chat",
                accent = hubColor,
                onClick = { showNewChatDialog = true },
                testTag = "whatsapp_new_chat_button",
            )
            WaActionChip(
                icon = if (useDesktopUa) Icons.Default.DesktopWindows else Icons.Default.PhoneAndroid,
                label = if (useDesktopUa) "Desktop" else "Mobile",
                accent = hubColor,
                onClick = {
                    useDesktopUa = !useDesktopUa
                    webViewRef?.settings?.userAgentString = if (useDesktopUa) WA_DESKTOP_UA else WA_MOBILE_UA
                    webViewRef?.reload()
                    statusNotice = if (useDesktopUa) "Desktop mode active (recommended for WhatsApp Web)." else "Mobile mode active."
                },
            )
            WaActionChip(
                icon = Icons.AutoMirrored.Filled.Logout,
                label = "Reset session",
                accent = hubColor,
                onClick = {
                    runCatching {
                        val cm = CookieManager.getInstance()
                        cm.removeAllCookies { cm.flush() }
                        webViewRef?.clearCache(true)
                        webViewRef?.clearHistory()
                    }
                    loadWaUrl(WA_WEB_URL)
                    statusNotice = "Session cleared. You can log in to another account."
                },
            )
        }

        if (!statusNotice.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(hubColor.copy(alpha = 0.16f))
                    .border(0.5.dp, hubColor)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = statusNotice.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onBackground,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "OK",
                    style = MaterialTheme.typography.labelMedium,
                    color = hubColor,
                    modifier = Modifier.clickable { statusNotice = null }.padding(horizontal = 10.dp, vertical = 6.dp),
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
                        val cm = CookieManager.getInstance()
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
                            userAgentString = if (useDesktopUa) WA_DESKTOP_UA else WA_MOBILE_UA
                        }

                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val uri = request?.url ?: return false
                                val scheme = uri.scheme?.lowercase().orEmpty()
                                return !(scheme == "http" || scheme == "https")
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
                                runCatching { CookieManager.getInstance().flush() }
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?,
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
                                filePathCallback: ValueCallback<Array<Uri>>?,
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

                            override fun onPermissionRequest(request: PermissionRequest?) {
                                if (request == null) return
                                val needsAudio = request.resources.contains(PermissionRequest.RESOURCE_AUDIO_CAPTURE)
                                if (needsAudio && ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                                    pendingWebPermRequest = request
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else {
                                    runCatching { request.grant(request.resources) }
                                }
                            }
                        }

                        loadUrl(WA_WEB_URL)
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
                    Text("Unable to load WhatsApp Web", style = MaterialTheme.typography.headlineSmall, color = cs.onBackground)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Check your internet connection and tap retry. Keep Desktop mode on so WhatsApp Web stays unlocked inside the launcher.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extras.subtleText,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    MetroPrimaryButton(
                        text = "retry",
                        accentColor = hubColor,
                        onClick = { loadWaUrl(currentUrl) },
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
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "WhatsApp back",
                        tint = if (canGoBack) cs.onBackground else extras.subtleText.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp),
                    )
                }
                Text(
                    text = "official HTTPS · ${if (useDesktopUa) "desktop web" else "mobile web"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.subtleText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier.size(48.dp).clickable(enabled = canGoForward) { webViewRef?.goForward() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "WhatsApp forward",
                        tint = if (canGoForward) cs.onBackground else extras.subtleText.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }

    if (showNewChatDialog) {
        AlertDialog(
            onDismissRequest = { showNewChatDialog = false },
            containerColor = cs.surfaceVariant,
            title = { Text("Start WhatsApp chat", style = MaterialTheme.typography.headlineSmall, color = cs.onBackground) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = chatPhone,
                        onValueChange = { chatPhone = it },
                        label = { Text("Phone with country code (e.g. 2348012345678)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = chatMessage,
                        onValueChange = { chatMessage = it },
                        label = { Text("Optional message") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val digits = chatPhone.filter(Char::isDigit)
                        if (digits.isNotEmpty()) {
                            val encodedMsg = Uri.encode(chatMessage.trim())
                            val target = "https://web.whatsapp.com/send?phone=$digits" +
                                if (encodedMsg.isNotEmpty()) "&text=$encodedMsg" else ""
                            showNewChatDialog = false
                            loadWaUrl(target)
                        }
                    },
                ) {
                    Text("OPEN CHAT", color = hubColor)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewChatDialog = false }) {
                    Text("CANCEL", color = extras.subtleText)
                }
            },
        )
    }
}

@Composable
private fun WaActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    highlighted: Boolean = false,
    testTag: String = "",
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val bg = if (highlighted) accent else cs.surfaceVariant
    val fg = if (highlighted) contentColorFor(accent) else cs.onBackground
    Row(
        modifier = Modifier
            .height(48.dp)
            .background(bg)
            .border(1.dp, if (highlighted) accent else extras.borderColor)
            .clickable(onClick = onClick)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = fg, maxLines = 1)
    }
}
