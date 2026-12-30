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
import kotlinx.coroutines.flow.Flow

@Dao
interface TileDao {
    @Query("SELECT * FROM pinned_tiles ORDER BY position ASC")
    fun observeTiles(): Flow<List<PinnedTile>>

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
    @Query("SELECT * FROM call_log ORDER BY timestamp DESC LIMIT 100")
    fun observeCalls(): Flow<List<CallRecord>>

    @Insert
    suspend fun insert(record: CallRecord)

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
    suspend fun insert(record: SmsRecord)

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
    ],
    version = 1,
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

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "metro_phone.db",
                ).build().also { instance = it }
            }
    }
}
