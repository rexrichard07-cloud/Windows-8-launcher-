package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.HubRoute
import com.example.data.InstalledApp
import com.example.data.InstalledAppsLoader
import com.example.data.LocalCortanaEngine
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.contentColorFor
import com.example.ui.theme.LocalMetroExtras
import kotlinx.coroutines.launch

data class AssistantChatLine(
    val id: Long,
    val fromUser: Boolean,
    val text: String,
)

@Composable
fun CortanaScreen(
    hubColor: Color,
    installedApps: List<InstalledApp> = emptyList(),
    autoSpeak: Boolean = true,
    showAnimatedRing: Boolean = true,
    voiceEnabled: Boolean = true,
    showBatteryPercent: Boolean = false,
    pendingPrompt: String? = null,
    onConsumePendingPrompt: () -> Unit = {},
    onOpenHub: (HubRoute) -> Unit = {},
    onSpeakReply: (String) -> Unit = {},
    onOpenHubSettings: () -> Unit = {},
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val engine = remember(context) { LocalCortanaEngine(context.applicationContext) }

    val messages = remember {
        mutableStateListOf(
            AssistantChatLine(
                id = 1L,
                fromUser = false,
                text = "Hi! Ask me to open apps, tell time/date, calculate math, or inspect battery, storage, RAM, and Wi-Fi.",
            ),
        )
    }

    var inputText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf<String?>(null) }

    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) SpeechRecognizer.createSpeechRecognizer(context) else null
    }

    DisposableEffect(recognizer) {
        onDispose { runCatching { recognizer?.destroy() } }
    }

    fun submitPrompt(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        messages.add(AssistantChatLine(System.nanoTime(), fromUser = true, text = clean))
        inputText = ""
        val reply = engine.answer(clean, installedApps)
        messages.add(AssistantChatLine(System.nanoTime() + 1, fromUser = false, text = reply.text))
        if (autoSpeak) onSpeakReply(reply.text)
        reply.launchHub?.let { onOpenHub(it) }
        reply.launchPackage?.let { InstalledAppsLoader.launchApp(context, it) }
        scope.launch {
            if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
        }
    }

    LaunchedEffect(pendingPrompt) {
        if (!pendingPrompt.isNullOrBlank()) {
            submitPrompt(pendingPrompt)
            onConsumePendingPrompt()
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            voiceStatus = "Microphone permission denied."
        }
    }

    fun startListening() {
        if (recognizer == null) {
            voiceStatus = "Speech recognition unavailable on this device."
            return
        }
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true; voiceStatus = "Listening..." }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) { isListening = false; voiceStatus = "Could not hear speech. Try again." }
            override fun onResults(results: Bundle?) {
                isListening = false
                voiceStatus = null
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!spoken.isNullOrBlank()) submitPrompt(spoken)
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        runCatching { recognizer.startListening(intent) }
            .onFailure { voiceStatus = "Unable to start microphone." }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "cortana_ring")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1300), RepeatMode.Reverse),
        label = "pulse",
    )

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "cortana",
            tabs = listOf("assistant"),
            selectedTab = 0,
            onTabSelected = {},
            onBack = onBack,
            accentOverride = hubColor,
            showBatteryPercent = showBatteryPercent,
            onOpenHubSettings = onOpenHubSettings,
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Canvas(modifier = Modifier.size(44.dp)) {
                    val scale = if (showAnimatedRing) (if (isListening) pulse * 1.15f else pulse) else 1f
                    drawCircle(hubColor.copy(alpha = 0.35f), radius = (size.minDimension / 2f) * scale, center = Offset(size.width / 2f, size.height / 2f), style = Stroke(4.dp.toPx()))
                    drawCircle(hubColor, radius = size.minDimension * 0.32f, center = Offset(size.width / 2f, size.height / 2f), style = Stroke(3.dp.toPx()))
                }
                Column {
                    Text(if (isListening) "Listening..." else "On-device ready", style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                    Text(voiceStatus ?: "Voice, math, apps & device info", style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                }
            }
            IconButton(onClick = { messages.clear() }) {
                Icon(Icons.Default.DeleteSweep, contentDescription = "Clear conversation", tint = extras.subtleText)
            }
        }

        // Quick command chips
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("What time is it?", "Battery", "Storage", "Open Music", "What is 24 * 15?", "Device info").forEach { chip ->
                Box(
                    modifier = Modifier
                        .border(1.dp, hubColor)
                        .clickable { submitPrompt(chip) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(chip, style = MaterialTheme.typography.labelSmall, color = cs.onBackground)
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(messages, key = { it.id }) { line ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (line.fromUser) Arrangement.End else Arrangement.Start,
                ) {
                    Box(
                        modifier = Modifier
                            .background(if (line.fromUser) hubColor else cs.surfaceVariant)
                            .border(1.dp, if (line.fromUser) hubColor else extras.borderColor)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = line.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (line.fromUser) contentColorFor(hubColor) else cs.onBackground,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(cs.surfaceVariant)
                .border(1.dp, extras.borderColor)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (voiceEnabled) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(if (isListening) hubColor else Color.Transparent)
                        .border(1.dp, hubColor)
                        .clickable {
                            if (isListening) {
                                runCatching { recognizer?.stopListening() }
                                isListening = false
                            } else {
                                startListening()
                            }
                        }
                        .testTag("cortana_mic_btn")
                        .semantics { contentDescription = "Voice input" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = null,
                        tint = if (isListening) contentColorFor(hubColor) else hubColor,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .border(1.dp, hubColor)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (inputText.isEmpty()) {
                    Text("Ask Cortana...", style = MaterialTheme.typography.bodyMedium, color = extras.subtleText)
                }
                BasicTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.onBackground),
                    cursorBrush = SolidColor(hubColor),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submitPrompt(inputText) }),
                    modifier = Modifier.fillMaxWidth().testTag("cortana_input"),
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(hubColor)
                    .clickable { submitPrompt(inputText) }
                    .testTag("cortana_send_btn")
                    .semantics { contentDescription = "Send prompt" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = contentColorFor(hubColor))
            }
        }
    }
}
