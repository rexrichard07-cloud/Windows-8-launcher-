package com.example.ui.screens

import android.graphics.Bitmap
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.DeviceVideoItem
import com.example.data.MediaLibraryLoader
import com.example.data.SystemActionsHelper
import com.example.ui.components.MetroEmptyState
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.MetroSectionHeading
import com.example.ui.components.contentColorFor
import com.example.ui.theme.LocalMetroExtras
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

data class RecentVideoItem(
    val title: String,
    val uriString: String,
    val isStream: Boolean,
)

private fun formatDurationMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val hrs = totalSec / 3600
    val min = (totalSec % 3600) / 60
    val sec = totalSec % 60
    return if (hrs > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hrs, min, sec)
    } else {
        String.format(Locale.US, "%02d:%02d", min, sec)
    }
}

private fun labelForVideoUri(uri: Uri): String {
    val segment = uri.lastPathSegment.orEmpty().substringAfterLast('/')
    return if (segment.isNotBlank()) Uri.decode(segment) else uri.host ?: "Selected video"
}

@Composable
fun VideoPlayerScreen(
    hubColor: Color,
    autoPlay: Boolean = true,
    defaultLoop: Boolean = false,
    defaultMuted: Boolean = false,
    showBatteryPercent: Boolean = false,
    pendingVideoUrl: String? = null,
    onConsumePendingVideoUrl: () -> Unit = {},
    onOpenHubSettings: () -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) } // 0=library, 1=player, 2=open / url, 3=recent
    var activeUri by remember { mutableStateOf<Uri?>(null) }
    var activeTitle by remember { mutableStateOf("") }
    var urlInput by remember { mutableStateOf("") }
    var isFullscreen by remember { mutableStateOf(false) }

    var hasVideoPermission by remember { mutableStateOf(MediaLibraryLoader.hasVideoPermission(context)) }
    var permissionRequestedOnce by remember { mutableStateOf(false) }
    var deviceVideos by remember { mutableStateOf<List<DeviceVideoItem>>(emptyList()) }
    var isScanning by remember { mutableStateOf(false) }

    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var isLooping by remember { mutableStateOf(defaultLoop) }
    var isMuted by remember { mutableStateOf(defaultMuted) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var positionMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val recentVideos = remember { mutableStateListOf<RecentVideoItem>() }

    fun scanVideos() {
        scope.launch {
            isScanning = true
            deviceVideos = MediaLibraryLoader.loadAllVideos(context)
            isScanning = false
        }
    }

    fun loadVideo(uri: Uri, title: String, isStream: Boolean) {
        activeUri = uri
        activeTitle = title
        errorMessage = null
        positionMs = 0
        durationMs = 0
        selectedTab = 1
        val uriStr = uri.toString()
        recentVideos.removeAll { it.uriString == uriStr }
        recentVideos.add(0, RecentVideoItem(title, uriStr, isStream))
    }

    val videoPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasVideoPermission = granted
        permissionRequestedOnce = true
        if (granted) scanVideos()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            loadVideo(uri, labelForVideoUri(uri), false)
        }
    }

    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            loadVideo(uri, labelForVideoUri(uri), false)
        }
    }

    LaunchedEffect(Unit) {
        hasVideoPermission = MediaLibraryLoader.hasVideoPermission(context)
        if (hasVideoPermission) {
            scanVideos()
        } else if (!permissionRequestedOnce) {
            permissionRequestedOnce = true
            videoPermissionLauncher.launch(MediaLibraryLoader.videoPermission())
        }
    }

    LaunchedEffect(pendingVideoUrl) {
        val raw = pendingVideoUrl?.trim().orEmpty()
        if (raw.isNotBlank()) {
            val uri = Uri.parse(raw)
            loadVideo(uri, labelForVideoUri(uri), true)
            urlInput = raw
            onConsumePendingVideoUrl()
        }
    }

    LaunchedEffect(isLooping, mediaPlayerRef) {
        runCatching { mediaPlayerRef?.isLooping = isLooping }
    }

    LaunchedEffect(isMuted, mediaPlayerRef) {
        val vol = if (isMuted) 0f else 1f
        runCatching { mediaPlayerRef?.setVolume(vol, vol) }
    }

    LaunchedEffect(playbackSpeed, mediaPlayerRef) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                mediaPlayerRef?.let { mp ->
                    mp.playbackParams = mp.playbackParams.setSpeed(playbackSpeed)
                }
            }
        }
    }

    LaunchedEffect(videoViewRef, activeUri) {
        while (activeUri != null) {
            val vv = videoViewRef
            if (vv != null) {
                runCatching {
                    isPlaying = vv.isPlaying
                    if (vv.duration > 0) durationMs = vv.duration
                    positionMs = vv.currentPosition.coerceAtLeast(0)
                }
            }
            delay(350)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
            videoViewRef = null
            mediaPlayerRef = null
        }
    }

    BackHandler {
        when {
            isFullscreen -> isFullscreen = false
            selectedTab != 0 -> selectedTab = 0
            else -> onBack()
        }
    }

    if (isFullscreen && activeUri != null) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    VideoView(ctx).apply {
                        val mc = MediaController(ctx)
                        mc.setAnchorView(this)
                        setMediaController(mc)
                        setVideoURI(activeUri)
                        setOnPreparedListener { mp ->
                            mp.isLooping = isLooping
                            val vol = if (isMuted) 0f else 1f
                            mp.setVolume(vol, vol)
                            seekTo(positionMs)
                            start()
                        }
                    }
                },
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(48.dp)
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable { isFullscreen = false }
                    .semantics { contentDescription = "Exit fullscreen" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.FullscreenExit, contentDescription = null, tint = Color.White)
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "video",
            tabs = listOf("library", "player", "open / url", "recent"),
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            onBack = onBack,
            accentOverride = hubColor,
            showBatteryPercent = showBatteryPercent,
            onOpenHubSettings = onOpenHubSettings,
            trailing = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable {
                            if (MediaLibraryLoader.hasVideoPermission(context)) {
                                hasVideoPermission = true
                                scanVideos()
                            } else {
                                videoPermissionLauncher.launch(MediaLibraryLoader.videoPermission())
                            }
                        }
                        .semantics { contentDescription = "Rescan device videos" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(20.dp))
                }
            },
        )

        when (selectedTab) {
            0 -> {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    if (!hasVideoPermission) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp)
                                .border(1.dp, hubColor)
                                .background(cs.surfaceVariant)
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("Read all videos on this phone", style = MaterialTheme.typography.headlineSmall, color = cs.onBackground)
                            Text(
                                "Allow video access so the built-in Video player automatically finds and plays every video stored on your Android phone.",
                                style = MaterialTheme.typography.bodySmall,
                                color = extras.subtleText,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetroPrimaryButton(
                                    text = "allow videos",
                                    accentColor = hubColor,
                                    onClick = { videoPermissionLauncher.launch(MediaLibraryLoader.videoPermission()) },
                                    modifier = Modifier.weight(1f).testTag("video_grant_permission_button"),
                                )
                                MetroPrimaryButton(
                                    text = "pick video",
                                    filled = false,
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                                        )
                                    },
                                    modifier = Modifier.weight(1f).testTag("video_pick_button"),
                                )
                            }
                        }
                    } else if (isScanning) {
                        Text("Scanning phone videos...", style = MaterialTheme.typography.bodyMedium, color = extras.subtleText, modifier = Modifier.padding(16.dp))
                    } else if (deviceVideos.isEmpty()) {
                        MetroEmptyState(
                            icon = Icons.Default.VideoLibrary,
                            title = "No videos found",
                            subtitle = "Videos saved on your device will automatically appear here. You can also stream a link in Open / URL.",
                        )
                    } else {
                        MetroSectionHeading("All videos on phone (${deviceVideos.size})")
                        LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                            items(deviceVideos, key = { it.id }) { item ->
                                DeviceVideoRow(
                                    item = item,
                                    hubColor = hubColor,
                                    onClick = { loadVideo(item.contentUri, item.title, false) },
                                )
                                HorizontalDivider(color = extras.borderColor)
                            }
                        }
                    }
                }
            }

            1 -> {
                if (activeUri == null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MetroEmptyState(
                            icon = Icons.Default.VideoLibrary,
                            title = "Built-in video player",
                            subtitle = "Select a video from your device library or paste a direct stream link to watch right here.",
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MetroPrimaryButton(
                                text = "device videos",
                                accentColor = hubColor,
                                onClick = { selectedTab = 0 },
                                modifier = Modifier.weight(1f),
                            )
                            MetroPrimaryButton(
                                text = "stream url",
                                accentColor = cs.surfaceVariant,
                                onClick = { selectedTab = 2 },
                                modifier = Modifier.weight(1f).testTag("video_open_url_tab"),
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = activeTitle.ifBlank { "Now playing" },
                                style = MaterialTheme.typography.titleMedium,
                                color = cs.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable {
                                        runCatching { videoViewRef?.stopPlayback() }
                                        activeUri = null
                                        isPlaying = false
                                    }
                                    .semantics { contentDescription = "Close video" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, tint = extras.subtleText)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .background(Color.Black)
                                .border(1.dp, extras.borderColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        setOnPreparedListener { mp ->
                                            mediaPlayerRef = mp
                                            mp.isLooping = isLooping
                                            val vol = if (isMuted) 0f else 1f
                                            mp.setVolume(vol, vol)
                                            durationMs = mp.duration.coerceAtLeast(0)
                                            errorMessage = null
                                            if (autoPlay) {
                                                start()
                                                isPlaying = true
                                            }
                                        }
                                        setOnCompletionListener {
                                            if (!isLooping) isPlaying = false
                                        }
                                        setOnErrorListener { _, what, extra ->
                                            errorMessage = "Playback failed (code $what/$extra). Try a direct .mp4 or .webm link."
                                            isPlaying = false
                                            true
                                        }
                                        setVideoURI(activeUri)
                                        tag = activeUri.toString()
                                        videoViewRef = this
                                    }
                                },
                                update = { view ->
                                    videoViewRef = view
                                    val targetStr = activeUri.toString()
                                    if (view.tag != targetStr) {
                                        view.stopPlayback()
                                        view.tag = targetStr
                                        view.setVideoURI(activeUri)
                                    }
                                },
                            )
                        }

                        if (!errorMessage.isNullOrBlank()) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val maxRange = durationMs.coerceAtLeast(1).toFloat()
                        Slider(
                            value = positionMs.coerceIn(0, maxRange.toInt()).toFloat(),
                            onValueChange = { target ->
                                positionMs = target.toInt()
                                runCatching { videoViewRef?.seekTo(positionMs) }
                            },
                            valueRange = 0f..maxRange,
                            colors = SliderDefaults.colors(
                                thumbColor = hubColor,
                                activeTrackColor = hubColor,
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("video_scrubber"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(formatDurationMs(positionMs), style = MaterialTheme.typography.labelSmall, color = extras.subtleText)
                            Text(formatDurationMs(durationMs), style = MaterialTheme.typography.labelSmall, color = extras.subtleText)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(cs.surfaceVariant)
                                    .clickable {
                                        val next = (positionMs - 10_000).coerceAtLeast(0)
                                        videoViewRef?.seekTo(next)
                                        positionMs = next
                                    }
                                    .semantics { contentDescription = "Rewind 10 seconds" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Default.Replay10, contentDescription = null, tint = cs.onBackground)
                            }
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .background(hubColor)
                                    .clickable {
                                        val vv = videoViewRef ?: return@clickable
                                        if (vv.isPlaying) {
                                            vv.pause()
                                            isPlaying = false
                                        } else {
                                            vv.start()
                                            isPlaying = true
                                        }
                                    }
                                    .testTag("video_play_pause")
                                    .semantics { contentDescription = if (isPlaying) "Pause" else "Play" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = contentColorFor(hubColor),
                                    modifier = Modifier.size(32.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(cs.surfaceVariant)
                                    .clickable {
                                        val limit = durationMs.coerceAtLeast(positionMs + 10_000)
                                        val next = (positionMs + 10_000).coerceAtMost(limit)
                                        videoViewRef?.seekTo(next)
                                        positionMs = next
                                    }
                                    .semantics { contentDescription = "Forward 10 seconds" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Default.Forward10, contentDescription = null, tint = cs.onBackground)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            VideoActionChip(
                                modifier = Modifier.weight(1f),
                                active = isMuted,
                                accent = hubColor,
                                label = if (isMuted) "Muted" else "Sound",
                                onClick = { isMuted = !isMuted },
                                icon = {
                                    Icon(
                                        if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = null,
                                        tint = if (isMuted) contentColorFor(hubColor) else cs.onBackground,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                            )
                            VideoActionChip(
                                modifier = Modifier.weight(1f),
                                active = isLooping,
                                accent = hubColor,
                                label = "Loop",
                                onClick = { isLooping = !isLooping },
                                icon = {
                                    Icon(
                                        Icons.Default.Repeat,
                                        contentDescription = null,
                                        tint = if (isLooping) contentColorFor(hubColor) else cs.onBackground,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                            )
                            VideoActionChip(
                                modifier = Modifier.weight(1f),
                                active = playbackSpeed != 1f,
                                accent = hubColor,
                                label = "${playbackSpeed}x",
                                onClick = {
                                    val speeds = listOf(0.75f, 1f, 1.25f, 1.5f, 2f)
                                    val nextIdx = (speeds.indexOf(playbackSpeed) + 1) % speeds.size
                                    playbackSpeed = speeds[nextIdx]
                                },
                            )
                            VideoActionChip(
                                modifier = Modifier.weight(1f),
                                active = false,
                                accent = hubColor,
                                label = "Full",
                                onClick = { isFullscreen = true },
                                icon = {
                                    Icon(
                                        Icons.Default.Fullscreen,
                                        contentDescription = null,
                                        tint = cs.onBackground,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                            )
                        }
                    }
                }
            }

            2 -> {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    MetroSectionHeading("Device videos")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetroPrimaryButton(
                            text = "gallery picker",
                            accentColor = hubColor,
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                                )
                            },
                            modifier = Modifier.weight(1f),
                        )
                        MetroPrimaryButton(
                            text = "browse files",
                            accentColor = cs.surfaceVariant,
                            onClick = { documentLauncher.launch(arrayOf("video/*")) },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    MetroSectionHeading("Play video stream URL")
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .background(cs.surfaceVariant)
                            .border(1.5.dp, extras.borderColor)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (urlInput.isEmpty()) {
                            Text(
                                "https://example.com/clip.mp4",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extras.subtleText,
                            )
                        }
                        BasicTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.onBackground),
                            cursorBrush = SolidColor(hubColor),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = {
                                val cleaned = urlInput.trim()
                                if (cleaned.startsWith("http://") || cleaned.startsWith("https://")) {
                                    val uri = Uri.parse(cleaned)
                                    loadVideo(uri, labelForVideoUri(uri), true)
                                }
                            }),
                            modifier = Modifier.fillMaxWidth().testTag("video_url_input"),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    MetroPrimaryButton(
                        text = "play link",
                        accentColor = hubColor,
                        onClick = {
                            val raw = urlInput.trim()
                            if (raw.isNotEmpty()) {
                                val safe = if (raw.startsWith("http://") || raw.startsWith("https://")) raw else "https://$raw"
                                val uri = Uri.parse(safe)
                                loadVideo(uri, labelForVideoUri(uri), true)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("video_play_url_button"),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Supports automatic device video scanning (MediaStore), gallery picker, and direct HTTP/HTTPS video streams (.mp4, .webm, .m3u8).",
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.subtleText,
                    )
                }
            }

            else -> {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        MetroSectionHeading("Recently played")
                        if (recentVideos.isNotEmpty()) {
                            Text(
                                text = "CLEAR",
                                style = MaterialTheme.typography.labelMedium,
                                color = hubColor,
                                modifier = Modifier.clickable { recentVideos.clear() }.padding(12.dp),
                            )
                        }
                    }
                    if (recentVideos.isEmpty()) {
                        MetroEmptyState(
                            icon = Icons.Default.FolderOpen,
                            title = "No recent videos",
                            subtitle = "Videos you open or stream during this session appear here.",
                        )
                    } else {
                        LazyColumn {
                            items(recentVideos, key = { it.uriString }) { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            loadVideo(Uri.parse(item.uriString), item.title, item.isStream)
                                        }
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier.size(44.dp).background(hubColor),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = contentColorFor(hubColor))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(if (item.isStream) "Network stream" else "Device video", style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                                    }
                                }
                                HorizontalDivider(color = extras.borderColor)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceVideoRow(
    item: DeviceVideoItem,
    hubColor: Color,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val thumb by produceState<Bitmap?>(initialValue = null, key1 = item.id) {
        value = MediaLibraryLoader.loadVideoThumbnail(context, item)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(104.dp)
                .height(60.dp)
                .background(cs.surfaceVariant)
                .border(1.dp, extras.borderColor),
            contentAlignment = Alignment.Center,
        ) {
            if (thumb != null) {
                Image(
                    bitmap = thumb!!.asImageBitmap(),
                    contentDescription = "Thumbnail for ${item.title}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = hubColor, modifier = Modifier.size(26.dp))
            }
            if (item.durationMs > 0L) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .background(Color.Black.copy(alpha = 0.78f))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = formatDurationMs(item.durationMs.toInt()),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = cs.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val meta = buildString {
                append(item.folder)
                if (item.width > 0 && item.height > 0) append(" · ${item.width}x${item.height}")
                if (item.sizeBytes > 0L) append(" · ${SystemActionsHelper.formatBytes(item.sizeBytes)}")
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = extras.subtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun VideoActionChip(
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val bg = if (active) accent else cs.surfaceVariant
    val fg = if (active) contentColorFor(accent) else cs.onBackground
    Row(
        modifier = modifier
            .height(48.dp)
            .background(bg)
            .border(1.dp, if (active) accent else extras.borderColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            icon()
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = fg,
            maxLines = 1,
        )
    }
}
