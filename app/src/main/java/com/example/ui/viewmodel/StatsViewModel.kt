package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.FocusSessionEntity
import com.example.data.local.TaskEntity
import com.example.data.preferences.UserPreferences
import com.example.data.repository.DailyFocusPoint
import com.example.data.repository.StreakSummary
import com.example.data.repository.UsageStatsResult
import com.example.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class StatsRange(val label: String, val days: Int, val isPremium: Boolean) {
    DAY("Daily", 1, false),
    WEEK("Weekly", 7, false),
    MONTH("Monthly", 30, true)
}

data class StatsUiState(
    val selectedRange: StatsRange = StatsRange.WEEK,
    val series: List<DailyFocusPoint> = emptyList(),
    val totalFocusMinutes: Int = 0,
    val totalSessions: Int = 0,
    val averageSessionMinutes: Int = 0,
    val streaks: StreakSummary = StreakSummary(0, 0, 0),
    val completedTasksCount: Int = 0,
    val totalTasksCount: Int = 0,
    val recentSessions: List<FocusSessionEntity> = emptyList(),
    val usageStatsResult: UsageStatsResult = UsageStatsResult.PermissionMissing,
    val todayBlockCount: Int = 0,
    val isPremium: Boolean = false
)

class StatsViewModel(private val container: AppContainer) : ViewModel() {

    private val selectedRange = MutableStateFlow(StatsRange.WEEK)
    private val usageStats = MutableStateFlow<UsageStatsResult>(UsageStatsResult.PermissionMissing)

    init {
        refreshUsageStats()
    }

    val uiState: StateFlow<StatsUiState> = combine(
        selectedRange,
        container.focusRepository.allSessions,
        container.taskRepository.allTasks,
        container.blockerRepository.todayBlockCount,
        container.preferencesRepository.preferences,
        usageStats
    ) { values ->
        val range = values[0] as StatsRange
        @Suppress("UNCHECKED_CAST")
        val sessions = values[1] as List<FocusSessionEntity>
        @Suppress("UNCHECKED_CAST")
        val tasks = values[2] as List<TaskEntity>
        val blockCount = values[3] as Int
        val prefs = values[4] as UserPreferences
        val usage = values[5] as UsageStatsResult

        val cutoffKey = DateUtils.daysAgoKey((range.days - 1).toLong())
        val workInRange = sessions.filter {
            container.focusRepository.isWorkSession(it) && it.dateKey >= cutoffKey
        }
        val totalMinutes = workInRange.sumOf { it.actualSeconds } / 60
        val avgMinutes = if (workInRange.isNotEmpty()) totalMinutes / workInRange.size else 0

        StatsUiState(
            selectedRange = range,
            series = container.focusRepository.computeDailySeries(sessions, if (range == StatsRange.DAY) 7 else range.days),
            totalFocusMinutes = totalMinutes,
            totalSessions = workInRange.size,
            averageSessionMinutes = avgMinutes,
            streaks = container.focusRepository.computeStreaks(sessions),
            completedTasksCount = tasks.count { it.isCompleted },
            totalTasksCount = tasks.size,
            recentSessions = sessions.take(25),
            usageStatsResult = usage,
            todayBlockCount = blockCount,
            isPremium = prefs.isPremiumEntitled
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StatsUiState()
    )

    fun selectRange(range: StatsRange) {
        selectedRange.value = range
    }

    fun refreshUsageStats() {
        viewModelScope.launch {
            usageStats.value = container.blockerRepository.queryTodayUsageStats()
        }
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch {
            container.focusRepository.deleteSession(id)
        }
    }

    fun buildShareableReport(state: StatsUiState): String {
        return buildString {
            appendLine("FocusForge Productivity Report (${state.selectedRange.label})")
            appendLine("Total Focus Time: ${DateUtils.formatDurationMinutes(state.totalFocusMinutes)}")
            appendLine("Completed Sessions: ${state.totalSessions}")
            appendLine("Current Streak: ${state.streaks.currentStreak} days (Best: ${state.streaks.longestStreak} days)")
            appendLine("Tasks Completed: ${state.completedTasksCount} / ${state.totalTasksCount}")
            appendLine("Distractions Blocked Today: ${state.todayBlockCount}")
        }
    }
}
