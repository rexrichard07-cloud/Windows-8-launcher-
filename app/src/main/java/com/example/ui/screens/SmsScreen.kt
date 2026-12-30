package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.Message
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SmsRecord
import com.example.ui.components.MetroApplicationBar
import com.example.ui.components.MetroBarAction
import com.example.ui.components.MetroEmptyState
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.MetroSectionHeading
import com.example.ui.components.contentColorFor
import com.example.ui.theme.LocalMetroExtras
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SmsScreen(
    messages: List<SmsRecord>,
    prefillNumber: String,
    hubColor: Color? = null,
    outlinedBubbles: Boolean = false,
    showBatteryPercent: Boolean = false,
    onOpenHubSettings: () -> Unit = {},
    onConsumePrefill: () -> Unit,
    onSendSms: (number: String, body: String, name: String) -> Unit,
    onSaveDraft: (number: String, body: String) -> Unit,
    onDeleteRecord: (Long) -> Unit,
    onDeleteThread: (String) -> Unit,
    onCallNumber: (String) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    var selectedTab by remember { mutableIntStateOf(if (prefillNumber.isNotBlank()) 1 else 0) }
    var recipient by remember { mutableStateOf(prefillNumber) }
    var body by remember { mutableStateOf("") }
    var activeThreadNumber by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(prefillNumber) {
        if (prefillNumber.isNotBlank()) {
            recipient = prefillNumber
            selectedTab = 1
            onConsumePrefill()
        }
    }

    val sentMessages = remember(messages) { messages.filter { !it.isDraft } }
    val drafts = remember(messages) { messages.filter { it.isDraft } }
    val threads = remember(sentMessages) {
        sentMessages.groupBy { it.recipientNumber }
            .entries
            .sortedByDescending { it.value.maxOfOrNull { m -> m.timestamp } ?: 0L }
    }
    val dateFmt = remember { SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()) }

    val resolvedColor = hubColor ?: extras.accent
    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "messaging",
            tabs = listOf("threads", "compose", "drafts"),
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
            when {
                selectedTab == 0 && activeThreadNumber != null -> {
                    val threadMsgs = sentMessages.filter { it.recipientNumber == activeThreadNumber }.sortedBy { it.timestamp }
                    val threadTitle = threadMsgs.firstOrNull()?.recipientName ?: activeThreadNumber.orEmpty()
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(threadTitle, style = MaterialTheme.typography.headlineSmall, color = cs.onBackground)
                                Text(activeThreadNumber.orEmpty(), style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable { onCallNumber(activeThreadNumber.orEmpty()) }
                                    .semantics { contentDescription = "Call $threadTitle" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, tint = extras.accent)
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable {
                                        onDeleteThread(activeThreadNumber.orEmpty())
                                        activeThreadNumber = null
                                    }
                                    .semantics { contentDescription = "Delete thread" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, tint = extras.subtleText)
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(threadMsgs, key = { it.id }) { msg ->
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
                                            .then(
                                                if (outlinedBubbles) {
                                                    Modifier.border(1.5.dp, if (msg.isOutgoing) resolvedColor else extras.borderColor)
                                                } else {
                                                    Modifier
                                                },
                                            )
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                    ) {
                                        Text(
                                            text = msg.body,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = if (msg.isOutgoing && !outlinedBubbles) contentColorFor(resolvedColor) else cs.onBackground,
                                        )
                                    }
                                    Text(
                                        text = dateFmt.format(Date(msg.timestamp)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extras.subtleText,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = body,
                                onValueChange = { body = it },
                                placeholder = { Text("type a reply") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            MetroPrimaryButton(
                                text = "send",
                                enabled = body.isNotBlank(),
                                onClick = {
                                    onSendSms(activeThreadNumber.orEmpty(), body, threadTitle)
                                    body = ""
                                },
                            )
                        }
                    }
                }

                selectedTab == 0 -> {
                    if (threads.isEmpty()) {
                        MetroEmptyState(
                            icon = Icons.Default.Message,
                            title = "No messages yet",
                            subtitle = "Compose a text message to send via Android SMS and keep your Metro thread history here.",
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            items(threads, key = { it.key }) { (number, items) ->
                                val latest = items.maxByOrNull { it.timestamp } ?: return@items
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { activeThreadNumber = number }
                                        .padding(vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier.size(46.dp).background(extras.accent),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = latest.recipientName.take(1).uppercase(),
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = contentColorFor(extras.accent),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(
                                                text = latest.recipientName,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = cs.onBackground,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = dateFmt.format(Date(latest.timestamp)),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = extras.subtleText,
                                            )
                                        }
                                        Text(
                                            text = latest.body,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = extras.subtleText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                HorizontalDivider(color = extras.borderColor)
                            }
                        }
                    }
                }

                selectedTab == 1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MetroSectionHeading("New SMS message")
                        OutlinedTextField(
                            value = recipient,
                            onValueChange = { recipient = it },
                            label = { Text("To (phone number)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("sms_recipient_input"),
                        )
                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            label = { Text("Message") },
                            minLines = 5,
                            modifier = Modifier.fillMaxWidth().testTag("sms_body_input"),
                        )
                        Text(
                            text = "Sending saves this message in your Metro threads and opens Android's SMS sender prefilled so your carrier sends it securely.",
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.subtleText,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetroPrimaryButton(
                                text = "send sms",
                                enabled = recipient.isNotBlank() && body.isNotBlank(),
                                onClick = {
                                    onSendSms(recipient, body, "")
                                    activeThreadNumber = recipient.trim()
                                    body = ""
                                    selectedTab = 0
                                },
                                modifier = Modifier.weight(1f),
                                testTag = "sms_send_button",
                            )
                            MetroPrimaryButton(
                                text = "save draft",
                                enabled = body.isNotBlank(),
                                filled = false,
                                onClick = {
                                    onSaveDraft(recipient, body)
                                    body = ""
                                    selectedTab = 2
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                selectedTab == 2 -> {
                    if (drafts.isEmpty()) {
                        MetroEmptyState(
                            icon = Icons.Default.Drafts,
                            title = "No drafts",
                            subtitle = "Save unfinished messages from the compose tab to continue later.",
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            items(drafts, key = { it.id }) { draft ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, extras.borderColor)
                                        .clickable {
                                            recipient = draft.recipientNumber
                                            body = draft.body
                                            onDeleteRecord(draft.id)
                                            selectedTab = 1
                                        }
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = draft.recipientNumber.ifBlank { "No recipient" },
                                            style = MaterialTheme.typography.titleMedium,
                                            color = cs.onBackground,
                                        )
                                        Text(
                                            text = draft.body,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = extras.subtleText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clickable { onDeleteRecord(draft.id) }
                                            .semantics { contentDescription = "Delete draft" },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = extras.subtleText)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }
        }

        MetroApplicationBar(
            primaryActions = listOf(
                MetroBarAction("new", Icons.Default.Add) {
                    activeThreadNumber = null
                    selectedTab = 1
                },
                MetroBarAction("send", Icons.AutoMirrored.Filled.Send) {
                    if (selectedTab == 1 && recipient.isNotBlank() && body.isNotBlank()) {
                        onSendSms(recipient, body, "")
                        body = ""
                        selectedTab = 0
                    } else {
                        selectedTab = 1
                    }
                },
            ),
        )
    }
}
