package com.example.ui.screens

import android.telecom.Call
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapCalls
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveCallState
import com.example.data.CallStateBridge
import com.example.data.TelecomDialerHelper
import com.example.ui.components.contentColorFor
import kotlinx.coroutines.delay

/**
 * Real active/incoming/outgoing call UI driven strictly by Android Telecom [CallStateBridge].
 * Only renders when Android delivers a live [Call] to [com.example.data.MetroInCallService].
 */
@Composable
fun ActiveCallOverlay(
    callState: ActiveCallState,
    accentColor: Color,
) {
    var elapsedSec by remember(callState.connectTimeMillis, callState.state) { mutableLongStateOf(0L) }
    var showKeypad by remember { mutableStateOf(false) }
    var dtmfBuffer by remember { mutableStateOf("") }

    LaunchedEffect(callState.state, callState.connectTimeMillis) {
        if (callState.state == Call.STATE_ACTIVE) {
            val baseTime = if (callState.connectTimeMillis > 0L) callState.connectTimeMillis else System.currentTimeMillis()
            while (true) {
                elapsedSec = ((System.currentTimeMillis() - baseTime) / 1000L).coerceAtLeast(0L)
                delay(1000L)
            }
        }
    }

    val statusText = when (callState.state) {
        Call.STATE_RINGING -> "incoming call"
        Call.STATE_CONNECTING -> "connecting..."
        Call.STATE_DIALING -> "dialing..."
        Call.STATE_HOLDING -> "on hold"
        Call.STATE_DISCONNECTING, Call.STATE_DISCONNECTED -> "call ended"
        Call.STATE_ACTIVE -> TelecomDialerHelper.formatDuration(elapsedSec)
        else -> "connecting..."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = statusText,
                style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 1.2.sp),
                color = accentColor,
            )
            if (callState.state != Call.STATE_RINGING) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "audio: ${callState.audioRouteLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.6f),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .background(accentColor),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = callState.displayName.take(1).uppercase().ifBlank { "#" },
                    style = MaterialTheme.typography.displayMedium,
                    color = contentColorFor(accentColor),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = callState.displayName,
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (callState.number.isNotBlank() && callState.number != callState.displayName) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = callState.number,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.72f),
                )
            }
            if (callState.hasWaitingCall) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .background(accentColor.copy(alpha = 0.25f))
                        .border(1.dp, accentColor)
                        .clickable { CallStateBridge.swapWaitingCall() }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.SwapCalls, contentDescription = null, tint = Color.White)
                    Text(
                        text = "Waiting: ${callState.waitingCallLabel.ifBlank { "Call" }} · Swap / Answer",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                    )
                }
            }
        }

        if (showKeypad) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                if (dtmfBuffer.isNotEmpty()) {
                    Text(
                        text = dtmfBuffer,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    )
                }
                listOf(
                    listOf('1', '2', '3'),
                    listOf('4', '5', '6'),
                    listOf('7', '8', '9'),
                    listOf('*', '0', '#'),
                ).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        row.forEach { d ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .background(Color(0xFF1A1A1A))
                                    .border(1.dp, Color.White.copy(alpha = 0.25f))
                                    .clickable {
                                        dtmfBuffer += d
                                        CallStateBridge.sendDtmf(d)
                                    }
                                    .testTag("active_dtmf_$d")
                                    .semantics { contentDescription = "DTMF tone $d" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(d.toString(), style = MaterialTheme.typography.headlineSmall, color = Color.White)
                            }
                        }
                    }
                }
            }
        } else if (callState.state != Call.STATE_RINGING) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    CallControlTile(
                        icon = if (callState.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                        label = if (callState.isMuted) "unmute" else "mute",
                        active = callState.isMuted,
                        accent = accentColor,
                        testTag = "active_call_mute",
                        onClick = { CallStateBridge.toggleMute() },
                    )
                    CallControlTile(
                        icon = Icons.Default.VolumeUp,
                        label = "speaker",
                        active = callState.isSpeaker,
                        accent = accentColor,
                        testTag = "active_call_speaker",
                        onClick = { CallStateBridge.toggleSpeaker() },
                    )
                    CallControlTile(
                        icon = if (callState.isOnHold) Icons.Default.PlayArrow else Icons.Default.Pause,
                        label = if (callState.isOnHold) "resume" else "hold",
                        active = callState.isOnHold,
                        accent = accentColor,
                        testTag = "active_call_hold",
                        onClick = { CallStateBridge.toggleHold() },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    CallControlTile(
                        icon = Icons.Default.Dialpad,
                        label = "keypad",
                        active = showKeypad,
                        accent = accentColor,
                        testTag = "active_call_keypad",
                        onClick = { showKeypad = !showKeypad },
                    )
                    if (callState.bluetoothAvailable) {
                        CallControlTile(
                            icon = Icons.Default.BluetoothAudio,
                            label = "bluetooth",
                            active = callState.isBluetooth,
                            accent = accentColor,
                            testTag = "active_call_bluetooth",
                            onClick = { CallStateBridge.toggleBluetooth() },
                        )
                    }
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (showKeypad) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 12.dp)
                        .clickable { showKeypad = false }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text("HIDE KEYPAD", style = MaterialTheme.typography.labelLarge, color = accentColor)
                }
            }
            if (callState.state == Call.STATE_RINGING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF107C10))
                                .clickable(role = Role.Button) { CallStateBridge.answer() }
                                .testTag("active_call_answer")
                                .semantics { contentDescription = "Answer call" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("answer", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFD13438))
                                .clickable(role = Role.Button) { CallStateBridge.decline() }
                                .testTag("active_call_decline")
                                .semantics { contentDescription = "Decline call" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.CallEnd, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("decline", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .background(Color(0xFFD13438))
                        .clickable(role = Role.Button) { CallStateBridge.hangUp() }
                        .testTag("active_call_end")
                        .semantics { contentDescription = "End call" },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.CallEnd, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("END CALL", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun CallControlTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    val bg = if (active) accent else Color(0xFF1A1A1A)
    val fg = if (active) contentColorFor(accent) else Color.White
    Column(
        modifier = Modifier
            .width(88.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag)
            .semantics { contentDescription = label },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .background(bg)
                .border(1.dp, if (active) accent else Color.White.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(26.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.9f))
    }
}
