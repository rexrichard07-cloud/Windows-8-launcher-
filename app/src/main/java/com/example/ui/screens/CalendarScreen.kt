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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CalendarEvent
import com.example.data.SystemActionsHelper
import com.example.ui.components.MetroApplicationBar
import com.example.ui.components.MetroBarAction
import com.example.ui.components.MetroEmptyState
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.MetroSectionHeading
import com.example.ui.theme.BrandCalendarPurple
import com.example.ui.theme.LocalMetroExtras
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CalendarScreen(
    events: List<CalendarEvent>,
    hubColor: Color = BrandCalendarPurple,
    showBatteryPercent: Boolean = false,
    onOpenHubSettings: () -> Unit = {},
    onSaveEvent: (title: String, dateIso: String, start: String, end: String, location: String, notes: String) -> Unit,
    onDeleteEvent: (Long) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val today = remember { LocalDate.now() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(today) }

    var title by remember { mutableStateOf("") }
    var startTime by remember { mutableStateOf("09:00") }
    var endTime by remember { mutableStateOf("10:00") }
    var location by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    val eventDates = remember(events) { events.map { it.dateIso }.toSet() }
    val dayEvents = remember(events, selectedDate) {
        events.filter { it.dateIso == selectedDate.toString() }
    }

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "calendar",
            tabs = listOf("month", "agenda", "new event"),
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
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp).clickable { currentMonth = currentMonth.minusMonths(1) }
                                    .semantics { contentDescription = "Previous month" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = cs.onBackground)
                            }
                            Text(
                                text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())).lowercase(),
                                style = MaterialTheme.typography.headlineSmall,
                                color = cs.onBackground,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier.size(48.dp).clickable { currentMonth = currentMonth.plusMonths(1) }
                                    .semantics { contentDescription = "Next month" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = cs.onBackground)
                            }
                        }

                        // Day of week header
                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("S", "M", "T", "W", "T", "F", "S").forEach { dow ->
                                Text(
                                    text = dow,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = extras.subtleText,
                                    modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                                )
                            }
                        }

                        val firstDay = currentMonth.atDay(1)
                        val startOffset = firstDay.dayOfWeek.value % 7
                        val totalDays = currentMonth.lengthOfMonth()
                        val cells = List(startOffset) { null } + (1..totalDays).map { currentMonth.atDay(it) }
                        val rows = cells.chunked(7)

                        rows.forEach { week ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                week.forEach { date ->
                                    if (date == null) {
                                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                    } else {
                                        val isToday = date == today
                                        val isSelected = date == selectedDate
                                        val hasEvent = eventDates.contains(date.toString())
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .background(
                                                    when {
                                                        isToday -> BrandCalendarPurple
                                                        isSelected -> cs.surfaceVariant
                                                        else -> Color.Transparent
                                                    },
                                                )
                                                .border(
                                                    width = if (isSelected && !isToday) 2.dp else 0.5.dp,
                                                    color = if (isSelected && !isToday) BrandCalendarPurple else extras.borderColor.copy(alpha = 0.5f),
                                                )
                                                .clickable { selectedDate = date }
                                                .semantics { contentDescription = "${date.dayOfMonth} ${date.month.name}${if (hasEvent) ", has event" else ""}" },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = date.dayOfMonth.toString(),
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                                ),
                                                color = if (isToday) Color.White else cs.onBackground,
                                            )
                                            if (hasEvent) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomCenter)
                                                        .padding(bottom = 4.dp)
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isToday) Color.White else BrandCalendarPurple),
                                                )
                                            }
                                        }
                                    }
                                }
                                repeat(7 - week.size) {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                }
                            }
                        }

                        MetroSectionHeading(selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d")))
                        if (dayEvents.isEmpty()) {
                            Text(
                                text = "No events scheduled for this day.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = extras.subtleText,
                                modifier = Modifier.padding(bottom = 12.dp),
                            )
                        } else {
                            dayEvents.forEach { ev ->
                                EventCard(
                                    event = ev,
                                    onExport = { SystemActionsHelper.exportCalendarEvent(context, ev) },
                                    onDelete = { onDeleteEvent(ev.id) },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                1 -> {
                    if (events.isEmpty()) {
                        MetroEmptyState(
                            icon = Icons.Default.CalendarMonth,
                            title = "Your agenda is clear",
                            subtitle = "Add events in the New Event tab to see them here and on your Start live tile.",
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            items(events, key = { it.id }) { ev ->
                                EventCard(
                                    event = ev,
                                    onExport = { SystemActionsHelper.exportCalendarEvent(context, ev) },
                                    onDelete = { onDeleteEvent(ev.id) },
                                )
                            }
                        }
                    }
                }

                2 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetroSectionHeading("Schedule on $selectedDate")
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Event title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("calendar_title_input"),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = startTime,
                                onValueChange = { startTime = it },
                                label = { Text("Start (HH:mm)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = endTime,
                                onValueChange = { endTime = it },
                                label = { Text("End (HH:mm)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        OutlinedTextField(
                            value = location,
                            onValueChange = { location = it },
                            label = { Text("Location (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Notes (optional)") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        MetroPrimaryButton(
                            text = "save event",
                            enabled = title.isNotBlank(),
                            accentColor = BrandCalendarPurple,
                            onClick = {
                                onSaveEvent(title, selectedDate.toString(), startTime, endTime, location, notes)
                                title = ""
                                location = ""
                                notes = ""
                                selectedTab = 0
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "calendar_save_button",
                        )
                    }
                }
            }
        }

        MetroApplicationBar(
            primaryActions = listOf(
                MetroBarAction("today", Icons.Default.Today) {
                    currentMonth = YearMonth.now()
                    selectedDate = today
                    selectedTab = 0
                },
                MetroBarAction("new", Icons.Default.Add) { selectedTab = 2 },
            ),
        )
    }
}

@Composable
private fun EventCard(
    event: CalendarEvent,
    onExport: () -> Unit,
    onDelete: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .border(1.dp, extras.borderColor),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.width(6.dp).height(76.dp).background(BrandCalendarPurple))
        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(event.title, style = MaterialTheme.typography.titleMedium, color = cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${event.dateIso} · ${event.startTime}–${event.endTime}", style = MaterialTheme.typography.bodySmall, color = BrandCalendarPurple)
            if (event.location.isNotBlank()) {
                Text(event.location, style = MaterialTheme.typography.bodySmall, color = extras.subtleText, maxLines = 1)
            }
        }
        Box(
            modifier = Modifier.size(48.dp).clickable(onClick = onExport)
                .semantics { contentDescription = "Export ${event.title} to system calendar" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.OpenInNew, contentDescription = null, tint = cs.onBackground, modifier = Modifier.size(18.dp))
        }
        Box(
            modifier = Modifier.size(48.dp).clickable(onClick = onDelete)
                .semantics { contentDescription = "Delete ${event.title}" },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.Delete, contentDescription = null, tint = extras.subtleText, modifier = Modifier.size(18.dp))
        }
    }
}
