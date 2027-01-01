package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface TileDao {
    @Query("SELECT * FROM pinned_tiles ORDER BY position ASC")
    fun observeTiles(): Flow<List<PinnedTile>>

    @Query("SELECT * FROM pinned_tiles ORDER BY position ASC")
    suspend fun getAllOnce(): List<PinnedTile>

    @Query("SELECT COUNT(*) FROM pinned_tiles")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tiles: List<PinnedTile>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tile: PinnedTile)

    @Query("DELETE FROM pinned_tiles WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM pinned_tiles")
    suspend fun clearAll()
}

@Dao
interface CallDao {
    @Query("SELECT * FROM call_log ORDER BY timestamp DESC LIMIT 300")
    fun observeCalls(): Flow<List<CallRecord>>

    @Query("SELECT * FROM call_log WHERE callKey = :callKey LIMIT 1")
    suspend fun findByCallKey(callKey: String): CallRecord?

    @Query("SELECT * FROM call_log WHERE number = :number AND callType = :callType AND timestamp >= :minTime ORDER BY timestamp DESC LIMIT 1")
    suspend fun findRecentDuplicate(number: String, callType: String, minTime: Long): CallRecord?

    @Query("SELECT * FROM call_log WHERE number = :number AND timestamp BETWEEN :minTime AND :maxTime LIMIT 1")
    suspend fun findNearbyByNumber(number: String, minTime: Long, maxTime: Long): CallRecord?

    @Insert
    suspend fun insert(record: CallRecord): Long

    @Query("UPDATE call_log SET callType = :callType, durationSec = :durationSec, name = :name WHERE id = :id")
    suspend fun updateCall(id: Long, name: String, callType: String, durationSec: Long)

    @Query("DELETE FROM call_log WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM call_log")
    suspend fun clearAll()
}

@Dao
interface SmsDao {
    @Query("SELECT * FROM sms_messages ORDER BY timestamp DESC")
    fun observeMessages(): Flow<List<SmsRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: SmsRecord): Long

    @Query("UPDATE sms_messages SET isRead = 1 WHERE recipientNumber = :number AND isRead = 0")
    suspend fun markThreadRead(number: String)

    @Query("UPDATE sms_messages SET deliveryStatus = :status WHERE id = :id")
    suspend fun updateDeliveryStatus(id: Long, status: String)

    @Query("DELETE FROM sms_messages WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM sms_messages WHERE recipientNumber = :number AND isDraft = 0")
    suspend fun deleteThread(number: String)
}

@Dao
interface CalendarDao {
    @Query("SELECT * FROM calendar_events ORDER BY dateIso ASC, startTime ASC")
    fun observeEvents(): Flow<List<CalendarEvent>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(event: CalendarEvent)

    @Update
    suspend fun update(event: CalendarEvent)

    @Query("DELETE FROM calendar_events WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface BrowserDao {
    @Query("SELECT * FROM browser_bookmarks ORDER BY createdAt DESC")
    fun observeBookmarks(): Flow<List<BrowserBookmark>>

    @Query("SELECT COUNT(*) FROM browser_bookmarks")
    suspend fun bookmarkCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BrowserBookmark)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmarks(bookmarks: List<BrowserBookmark>)

    @Query("DELETE FROM browser_bookmarks WHERE id = :id")
    suspend fun deleteBookmarkById(id: Long)

    @Query("SELECT * FROM browser_history ORDER BY visitedAt DESC LIMIT 100")
    fun observeHistory(): Flow<List<BrowserHistoryEntry>>

    @Insert
    suspend fun insertHistory(entry: BrowserHistoryEntry)

    @Query("DELETE FROM browser_history")
    suspend fun clearHistory()
}

@Dao
interface CalcDao {
    @Query("SELECT * FROM calc_history ORDER BY timestamp DESC LIMIT 50")
    fun observeHistory(): Flow<List<CalcHistoryEntry>>

    @Insert
    suspend fun insert(entry: CalcHistoryEntry)

    @Query("DELETE FROM calc_history")
    suspend fun clearAll()
}

@Dao
interface QuickContactDao {
    @Query("SELECT * FROM quick_contacts ORDER BY name ASC")
    fun observeContacts(): Flow<List<QuickContact>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(contact: QuickContact)

    @Query("DELETE FROM quick_contacts WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface BlockedNumberDao {
    @Query("SELECT * FROM blocked_numbers ORDER BY blockedAt DESC")
    fun observeBlocked(): Flow<List<BlockedNumber>>

    @Query("SELECT * FROM blocked_numbers")
    suspend fun getAllOnce(): List<BlockedNumber>

    @Query("SELECT COUNT(*) FROM blocked_numbers WHERE normalizedNumber = :normalized")
    suspend fun isBlockedCount(normalized: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun block(entry: BlockedNumber)

    @Query("DELETE FROM blocked_numbers WHERE normalizedNumber = :normalized")
    suspend fun unblock(normalized: String)
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM music_playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<MusicPlaylist>>

    @Query("SELECT * FROM music_playlists ORDER BY createdAt DESC")
    suspend fun getPlaylistsOnce(): List<MusicPlaylist>

    @Query("SELECT * FROM playlist_tracks ORDER BY addedAt ASC")
    fun observeAllTracks(): Flow<List<PlaylistTrack>>

    @Query("SELECT * FROM playlist_tracks ORDER BY addedAt ASC")
    suspend fun getTracksOnce(): List<PlaylistTrack>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(playlist: MusicPlaylist)

    @Query("DELETE FROM music_playlists WHERE id = :id")
    suspend fun deletePlaylist(id: String)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun deleteTracksForPlaylist(playlistId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addTrack(track: PlaylistTrack)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackUri = :trackUri")
    suspend fun removeTrack(playlistId: String, trackUri: String)
}

@Dao
interface FolderDao {
    @Query("SELECT * FROM app_folders ORDER BY createdAt ASC")
    fun observeFolders(): Flow<List<AppFolder>>

    @Query("SELECT * FROM app_folders ORDER BY createdAt ASC")
    suspend fun getAllOnce(): List<AppFolder>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(folder: AppFolder)

    @Query("DELETE FROM app_folders WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications ORDER BY timestamp DESC LIMIT 200")
    fun observeNotifications(): Flow<List<NotificationItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: NotificationItem)

    @Query("UPDATE notifications SET isRead = 1 WHERE isRead = 0")
    suspend fun markAllRead()

    @Query("DELETE FROM notifications WHERE `key` = :key")
    suspend fun deleteByKey(key: String)

    @Query("DELETE FROM notifications")
    suspend fun clearAll()
}

@Database(
    entities = [
        PinnedTile::class,
        CallRecord::class,
        SmsRecord::class,
        CalendarEvent::class,
        BrowserBookmark::class,
        BrowserHistoryEntry::class,
        CalcHistoryEntry::class,
        QuickContact::class,
        BlockedNumber::class,
        MusicPlaylist::class,
        PlaylistTrack::class,
        AppFolder::class,
        NotificationItem::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tileDao(): TileDao
    abstract fun callDao(): CallDao
    abstract fun smsDao(): SmsDao
    abstract fun calendarDao(): CalendarDao
    abstract fun browserDao(): BrowserDao
    abstract fun calcDao(): CalcDao
    abstract fun quickContactDao(): QuickContactDao
    abstract fun blockedNumberDao(): BlockedNumberDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun folderDao(): FolderDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sms_messages ADD COLUMN isRead INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE sms_messages ADD COLUMN deliveryStatus TEXT NOT NULL DEFAULT 'saved'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS blocked_numbers (
                        normalizedNumber TEXT NOT NULL PRIMARY KEY,
                        displayNumber TEXT NOT NULL,
                        label TEXT NOT NULL,
                        blockedAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS music_playlists (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS playlist_tracks (
                        playlistId TEXT NOT NULL,
                        trackUri TEXT NOT NULL,
                        title TEXT NOT NULL,
                        artist TEXT NOT NULL,
                        addedAt INTEGER NOT NULL,
                        PRIMARY KEY(playlistId, trackUri)
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS app_folders (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        colorKey TEXT NOT NULL,
                        memberIdsCsv TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS notifications (
                        `key` TEXT NOT NULL PRIMARY KEY,
                        packageName TEXT NOT NULL,
                        appLabel TEXT NOT NULL,
                        title TEXT NOT NULL,
                        body TEXT NOT NULL,
                        category TEXT NOT NULL,
                        timestamp INTEGER NOT NULL,
                        isRead INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE call_log ADD COLUMN durationSec INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE call_log ADD COLUMN callKey TEXT NOT NULL DEFAULT ''")
            }
        }

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "metro_phone.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
    }
}
