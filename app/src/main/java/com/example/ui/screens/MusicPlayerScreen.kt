package com.example.ui.screens

import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DeviceAudioTrack
import com.example.data.MediaLibraryLoader
import com.example.ui.components.MetroEmptyState
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.MetroSectionHeading
import com.example.ui.components.contentColorFor
import com.example.ui.theme.LocalMetroExtras
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private fun formatTrackTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val min = (totalSec % 3600L) / 60L
    val sec = totalSec % 60L
    return if (hrs > 0L) {
        String.format(Locale.US, "%d:%02d:%02d", hrs, min, sec)
    } else {
        String.format(Locale.US, "%d:%02d", min, sec)
    }
}

@Composable
fun MusicPlayerScreen(
    hubColor: Color,
    autoPlayNext: Boolean = true,
    defaultShuffle: Boolean = false,
    defaultRepeatAll: Boolean = false,
    showBatteryPercent: Boolean = false,
    pendingAudioUri: Uri? = null,
    onConsumePendingAudioUri: () -> Unit = {},
    onOpenHubSettings: () -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(1) } // 0=now playing, 1=songs, 2=artists, 3=albums
    var hasPermission by remember { mutableStateOf(MediaLibraryLoader.hasAudioPermission(context)) }
    var permissionRequestedOnce by remember { mutableStateOf(false) }
    var tracks by remember { mutableStateOf<List<DeviceAudioTrack>>(emptyList()) }
    var isScanning by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    var activeTrack by remember { mutableStateOf<DeviceAudioTrack?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var shuffleEnabled by remember { mutableStateOf(defaultShuffle) }
    var repeatMode by remember { mutableIntStateOf(if (defaultRepeatAll) 1 else 0) } // 0=off, 1=all, 2=one
    var playbackError by remember { mutableStateOf<String?>(null) }

    fun scanLibrary() {
        scope.launch {
            isScanning = true
            tracks = MediaLibraryLoader.loadAllAudio(context)
            isScanning = false
        }
    }

    fun releasePlayer() {
        runCatching {
            mediaPlayerRef?.stop()
            mediaPlayerRef?.release()
        }
        mediaPlayerRef = null
        isPlaying = false
    }

    lateinit var playTrack: (DeviceAudioTrack, Boolean) -> Unit

    fun playNextTrack(autoTriggered: Boolean = false) {
        if (tracks.isEmpty()) return
        val current = activeTrack
        if (autoTriggered && repeatMode == 2 && current != null) {
            playTrack(current, true)
            return
        }
        if (shuffleEnabled && tracks.size > 1) {
            val candidates = tracks.filter { it.id != current?.id }
            playTrack(candidates.random(), true)
            return
        }
        val idx = tracks.indexOfFirst { it.id == current?.id }
        val nextIdx = if (idx < 0) 0 else idx + 1
        if (nextIdx < tracks.size) {
            playTrack(tracks[nextIdx], true)
        } else if (repeatMode == 1 || !autoTriggered) {
            playTrack(tracks.first(), true)
        } else {
            isPlaying = false
        }
    }

    fun playPreviousTrack() {
        if (tracks.isEmpty()) return
        if (positionMs > 4000L) {
            runCatching { mediaPlayerRef?.seekTo(0) }
            positionMs = 0L
            return
        }
        val idx = tracks.indexOfFirst { it.id == activeTrack?.id }
        val prevIdx = if (idx <= 0) tracks.lastIndex else idx - 1
        playTrack(tracks[prevIdx], true)
    }

    playTrack = { track, switchToNowPlaying ->
        releasePlayer()
        activeTrack = track
        playbackError = null
        positionMs = 0L
        durationMs = track.durationMs
        if (switchToNowPlaying) selectedTab = 0

        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                setDataSource(context, track.contentUri)
                setOnPreparedListener { prepared ->
                    durationMs = prepared.duration.toLong().coerceAtLeast(track.durationMs)
                    prepared.start()
                    isPlaying = true
                }
                setOnCompletionListener {
                    if (autoPlayNext || repeatMode != 0) {
                        playNextTrack(autoTriggered = true)
                    } else {
                        isPlaying = false
                        positionMs = durationMs
                    }
                }
                setOnErrorListener { _, _, _ ->
                    playbackError = "Could not play this audio file."
                    isPlaying = false
                    true
                }
                prepareAsync()
            }
            mediaPlayerRef = mp
        }.onFailure {
            playbackError = "Unable to open audio stream."
            isPlaying = false
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
        permissionRequestedOnce = true
        if (granted) scanLibrary()
    }

    val pickAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val label = uri.lastPathSegment?.substringAfterLast('/')?.let { Uri.decode(it) } ?: "Selected audio"
            val externalTrack = DeviceAudioTrack(
                id = -System.currentTimeMillis(),
                title = label,
                artist = "External file",
                album = "Device storage",
                durationMs = 0L,
                sizeBytes = 0L,
                contentUri = uri,
                albumId = -1L,
            )
            playTrack(externalTrack, true)
        }
    }

    LaunchedEffect(Unit) {
        hasPermission = MediaLibraryLoader.hasAudioPermission(context)
        if (hasPermission) {
            scanLibrary()
        } else if (!permissionRequestedOnce) {
            permissionRequestedOnce = true
            audioPermissionLauncher.launch(MediaLibraryLoader.audioPermission())
        }
    }

    LaunchedEffect(pendingAudioUri) {
        val uri = pendingAudioUri ?: return@LaunchedEffect
        val label = uri.lastPathSegment?.substringAfterLast('/')?.let { Uri.decode(it) } ?: "Audio file"
        playTrack(
            DeviceAudioTrack(
                id = -System.currentTimeMillis(),
                title = label,
                artist = "Opened file",
                album = "Device storage",
                durationMs = 0L,
                sizeBytes = 0L,
                contentUri = uri,
                albumId = -1L,
            ),
            true,
        )
        onConsumePendingAudioUri()
    }

    LaunchedEffect(mediaPlayerRef, isPlaying) {
        while (mediaPlayerRef != null && isPlaying) {
            runCatching {
                mediaPlayerRef?.let { mp ->
                    if (mp.isPlaying) {
                        positionMs = mp.currentPosition.toLong().coerceAtLeast(0L)
                        if (mp.duration > 0) durationMs = mp.duration.toLong()
                    }
                }
            }
            delay(350)
        }
    }

    DisposableEffect(Unit) {
        onDispose { releasePlayer() }
    }

    BackHandler {
        if (selectedTab != 1 && activeTrack == null) {
            selectedTab = 1
        } else {
            onBack()
        }
    }

    val filteredTracks = remember(tracks, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) tracks
        else tracks.filter {
            it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true)
        }
    }

    val artistsGrouped = remember(filteredTracks) {
        filteredTracks.groupBy { it.artist }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
    }

    val albumsGrouped = remember(filteredTracks) {
        filteredTracks.groupBy { it.album }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
    }

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "music + videos",
            tabs = listOf("now playing", "songs", "artists", "albums"),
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
                            if (MediaLibraryLoader.hasAudioPermission(context)) {
                                hasPermission = true
                                scanLibrary()
                            } else {
                                audioPermissionLauncher.launch(MediaLibraryLoader.audioPermission())
                            }
                        }
                        .semantics { contentDescription = "Rescan device music" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(20.dp))
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { pickAudioLauncher.launch(arrayOf("audio/*")) }
                        .semantics { contentDescription = "Open audio file" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(20.dp))
                }
            },
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> {
                    val track = activeTrack
                    if (track == null) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            MetroEmptyState(
                                icon = Icons.Default.MusicNote,
                                title = "Nothing playing",
                                subtitle = if (hasPermission && tracks.isNotEmpty()) {
                                    "Pick a song from your ${tracks.size} device tracks to start playing."
                                } else {
                                    "Allow music access or pick an audio file from your phone."
                                },
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            MetroPrimaryButton(
                                text = if (tracks.isNotEmpty()) "browse songs" else "open audio file",
                                accentColor = hubColor,
                                onClick = {
                                    if (tracks.isNotEmpty()) selectedTab = 1
                                    else pickAudioLauncher.launch(arrayOf("audio/*"))
                                },
                                modifier = Modifier.testTag("music_browse_songs_button"),
                            )
                        }
                    } else {
                        val artBitmap by produceState<Bitmap?>(initialValue = null, key1 = track.id) {
                            value = if (track.id >= 0) MediaLibraryLoader.loadAlbumArt(context, track) else null
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            // Album art square (sharp 0.dp WP8 aesthetic)
                            Box(
                                modifier = Modifier
                                    .size(220.dp)
                                    .background(hubColor)
                                    .border(2.dp, extras.borderColor),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (artBitmap != null) {
                                    Image(
                                        bitmap = artBitmap!!.asImageBitmap(),
                                        contentDescription = "Album art for ${track.title}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = contentColorFor(hubColor),
                                        modifier = Modifier.size(84.dp),
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Light),
                                color = cs.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${track.artist} · ${track.album}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = hubColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )

                            if (!playbackError.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(playbackError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = cs.error)
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            val maxRange = durationMs.coerceAtLeast(1L).toFloat()
                            Slider(
                                value = positionMs.coerceIn(0L, maxRange.toLong()).toFloat(),
                                onValueChange = { target ->
                                    positionMs = target.toLong()
                                    runCatching { mediaPlayerRef?.seekTo(positionMs.toInt()) }
                                },
                                valueRange = 0f..maxRange,
                                colors = SliderDefaults.colors(thumbColor = hubColor, activeTrackColor = hubColor),
                                modifier = Modifier.fillMaxWidth().testTag("music_scrubber"),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(formatTrackTime(positionMs), style = MaterialTheme.typography.labelSmall, color = extras.subtleText)
                                Text(formatTrackTime(durationMs), style = MaterialTheme.typography.labelSmall, color = extras.subtleText)
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Transport controls
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(if (shuffleEnabled) hubColor else cs.surfaceVariant)
                                        .clickable { shuffleEnabled = !shuffleEnabled }
                                        .semantics { contentDescription = "Toggle shuffle" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Default.Shuffle,
                                        contentDescription = null,
                                        tint = if (shuffleEnabled) contentColorFor(hubColor) else cs.onBackground,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .background(cs.surfaceVariant)
                                        .clickable { playPreviousTrack() }
                                        .semantics { contentDescription = "Previous track" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Default.SkipPrevious, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(28.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .background(hubColor)
                                        .clickable {
                                            val mp = mediaPlayerRef
                                            if (mp == null) {
                                                playTrack(track, false)
                                            } else if (isPlaying) {
                                                runCatching { mp.pause() }
                                                isPlaying = false
                                            } else {
                                                runCatching { mp.start() }
                                                isPlaying = true
                                            }
                                        }
                                        .testTag("music_play_pause")
                                        .semantics { contentDescription = if (isPlaying) "Pause" else "Play" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = contentColorFor(hubColor),
                                        modifier = Modifier.size(34.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .background(cs.surfaceVariant)
                                        .clickable { playNextTrack(false) }
                                        .semantics { contentDescription = "Next track" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Default.SkipNext, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(28.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .background(if (repeatMode != 0) hubColor else cs.surfaceVariant)
                                        .clickable { repeatMode = (repeatMode + 1) % 3 }
                                        .semantics { contentDescription = "Cycle repeat mode" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        if (repeatMode == 2) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                        contentDescription = null,
                                        tint = if (repeatMode != 0) contentColorFor(hubColor) else cs.onBackground,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                        if (!hasPermission) {
                            MusicPermissionBanner(
                                hubColor = hubColor,
                                onGrant = { audioPermissionLauncher.launch(MediaLibraryLoader.audioPermission()) },
                                onPickFile = { pickAudioLauncher.launch(arrayOf("audio/*")) },
                            )
                        } else {
                            // Search bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .height(48.dp)
                                    .background(cs.surfaceVariant)
                                    .border(1.dp, extras.borderColor)
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null, tint = hubColor, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(modifier = Modifier.weight(1f)) {
                                    if (searchQuery.isEmpty()) {
                                        Text("search ${tracks.size} songs on device", style = MaterialTheme.typography.bodyMedium, color = extras.subtleText)
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.onBackground),
                                        cursorBrush = SolidColor(hubColor),
                                        modifier = Modifier.fillMaxWidth().testTag("music_search_input"),
                                    )
                                }
                            }

                            if (isScanning) {
                                Text("Scanning phone music library...", style = MaterialTheme.typography.bodyMedium, color = extras.subtleText, modifier = Modifier.padding(16.dp))
                            } else if (filteredTracks.isEmpty()) {
                                MetroEmptyState(
                                    icon = Icons.Default.MusicNote,
                                    title = "No songs found",
                                    subtitle = "Add MP3/M4A/FLAC music files to your phone or tap the folder icon above to open one.",
                                )
                            } else {
                                LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                                    items(filteredTracks, key = { it.id }) { track ->
                                        val isCurrent = track.id == activeTrack?.id
                                        MusicTrackRow(
                                            track = track,
                                            isCurrent = isCurrent,
                                            isPlaying = isCurrent && isPlaying,
                                            hubColor = hubColor,
                                            onClick = { playTrack(track, true) },
                                        )
                                        HorizontalDivider(color = extras.borderColor)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    if (!hasPermission) {
                        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                            MusicPermissionBanner(
                                hubColor = hubColor,
                                onGrant = { audioPermissionLauncher.launch(MediaLibraryLoader.audioPermission()) },
                                onPickFile = { pickAudioLauncher.launch(arrayOf("audio/*")) },
                            )
                        }
                    } else if (artistsGrouped.isEmpty()) {
                        MetroEmptyState(Icons.Default.Person, "No artists yet", "Scanned music will automatically group by artist here.")
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            contentPadding = PaddingValues(bottom = 16.dp),
                        ) {
                            artistsGrouped.forEach { (artist, artistTracks) ->
                                item(key = "artist_$artist") {
                                    MetroSectionHeading("$artist (${artistTracks.size})")
                                }
                                items(artistTracks, key = { "art_${it.id}" }) { track ->
                                    MusicTrackRow(
                                        track = track,
                                        isCurrent = track.id == activeTrack?.id,
                                        isPlaying = track.id == activeTrack?.id && isPlaying,
                                        hubColor = hubColor,
                                        onClick = { playTrack(track, true) },
                                    )
                                    HorizontalDivider(color = extras.borderColor)
                                }
                            }
                        }
                    }
                }

                else -> {
                    if (!hasPermission) {
                        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                            MusicPermissionBanner(
                                hubColor = hubColor,
                                onGrant = { audioPermissionLauncher.launch(MediaLibraryLoader.audioPermission()) },
                                onPickFile = { pickAudioLauncher.launch(arrayOf("audio/*")) },
                            )
                        }
                    } else if (albumsGrouped.isEmpty()) {
                        MetroEmptyState(Icons.Default.Album, "No albums yet", "Scanned music will automatically group by album here.")
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            contentPadding = PaddingValues(bottom = 16.dp),
                        ) {
                            albumsGrouped.forEach { (album, albumTracks) ->
                                item(key = "album_$album") {
                                    MetroSectionHeading("$album (${albumTracks.size})")
                                }
                                items(albumTracks, key = { "alb_${it.id}" }) { track ->
                                    MusicTrackRow(
                                        track = track,
                                        isCurrent = track.id == activeTrack?.id,
                                        isPlaying = track.id == activeTrack?.id && isPlaying,
                                        hubColor = hubColor,
                                        onClick = { playTrack(track, true) },
                                    )
                                    HorizontalDivider(color = extras.borderColor)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Persistent WP8 mini now-playing bar when browsing library tabs
        activeTrack?.let { current ->
            if (selectedTab != 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(extras.appBarBg)
                        .border(1.dp, extras.borderColor)
                        .clickable { selectedTab = 0 }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).background(hubColor),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = contentColorFor(hubColor), modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(current.title, style = MaterialTheme.typography.titleSmall, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(current.artist, style = MaterialTheme.typography.labelSmall, color = hubColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable {
                                val mp = mediaPlayerRef
                                if (mp == null) {
                                    playTrack(current, false)
                                } else if (isPlaying) {
                                    runCatching { mp.pause() }
                                    isPlaying = false
                                } else {
                                    runCatching { mp.start() }
                                    isPlaying = true
                                }
                            }
                            .semantics { contentDescription = if (isPlaying) "Pause" else "Play" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = cs.onBackground,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable { playNextTrack(false) }
                            .semantics { contentDescription = "Next song" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.SkipNext, contentDescription = null, tint = cs.onBackground)
                    }
                }
            }
        }
    }
}

@Composable
private fun MusicPermissionBanner(
    hubColor: Color,
    onGrant: () -> Unit,
    onPickFile: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp)
            .border(1.dp, hubColor)
            .background(cs.surfaceVariant)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Read all music on this phone", style = MaterialTheme.typography.headlineSmall, color = cs.onBackground)
        Text(
            "Grant audio access so the built-in Music player automatically lists every song, artist, and album stored on your Android device.",
            style = MaterialTheme.typography.bodySmall,
            color = extras.subtleText,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetroPrimaryButton(
                text = "allow music",
                accentColor = hubColor,
                onClick = onGrant,
                modifier = Modifier.weight(1f).testTag("music_grant_permission_button"),
            )
            MetroPrimaryButton(
                text = "pick file",
                filled = false,
                onClick = onPickFile,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MusicTrackRow(
    track: DeviceAudioTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    hubColor: Color,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(if (isCurrent) hubColor else cs.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.MusicNote,
                contentDescription = null,
                tint = if (isCurrent) contentColorFor(hubColor) else hubColor,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = if (isCurrent) hubColor else cs.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${track.artist} · ${track.album}",
                style = MaterialTheme.typography.bodySmall,
                color = extras.subtleText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (track.durationMs > 0L) {
            Text(
                text = formatTrackTime(track.durationMs),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = extras.subtleText,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}
