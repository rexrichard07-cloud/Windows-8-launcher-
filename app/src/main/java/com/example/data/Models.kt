package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TileSize(val code: Int, val spanUnits: Int, val rowUnits: Int, val label: String) {
    SMALL(0, 1, 1, "Small"),
    MEDIUM(1, 2, 2, "Medium"),
    WIDE(2, 4, 2, "Wide");

    fun next(): TileSize = when (this) {
        SMALL -> MEDIUM
        MEDIUM -> WIDE
        WIDE -> SMALL
    }

    companion object {
        fun fromCode(code: Int): TileSize = entries.firstOrNull { it.code == code } ?: MEDIUM
    }
}

enum class HubRoute(val key: String, val label: String) {
    HOME("home", "start"),
    PHONE("phone", "phone"),
    SMS("sms", "messaging"),
    BROWSER("browser", "explorer"),
    FACEBOOK("facebook", "facebook"),
    YOUTUBE("youtube", "youtube"),
    CALENDAR("calendar", "calendar"),
    FILES("files", "files"),
    CALCULATOR("calculator", "calculator"),
    SETTINGS("settings", "settings"),
    CORTANA("cortana", "cortana"),
    VIDEO("video", "video"),
    MUSIC("music", "music"),
    WHATSAPP("whatsapp", "whatsapp");

    companion object {
        fun fromKey(key: String): HubRoute? = entries.firstOrNull { it.key == key }
    }
}

@Entity(tableName = "pinned_tiles")
data class PinnedTile(
    @PrimaryKey val id: String,
    val title: String,
    val targetType: String, // "hub" or "app"
    val targetValue: String, // HubRoute.key or packageName
    val sizeCode: Int = TileSize.MEDIUM.code,
    val colorKey: String = "accent", // "accent" or fixed brand key ("facebook", "youtube", "phone", etc.)
    val position: Int = 0,
    val isLiveTile: Boolean = false,
)

@Entity(tableName = "call_log")
data class CallRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val number: String,
    val callType: String, // "outgoing", "incoming", "missed"
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "sms_messages")
data class SmsRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipientName: String,
    val recipientNumber: String,
    val body: String,
    val isOutgoing: Boolean = true,
    val isDraft: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "calendar_events")
data class CalendarEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val dateIso: String, // YYYY-MM-DD
    val startTime: String, // HH:mm
    val endTime: String, // HH:mm
    val location: String = "",
    val notes: String = "",
    val colorKey: String = "accent",
)

@Entity(tableName = "browser_bookmarks")
data class BrowserBookmark(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "browser_history")
data class BrowserHistoryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "calc_history")
data class CalcHistoryEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val expression: String,
    val result: String,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "quick_contacts")
data class QuickContact(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val number: String,
    val label: String = "Mobile",
)

fun defaultStartTiles(): List<PinnedTile> = listOf(
    PinnedTile("hub_phone", "Phone", "hub", HubRoute.PHONE.key, TileSize.MEDIUM.code, "phone", 0, true),
    PinnedTile("hub_sms", "Messaging", "hub", HubRoute.SMS.key, TileSize.MEDIUM.code, "accent", 1, true),
    PinnedTile("hub_calendar", "Calendar", "hub", HubRoute.CALENDAR.key, TileSize.WIDE.code, "calendar", 2, true),
    PinnedTile("hub_browser", "Explorer", "hub", HubRoute.BROWSER.key, TileSize.MEDIUM.code, "explorer", 3, true),
    PinnedTile("hub_calculator", "Calculator", "hub", HubRoute.CALCULATOR.key, TileSize.SMALL.code, "calc", 4, false),
    PinnedTile("hub_files", "Files", "hub", HubRoute.FILES.key, TileSize.SMALL.code, "files", 5, false),
    PinnedTile("hub_settings", "Settings", "hub", HubRoute.SETTINGS.key, TileSize.SMALL.code, "settings", 6, false),
    PinnedTile("hub_facebook", "Facebook", "hub", HubRoute.FACEBOOK.key, TileSize.SMALL.code, "facebook", 7, false),
    PinnedTile("hub_youtube", "YouTube", "hub", HubRoute.YOUTUBE.key, TileSize.WIDE.code, "youtube", 8, true),
    PinnedTile("hub_cortana", "Cortana", "hub", HubRoute.CORTANA.key, TileSize.MEDIUM.code, "cortana", 9, true),
    PinnedTile("hub_video", "Video", "hub", HubRoute.VIDEO.key, TileSize.MEDIUM.code, "video", 10, false),
    PinnedTile("hub_music", "Music", "hub", HubRoute.MUSIC.key, TileSize.WIDE.code, "music", 11, true),
    PinnedTile("hub_whatsapp", "WhatsApp", "hub", HubRoute.WHATSAPP.key, TileSize.MEDIUM.code, "whatsapp", 12, false),
)

fun defaultBookmarks(): List<BrowserBookmark> = listOf(
    BrowserBookmark(title = "Wikipedia", url = "https://en.m.wikipedia.org"),
    BrowserBookmark(title = "DuckDuckGo", url = "https://duckduckgo.com"),
    BrowserBookmark(title = "BBC News", url = "https://www.bbc.com/news"),
    BrowserBookmark(title = "GitHub", url = "https://github.com"),
    BrowserBookmark(title = "Reddit", url = "https://www.reddit.com"),
    BrowserBookmark(title = "OpenStreetMap", url = "https://www.openstreetmap.org"),
)
