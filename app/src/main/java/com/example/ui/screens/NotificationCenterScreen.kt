package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.CallMissed
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CallRecord
import com.example.data.NotificationCenterHelper
import com.example.data.NotificationItem
import com.example.data.SmsRecord
import com.example.ui.components.MetroEmptyState
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.theme.LocalMetroExtras
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun NotificationCenterScreen(
    notifications: List<NotificationItem>,
    missedCalls: List<CallRecord>,
    unreadSms: List<SmsRecord>,
    hubColor: Color,
    showBatteryPercent: Boolean = false,
    onClearOne: (String) -> Unit,
    onClearAll: () -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenPhone: () -> Unit,
    onOpenSms: () -> Unit,
    onOpenHubSettings: () -> Unit = {},
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0: all, 1: calls & sms, 2: apps
    var listenerEnabled by remember { mutableStateOf(NotificationCenterHelper.isListenerEnabled(context)) }
    val fmt = remember { SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()) }

    LaunchedEffect(Unit) {
        listenerEnabled = NotificationCenterHelper.isListenerEnabled(context)
        onMarkAllRead()
    }

    val filtered = remember(notifications, selectedTab) {
        when (selectedTab) {
            1 -> notifications.filter { it.category == "sms" || it.category == "call" }
            2 -> notifications.filter { it.category == "app" }
            else -> notifications
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "notifications",
            tabs = listOf("all (${notifications.size + missedCalls.size})", "calls & sms", "apps"),
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            onBack = onBack,
            accentOverride = hubColor,
            showBatteryPercent = showBatteryPercent,
            onOpenHubSettings = onOpenHubSettings,
        )

        if (!listenerEnabled) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .border(1.dp, hubColor)
                    .background(hubColor.copy(alpha = 0.14f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = hubColor)
                Column(modifier = Modifier.weight(1f)) {
                    Text("App notifications opt-in", style = MaterialTheme.typography.titleSmall, color = cs.onBackground)
                    Text(
                        "Enable Notification Access in Android Settings to mirror alerts from other apps.",
                        style = MaterialTheme.typography.bodySmall,
                        color = extras.subtleText,
                    )
                }
                Text(
                    text = "ENABLE",
                    style = MaterialTheme.typography.labelLarge,
                    color = hubColor,
                    modifier = Modifier
                        .clickable { NotificationCenterHelper.openListenerSettings(context) }
                        .padding(horizontal = 8.dp, vertical = 12.dp)
                        .testTag("notif_enable_listener"),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Missed calls: ${missedCalls.size} · Unread SMS: ${unreadSms.size}",
                style = MaterialTheme.typography.labelMedium,
                color = extras.subtleText,
            )
            if (notifications.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .clickable(onClick = onClearAll)
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .testTag("notif_clear_all"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = hubColor, modifier = Modifier.size(18.dp))
                    Text("CLEAR ALL", style = MaterialTheme.typography.labelSmall, color = hubColor)
                }
            }
        }

        if (filtered.isEmpty() && (selectedTab == 2 || (missedCalls.isEmpty() && unreadSms.isEmpty()))) {
            MetroEmptyState(
                icon = Icons.Default.Notifications,
                title = "All caught up",
                subtitle = "Missed calls, incoming SMS, and approved app alerts appear here.",
            )
        } else {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (selectedTab != 2 && missedCalls.isNotEmpty()) {
                    items(missedCalls.take(10), key = { "mc_${it.id}" }) { call ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenPhone)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.CallMissed, contentDescription = null, tint = cs.error, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Missed call · ${call.name}", style = MaterialTheme.typography.titleSmall, color = cs.onBackground)
                                Text("${call.number} · ${fmt.format(Date(call.timestamp))}", style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                            }
                        }
                        HorizontalDivider(color = extras.borderColor)
                    }
                }
                items(filtered, key = { it.key }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                when (item.category) {
                                    "sms" -> onOpenSms()
                                    "call" -> onOpenPhone()
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = when (item.category) {
                                "sms" -> Icons.Default.Message
                                "call" -> Icons.Default.CallMissed
                                else -> Icons.Default.Notifications
                            },
                            contentDescription = null,
                            tint = hubColor,
                            modifier = Modifier.size(22.dp).padding(top = 2.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(item.appLabel.uppercase(), style = MaterialTheme.typography.labelSmall, color = hubColor)
                                Text(fmt.format(Date(item.timestamp)), style = MaterialTheme.typography.labelSmall, color = extras.subtleText)
                            }
                            Text(item.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium), color = cs.onBackground)
                            if (item.body.isNotBlank()) {
                                Text(item.body, style = MaterialTheme.typography.bodySmall, color = extras.subtleText, maxLines = 3, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        IconButton(onClick = { onClearOne(item.key) }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear notification", tint = extras.subtleText, modifier = Modifier.size(18.dp))
                        }
                    }
                    HorizontalDivider(color = extras.borderColor)
                }
            }
        }
    }
}
