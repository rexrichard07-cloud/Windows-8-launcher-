package com.example.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.DeviceVideoItem
import com.example.data.MediaLibraryLoader
import com.example.data.SystemActionsHelper
import com.example.ui.components.MetroEmptyState
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.contentColorFor
import com.example.ui.theme.LocalMetroExtras
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private data class SubtitleCue(val startMs: Long, val endMs: Long, val text: String)

private enum class AspectMode(val label: String) {
    FIT("Fit"),
    CROP("Crop"),
    STRETCH("Stretch");
    fun next(): AspectMode = entries[(ordinal + 1) % entries.size]
}

private fun parseSrtOrVtt(raw: String): List<SubtitleCue> {
    val cues = mutableListOf<SubtitleCue>()
    val regex = Regex("""(\d{1,2}:)?(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{1,2}:)?(\d{2}):(\d{2})[,.](\d{3})""")
    fun toMs(h: String?, m: String, s: String, ms: String): Long {
        val hh = h?.removeSuffix(":")?.toLongOrNull() ?: 0L
        return hh * 3600_000L + m.toLong() * 60_000L + s.toLong() * 1000L + ms.toLong()
    }
    val blocks = raw.replace("\r\n", "\n").split("\n\n")
    for (block in blocks) {
        val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val timeIdx = lines.indexOfFirst { regex.containsMatchIn(it) }
        if (timeIdx < 0) continue
        val match = regex.find(lines[timeIdx]) ?: continue
        val g = match.groupValues
        val start = toMs(g[1].ifBlank { null }, g[2], g[3], g[4])
        val end = toMs(g[5].ifBlank { null }, g[6], g[7], g[8])
        val text = lines.drop(timeIdx + 1).joinToString("\n").replace(Regex("<[^>]+>"), "")
        if (text.isNotBlank()) cues.add(SubtitleCue(start, end, text))
    }
    return cues
}

private fun formatDurationMs(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val hrs = totalSec / 3600
    val min = (totalSec % 3600) / 60
    val sec = totalSec % 60
    return if (hrs > 0) String.format(Locale.US, "%d:%02d:%02d", hrs, min, sec)
    else String.format(Locale.US, "%02d:%02d", min, sec)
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
    onMediaChromeHiddenChanged: (Boolean) -> Unit = {},
    onOpenHubSettings: () -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) } // 0=library, 1=player, 2=open/url
    var hasPermission by remember { mutableStateOf(MediaLibraryLoader.hasVideoPermission(context)) }
    var deviceVideos by remember { mutableStateOf<List<DeviceVideoItem>>(emptyList()) }
    var isScanning by remember { mutableStateOf(false) }

    var activeUri by remember { mutableStateOf<Uri?>(null) }
    var activeTitle by remember { mutableStateOf("No video selected") }
    var streamUrlInput by remember { mutableStateOf("") }
    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(defaultMuted) }
    var isLooping by remember { mutableStateOf(defaultLoop) }
    var isFullscreen by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }
    var aspectMode by remember { mutableStateOf(AspectMode.FIT) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var playbackSpeed by remember { mutableFloatStateOf(1f) }
    var positionMs by remember { mutableIntStateOf(0) }
    var durationMs by remember { mutableIntStateOf(0) }
    var controlsVisible by remember { mutableStateOf(true) }
    var showAdjustPanel by remember { mutableStateOf(false) }
    val audioManager = remember { context.getSystemService(AudioManager::class.java) }
    var volumeRatio by remember {
        val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
        val cur = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 8
        mutableFloatStateOf((cur / max.toFloat()).coerceIn(0f, 1f))
    }
    var contrastValue by remember { mutableFloatStateOf(1.0f) }
    var lastInteractionMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var gestureHudText by remember { mutableStateOf<String?>(null) }
    var subtitleCues by remember { mutableStateOf<List<SubtitleCue>>(emptyList()) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    val recentVideos = remember { mutableStateListOf<Pair<String, String>>() }

    fun markActive() {
        controlsVisible = true
        lastInteractionMs = System.currentTimeMillis()
        onMediaChromeHiddenChanged(false)
    }

    fun openVideo(uri: Uri, title: String) {
        activeUri = uri
        activeTitle = title
        selectedTab = 1
        markActive()
        recentVideos.removeAll { it.second == uri.toString() }
        recentVideos.add(0, title to uri.toString())
    }

    fun scanVideos() {
        scope.launch {
            isScanning = true
            deviceVideos = MediaLibraryLoader.loadAllVideos(context)
            isScanning = false
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
        if (granted) scanVideos()
    }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            openVideo(uri, uri.lastPathSegment?.substringAfterLast('/') ?: "Local video")
        }
    }

    val subtitlePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
                subtitleCues = parseSrtOrVtt(text)
                gestureHudText = "Loaded ${subtitleCues.size} subtitle line(s)"
            }
        }
    }

    // Restore orientation and bottom navigation bar on leave
    DisposableEffect(Unit) {
        onDispose {
            onMediaChromeHiddenChanged(false)
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(Unit) {
        if (hasPermission) scanVideos()
    }

    LaunchedEffect(pendingVideoUrl) {
        if (!pendingVideoUrl.isNullOrBlank()) {
            val u = Uri.parse(pendingVideoUrl)
            openVideo(u, u.lastPathSegment ?: "Stream video")
            onConsumePendingVideoUrl()
        }
    }

    // Auto-hide ALL video controls, icons, text & bottom nav bar 2s after playing starts
    LaunchedEffect(controlsVisible, isPlaying, showAdjustPanel, lastInteractionMs, selectedTab) {
        if (selectedTab != 1 || !isPlaying) {
            onMediaChromeHiddenChanged(false)
        } else if (controlsVisible && !showAdjustPanel) {
            delay(2000L)
            if (System.currentTimeMillis() - lastInteractionMs >= 1950L && isPlaying) {
                controlsVisible = false
                onMediaChromeHiddenChanged(true)
            }
        }
    }

    // Poll playback position
    LaunchedEffect(selectedTab, activeUri) {
        while (true) {
            val vv = videoViewRef
            if (vv != null && selectedTab == 1) {
                runCatching {
                    isPlaying = vv.isPlaying
                    positionMs = vv.currentPosition
                    if (vv.duration > 0) durationMs = vv.duration
                }
            }
            delay(350L)
        }
    }

    // Clear transient HUD text
    LaunchedEffect(gestureHudText) {
        if (gestureHudText != null) {
            delay(1200L)
            gestureHudText = null
        }
    }

    BackHandler {
        if (isFullscreen) {
            isFullscreen = false
            isLandscape = false
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        } else {
            onBack()
        }
    }

    val activeSubtitle = remember(subtitleCues, positionMs) {
        val pos = positionMs.toLong()
        subtitleCues.firstOrNull { pos in it.startMs..it.endMs }?.text
    }

    Column(modifier = Modifier.fillMaxSize().background(if (isFullscreen || (selectedTab == 1 && activeUri != null && !controlsVisible)) Color.Black else cs.background)) {
        if (!isFullscreen && !(selectedTab == 1 && activeUri != null && !controlsVisible)) {
            MetroHubHeader(
                appTitle = "video",
                tabs = listOf("library", "player", "open / url"),
                selectedTab = selectedTab,
                onTabSelected = {
                    selectedTab = it
                    markActive()
                },
                onBack = onBack,
                accentOverride = hubColor,
                showBatteryPercent = showBatteryPercent,
                onOpenHubSettings = onOpenHubSettings,
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Device videos (${deviceVideos.size})", style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                            Row {
                                IconButton(onClick = { scanVideos() }) { Icon(Icons.Default.Refresh, contentDescription = "Rescan", tint = hubColor) }
                                IconButton(onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }) {
                                    Icon(Icons.Default.FolderOpen, contentDescription = "Pick video", tint = cs.onBackground)
                                }
                            }
                        }
                        if (!hasPermission) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetroEmptyState(icon = Icons.Default.VideoLibrary, title = "Video permission needed", subtitle = "Allow video access to automatically scan all videos stored on your phone.")
                                MetroPrimaryButton(text = "Scan device videos", onClick = { permLauncher.launch(MediaLibraryLoader.videoPermission()) })
                            }
                        } else if (isScanning) {
                            MetroEmptyState(icon = Icons.Default.VideoLibrary, title = "Scanning...", subtitle = "Reading device videos.")
                        } else if (deviceVideos.isEmpty()) {
                            MetroEmptyState(icon = Icons.Default.VideoLibrary, title = "No videos found", subtitle = "Tap the folder icon to choose a video or open a stream URL.")
                        } else {
                            LazyColumn(modifier = Modifier.weight(1f)) {
                                items(deviceVideos, key = { it.id }) { item ->
                                    val thumb by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = item.id) {
                                        value = MediaLibraryLoader.loadVideoThumbnail(context, item)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable { openVideo(item.contentUri, item.title) }.padding(horizontal = 16.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(modifier = Modifier.width(104.dp).height(60.dp).background(Color.Black), contentAlignment = Alignment.Center) {
                                            if (thumb != null) {
                                                Image(bitmap = thumb!!.asImageBitmap(), contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                            } else {
                                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(item.title, style = MaterialTheme.typography.titleSmall, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                "${formatDurationMs(item.durationMs.toInt())} · ${SystemActionsHelper.formatBytes(item.sizeBytes)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = extras.subtleText,
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = extras.borderColor)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    val uri = activeUri
                    if (uri == null) {
                        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            MetroEmptyState(icon = Icons.Default.VideoLibrary, title = "No video open", subtitle = "Pick a video from Library or paste a direct HTTPS video URL.")
                            MetroPrimaryButton(
                                text = "Choose video file",
                                icon = Icons.Default.FolderOpen,
                                onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                            )
                        }
                    } else {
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
                                }
                                .pointerInput(Unit) {
                                    detectTransformGestures { _, _, zoom, _ ->
                                        if (zoom != 1f) {
                                            zoomScale = (zoomScale * zoom).coerceIn(1f, 3f)
                                            gestureHudText = String.format(Locale.US, "Zoom %.1fx", zoomScale)
                                        }
                                    }
                                }
                                .pointerInput(Unit) {
                                    var isLeft = true
                                    detectVerticalDragGestures(
                                        onDragStart = { offset -> isLeft = offset.x < size.width / 2f },
                                        onVerticalDrag = { _, dragAmount ->
                                            val delta = -dragAmount / 600f
                                            if (isLeft) {
                                                val w = activity?.window
                                                if (w != null) {
                                                    val lp = w.attributes
                                                    val base = if (lp.screenBrightness < 0f) 0.5f else lp.screenBrightness
                                                    val next = (base + delta).coerceIn(0.05f, 1f)
                                                    lp.screenBrightness = next
                                                    w.attributes = lp
                                                    gestureHudText = "Brightness ${(next * 100).toInt()}%"
                                                }
                                            } else {
                                                val am = context.getSystemService(AudioManager::class.java)
                                                if (am != null) {
                                                    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                                    val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC) / max.toFloat()
                                                    val next = (cur + delta).coerceIn(0f, 1f)
                                                    am.setStreamVolume(AudioManager.STREAM_MUSIC, (next * max).toInt(), 0)
                                                    gestureHudText = "Volume ${(next * 100).toInt()}%"
                                                }
                                            }
                                        },
                                    )
                                },
                        ) {
                            val aspectModifier = when (aspectMode) {
                                AspectMode.FIT -> Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                                AspectMode.CROP -> Modifier.fillMaxSize()
                                AspectMode.STRETCH -> Modifier.fillMaxSize()
                            }

                            AndroidView(
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        videoViewRef = this
                                        setOnPreparedListener { mp ->
                                            mediaPlayerRef = mp
                                            mp.isLooping = isLooping
                                            val vol = if (isMuted) 0f else 1f
                                            mp.setVolume(vol, vol)
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                                runCatching { mp.playbackParams = mp.playbackParams.setSpeed(playbackSpeed) }
                                            }
                                            if (autoPlay) start()
                                        }
                                        setVideoURI(uri)
                                    }
                                },
                                update = { vv ->
                                    if (vv.tag != uri.toString()) {
                                        vv.tag = uri.toString()
                                        vv.setVideoURI(uri)
                                    }
                                    mediaPlayerRef?.isLooping = isLooping
                                    val vol = if (isMuted) 0f else 1f
                                    mediaPlayerRef?.setVolume(vol, vol)
                                },
                                modifier = aspectModifier
                                    .align(Alignment.Center)
                                    .graphicsLayer(
                                        scaleX = if (aspectMode == AspectMode.CROP) zoomScale * 1.25f else zoomScale,
                                        scaleY = if (aspectMode == AspectMode.CROP) zoomScale * 1.25f else zoomScale,
                                    ),
                            )

                            // Visual contrast filter layer
                            if (contrastValue != 1.0f) {
                                val overlay = if (contrastValue < 1.0f) {
                                    Color.Gray.copy(alpha = ((1.0f - contrastValue) * 0.52f).coerceIn(0f, 0.45f))
                                } else {
                                    Color.Black.copy(alpha = ((contrastValue - 1.0f) * 0.25f).coerceIn(0f, 0.28f))
                                }
                                Box(modifier = Modifier.fillMaxSize().background(overlay))
                            }

                            // Subtitle overlay
                            activeSubtitle?.let { line ->
                                Text(
                                    text = line,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = if (controlsVisible) 130.dp else 28.dp, start = 20.dp, end = 20.dp)
                                        .background(Color.Black.copy(alpha = 0.72f))
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }

                            // Transient brightness / volume / zoom HUD
                            gestureHudText?.let { hud ->
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .background(Color.Black.copy(alpha = 0.8f))
                                        .border(1.dp, hubColor)
                                        .padding(horizontal = 18.dp, vertical = 10.dp),
                                ) {
                                    Text(hud, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                }
                            }

                            // Auto-hiding controls overlay
                            androidx.compose.animation.AnimatedVisibility(
                                visible = controlsVisible,
                                enter = fadeIn(),
                                exit = fadeOut(),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .fillMaxWidth()
                                            .background(Color.Black.copy(alpha = 0.65f))
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(activeTitle, color = Color.White, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        Row {
                                            IconButton(onClick = { markActive(); showAdjustPanel = !showAdjustPanel }) {
                                                Icon(Icons.Default.Tune, contentDescription = "Volume and contrast", tint = if (showAdjustPanel) hubColor else Color.White)
                                            }
                                            IconButton(onClick = { markActive(); subtitlePicker.launch(arrayOf("*/*")) }) {
                                                Icon(Icons.Default.Subtitles, contentDescription = "Load subtitles", tint = if (subtitleCues.isNotEmpty()) hubColor else Color.White)
                                            }
                                            IconButton(onClick = { markActive(); aspectMode = aspectMode.next(); gestureHudText = aspectMode.label }) {
                                                Icon(Icons.Default.AspectRatio, contentDescription = "Aspect ratio", tint = Color.White)
                                            }
                                            IconButton(
                                                onClick = {
                                                    markActive()
                                                    isLandscape = !isLandscape
                                                    activity?.requestedOrientation = if (isLandscape) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                                },
                                            ) {
                                                Icon(Icons.Default.ScreenRotation, contentDescription = "Rotate screen", tint = Color.White)
                                            }
                                        }
                                    }

                                    Column(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .background(Color.Black.copy(alpha = 0.78f))
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                    ) {
                                        if (showAdjustPanel) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = hubColor, modifier = Modifier.size(18.dp))
                                                Text("Vol ${(volumeRatio * 100).toInt()}%", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(64.dp))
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
                                                Icon(Icons.Default.Contrast, contentDescription = null, tint = hubColor, modifier = Modifier.size(18.dp))
                                                Text("Con ${(contrastValue * 100).toInt()}%", color = Color.White, style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(64.dp))
                                                Slider(
                                                    value = contrastValue,
                                                    valueRange = 0.5f..1.8f,
                                                    onValueChange = { c ->
                                                        markActive()
                                                        contrastValue = c
                                                    },
                                                    modifier = Modifier.weight(1f),
                                                    colors = SliderDefaults.colors(thumbColor = hubColor, activeTrackColor = hubColor),
                                                )
                                            }
                                        }
                                        Slider(
                                            value = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f,
                                            onValueChange = { ratio ->
                                                markActive()
                                                if (durationMs > 0) videoViewRef?.seekTo((ratio * durationMs).toInt())
                                            },
                                            colors = SliderDefaults.colors(thumbColor = hubColor, activeTrackColor = hubColor),
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text("${formatDurationMs(positionMs)} / ${formatDurationMs(durationMs)}", color = Color.White, style = MaterialTheme.typography.labelSmall)
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(onClick = { markActive(); videoViewRef?.seekTo((positionMs - 10_000).coerceAtLeast(0)) }) {
                                                    Icon(Icons.Default.Replay10, contentDescription = "Back 10s", tint = Color.White)
                                                }
                                                IconButton(
                                                    onClick = {
                                                        markActive()
                                                        val vv = videoViewRef
                                                        if (vv != null) {
                                                            if (vv.isPlaying) { vv.pause(); isPlaying = false } else { vv.start(); isPlaying = true }
                                                        }
                                                    },
                                                    modifier = Modifier.testTag("video_play_pause_btn"),
                                                ) {
                                                    Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Play/Pause", tint = hubColor, modifier = Modifier.size(32.dp))
                                                }
                                                IconButton(onClick = { markActive(); videoViewRef?.seekTo((positionMs + 10_000).coerceAtMost(durationMs)) }) {
                                                    Icon(Icons.Default.Forward10, contentDescription = "Forward 10s", tint = Color.White)
                                                }
                                                IconButton(onClick = { markActive(); isMuted = !isMuted }) {
                                                    Icon(if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Mute", tint = Color.White)
                                                }
                                                IconButton(onClick = { markActive(); isLooping = !isLooping }) {
                                                    Icon(Icons.Default.Repeat, contentDescription = "Loop", tint = if (isLooping) hubColor else Color.White)
                                                }
                                                IconButton(onClick = { markActive(); isFullscreen = !isFullscreen }) {
                                                    Icon(if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen, contentDescription = "Fullscreen", tint = Color.White)
                                                }
                                            }
                                            Text(
                                                "${playbackSpeed}x",
                                                color = hubColor,
                                                style = MaterialTheme.typography.labelLarge,
                                                modifier = Modifier
                                                    .clickable {
                                                        markActive()
                                                        val speeds = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
                                                        playbackSpeed = speeds[(speeds.indexOf(playbackSpeed) + 1) % speeds.size]
                                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                                            runCatching {
                                                                mediaPlayerRef?.playbackParams = mediaPlayerRef!!.playbackParams.setSpeed(playbackSpeed)
                                                            }
                                                        }
                                                    }
                                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedTextField(
                            value = streamUrlInput,
                            onValueChange = { streamUrlInput = it },
                            label = { Text("Direct HTTPS video URL (.mp4, .m3u8)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        MetroPrimaryButton(
                            text = "Play stream URL",
                            icon = Icons.Default.PlayArrow,
                            onClick = {
                                val u = streamUrlInput.trim()
                                if (u.startsWith("https://")) openVideo(Uri.parse(u), u.substringAfterLast('/'))
                            },
                        )
                        MetroPrimaryButton(
                            text = "Pick local video file",
                            icon = Icons.Default.FolderOpen,
                            onClick = { videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) },
                        )
                        if (recentVideos.isNotEmpty()) {
                            Text("Recent", style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                            recentVideos.forEach { (title, url) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { openVideo(Uri.parse(url), title) }.padding(vertical = 8.dp),
                                ) {
                                    Text(title, style = MaterialTheme.typography.bodyMedium, color = hubColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
