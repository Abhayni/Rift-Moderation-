package com.example.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "home_app_placements")
data class HomeAppPlacementEntity(
    @PrimaryKey val id: String,
    val packageName: String,
    val pageIndex: Int,
    val gridCol: Int,
    val gridRow: Int
)

@Entity(tableName = "home_folders")
data class HomeFolderEntity(
    @PrimaryKey val id: String,
    val title: String,
    val pageIndex: Int,
    val gridCol: Int,
    val gridRow: Int,
    val memberPackagesCsv: String
)

@Entity(tableName = "app_icon_overrides")
data class AppIconOverrideEntity(
    @PrimaryKey val packageName: String,
    val customLabel: String? = null,
    val customImageUri: String? = null,
    val iconPackDrawableName: String? = null
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val queryText: String,
    val timestampMs: Long
)

@Entity(tableName = "notification_history")
data class NotificationHistoryEntity(
    @PrimaryKey val id: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val body: String,
    val postTimeMs: Long
)

@Entity(tableName = "habit_entries")
data class HabitEntryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val streakCount: Int,
    val lastCompletedDateIso: String
)

@Entity(tableName = "calendar_notes")
data class CalendarNoteEntity(
    @PrimaryKey val dateIso: String,
    val noteText: String,
    val updatedAtMs: Long
)

@Dao
interface ObsidianDao {
    @Query("SELECT * FROM home_app_placements ORDER BY pageIndex, gridRow, gridCol")
    fun observeHomeApps(): Flow<List<HomeAppPlacementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHomeApp(item: HomeAppPlacementEntity)

    @Query("DELETE FROM home_app_placements WHERE id = :id")
    suspend fun deleteHomeApp(id: String)

    @Query("DELETE FROM home_app_placements")
    suspend fun clearHomeApps()

    @Query("SELECT * FROM home_folders ORDER BY pageIndex, gridRow, gridCol")
    fun observeFolders(): Flow<List<HomeFolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFolder(folder: HomeFolderEntity)

    @Query("DELETE FROM home_folders WHERE id = :id")
    suspend fun deleteFolder(id: String)

    @Query("DELETE FROM home_folders")
    suspend fun clearFolders()

    @Query("SELECT * FROM app_icon_overrides")
    fun observeIconOverrides(): Flow<List<AppIconOverrideEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIconOverride(override: AppIconOverrideEntity)

    @Query("DELETE FROM app_icon_overrides WHERE packageName = :packageName")
    suspend fun deleteIconOverride(packageName: String)

    @Query("DELETE FROM app_icon_overrides")
    suspend fun clearIconOverrides()

    @Query("SELECT * FROM search_history ORDER BY timestampMs DESC LIMIT 12")
    fun observeRecentSearches(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSearch(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()

    @Query("SELECT * FROM notification_history ORDER BY postTimeMs DESC LIMIT 80")
    fun observeNotificationHistory(): Flow<List<NotificationHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotificationHistory(entry: NotificationHistoryEntity)

    @Query("DELETE FROM notification_history")
    suspend fun clearNotificationHistory()

    @Query("SELECT * FROM habit_entries ORDER BY title ASC")
    fun observeHabits(): Flow<List<HabitEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: HabitEntryEntity)

    @Query("DELETE FROM habit_entries WHERE id = :id")
    suspend fun deleteHabit(id: String)

    @Query("DELETE FROM habit_entries")
    suspend fun clearHabits()

    @Query("SELECT * FROM calendar_notes ORDER BY dateIso DESC")
    fun observeCalendarNotes(): Flow<List<CalendarNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCalendarNote(note: CalendarNoteEntity)

    @Query("DELETE FROM calendar_notes WHERE dateIso = :dateIso")
    suspend fun deleteCalendarNote(dateIso: String)

    @Query("DELETE FROM calendar_notes")
    suspend fun clearCalendarNotes()
}

@Database(
    entities = [
        HomeAppPlacementEntity::class,
        HomeFolderEntity::class,
        AppIconOverrideEntity::class,
        SearchHistoryEntity::class,
        NotificationHistoryEntity::class,
        HabitEntryEntity::class,
        CalendarNoteEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class ObsidianDatabase : RoomDatabase() {
    abstract fun obsidianDao(): ObsidianDao

    companion object {
        @Volatile
        private var INSTANCE: ObsidianDatabase? = null

        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `notification_history` (`id` TEXT NOT NULL, `packageName` TEXT NOT NULL, `appLabel` TEXT NOT NULL, `title` TEXT NOT NULL, `body` TEXT NOT NULL, `postTimeMs` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `habit_entries` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `streakCount` INTEGER NOT NULL, `lastCompletedDateIso` TEXT NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `calendar_notes` (`dateIso` TEXT NOT NULL, `noteText` TEXT NOT NULL, `updatedAtMs` INTEGER NOT NULL, PRIMARY KEY(`dateIso`))"
                )
            }
        }

        fun getInstance(context: Context): ObsidianDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ObsidianDatabase::class.java,
                    "obsidian_liquid_workspace.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
