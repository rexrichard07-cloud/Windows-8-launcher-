package com.example.ui.screens

import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MediaCatalog
import com.example.data.RadioStationItem
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.MetroSectionHeading
import com.example.ui.components.contentColorFor
import com.example.ui.theme.LocalMetroExtras
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs

private fun parseCustomStations(raw: String): List<RadioStationItem> = runCatching {
    val arr = JSONArray(raw)
    buildList {
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            add(
                RadioStationItem(
                    id = o.optString("id"),
                    frequencyMhz = o.optDouble("freq", 107.5).toFloat(),
                    name = o.optString("name"),
                    genre = "Custom",
                    streamUrl = o.optString("url"),
                    region = "User",
                ),
            )
        }
    }
}.getOrDefault(emptyList())

private fun serializeCustomStations(list: List<RadioStationItem>): String {
    val arr = JSONArray()
    list.forEach { s ->
        arr.put(
            JSONObject()
                .put("id", s.id)
                .put("freq", s.frequencyMhz.toDouble())
                .put("name", s.name)
                .put("url", s.streamUrl),
        )
    }
    return arr.toString()
}

@Composable
fun RadioScreen(
    hubColor: Color,
    customStationsJson: String,
    showBatteryPercent: Boolean = false,
    onSaveCustomStationsJson: (String) -> Unit,
    onOpenHubSettings: () -> Unit = {},
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val audioManager = remember { context.getSystemService(AudioManager::class.java) }

    var selectedTab by remember { mutableIntStateOf(0) } // 0=tuner, 1=add station
    var customStations by remember(customStationsJson) { mutableStateOf(parseCustomStations(customStationsJson)) }
    val allStations = remember(customStations) {
        (MediaCatalog.builtInRadioStations + customStations).sortedBy { it.frequencyMhz }
    }

    var dialFreq by remember { mutableFloatStateOf(allStations.firstOrNull()?.frequencyMhz ?: 88.5f) }
    var activeStation by remember { mutableStateOf<RadioStationItem?>(allStations.firstOrNull()) }
    var isPlaying by remember { mutableStateOf(false) }
    var isBuffering by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Tap Play to stream live radio") }
    var sleepMinutes by remember { mutableIntStateOf(0) }
    var sleepRemainingSec by remember { mutableIntStateOf(0) }
    var volumeRatio by remember {
        val max = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC)?.coerceAtLeast(1) ?: 15
        val cur = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 8
        mutableFloatStateOf((cur / max.toFloat()).coerceIn(0f, 1f))
    }

    var newName by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }
    var newFreqText by remember { mutableStateOf("107.5") }
    var addError by remember { mutableStateOf<String?>(null) }

    var playerRef by remember { mutableStateOf<MediaPlayer?>(null) }

    fun stopRadio() {
        runCatching {
            playerRef?.stop()
            playerRef?.release()
        }
        playerRef = null
        isPlaying = false
        isBuffering = false
    }

    fun playStation(station: RadioStationItem) {
        stopRadio()
        activeStation = station
        dialFreq = station.frequencyMhz
        isBuffering = true
        statusText = "Connecting to ${station.name}..."
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                setDataSource(station.streamUrl)
                setOnPreparedListener {
                    it.start()
                    isBuffering = false
                    isPlaying = true
                    statusText = "Streaming live · ${station.name}"
                }
                setOnErrorListener { _, _, _ ->
                    isBuffering = false
                    isPlaying = false
                    statusText = "Stream unavailable right now. Try another station."
                    true
                }
                prepareAsync()
            }
            playerRef = mp
        }.onFailure {
            isBuffering = false
            isPlaying = false
            statusText = "Unable to connect to stream."
        }
    }

    DisposableEffect(Unit) {
        onDispose { stopRadio() }
    }

    LaunchedEffect(sleepRemainingSec, isPlaying) {
        if (sleepRemainingSec > 0 && isPlaying) {
            delay(1000L)
            sleepRemainingSec -= 1
            if (sleepRemainingSec == 0) {
                stopRadio()
                sleepMinutes = 0
                statusText = "Sleep timer paused radio."
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "fm radio",
            tabs = listOf("tuner", "add station"),
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            onBack = onBack,
            accentOverride = hubColor,
            showBatteryPercent = showBatteryPercent,
            onOpenHubSettings = onOpenHubSettings,
        )

        if (selectedTab == 0) {
            // Classic Lumia FM Dial Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .background(hubColor)
                    .padding(18.dp),
            ) {
                val fg = contentColorFor(hubColor)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f", dialFreq),
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 56.sp, fontWeight = FontWeight.Light),
                        color = fg,
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        Text("MHz · FM", style = MaterialTheme.typography.labelLarge, color = fg)
                        Text(activeStation?.name ?: "Manual tune", style = MaterialTheme.typography.titleMedium, color = fg.copy(alpha = 0.92f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                // Painted scale ticks
                Canvas(modifier = Modifier.fillMaxWidth().height(24.dp)) {
                    val steps = 41
                    for (i in 0 until steps) {
                        val x = size.width * (i / (steps - 1f))
                        val major = i % 5 == 0
                        drawLine(
                            color = fg.copy(alpha = if (major) 0.9f else 0.45f),
                            start = Offset(x, if (major) 2f else 10f),
                            end = Offset(x, size.height),
                            strokeWidth = if (major) 3f else 1.5f,
                        )
                    }
                }
                Slider(
                    value = dialFreq,
                    valueRange = 87.5f..108.0f,
                    onValueChange = { f ->
                        dialFreq = f
                        val nearest = allStations.minByOrNull { abs(it.frequencyMhz - f) }
                        if (nearest != null && abs(nearest.frequencyMhz - f) < 0.7f) {
                            activeStation = nearest
                        }
                    },
                    onValueChangeFinished = {
                        val nearest = allStations.minByOrNull { abs(it.frequencyMhz - dialFreq) }
                        if (nearest != null && abs(nearest.frequencyMhz - dialFreq) < 0.8f) {
                            playStation(nearest)
                        }
                    },
                    colors = SliderDefaults.colors(thumbColor = fg, activeTrackColor = fg, inactiveTrackColor = fg.copy(alpha = 0.35f)),
                )
                Text(statusText, style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.9f))
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .weight(1f)
                            .background(Color.Black.copy(alpha = 0.25f))
                            .border(1.5.dp, fg)
                            .clickable {
                                if (isPlaying || isBuffering) {
                                    stopRadio()
                                    statusText = "Paused"
                                } else {
                                    val target = activeStation ?: allStations.firstOrNull()
                                    if (target != null) playStation(target)
                                }
                            }
                            .testTag("radio_play_pause_btn"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(if (isPlaying || isBuffering) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null, tint = fg)
                            Text(if (isBuffering) "TUNING..." else if (isPlaying) "PAUSE" else "PLAY", style = MaterialTheme.typography.titleSmall, color = fg)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .background(Color.Black.copy(alpha = 0.22f))
                            .border(1.dp, fg)
                            .clickable {
                                val next = when (sleepMinutes) {
                                    0 -> 15
                                    15 -> 30
                                    30 -> 60
                                    else -> 0
                                }
                                sleepMinutes = next
                                sleepRemainingSec = next * 60
                            }
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Timer, contentDescription = "Sleep timer", tint = fg, modifier = Modifier.size(18.dp))
                            Text(if (sleepMinutes == 0) "Off" else "${sleepMinutes}m", style = MaterialTheme.typography.labelMedium, color = fg)
                        }
                    }
                }
            }

            // Volume row
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = hubColor)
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
                Text("${(volumeRatio * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = cs.onBackground)
            }

            Text(
                text = "Streams live HTTPS radio stations. Most modern Android phones do not expose an analog FM tuner chip API.",
                style = MaterialTheme.typography.labelSmall,
                color = extras.subtleText,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
            )

            LazyColumn(modifier = Modifier.weight(1f)) {
                items(allStations, key = { it.id }) { st ->
                    val selected = activeStation?.id == st.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (selected) hubColor.copy(alpha = 0.14f) else Color.Transparent)
                            .clickable { playStation(st) }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp).background(if (selected) hubColor else cs.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.Radio, contentDescription = null, tint = if (selected) contentColorFor(hubColor) else cs.onBackground)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(st.name, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                            Text("${String.format(Locale.US, "%.1f", st.frequencyMhz)} MHz · ${st.genre} · ${st.region}", style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                        }
                        if (st.genre == "Custom") {
                            IconButton(onClick = {
                                val next = customStations.filterNot { it.id == st.id }
                                customStations = next
                                onSaveCustomStationsJson(serializeCustomStations(next))
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove station", tint = extras.subtleText)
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
                MetroSectionHeading("Add HTTPS radio stream")
                OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Station name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = newFreqText, onValueChange = { newFreqText = it }, label = { Text("Dial frequency (87.5 - 108.0)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = newUrl, onValueChange = { newUrl = it }, label = { Text("Direct HTTPS stream URL (.mp3 / .aac)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (!addError.isNullOrBlank()) {
                    Text(addError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = hubColor)
                }
                MetroPrimaryButton(
                    text = "Save station",
                    icon = Icons.Default.Add,
                    accentColor = hubColor,
                    onClick = {
                        val n = newName.trim()
                        val u = newUrl.trim()
                        val f = newFreqText.toFloatOrNull()?.coerceIn(87.5f, 108.0f) ?: 107.5f
                        if (n.isBlank() || !u.startsWith("https://")) {
                            addError = "Enter a name and valid https:// stream URL."
                        } else {
                            val st = RadioStationItem("custom_${System.currentTimeMillis()}", f, n, "Custom", u, "User")
                            val next = customStations + st
                            customStations = next
                            onSaveCustomStationsJson(serializeCustomStations(next))
                            newName = ""
                            newUrl = ""
                            addError = null
                            selectedTab = 0
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
