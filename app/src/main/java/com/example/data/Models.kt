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
    CONTACTS("contacts", "people"),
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
    WHATSAPP("whatsapp", "whatsapp"),
    NOTIFICATIONS("notifications", "notifications"),
    PHOTOS("photos", "photos"),
    WEATHER("weather", "weather"),
    TV("tv", "live tv"),
    STORE("store", "store"),
    RADIO("radio", "fm radio");

    companion object {
        fun fromKey(key: String): HubRoute? = entries.firstOrNull { it.key == key }
    }
}

@Entity(tableName = "pinned_tiles")
data class PinnedTile(
    @PrimaryKey val id: String,
    val title: String,
    val targetType: String, // "hub", "app", or "folder"
    val targetValue: String, // HubRoute.key, packageName, or folderId
    val sizeCode: Int = TileSize.MEDIUM.code,
    val colorKey: String = "accent",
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
    val durationSec: Long = 0L,
    val callKey: String = "",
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
    val isRead: Boolean = true,
    val deliveryStatus: String = "saved", // "saved", "sending", "sent", "delivered", "failed"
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

@Entity(tableName = "blocked_numbers")
data class BlockedNumber(
    @PrimaryKey val normalizedNumber: String,
    val displayNumber: String,
    val label: String = "",
    val blockedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "music_playlists")
data class MusicPlaylist(
    @PrimaryKey val id: String,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "playlist_tracks", primaryKeys = ["playlistId", "trackUri"])
data class PlaylistTrack(
    val playlistId: String,
    val trackUri: String,
    val title: String,
    val artist: String,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "app_folders")
data class AppFolder(
    @PrimaryKey val id: String,
    val name: String,
    val colorKey: String = "accent",
    val memberIdsCsv: String = "", // comma-separated tile target IDs or package names
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "notifications")
data class NotificationItem(
    @PrimaryKey val key: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val body: String,
    val category: String = "app", // "call", "sms", "app"
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
)

fun defaultStartTiles(): List<PinnedTile> = listOf(
    PinnedTile("hub_phone", "Phone", "hub", HubRoute.PHONE.key, TileSize.MEDIUM.code, "phone", 0, true),
    PinnedTile("hub_sms", "Messaging", "hub", HubRoute.SMS.key, TileSize.MEDIUM.code, "accent", 1, true),
    PinnedTile("hub_contacts", "People", "hub", HubRoute.CONTACTS.key, TileSize.SMALL.code, "accent", 2, true),
    PinnedTile("hub_calendar", "Calendar", "hub", HubRoute.CALENDAR.key, TileSize.WIDE.code, "calendar", 3, true),
    PinnedTile("hub_browser", "Explorer", "hub", HubRoute.BROWSER.key, TileSize.MEDIUM.code, "explorer", 4, true),
    PinnedTile("hub_calculator", "Calculator", "hub", HubRoute.CALCULATOR.key, TileSize.SMALL.code, "calc", 5, false),
    PinnedTile("hub_files", "Files", "hub", HubRoute.FILES.key, TileSize.SMALL.code, "files", 6, false),
    PinnedTile("hub_settings", "Settings", "hub", HubRoute.SETTINGS.key, TileSize.SMALL.code, "settings", 7, false),
    PinnedTile("hub_facebook", "Facebook", "hub", HubRoute.FACEBOOK.key, TileSize.SMALL.code, "facebook", 8, false),
    PinnedTile("hub_youtube", "YouTube", "hub", HubRoute.YOUTUBE.key, TileSize.WIDE.code, "youtube", 9, true),
    PinnedTile("hub_cortana", "Cortana", "hub", HubRoute.CORTANA.key, TileSize.MEDIUM.code, "cortana", 10, true),
    PinnedTile("hub_video", "Video", "hub", HubRoute.VIDEO.key, TileSize.MEDIUM.code, "video", 11, false),
    PinnedTile("hub_music", "Music", "hub", HubRoute.MUSIC.key, TileSize.WIDE.code, "music", 12, true),
    PinnedTile("hub_whatsapp", "WhatsApp", "hub", HubRoute.WHATSAPP.key, TileSize.MEDIUM.code, "whatsapp", 13, false),
    PinnedTile("hub_notifications", "Notifications", "hub", HubRoute.NOTIFICATIONS.key, TileSize.SMALL.code, "accent", 14, true),
    PinnedTile("hub_photos", "Photos", "hub", HubRoute.PHOTOS.key, TileSize.WIDE.code, "accent", 15, true),
    PinnedTile("hub_weather", "Weather", "hub", HubRoute.WEATHER.key, TileSize.MEDIUM.code, "cyan", 16, true),
    PinnedTile("hub_tv", "Live TV", "hub", HubRoute.TV.key, TileSize.MEDIUM.code, "crimson", 17, false),
    PinnedTile("hub_store", "Store", "hub", HubRoute.STORE.key, TileSize.MEDIUM.code, "emerald", 18, false),
    PinnedTile("hub_radio", "FM Radio", "hub", HubRoute.RADIO.key, TileSize.MEDIUM.code, "orange", 19, true),
)

fun defaultBookmarks(): List<BrowserBookmark> = listOf(
    BrowserBookmark(title = "Wikipedia", url = "https://en.m.wikipedia.org"),
    BrowserBookmark(title = "DuckDuckGo", url = "https://duckduckgo.com"),
    BrowserBookmark(title = "BBC News", url = "https://www.bbc.com/news"),
    BrowserBookmark(title = "GitHub", url = "https://github.com"),
    BrowserBookmark(title = "Reddit", url = "https://www.reddit.com"),
    BrowserBookmark(title = "OpenStreetMap", url = "https://www.openstreetmap.org"),
)
