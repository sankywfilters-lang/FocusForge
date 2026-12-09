package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusDao {
    @Query("SELECT * FROM focus_sessions ORDER BY completedAtEpochMs DESC")
    fun getAllSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions WHERE dateKey = :dateKey ORDER BY completedAtEpochMs DESC")
    fun getSessionsForDate(dateKey: String): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions WHERE dateKey >= :startDateKey ORDER BY completedAtEpochMs DESC")
    fun getSessionsSince(startDateKey: String): Flow<List<FocusSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: FocusSessionEntity): Long

    @Query("DELETE FROM focus_sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)

    @Query("DELETE FROM focus_sessions")
    suspend fun clearAllSessions()
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, COALESCE(deadlineEpochMs, 9223372036854775807) ASC, createdAtEpochMs DESC")
    fun getAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskEntity): Long

    @Update
    suspend fun updateTask(task: TaskEntity)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: Long)
}

@Dao
interface BlockerDao {
    @Query("SELECT * FROM blocked_apps ORDER BY appName ASC")
    fun getAllBlockedApps(): Flow<List<BlockedAppEntity>>

    @Query("SELECT * FROM blocked_apps WHERE isBlocked = 1")
    suspend fun getActiveBlockedAppsSync(): List<BlockedAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBlockedApp(app: BlockedAppEntity)

    @Query("DELETE FROM blocked_apps WHERE packageName = :packageName")
    suspend fun removeBlockedApp(packageName: String)

    @Query("SELECT * FROM block_events ORDER BY timestampEpochMs DESC LIMIT 100")
    fun getRecentBlockEvents(): Flow<List<BlockEventEntity>>

    @Query("SELECT COUNT(*) FROM block_events WHERE dateKey = :dateKey")
    fun getBlockCountForDate(dateKey: String): Flow<Int>

    @Insert
    suspend fun insertBlockEvent(event: BlockEventEntity)
}

@Dao
interface PresetDao {
    @Query("SELECT * FROM custom_timer_presets ORDER BY createdAtEpochMs DESC")
    fun getAllPresets(): Flow<List<CustomTimerPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: CustomTimerPresetEntity): Long

    @Delete
    suspend fun deletePreset(preset: CustomTimerPresetEntity)
}
