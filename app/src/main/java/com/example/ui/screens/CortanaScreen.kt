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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.Icon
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
import com.example.data.AiRepository
import com.example.data.PlaceholderCortanaRepository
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
    autoSpeak: Boolean = true,
    showAnimatedRing: Boolean = true,
    voiceEnabled: Boolean = true,
    showBatteryPercent: Boolean = false,
    pendingPrompt: String? = null,
    onConsumePendingPrompt: () -> Unit = {},
    onSpeakReply: (String) -> Unit = {},
    onOpenHubSettings: () -> Unit = {},
    onBack: () -> Unit,
    repository: AiRepository = remember { PlaceholderCortanaRepository() },
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val messages = remember {
        mutableStateListOf(
            AssistantChatLine(
                id = 1L,
                fromUser = false,
                text = "Preview mode active. Connect Firebase to unlock live Gemini answers.",
            ),
        )
    }

    var inputText by remember { mutableStateOf("") }
    var isThinking by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf<String?>(null) }

    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else {
            null
        }
    }

    fun submitQuery(raw: String) {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || isThinking) return
        messages.add(AssistantChatLine(System.nanoTime(), true, trimmed))
        inputText = ""
        isThinking = true
        scope.launch {
            listState.animateScrollToItem(messages.lastIndex)
            val result = repository.ask(trimmed)
            val reply = result.getOrElse { "Could not get a response right now." }
            messages.add(AssistantChatLine(System.nanoTime(), false, reply))
            isThinking = false
            listState.animateScrollToItem(messages.lastIndex)
            if (autoSpeak) onSpeakReply(reply)
        }
    }

    fun startVoiceListen() {
        val sr = recognizer
        if (sr == null) {
            voiceStatus = "Speech recognition unavailable on this device."
            return
        }
        voiceStatus = "Listening..."
        isListening = true
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        runCatching { sr.startListening(intent) }
            .onFailure {
                isListening = false
                voiceStatus = "Unable to start microphone."
            }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) startVoiceListen() else voiceStatus = "Microphone permission denied."
    }

    DisposableEffect(recognizer) {
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { voiceStatus = "Listening..." }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                voiceStatus = "Could not hear speech. Tap mic to retry."
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                voiceStatus = null
                val match = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!match.isNullOrBlank()) submitQuery(match)
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!partial.isNullOrBlank()) inputText = partial
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        onDispose {
            runCatching { recognizer?.destroy() }
        }
    }

    LaunchedEffect(pendingPrompt) {
        val p = pendingPrompt?.trim().orEmpty()
        if (p.isNotBlank()) {
            onConsumePendingPrompt()
            submitQuery(p)
        }
    }

    BackHandler { onBack() }

    val pulseTransition = rememberInfiniteTransition(label = "ring_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isListening || isThinking) 650 else 1800),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )
    val effectiveScale = if (showAnimatedRing && !extras.reduceMotion) pulse else 1f

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "cortana",
            onBack = onBack,
            accentOverride = hubColor,
            showBatteryPercent = showBatteryPercent,
            onOpenHubSettings = onOpenHubSettings,
            trailing = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable {
                            messages.clear()
                            messages.add(AssistantChatLine(System.nanoTime(), false, "Conversation cleared."))
                        }
                        .semantics { contentDescription = "Clear conversation" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = cs.onBackground)
                }
            },
        )

        if (repository.requiresFirebaseSetup) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(hubColor.copy(alpha = 0.16f))
                    .border(1.dp, hubColor.copy(alpha = 0.5f))
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "AI replies require Firebase setup and currently show sample responses.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onBackground,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(84.dp)
                    .clickable(enabled = voiceEnabled) {
                        if (isListening) {
                            runCatching { recognizer?.stopListening() }
                            isListening = false
                            voiceStatus = null
                        } else {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) startVoiceListen() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                    .testTag("assistant_ring_button")
                    .semantics { contentDescription = "Tap to speak" },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val baseR = size.minDimension * 0.34f * effectiveScale
                    drawCircle(
                        color = hubColor.copy(alpha = if (isListening) 0.55f else 0.30f),
                        radius = baseR * 1.18f,
                        center = c,
                        style = Stroke(width = 10f),
                    )
                    drawCircle(
                        color = hubColor,
                        radius = baseR * 0.85f,
                        center = c,
                        style = Stroke(width = 12f),
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when {
                    isListening -> "listening..."
                    isThinking -> "thinking..."
                    !voiceStatus.isNullOrBlank() -> voiceStatus.orEmpty()
                    else -> "tap ring to speak or type below"
                },
                style = MaterialTheme.typography.labelSmall,
                color = extras.subtleText,
            )
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(messages, key = { it.id }) { line ->
                val bg = if (line.fromUser) hubColor else cs.surfaceVariant
                val fg = if (line.fromUser) contentColorFor(hubColor) else cs.onBackground
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (line.fromUser) Arrangement.End else Arrangement.Start,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .background(bg)
                            .border(1.dp, if (line.fromUser) hubColor else extras.borderColor)
                            .padding(12.dp),
                    ) {
                        Text(text = line.text, style = MaterialTheme.typography.bodyMedium, color = fg)
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(6.dp)) }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("Draft a text", "Plan my day", "Convert units").forEach { chip ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .background(cs.surfaceVariant)
                        .border(1.dp, extras.borderColor)
                        .clickable { submitQuery(chip) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(chip, style = MaterialTheme.typography.labelSmall, color = cs.onBackground, maxLines = 1)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(extras.appBarBg)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (voiceEnabled) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(if (isListening) hubColor else cs.surfaceVariant)
                        .clickable {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) startVoiceListen() else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                        .semantics { contentDescription = "Voice input" },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Default.Mic else Icons.Default.MicOff,
                        contentDescription = null,
                        tint = if (isListening) contentColorFor(hubColor) else cs.onBackground,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .background(cs.background)
                    .border(1.5.dp, extras.borderColor)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (inputText.isEmpty()) {
                    Text("ask anything...", style = MaterialTheme.typography.bodyMedium, color = extras.subtleText)
                }
                BasicTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.onBackground),
                    cursorBrush = SolidColor(hubColor),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submitQuery(inputText) }),
                    modifier = Modifier.fillMaxWidth().testTag("assistant_input"),
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(hubColor)
                    .clickable { submitQuery(inputText) }
                    .testTag("assistant_send_button")
                    .semantics { contentDescription = "Send message" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = contentColorFor(hubColor))
            }
        }
    }
}
