package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.CallRecord
import com.example.data.QuickContact
import com.example.ui.components.MetroApplicationBar
import com.example.ui.components.MetroBarAction
import com.example.ui.components.MetroEmptyState
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.MetroSectionHeading
import com.example.ui.theme.BrandPhoneGreen
import com.example.ui.theme.LocalMetroExtras
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class DialKey(val digit: String, val letters: String, val tone: Int)

private val dialKeys = listOf(
    listOf(
        DialKey("1", "", ToneGenerator.TONE_DTMF_1),
        DialKey("2", "abc", ToneGenerator.TONE_DTMF_2),
        DialKey("3", "def", ToneGenerator.TONE_DTMF_3),
    ),
    listOf(
        DialKey("4", "ghi", ToneGenerator.TONE_DTMF_4),
        DialKey("5", "jkl", ToneGenerator.TONE_DTMF_5),
        DialKey("6", "mno", ToneGenerator.TONE_DTMF_6),
    ),
    listOf(
        DialKey("7", "pqrs", ToneGenerator.TONE_DTMF_7),
        DialKey("8", "tuv", ToneGenerator.TONE_DTMF_8),
        DialKey("9", "wxyz", ToneGenerator.TONE_DTMF_9),
    ),
    listOf(
        DialKey("*", "", ToneGenerator.TONE_DTMF_S),
        DialKey("0", "+", ToneGenerator.TONE_DTMF_0),
        DialKey("#", "", ToneGenerator.TONE_DTMF_P),
    ),
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhoneScreen(
    callLog: List<CallRecord>,
    quickContacts: List<QuickContact>,
    deviceContacts: List<QuickContact>,
    directCallEnabled: Boolean,
    hubColor: Color = BrandPhoneGreen,
    playDtmf: Boolean = true,
    showBatteryPercent: Boolean = false,
    onOpenHubSettings: () -> Unit = {},
    onCall: (number: String, name: String) -> Unit,
    onMessage: (String) -> Unit,
    onDeleteCall: (Long) -> Unit,
    onClearHistory: () -> Unit,
    onSaveQuickContact: (name: String, number: String, label: String) -> Unit,
    onDeleteQuickContact: (Long) -> Unit,
    onRefreshDeviceContacts: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var dialedNumber by remember { mutableStateOf("") }
    var showAddContact by remember { mutableStateOf(false) }

    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_DTMF, 65) }.getOrNull()
    }
    DisposableEffect(Unit) {
        onDispose { runCatching { toneGenerator?.release() } }
    }

    val callPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (dialedNumber.isNotBlank() && granted) {
            onCall(dialedNumber, "")
        }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onRefreshDeviceContacts()
    }

    val hasContactsPerm = remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED,
        )
    }

    fun triggerCall(number: String, name: String = "") {
        if (number.isBlank()) return
        if (directCallEnabled &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED
        ) {
            dialedNumber = number
            callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
            return
        }
        onCall(number, name)
    }

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "phone",
            tabs = listOf("dialer", "history", "contacts"),
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            onBack = onBack,
            accentOverride = hubColor,
            showBatteryPercent = showBatteryPercent,
            onOpenHubSettings = onOpenHubSettings,
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        // Number display
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = dialedNumber.ifEmpty { "enter number" },
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontSize = if (dialedNumber.length > 12) 26.sp else 36.sp,
                                ),
                                color = if (dialedNumber.isEmpty()) extras.subtleText else cs.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                            if (dialedNumber.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .combinedClickable(
                                            onClick = { dialedNumber = dialedNumber.dropLast(1) },
                                            onLongClick = { dialedNumber = "" },
                                        )
                                        .semantics { contentDescription = "Backspace digit" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = null,
                                        tint = cs.onBackground,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }

                        // Authentic Metro Dialpad grid
                        dialKeys.forEach { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                row.forEach { key ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(66.dp)
                                            .background(cs.surfaceVariant)
                                            .border(
                                                width = if (extras.highContrast) 1.5.dp else 1.dp,
                                                color = extras.borderColor,
                                            )
                                            .combinedClickable(
                                                role = Role.Button,
                                                onClick = {
                                                    dialedNumber += key.digit
                                                    if (playDtmf) runCatching { toneGenerator?.startTone(key.tone, 90) }
                                                },
                                                onLongClick = {
                                                    if (key.digit == "0") dialedNumber += "+"
                                                },
                                            )
                                            .testTag("dial_key_${key.digit}")
                                            .semantics { contentDescription = "Digit ${key.digit}" },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = key.digit,
                                                style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Light),
                                                color = cs.onBackground,
                                            )
                                            if (key.letters.isNotEmpty()) {
                                                Text(
                                                    text = key.letters,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = extras.subtleText,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MetroPrimaryButton(
                                text = "call",
                                onClick = { triggerCall(dialedNumber) },
                                enabled = dialedNumber.isNotBlank(),
                                accentColor = hubColor,
                                modifier = Modifier.weight(2f),
                                testTag = "phone_call_button",
                            )
                            MetroPrimaryButton(
                                text = "sms",
                                onClick = { onMessage(dialedNumber) },
                                enabled = dialedNumber.isNotBlank(),
                                filled = false,
                                modifier = Modifier.weight(1f),
                                testTag = "phone_sms_button",
                            )
                            MetroPrimaryButton(
                                text = "save",
                                onClick = { showAddContact = true },
                                enabled = dialedNumber.isNotBlank(),
                                filled = false,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                1 -> {
                    if (callLog.isEmpty()) {
                        MetroEmptyState(
                            icon = Icons.Default.History,
                            title = "No recent calls",
                            subtitle = "Calls you place from the Metro dialer appear here.",
                        )
                    } else {
                        val fmt = remember { SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()) }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            items(callLog, key = { it.id }) { call ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { triggerCall(call.number, call.name) }
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .background(BrandPhoneGreen),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = call.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = cs.onBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${call.number} · ${fmt.format(Date(call.timestamp))}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = extras.subtleText,
                                            maxLines = 1,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clickable { onMessage(call.number) }
                                            .semantics { contentDescription = "Send SMS to ${call.name}" },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Default.Message, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(20.dp))
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clickable { onDeleteCall(call.id) }
                                            .semantics { contentDescription = "Delete call record" },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = extras.subtleText, modifier = Modifier.size(20.dp))
                                    }
                                }
                                HorizontalDivider(color = extras.borderColor)
                            }
                        }
                    }
                }

                2 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                MetroPrimaryButton(
                                    text = "add favorite",
                                    onClick = { showAddContact = true },
                                    accentColor = BrandPhoneGreen,
                                    modifier = Modifier.weight(1f),
                                )
                                MetroPrimaryButton(
                                    text = if (hasContactsPerm.value) "sync device" else "load device",
                                    onClick = {
                                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                                            hasContactsPerm.value = true
                                            onRefreshDeviceContacts()
                                        } else {
                                            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                        }
                                    },
                                    filled = false,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        if (quickContacts.isNotEmpty()) {
                            item { MetroSectionHeading("Quick-dial favorites") }
                            items(quickContacts, key = { "q_${it.id}" }) { contact ->
                                ContactRow(
                                    contact = contact,
                                    onCall = { triggerCall(contact.number, contact.name) },
                                    onMessage = { onMessage(contact.number) },
                                    onDelete = { onDeleteQuickContact(contact.id) },
                                )
                            }
                        }

                        if (deviceContacts.isNotEmpty()) {
                            item { MetroSectionHeading("Device contacts") }
                            items(deviceContacts, key = { "d_${it.id}" }) { contact ->
                                ContactRow(
                                    contact = contact,
                                    onCall = { triggerCall(contact.number, contact.name) },
                                    onMessage = { onMessage(contact.number) },
                                    onDelete = null,
                                )
                            }
                        }

                        if (quickContacts.isEmpty() && deviceContacts.isEmpty()) {
                            item {
                                MetroEmptyState(
                                    icon = Icons.Default.Contacts,
                                    title = "No contacts yet",
                                    subtitle = "Add a quick-dial favorite or load contacts from your device.",
                                )
                            }
                        }
                    }
                }
            }
        }

        MetroApplicationBar(
            primaryActions = listOf(
                MetroBarAction("dialpad", Icons.Default.Call) { selectedTab = 0 },
                MetroBarAction("history", Icons.Default.History) { selectedTab = 1 },
                MetroBarAction("add", Icons.Default.Add) { showAddContact = true },
            ),
            menuActions = listOf(
                "clear call history" to onClearHistory,
            ),
        )
    }

    if (showAddContact) {
        var name by remember { mutableStateOf("") }
        var number by remember { mutableStateOf(dialedNumber) }
        AlertDialog(
            onDismissRequest = { showAddContact = false },
            containerColor = cs.surfaceVariant,
            title = { Text("new favorite contact", color = cs.onBackground) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = number,
                        onValueChange = { number = it },
                        label = { Text("Phone number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank() && number.isNotBlank()) {
                        onSaveQuickContact(name, number, "Mobile")
                        showAddContact = false
                    }
                }) { Text("SAVE", color = BrandPhoneGreen) }
            },
            dismissButton = {
                TextButton(onClick = { showAddContact = false }) { Text("CANCEL", color = cs.onBackground) }
            },
        )
    }
}

@Composable
private fun ContactRow(
    contact: QuickContact,
    onCall: () -> Unit,
    onMessage: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCall)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(44.dp).background(extras.accent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(contact.name, style = MaterialTheme.typography.titleMedium, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${contact.number} · ${contact.label}", style = MaterialTheme.typography.bodySmall, color = extras.subtleText, maxLines = 1)
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clickable(onClick = onMessage)
                .semantics { contentDescription = "Message ${contact.name}" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.Message, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(20.dp))
        }
        if (onDelete != null) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clickable(onClick = onDelete)
                    .semantics { contentDescription = "Delete ${contact.name}" },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = extras.subtleText, modifier = Modifier.size(20.dp))
            }
        }
    }
    HorizontalDivider(color = extras.borderColor)
}
