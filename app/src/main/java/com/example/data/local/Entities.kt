package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class SessionMode(val label: String) {
    FOCUS("Focus"),
    SHORT_BREAK("Short Break"),
    LONG_BREAK("Long Break"),
    CUSTOM("Custom")
}

@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String,
    val plannedMinutes: Int,
    val actualSeconds: Int,
    val completedAtEpochMs: Long,
    val dateKey: String,
    val taskId: Long? = null,
    val taskTitle: String? = null
)

enum class TaskPriority(val label: String, val weight: Int) {
    HIGH("High", 3),
    MEDIUM("Medium", 2),
    LOW("Low", 1)
}

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val category: String = "Focus",
    val priority: String = TaskPriority.MEDIUM.name,
    val isCompleted: Boolean = false,
    val deadlineEpochMs: Long? = null,
    val completedAtEpochMs: Long? = null,
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val dateKey: String
)

@Entity(tableName = "blocked_apps")
data class BlockedAppEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val isBlocked: Boolean = true,
    val dailyLimitMinutes: Int = 0,
    val addedAtEpochMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "block_events")
data class BlockEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val appName: String,
    val timestampEpochMs: Long = System.currentTimeMillis(),
    val dateKey: String
)

@Entity(tableName = "custom_timer_presets")
data class CustomTimerPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val focusMinutes: Int,
    val shortBreakMinutes: Int,
    val longBreakMinutes: Int,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)
