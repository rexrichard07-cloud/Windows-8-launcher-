package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.DefaultLauncherHelper
import com.example.data.DialResult
import com.example.data.QuickContact
import com.example.data.TelecomDialerHelper
import com.example.ui.components.MetroApplicationBar
import com.example.ui.components.MetroBarAction
import com.example.ui.components.MetroEmptyState
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.MetroSectionHeading
import com.example.ui.components.contentColorFor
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
    isDefaultDialer: Boolean = false,
    prefillNumber: String = "",
    callError: DialResult.Error? = null,
    hubColor: Color = BrandPhoneGreen,
    playDtmf: Boolean = true,
    showBatteryPercent: Boolean = false,
    onOpenHubSettings: () -> Unit = {},
    onConsumePrefill: () -> Unit = {},
    onClearError: () -> Unit = {},
    onSyncSystemCallLog: () -> Unit = {},
    onOpenContactsHub: () -> Unit = {},
    onRefreshRoleStatus: () -> Unit = {},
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
    var historyFilter by remember { mutableStateOf("all") }
    var contactQuery by remember { mutableStateOf("") }
    var showAddContact by remember { mutableStateOf(false) }
    var confirmClearHistory by remember { mutableStateOf(false) }
    var pendingDeleteCall by remember { mutableStateOf<CallRecord?>(null) }
    var pendingCallTarget by remember { mutableStateOf<Pair<String, String>?>(null) }

    var hasContactsPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var hasCallLogPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED,
        )
    }

    val dialerPermissions = remember {
        buildList {
            add(Manifest.permission.CALL_PHONE)
            add(Manifest.permission.READ_PHONE_STATE)
            add(Manifest.permission.READ_CALL_LOG)
            add(Manifest.permission.ANSWER_PHONE_CALLS)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    val toneGenerator = remember {
        runCatching { ToneGenerator(AudioManager.STREAM_DTMF, 65) }.getOrNull()
    }
    DisposableEffect(Unit) {
        onDispose { runCatching { toneGenerator?.release() } }
    }

    val callPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        hasCallLogPerm = results[Manifest.permission.READ_CALL_LOG] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED
        if (hasCallLogPerm) onSyncSystemCallLog()
        val callGranted = results[Manifest.permission.CALL_PHONE] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
        val target = pendingCallTarget
        pendingCallTarget = null
        if (callGranted && target != null) {
            onClearError()
            onCall(target.first, target.second)
        }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasContactsPerm = granted
        if (granted) onRefreshDeviceContacts()
    }

    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        onRefreshRoleStatus()
        onSyncSystemCallLog()
    }

    LaunchedEffect(prefillNumber) {
        if (prefillNumber.isNotBlank()) {
            dialedNumber = TelecomDialerHelper.sanitizeForDial(prefillNumber)
            selectedTab = 0
            onConsumePrefill()
        }
    }

    LaunchedEffect(Unit) {
        if (hasContactsPerm && deviceContacts.isEmpty()) {
            onRefreshDeviceContacts()
        }
        if (hasCallLogPerm) {
            onSyncSystemCallLog()
        }
    }

    fun triggerCall(number: String, name: String = "") {
        val cleaned = TelecomDialerHelper.sanitizeForDial(number)
        if (cleaned.isBlank()) {
            onCall("", name)
            return
        }
        val needsDirect = isDefaultDialer || directCallEnabled
        val hasCallPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
        if (needsDirect && !hasCallPerm) {
            pendingCallTarget = cleaned to name
            callPermissionLauncher.launch(dialerPermissions)
            return
        }
        onClearError()
        onCall(cleaned, name)
    }

    val filteredCallLog = remember(callLog, historyFilter) {
        if (historyFilter == "all") callLog
        else callLog.filter { it.callType.equals(historyFilter, ignoreCase = true) }
    }

    val filteredQuickContacts = remember(quickContacts, contactQuery) {
        val q = contactQuery.trim()
        if (q.isBlank()) quickContacts
        else quickContacts.filter { it.name.contains(q, true) || it.number.contains(q, true) }
    }
    val filteredDeviceContacts = remember(deviceContacts, contactQuery) {
        val q = contactQuery.trim()
        if (q.isBlank()) deviceContacts
        else deviceContacts.filter { it.name.contains(q, true) || it.number.contains(q, true) }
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

        // Compact Default Dialer Role prompt when not yet default
        if (!isDefaultDialer && selectedTab == 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(hubColor.copy(alpha = 0.14f))
                    .border(1.dp, hubColor.copy(alpha = 0.55f))
                    .clickable {
                        runCatching { roleLauncher.launch(DefaultLauncherHelper.createRequestDialerIntent(context)) }
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("phone_set_default_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Set as default Phone app for incoming calls",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onBackground,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Text(
                    text = "SET DEFAULT",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = hubColor,
                )
            }
        }

        // Error banner for SIM, Airplane mode, invalid number, permission, or Telecom failures
        callError?.let { err ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFD13438).copy(alpha = 0.18f))
                    .border(1.dp, Color(0xFFD13438))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("phone_error_banner"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFD13438), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = err.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(onClick = onClearError)
                            .semantics { contentDescription = "Dismiss error" },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(18.dp))
                    }
                }
                Text(err.message, style = MaterialTheme.typography.bodySmall, color = cs.onBackground.copy(alpha = 0.9f))
                if (err.needsPermission) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "GRANT PERMISSIONS",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = hubColor,
                        modifier = Modifier
                            .clickable {
                                pendingCallTarget = dialedNumber.takeIf { it.isNotBlank() }?.let { it to "" }
                                callPermissionLauncher.launch(dialerPermissions)
                            }
                            .padding(vertical = 6.dp),
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        // Number display with + button, Clear button, and Backspace
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable {
                                        if (!dialedNumber.startsWith("+")) dialedNumber = "+$dialedNumber"
                                    }
                                    .testTag("dial_plus_button")
                                    .semantics { contentDescription = "Add international plus prefix" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "+",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = hubColor,
                                )
                            }

                            Text(
                                text = dialedNumber.ifEmpty { "enter number" },
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontSize = when {
                                        dialedNumber.length > 15 -> 22.sp
                                        dialedNumber.length > 11 -> 26.sp
                                        else -> 34.sp
                                    },
                                ),
                                color = if (dialedNumber.isEmpty()) extras.subtleText else cs.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f).testTag("dial_number_display"),
                            )

                            if (dialedNumber.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clickable { dialedNumber = "" }
                                        .testTag("dial_clear_button")
                                        .semantics { contentDescription = "Clear number" },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = null,
                                        tint = extras.subtleText,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .combinedClickable(
                                            onClick = { dialedNumber = dialedNumber.dropLast(1) },
                                            onLongClick = { dialedNumber = "" },
                                        )
                                        .testTag("dial_backspace_button")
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
                                            .height(64.dp)
                                            .background(cs.surfaceVariant)
                                            .border(
                                                width = if (extras.highContrast) 1.5.dp else 1.dp,
                                                color = extras.borderColor,
                                            )
                                            .combinedClickable(
                                                role = Role.Button,
                                                onClick = {
                                                    if (dialedNumber.length < 32) {
                                                        dialedNumber += key.digit
                                                    }
                                                    if (playDtmf) runCatching { toneGenerator?.startTone(key.tone, 90) }
                                                },
                                                onLongClick = {
                                                    if (key.digit == "0" && dialedNumber.length < 32) {
                                                        dialedNumber += "+"
                                                    } else if (key.digit == "*" && dialedNumber.isNotEmpty() && dialedNumber.length < 32) {
                                                        dialedNumber += ","
                                                    } else if (key.digit == "#" && dialedNumber.isNotEmpty() && dialedNumber.length < 32) {
                                                        dialedNumber += ";"
                                                    }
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

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MetroPrimaryButton(
                                text = "call",
                                icon = Icons.Default.Call,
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
                                testTag = "phone_save_contact_button",
                            )
                        }
                    }
                }

                1 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            listOf("all", "missed", "incoming", "outgoing").forEach { filter ->
                                val active = historyFilter == filter
                                Box(
                                    modifier = Modifier
                                        .height(38.dp)
                                        .background(if (active) hubColor else cs.surfaceVariant)
                                        .border(1.dp, if (active) hubColor else extras.borderColor)
                                        .clickable { historyFilter = filter }
                                        .padding(horizontal = 14.dp)
                                        .testTag("history_filter_$filter"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = filter.uppercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = if (active) contentColorFor(hubColor) else cs.onBackground,
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(cs.surfaceVariant)
                                    .border(1.dp, extras.borderColor)
                                    .clickable {
                                        if (hasCallLogPerm) {
                                            onSyncSystemCallLog()
                                        } else {
                                            callPermissionLauncher.launch(dialerPermissions)
                                        }
                                    }
                                    .semantics { contentDescription = "Sync Android call history" }
                                    .testTag("history_sync_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = null, tint = hubColor, modifier = Modifier.size(18.dp))
                            }
                        }

                        if (filteredCallLog.isEmpty()) {
                            MetroEmptyState(
                                icon = Icons.Default.History,
                                title = if (historyFilter == "all") "No recent calls" else "No $historyFilter calls",
                                subtitle = "Real incoming, outgoing, and missed calls appear here with duration and timestamps.",
                            )
                        } else {
                            val fmt = remember { SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()) }
                            LazyColumn(
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            ) {
                                items(filteredCallLog, key = { it.id }) { call ->
                                    val isMissed = call.callType == "missed"
                                    val isIncoming = call.callType == "incoming"
                                    val dirIcon = when {
                                        isMissed -> Icons.AutoMirrored.Filled.CallMissed
                                        isIncoming -> Icons.AutoMirrored.Filled.CallReceived
                                        else -> Icons.AutoMirrored.Filled.CallMade
                                    }
                                    val badgeColor = when {
                                        isMissed -> Color(0xFFD13438)
                                        isIncoming -> hubColor
                                        else -> cs.surfaceVariant
                                    }
                                    val iconTint = if (isMissed || isIncoming) Color.White else cs.onBackground
                                    val metaDuration = if (isMissed) {
                                        "Missed"
                                    } else if (call.durationSec > 0L) {
                                        TelecomDialerHelper.formatDuration(call.durationSec)
                                    } else {
                                        call.callType.replaceFirstChar { it.uppercase() }
                                    }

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
                                                .background(badgeColor)
                                                .border(1.dp, if (isMissed || isIncoming) badgeColor else extras.borderColor),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(dirIcon, contentDescription = call.callType, tint = iconTint, modifier = Modifier.size(20.dp))
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = call.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (isMissed) Color(0xFFD13438) else cs.onBackground,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${call.number} · ${fmt.format(Date(call.timestamp))} · $metaDuration",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = extras.subtleText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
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
                                                .clickable { pendingDeleteCall = call }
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
                }

                2 -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        item {
                            OutlinedTextField(
                                value = contactQuery,
                                onValueChange = { contactQuery = it },
                                placeholder = { Text("Search contacts by name or number") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp).testTag("phone_contacts_search"),
                            )
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                MetroPrimaryButton(
                                    text = "add favorite",
                                    onClick = { showAddContact = true },
                                    accentColor = hubColor,
                                    modifier = Modifier.weight(1f),
                                )
                                MetroPrimaryButton(
                                    text = if (hasContactsPerm) "sync" else "load contacts",
                                    onClick = {
                                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                                            hasContactsPerm = true
                                            onRefreshDeviceContacts()
                                        } else {
                                            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                        }
                                    },
                                    filled = false,
                                    modifier = Modifier.weight(1f),
                                )
                                MetroPrimaryButton(
                                    text = "people",
                                    onClick = onOpenContactsHub,
                                    filled = false,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        if (filteredQuickContacts.isNotEmpty()) {
                            item { MetroSectionHeading("Quick-dial favorites") }
                            items(filteredQuickContacts, key = { "q_${it.id}" }) { contact ->
                                ContactRow(
                                    contact = contact,
                                    onCall = { triggerCall(contact.number, contact.name) },
                                    onMessage = { onMessage(contact.number) },
                                    onDelete = { onDeleteQuickContact(contact.id) },
                                )
                            }
                        }

                        if (filteredDeviceContacts.isNotEmpty()) {
                            item { MetroSectionHeading("Device contacts (${filteredDeviceContacts.size})") }
                            items(filteredDeviceContacts, key = { "d_${it.id}" }) { contact ->
                                ContactRow(
                                    contact = contact,
                                    onCall = { triggerCall(contact.number, contact.name) },
                                    onMessage = { onMessage(contact.number) },
                                    onDelete = null,
                                )
                            }
                        }

                        if (filteredQuickContacts.isEmpty() && filteredDeviceContacts.isEmpty()) {
                            item {
                                MetroEmptyState(
                                    icon = Icons.Default.Contacts,
                                    title = if (contactQuery.isBlank()) "No contacts yet" else "No matching contacts",
                                    subtitle = if (contactQuery.isBlank()) "Add a quick-dial favorite or load contacts from your Android device." else "Try a different name or phone number.",
                                )
                            }
                        }
                    }
                }
            }
        }

        MetroApplicationBar(
            primaryActions = listOf(
                MetroBarAction("dialpad", Icons.Default.Call, "phone_bar_dialpad") { selectedTab = 0 },
                MetroBarAction("history", Icons.Default.History, "phone_bar_history") { selectedTab = 1 },
                MetroBarAction("add", Icons.Default.Add, "phone_bar_add") { showAddContact = true },
            ),
            menuActions = listOf(
                "sync android call log" to {
                    if (hasCallLogPerm) onSyncSystemCallLog() else callPermissionLauncher.launch(dialerPermissions)
                },
                "set as default phone app" to {
                    runCatching { roleLauncher.launch(DefaultLauncherHelper.createRequestDialerIntent(context)) }
                },
                "open people hub" to onOpenContactsHub,
                "clear call history" to { confirmClearHistory = true },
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
                }) { Text("SAVE", color = hubColor) }
            },
            dismissButton = {
                TextButton(onClick = { showAddContact = false }) { Text("CANCEL", color = cs.onBackground) }
            },
        )
    }

    pendingDeleteCall?.let { rec ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCall = null },
            containerColor = cs.surfaceVariant,
            title = { Text("delete call record?", color = cs.onBackground) },
            text = { Text("Remove ${rec.name} (${rec.number}) from call history?", color = extras.subtleText) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteCall(rec.id)
                    pendingDeleteCall = null
                }) { Text("DELETE", color = Color(0xFFD13438)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCall = null }) { Text("CANCEL", color = cs.onBackground) }
            },
        )
    }

    if (confirmClearHistory) {
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            containerColor = cs.surfaceVariant,
            title = { Text("clear all call history?", color = cs.onBackground) },
            text = { Text("This deletes all saved call history records inside Metro Phone.", color = extras.subtleText) },
            confirmButton = {
                TextButton(onClick = {
                    onClearHistory()
                    confirmClearHistory = false
                }) { Text("CLEAR ALL", color = Color(0xFFD13438)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearHistory = false }) { Text("CANCEL", color = cs.onBackground) }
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
