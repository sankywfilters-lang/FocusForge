package com.example.data.repository

import com.example.data.local.CustomTimerPresetEntity
import com.example.data.local.FocusDao
import com.example.data.local.FocusSessionEntity
import com.example.data.local.PresetDao
import com.example.data.local.SessionMode
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

data class DailyFocusPoint(
    val dateKey: String,
    val label: String,
    val focusMinutes: Int,
    val sessionsCount: Int
)

data class StreakSummary(
    val currentStreak: Int,
    val longestStreak: Int,
    val activeDaysLast30: Int
)

class FocusRepository(
    private val focusDao: FocusDao,
    private val presetDao: PresetDao
) {
    val allSessions: Flow<List<FocusSessionEntity>> = focusDao.getAllSessions()
    val allPresets: Flow<List<CustomTimerPresetEntity>> = presetDao.getAllPresets()

    suspend fun recordSession(
        mode: SessionMode,
        plannedMinutes: Int,
        actualSeconds: Int,
        taskId: Long? = null,
        taskTitle: String? = null
    ) {
        if (actualSeconds < 5) return
        val now = System.currentTimeMillis()
        focusDao.insertSession(
            FocusSessionEntity(
                mode = mode.name,
                plannedMinutes = plannedMinutes,
                actualSeconds = actualSeconds,
                completedAtEpochMs = now,
                dateKey = DateUtils.dateKeyFor(now),
                taskId = taskId,
                taskTitle = taskTitle
            )
        )
    }

    suspend fun deleteSession(id: Long) = focusDao.deleteSession(id)

    suspend fun savePreset(
        name: String,
        focusMinutes: Int,
        shortBreakMinutes: Int,
        longBreakMinutes: Int
    ) {
        presetDao.insertPreset(
            CustomTimerPresetEntity(
                name = name.trim(),
                focusMinutes = focusMinutes.coerceIn(1, 180),
                shortBreakMinutes = shortBreakMinutes.coerceIn(1, 60),
                longBreakMinutes = longBreakMinutes.coerceIn(1, 90)
            )
        )
    }

    suspend fun deletePreset(preset: CustomTimerPresetEntity) = presetDao.deletePreset(preset)

    fun isWorkSession(session: FocusSessionEntity): Boolean {
        return session.mode == SessionMode.FOCUS.name || session.mode == SessionMode.CUSTOM.name
    }

    fun computeDailySeries(sessions: List<FocusSessionEntity>, days: Int): List<DailyFocusPoint> {
        val formatter = DateTimeFormatter.ISO_LOCAL_DATE
        val today = LocalDate.now()
        val workSessionsByDate = sessions
            .filter { isWorkSession(it) }
            .groupBy { it.dateKey }

        return (days - 1 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            val key = date.format(formatter)
            val dayList = workSessionsByDate[key].orEmpty()
            val minutes = dayList.sumOf { it.actualSeconds } / 60
            val label = if (days <= 7) DateUtils.shortDayLabel(key) else DateUtils.monthDayLabel(key)
            DailyFocusPoint(
                dateKey = key,
                label = label,
                focusMinutes = minutes,
                sessionsCount = dayList.size
            )
        }
    }

    fun computeStreaks(sessions: List<FocusSessionEntity>): StreakSummary {
        val formatter = DateTimeFormatter.ISO_LOCAL_DATE
        val activeDates = sessions
            .filter { isWorkSession(it) && it.actualSeconds >= 60 }
            .mapNotNull { runCatching { LocalDate.parse(it.dateKey, formatter) }.getOrNull() }
            .toSortedSet()

        if (activeDates.isEmpty()) {
            return StreakSummary(currentStreak = 0, longestStreak = 0, activeDaysLast30 = 0)
        }

        val today = LocalDate.now()
        var current = 0
        var cursor = if (activeDates.contains(today)) today else today.minusDays(1)
        while (activeDates.contains(cursor)) {
            current++
            cursor = cursor.minusDays(1)
        }

        var longest = 0
        var run = 0
        var prev: LocalDate? = null
        for (d in activeDates) {
            run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
            if (run > longest) longest = run
            prev = d
        }

        val cutoff = today.minusDays(29)
        val last30 = activeDates.count { !it.isBefore(cutoff) }

        return StreakSummary(
            currentStreak = current,
            longestStreak = longest,
            activeDaysLast30 = last30
        )
    }

    fun computeProductivityScore(
        todayFocusMinutes: Int,
        focusGoalMinutes: Int,
        completedTasksToday: Int,
        dailyTaskGoal: Int
    ): Int {
        val focusRatio = if (focusGoalMinutes > 0) {
            (todayFocusMinutes.toFloat() / focusGoalMinutes).coerceIn(0f, 1f)
        } else 0f
        val taskRatio = if (dailyTaskGoal > 0) {
            (completedTasksToday.toFloat() / dailyTaskGoal).coerceIn(0f, 1f)
        } else 0f
        return ((focusRatio * 65f) + (taskRatio * 35f)).roundToInt().coerceIn(0, 100)
    }
}
