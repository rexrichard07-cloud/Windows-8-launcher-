package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DeviceAudioTrack
import com.example.data.MediaLibraryLoader
import com.example.data.MusicPlaybackController
import com.example.data.MusicPlaylist
import com.example.data.PlaylistTrack
import com.example.ui.components.MetroEmptyState
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.contentColorFor
import com.example.ui.theme.LocalMetroExtras
import kotlinx.coroutines.launch
import java.util.Locale

private fun formatTrackTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val min = (totalSec % 3600L) / 60L
    val sec = totalSec % 60L
    return if (hrs > 0L) String.format(Locale.US, "%d:%02d:%02d", hrs, min, sec)
    else String.format(Locale.US, "%d:%02d", min, sec)
}

@Composable
fun MusicPlayerScreen(
    hubColor: Color,
    playlists: List<MusicPlaylist> = emptyList(),
    playlistTracks: List<PlaylistTrack> = emptyList(),
    autoPlayNext: Boolean = true,
    defaultShuffle: Boolean = false,
    defaultRepeatAll: Boolean = false,
    showBatteryPercent: Boolean = false,
    pendingAudioUri: Uri? = null,
    onConsumePendingAudioUri: () -> Unit = {},
    onCreatePlaylist: (String) -> Unit = {},
    onDeletePlaylist: (String) -> Unit = {},
    onAddTrackToPlaylist: (playlistId: String, track: DeviceAudioTrack) -> Unit = { _, _ -> },
    onRemoveTrackFromPlaylist: (playlistId: String, trackUri: String) -> Unit = { _, _ -> },
    onOpenHubSettings: () -> Unit = {},
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val scope = rememberCoroutineScope()

    val playerState by MusicPlaybackController.state.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(1) } // 0=now playing, 1=songs, 2=artists, 3=albums, 4=playlists, 5=eq
    var hasPermission by remember { mutableStateOf(MediaLibraryLoader.hasAudioPermission(context)) }
    var tracks by remember { mutableStateOf<List<DeviceAudioTrack>>(emptyList()) }
    var isScanning by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedArtist by remember { mutableStateOf<String?>(null) }
    var selectedAlbum by remember { mutableStateOf<String?>(null) }
    var selectedPlaylist by remember { mutableStateOf<MusicPlaylist?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var addTrackTarget by remember { mutableStateOf<DeviceAudioTrack?>(null) }

    fun scanLibrary() {
        scope.launch {
            isScanning = true
            tracks = MediaLibraryLoader.loadAllAudio(context)
            isScanning = false
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasPermission = granted
        if (granted) scanLibrary()
    }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri != null) {
            val title = uri.lastPathSegment?.substringAfterLast('/') ?: "Audio track"
            MusicPlaybackController.playUri(context, uri, title = title)
            selectedTab = 0
        }
    }

    LaunchedEffect(Unit) {
        MusicPlaybackController.setShuffle(defaultShuffle)
        MusicPlaybackController.setRepeatAll(defaultRepeatAll)
        if (hasPermission) scanLibrary()
    }

    LaunchedEffect(pendingAudioUri) {
        if (pendingAudioUri != null) {
            val title = pendingAudioUri.lastPathSegment?.substringAfterLast('/') ?: "Audio track"
            MusicPlaybackController.playUri(context, pendingAudioUri, title = title)
            selectedTab = 0
            onConsumePendingAudioUri()
        }
    }

    val filteredTracks = remember(tracks, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) tracks
        else tracks.filter {
            it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true)
        }
    }

    val currentTrack = playerState.currentTrack
    val artBitmap by produceState<android.graphics.Bitmap?>(initialValue = null, key1 = currentTrack?.contentUri) {
        value = currentTrack?.let { MediaLibraryLoader.loadAlbumArt(context, it) }
    }

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "music",
            tabs = listOf("now playing", "songs", "artists", "albums", "playlists", "eq"),
            selectedTab = selectedTab,
            onTabSelected = {
                selectedArtist = null
                selectedAlbum = null
                selectedTab = it
            },
            onBack = onBack,
            accentOverride = hubColor,
            showBatteryPercent = showBatteryPercent,
            onOpenHubSettings = onOpenHubSettings,
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .aspectRatio(1f)
                                .background(hubColor.copy(alpha = 0.25f))
                                .border(2.dp, hubColor),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (artBitmap != null) {
                                Image(
                                    bitmap = artBitmap!!.asImageBitmap(),
                                    contentDescription = currentTrack?.title ?: "Album art",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = hubColor, modifier = Modifier.size(84.dp))
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = currentTrack?.title ?: "No song playing",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                                color = cs.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (currentTrack != null) "${currentTrack.artist} · ${currentTrack.album}" else "Pick a song from library or open a file",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extras.subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            playerState.errorMessage?.let { err ->
                                Text(err, style = MaterialTheme.typography.bodySmall, color = cs.error)
                            }
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            val dur = playerState.durationMs.coerceAtLeast(1L).toFloat()
                            Slider(
                                value = (playerState.positionMs.toFloat() / dur).coerceIn(0f, 1f),
                                onValueChange = { ratio -> MusicPlaybackController.seekTo((ratio * dur).toLong()) },
                                colors = SliderDefaults.colors(thumbColor = hubColor, activeTrackColor = hubColor),
                            )
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(formatTrackTime(playerState.positionMs), style = MaterialTheme.typography.labelSmall, color = extras.subtleText)
                                Text(formatTrackTime(playerState.durationMs), style = MaterialTheme.typography.labelSmall, color = extras.subtleText)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(onClick = { MusicPlaybackController.setShuffle(!playerState.shuffle) }) {
                                    Icon(Icons.Default.Shuffle, contentDescription = "Shuffle", tint = if (playerState.shuffle) hubColor else extras.subtleText)
                                }
                                IconButton(onClick = { MusicPlaybackController.previous() }) {
                                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = cs.onBackground, modifier = Modifier.size(32.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .background(hubColor)
                                        .clickable { MusicPlaybackController.togglePlayPause() }
                                        .testTag("music_play_pause_btn")
                                        .semantics { contentDescription = if (playerState.isPlaying) "Pause" else "Play" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = contentColorFor(hubColor),
                                        modifier = Modifier.size(36.dp),
                                    )
                                }
                                IconButton(onClick = { MusicPlaybackController.next() }) {
                                    Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = cs.onBackground, modifier = Modifier.size(32.dp))
                                }
                                IconButton(onClick = { MusicPlaybackController.setRepeatAll(!playerState.repeatAll) }) {
                                    Icon(Icons.Default.Repeat, contentDescription = "Repeat", tint = if (playerState.repeatAll) hubColor else extras.subtleText)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                                TextButton(onClick = { MusicPlaybackController.stop(context) }) {
                                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp), tint = extras.subtleText)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("STOP BACKGROUND SERVICE", style = MaterialTheme.typography.labelSmall, color = extras.subtleText)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search songs, artists, albums") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("music_search"),
                            )
                            IconButton(onClick = { scanLibrary() }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Rescan library", tint = hubColor)
                            }
                            IconButton(onClick = { audioPicker.launch(arrayOf("audio/*")) }) {
                                Icon(Icons.Default.FolderOpen, contentDescription = "Open audio file", tint = cs.onBackground)
                            }
                        }

                        if (!hasPermission) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetroEmptyState(
                                    icon = Icons.Default.MusicNote,
                                    title = "Music permission needed",
                                    subtitle = "Allow audio access to scan all music stored on your phone automatically.",
                                )
                                MetroPrimaryButton(
                                    text = "Scan phone music",
                                    onClick = { permLauncher.launch(MediaLibraryLoader.audioPermission()) },
                                )
                            }
                        } else if (isScanning) {
                            MetroEmptyState(icon = Icons.Default.LibraryMusic, title = "Scanning...", subtitle = "Reading your Android MediaStore audio library.")
                        } else if (filteredTracks.isEmpty()) {
                            MetroEmptyState(icon = Icons.Default.MusicNote, title = "No songs found", subtitle = "Add audio files to your phone or tap the folder icon to open one directly.")
                        } else {
                            LazyColumn(modifier = Modifier.weight(1f)) {
                                items(filteredTracks, key = { it.id }) { t ->
                                    val idx = filteredTracks.indexOf(t)
                                    val active = currentTrack?.id == t.id
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (active) hubColor.copy(alpha = 0.16f) else Color.Transparent)
                                            .clickable {
                                                MusicPlaybackController.playQueue(context, filteredTracks, idx)
                                                selectedTab = 0
                                            }
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = if (active) hubColor else extras.subtleText)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(t.title, style = MaterialTheme.typography.titleMedium, color = if (active) hubColor else cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${t.artist} · ${formatTrackTime(t.durationMs)}", style = MaterialTheme.typography.bodySmall, color = extras.subtleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        IconButton(onClick = { addTrackTarget = t }) {
                                            Icon(Icons.Default.PlaylistAdd, contentDescription = "Add to playlist", tint = extras.subtleText)
                                        }
                                    }
                                    HorizontalDivider(color = extras.borderColor)
                                }
                            }
                        }
                    }
                }

                2 -> {
                    val artistTracks = selectedArtist?.let { a -> tracks.filter { it.artist == a } }
                    if (artistTracks != null) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            TextButton(onClick = { selectedArtist = null }) { Text("← ALL ARTISTS", color = hubColor) }
                            LazyColumn(modifier = Modifier.weight(1f)) {
                                items(artistTracks, key = { it.id }) { t ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            MusicPlaybackController.playQueue(context, artistTracks, artistTracks.indexOf(t))
                                            selectedTab = 0
                                        }.padding(horizontal = 16.dp, vertical = 12.dp),
                                    ) {
                                        Column {
                                            Text(t.title, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                                            Text(t.album, style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                                        }
                                    }
                                    HorizontalDivider(color = extras.borderColor)
                                }
                            }
                        }
                    } else {
                        val artists = remember(tracks) { tracks.groupBy { it.artist }.entries.sortedBy { it.key.lowercase() } }
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(artists, key = { it.key }) { (artist, list) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { selectedArtist = artist }.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = hubColor)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(artist, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                                        Text("${list.size} song(s)", style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                                    }
                                }
                                HorizontalDivider(color = extras.borderColor)
                            }
                        }
                    }
                }

                3 -> {
                    val albumTracks = selectedAlbum?.let { a -> tracks.filter { it.album == a } }
                    if (albumTracks != null) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            TextButton(onClick = { selectedAlbum = null }) { Text("← ALL ALBUMS", color = hubColor) }
                            LazyColumn(modifier = Modifier.weight(1f)) {
                                items(albumTracks, key = { it.id }) { t ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().clickable {
                                            MusicPlaybackController.playQueue(context, albumTracks, albumTracks.indexOf(t))
                                            selectedTab = 0
                                        }.padding(horizontal = 16.dp, vertical = 12.dp),
                                    ) {
                                        Column {
                                            Text(t.title, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                                            Text(t.artist, style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                                        }
                                    }
                                    HorizontalDivider(color = extras.borderColor)
                                }
                            }
                        }
                    } else {
                        val albums = remember(tracks) { tracks.groupBy { it.album }.entries.sortedBy { it.key.lowercase() } }
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(albums, key = { it.key }) { (album, list) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { selectedAlbum = album }.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(Icons.Default.Album, contentDescription = null, tint = hubColor)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(album, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                                        Text("${list.size} song(s)", style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                                    }
                                }
                                HorizontalDivider(color = extras.borderColor)
                            }
                        }
                    }
                }

                4 -> {
                    val activePl = selectedPlaylist
                    if (activePl != null) {
                        val itemsInPl = playlistTracks.filter { it.playlistId == activePl.id }
                        Column(modifier = Modifier.fillMaxSize()) {
                            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { selectedPlaylist = null }) { Text("← ${activePl.name}", color = hubColor) }
                                if (itemsInPl.isNotEmpty()) {
                                    TextButton(
                                        onClick = {
                                            val playable = itemsInPl.mapIndexed { idx, pt ->
                                                DeviceAudioTrack(idx.toLong(), pt.title, pt.artist, activePl.name, 0L, 0L, Uri.parse(pt.trackUri), -1L)
                                            }
                                            MusicPlaybackController.playQueue(context, playable, 0)
                                            selectedTab = 0
                                        },
                                    ) { Text("PLAY ALL", color = hubColor) }
                                }
                            }
                            if (itemsInPl.isEmpty()) {
                                MetroEmptyState(icon = Icons.Default.LibraryMusic, title = "Empty playlist", subtitle = "Go to Songs and tap the playlist+ icon to add tracks.")
                            } else {
                                LazyColumn(modifier = Modifier.weight(1f)) {
                                    items(itemsInPl, key = { it.trackUri }) { pt ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().clickable {
                                                val playable = itemsInPl.mapIndexed { idx, x ->
                                                    DeviceAudioTrack(idx.toLong(), x.title, x.artist, activePl.name, 0L, 0L, Uri.parse(x.trackUri), -1L)
                                                }
                                                MusicPlaybackController.playQueue(context, playable, itemsInPl.indexOf(pt))
                                                selectedTab = 0
                                            }.padding(horizontal = 16.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(pt.title, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                                                Text(pt.artist, style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                                            }
                                            IconButton(onClick = { onRemoveTrackFromPlaylist(activePl.id, pt.trackUri) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = cs.error)
                                            }
                                        }
                                        HorizontalDivider(color = extras.borderColor)
                                    }
                                }
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetroPrimaryButton(
                                text = "New playlist",
                                icon = Icons.Default.Add,
                                onClick = { showCreatePlaylist = true },
                                modifier = Modifier.testTag("music_new_playlist"),
                            )
                            if (playlists.isEmpty()) {
                                MetroEmptyState(icon = Icons.Default.LibraryMusic, title = "No playlists", subtitle = "Create playlists to organize your favorite tracks.")
                            } else {
                                LazyColumn(modifier = Modifier.weight(1f)) {
                                    items(playlists, key = { it.id }) { pl ->
                                        val count = playlistTracks.count { it.playlistId == pl.id }
                                        Row(
                                            modifier = Modifier.fillMaxWidth().clickable { selectedPlaylist = pl }.padding(vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = hubColor)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(pl.name, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                                                Text("$count track(s)", style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                                            }
                                            IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete playlist", tint = cs.error)
                                            }
                                        }
                                        HorizontalDivider(color = extras.borderColor)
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.Equalizer, contentDescription = null, tint = hubColor, modifier = Modifier.size(28.dp))
                                Text("Audio Equalizer", style = MaterialTheme.typography.headlineSmall, color = cs.onBackground)
                            }
                            Switch(
                                checked = playerState.eqEnabled,
                                onCheckedChange = { MusicPlaybackController.setEqEnabled(it) },
                                enabled = playerState.eqSupported,
                            )
                        }
                        if (!playerState.eqSupported || playerState.eqBands.isEmpty()) {
                            MetroEmptyState(
                                icon = Icons.Default.Equalizer,
                                title = "Start playback to enable EQ",
                                subtitle = "Hardware equalizer bands appear once a song is playing (if supported by your device audio driver).",
                            )
                        } else {
                            playerState.eqBands.forEach { band ->
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    val freqLabel = if (band.centerFreqHz >= 1000) "${band.centerFreqHz / 1000} kHz" else "${band.centerFreqHz} Hz"
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(freqLabel, style = MaterialTheme.typography.labelMedium, color = cs.onBackground)
                                        Text("${band.level / 100} dB", style = MaterialTheme.typography.labelSmall, color = hubColor)
                                    }
                                    Slider(
                                        value = band.level.toFloat(),
                                        onValueChange = { MusicPlaybackController.setEqBandLevel(band.index, it.toInt().toShort()) },
                                        valueRange = band.minLevel.toFloat()..band.maxLevel.toFloat(),
                                        enabled = playerState.eqEnabled,
                                        colors = SliderDefaults.colors(thumbColor = hubColor, activeTrackColor = hubColor),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Persistent mini-player bar when browsing tabs
        if (selectedTab != 0 && currentTrack != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cs.surfaceVariant)
                    .border(1.dp, hubColor)
                    .clickable { selectedTab = 0 }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.MusicNote, contentDescription = null, tint = hubColor)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(currentTrack.title, style = MaterialTheme.typography.titleSmall, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(currentTrack.artist, style = MaterialTheme.typography.bodySmall, color = extras.subtleText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { MusicPlaybackController.togglePlayPause() }) {
                    Icon(if (playerState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Play/Pause", tint = hubColor)
                }
                IconButton(onClick = { MusicPlaybackController.next() }) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = cs.onBackground)
                }
            }
        }
    }

    if (showCreatePlaylist) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            containerColor = cs.surfaceVariant,
            title = { Text("Create playlist", color = cs.onBackground) },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Playlist name") }, singleLine = true) },
            confirmButton = {
                TextButton(enabled = name.isNotBlank(), onClick = { onCreatePlaylist(name.trim()); showCreatePlaylist = false }) {
                    Text("CREATE", color = hubColor)
                }
            },
            dismissButton = { TextButton(onClick = { showCreatePlaylist = false }) { Text("CANCEL") } },
        )
    }

    addTrackTarget?.let { track ->
        AlertDialog(
            onDismissRequest = { addTrackTarget = null },
            containerColor = cs.surfaceVariant,
            title = { Text("Add to playlist", color = cs.onBackground) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(track.title, style = MaterialTheme.typography.titleSmall, color = hubColor)
                    if (playlists.isEmpty()) {
                        Text("Create a playlist first in the Playlists tab.", style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                    } else {
                        playlists.forEach { pl ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, extras.borderColor)
                                    .clickable {
                                        onAddTrackToPlaylist(pl.id, track)
                                        addTrackTarget = null
                                    }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Default.LibraryMusic, contentDescription = null, tint = hubColor)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(pl.name, color = cs.onBackground)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { addTrackTarget = null }) { Text("CLOSE") } },
        )
    }
}
