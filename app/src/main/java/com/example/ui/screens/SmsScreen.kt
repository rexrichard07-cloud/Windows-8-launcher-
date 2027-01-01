package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.BlockedNumber
import com.example.data.SmsRecord
import com.example.ui.components.MetroApplicationBar
import com.example.ui.components.MetroBarAction
import com.example.ui.components.MetroEmptyState
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.contentColorFor
import com.example.ui.theme.LocalMetroExtras
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SmsScreen(
    messages: List<SmsRecord>,
    blockedNumbers: List<BlockedNumber> = emptyList(),
    prefillNumber: String,
    hubColor: Color? = null,
    outlinedBubbles: Boolean = false,
    showBatteryPercent: Boolean = false,
    onOpenHubSettings: () -> Unit = {},
    onConsumePrefill: () -> Unit,
    onSendSms: (number: String, body: String, name: String, directSend: Boolean) -> Unit,
    onSaveDraft: (number: String, body: String) -> Unit,
    onMarkThreadRead: (String) -> Unit = {},
    onBlockNumber: (number: String, label: String) -> Unit = { _, _ -> },
    onUnblockNumber: (String) -> Unit = {},
    onDeleteRecord: (Long) -> Unit,
    onDeleteThread: (String) -> Unit,
    onCallNumber: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler {
        onBack()
    }

    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    var selectedTab by remember { mutableIntStateOf(if (prefillNumber.isNotBlank()) 1 else 0) }
    var recipient by remember { mutableStateOf(prefillNumber) }
    var body by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var activeThreadNumber by remember { mutableStateOf<String?>(null) }
    var confirmDeleteThread by remember { mutableStateOf<String?>(null) }
    var blockInput by remember { mutableStateOf("") }
    var hasSmsPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED,
        )
    }

    val smsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { res ->
        hasSmsPerm = res[Manifest.permission.SEND_SMS] == true || hasSmsPerm
    }

    LaunchedEffect(prefillNumber) {
        if (prefillNumber.isNotBlank()) {
            recipient = prefillNumber
            selectedTab = 1
            onConsumePrefill()
        }
    }

    val sentMessages = remember(messages) { messages.filter { !it.isDraft } }
    val drafts = remember(messages) { messages.filter { it.isDraft } }
    val threads = remember(sentMessages, searchQuery) {
        val q = searchQuery.trim()
        val filtered = if (q.isBlank()) sentMessages
        else sentMessages.filter {
            it.recipientName.contains(q, true) || it.recipientNumber.contains(q, true) || it.body.contains(q, true)
        }
        filtered.groupBy { it.recipientNumber }
            .entries
            .sortedByDescending { it.value.maxOfOrNull { m -> m.timestamp } ?: 0L }
    }
    val dateFmt = remember { SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()) }
    val resolvedColor = hubColor ?: extras.accent

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "messaging",
            tabs = listOf("threads", "compose", "drafts", "blocked"),
            selectedTab = selectedTab,
            onTabSelected = {
                activeThreadNumber = null
                selectedTab = it
            },
            onBack = {
                if (activeThreadNumber != null) {
                    activeThreadNumber = null
                } else {
                    onBack()
                }
            },
            accentOverride = resolvedColor,
            showBatteryPercent = showBatteryPercent,
            onOpenHubSettings = onOpenHubSettings,
        )

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val threadNum = activeThreadNumber
            when {
                threadNum != null -> {
                    val threadItems = remember(sentMessages, threadNum) {
                        sentMessages.filter { it.recipientNumber == threadNum }.sortedBy { it.timestamp }
                    }
                    LaunchedEffect(threadNum) {
                        onMarkThreadRead(threadNum)
                    }
                    val threadName = threadItems.lastOrNull()?.recipientName ?: threadNum
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(cs.surfaceVariant)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(threadName, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                                Text(threadNum, style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                            }
                            Row {
                                IconButton(onClick = { onCallNumber(threadNum) }) {
                                    Icon(Icons.Default.Call, contentDescription = "Call $threadName", tint = resolvedColor)
                                }
                                IconButton(onClick = { onBlockNumber(threadNum, threadName) }) {
                                    Icon(Icons.Default.Block, contentDescription = "Block $threadName", tint = cs.error)
                                }
                                IconButton(onClick = { confirmDeleteThread = threadNum }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete thread", tint = cs.error)
                                }
                            }
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(threadItems, key = { it.id }) { msg ->
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = if (msg.isOutgoing) Alignment.End else Alignment.Start,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                when {
                                                    outlinedBubbles -> Color.Transparent
                                                    msg.isOutgoing -> resolvedColor
                                                    else -> cs.surfaceVariant
                                                },
                                            )
                                            .border(
                                                width = if (outlinedBubbles) 1.5.dp else 0.dp,
                                                color = if (msg.isOutgoing) resolvedColor else extras.borderColor,
                                            )
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = msg.body,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = when {
                                                outlinedBubbles -> cs.onBackground
                                                msg.isOutgoing -> contentColorFor(resolvedColor)
                                                else -> cs.onBackground
                                            },
                                        )
                                    }
                                    Text(
                                        text = "${dateFmt.format(Date(msg.timestamp))}${if (msg.isOutgoing && msg.deliveryStatus.isNotBlank()) " · ${msg.deliveryStatus}" else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extras.subtleText,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(cs.surfaceVariant)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = body,
                                onValueChange = { body = it },
                                placeholder = { Text("Reply") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("sms_reply_input"),
                            )
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(resolvedColor)
                                    .clickable {
                                        if (body.isNotBlank()) {
                                            onSendSms(threadNum, body, threadName, hasSmsPerm)
                                            body = ""
                                        }
                                    }
                                    .testTag("sms_reply_send")
                                    .semantics { contentDescription = "Send reply" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = contentColorFor(resolvedColor))
                            }
                        }
                    }
                }

                selectedTab == 0 -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search messages or numbers") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).testTag("sms_search_input"),
                        )
                        if (threads.isEmpty()) {
                            MetroEmptyState(
                                icon = Icons.Default.Message,
                                title = "No messages yet",
                                subtitle = "Compose a text message or set Windows Phone 1020 as your default SMS app to receive SMS directly.",
                            )
                        } else {
                            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                items(threads, key = { it.key }) { (number, items) ->
                                    val latest = items.maxByOrNull { it.timestamp } ?: return@items
                                    val unreadCount = items.count { !it.isOutgoing && !it.isRead }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { activeThreadNumber = number }
                                            .padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier.size(42.dp).background(resolvedColor),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                latest.recipientName.take(1).uppercase(),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = contentColorFor(resolvedColor),
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text(
                                                    latest.recipientName,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontWeight = if (unreadCount > 0) FontWeight.Bold else FontWeight.Normal,
                                                    ),
                                                    color = cs.onBackground,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(dateFmt.format(Date(latest.timestamp)), style = MaterialTheme.typography.labelSmall, color = extras.subtleText)
                                            }
                                            Text(
                                                latest.body,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (unreadCount > 0) cs.onBackground else extras.subtleText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (unreadCount > 0) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier.background(resolvedColor).padding(horizontal = 8.dp, vertical = 3.dp),
                                            ) {
                                                Text("$unreadCount", style = MaterialTheme.typography.labelSmall, color = contentColorFor(resolvedColor))
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = extras.borderColor)
                                }
                            }
                        }
                    }
                }

                selectedTab == 1 -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (!hasSmsPerm) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, resolvedColor)
                                    .background(resolvedColor.copy(alpha = 0.14f))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    "Allow SMS permission to send directly (or send via system app).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onBackground,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    "ALLOW",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = resolvedColor,
                                    modifier = Modifier
                                        .clickable {
                                            smsPermLauncher.launch(
                                                arrayOf(Manifest.permission.SEND_SMS, Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS),
                                            )
                                        }
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                )
                            }
                        }
                        OutlinedTextField(
                            value = recipient,
                            onValueChange = { recipient = it },
                            label = { Text("Recipient phone number") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("sms_recipient_input"),
                        )
                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            label = { Text("Message") },
                            minLines = 4,
                            modifier = Modifier.fillMaxWidth().testTag("sms_body_input"),
                        )
                        MetroPrimaryButton(
                            text = if (hasSmsPerm) "Send SMS now" else "Send via system SMS",
                            icon = Icons.AutoMirrored.Filled.Send,
                            onClick = {
                                if (recipient.isNotBlank() && body.isNotBlank()) {
                                    onSendSms(recipient, body, "", hasSmsPerm)
                                    body = ""
                                    selectedTab = 0
                                }
                            },
                            modifier = Modifier.testTag("sms_send_btn"),
                        )
                        MetroPrimaryButton(
                            text = "Save as draft",
                            icon = Icons.Default.Drafts,
                            onClick = {
                                if (body.isNotBlank()) {
                                    onSaveDraft(recipient, body)
                                    body = ""
                                    selectedTab = 2
                                }
                            },
                            modifier = Modifier.testTag("sms_draft_btn"),
                        )
                    }
                }

                selectedTab == 2 -> {
                    if (drafts.isEmpty()) {
                        MetroEmptyState(icon = Icons.Default.Drafts, title = "No drafts", subtitle = "Saved SMS drafts appear here.")
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(drafts, key = { it.id }) { draft ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            recipient = draft.recipientNumber
                                            body = draft.body
                                            selectedTab = 1
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(draft.recipientNumber.ifBlank { "No recipient" }, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                                        Text(draft.body, style = MaterialTheme.typography.bodySmall, color = extras.subtleText, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(onClick = { onDeleteRecord(draft.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete draft", tint = cs.error)
                                    }
                                }
                                HorizontalDivider(color = extras.borderColor)
                            }
                        }
                    }
                }

                else -> {
                    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = blockInput,
                                onValueChange = { blockInput = it },
                                label = { Text("Block phone number") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("sms_block_input"),
                            )
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(resolvedColor)
                                    .clickable {
                                        if (blockInput.isNotBlank()) {
                                            onBlockNumber(blockInput, "Blocked")
                                            blockInput = ""
                                        }
                                    }
                                    .semantics { contentDescription = "Block number" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Default.Block, contentDescription = null, tint = contentColorFor(resolvedColor))
                            }
                        }
                        if (blockedNumbers.isEmpty()) {
                            MetroEmptyState(icon = Icons.Default.Block, title = "No blocked numbers", subtitle = "Blocked senders won't appear in incoming SMS.")
                        } else {
                            LazyColumn(modifier = Modifier.weight(1f)) {
                                items(blockedNumbers, key = { it.normalizedNumber }) { b ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(b.displayNumber, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                                            if (b.label.isNotBlank()) Text(b.label, style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                                        }
                                        TextButton(onClick = { onUnblockNumber(b.normalizedNumber) }) {
                                            Text("UNBLOCK", color = resolvedColor)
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

        MetroApplicationBar(
            primaryActions = listOf(
                MetroBarAction("new", Icons.Default.Add) { activeThreadNumber = null; selectedTab = 1 },
                MetroBarAction("blocked", Icons.Default.Block) { activeThreadNumber = null; selectedTab = 3 },
            ),
        )
    }

    confirmDeleteThread?.let { num ->
        AlertDialog(
            onDismissRequest = { confirmDeleteThread = null },
            containerColor = cs.surfaceVariant,
            title = { Text("Delete conversation?", color = cs.onBackground) },
            text = { Text("All messages with $num in this app will be removed.", color = extras.subtleText) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteThread(num)
                        activeThreadNumber = null
                        confirmDeleteThread = null
                    },
                ) { Text("DELETE", color = cs.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteThread = null }) { Text("CANCEL", color = cs.onBackground) }
            },
        )
    }
}
