package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.ObsidianLauncherState
import com.example.data.db.AppIconOverrideEntity
import com.example.data.db.CalendarNoteEntity
import com.example.data.db.HabitEntryEntity
import com.example.data.db.HomeAppPlacementEntity
import com.example.data.db.HomeFolderEntity
import com.example.data.db.NotificationHistoryEntity
import com.example.data.db.SearchHistoryEntity
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.obsidianDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "obsidian_liquid_prefs"
)

data class ObsidianFullBackup(
    val backupVersion: Int = 2,
    val state: ObsidianLauncherState,
    val homeApps: List<HomeAppPlacementEntity> = emptyList(),
    val homeFolders: List<HomeFolderEntity> = emptyList(),
    val iconOverrides: List<AppIconOverrideEntity> = emptyList(),
    val searchHistory: List<SearchHistoryEntity> = emptyList(),
    val notificationHistory: List<NotificationHistoryEntity> = emptyList(),
    val habitEntries: List<HabitEntryEntity> = emptyList(),
    val calendarNotes: List<CalendarNoteEntity> = emptyList()
)

class LauncherPreferencesRepository(private val context: Context) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val stateAdapter = moshi.adapter(ObsidianLauncherState::class.java).indent("  ")
    private val fullBackupAdapter = moshi.adapter(ObsidianFullBackup::class.java).indent("  ")

    private object Keys {
        val LAUNCHER_STATE_JSON = stringPreferencesKey("launcher_state_json")
    }

    val stateFlow: Flow<ObsidianLauncherState> = context.obsidianDataStore.data
        .map { prefs ->
            val raw = prefs[Keys.LAUNCHER_STATE_JSON]
            if (raw.isNullOrBlank()) {
                ObsidianLauncherState()
            } else {
                runCatching { stateAdapter.fromJson(raw) }.getOrNull() ?: ObsidianLauncherState()
            }
        }
        .catch { emit(ObsidianLauncherState()) }

    suspend fun updateState(transform: (ObsidianLauncherState) -> ObsidianLauncherState) {
        context.obsidianDataStore.edit { prefs ->
            val current = prefs[Keys.LAUNCHER_STATE_JSON]?.let {
                runCatching { stateAdapter.fromJson(it) }.getOrNull()
            } ?: ObsidianLauncherState()
            val next = transform(current)
            prefs[Keys.LAUNCHER_STATE_JSON] = stateAdapter.toJson(next)
        }
    }

    suspend fun replaceState(newState: ObsidianLauncherState) {
        context.obsidianDataStore.edit { prefs ->
            prefs[Keys.LAUNCHER_STATE_JSON] = stateAdapter.toJson(newState)
        }
    }

    fun exportToJson(state: ObsidianLauncherState): String {
        return stateAdapter.toJson(state)
    }

    fun importFromJson(json: String): Result<ObsidianLauncherState> {
        return runCatching {
            stateAdapter.fromJson(json) ?: error("Invalid Obsidian Liquid configuration JSON")
        }
    }

    fun exportFullBackup(backup: ObsidianFullBackup): String {
        return fullBackupAdapter.toJson(backup)
    }

    fun importFullBackup(json: String): Result<ObsidianFullBackup> {
        return runCatching {
            fullBackupAdapter.fromJson(json)
                ?: error("Invalid Obsidian Liquid full backup JSON")
        }
    }

    suspend fun resetAllDefaults() {
        replaceState(ObsidianLauncherState())
    }
}
