package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.TaskEntity
import com.example.data.preferences.UserPreferences
import com.example.data.repository.DailyFocusPoint
import com.example.data.repository.UsageStatsResult
import com.example.timer.TimerState
import com.example.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardUiState(
    val todayFocusMinutes: Int = 0,
    val dailyFocusGoalMinutes: Int = 120,
    val todaySessionsCompleted: Int = 0,
    val productivityScore: Int = 0,
    val currentStreak: Int = 0,
    val dailyScreenTimeLimitMinutes: Int = 120,
    val usageStatsResult: UsageStatsResult = UsageStatsResult.PermissionMissing,
    val todayTasks: List<TaskEntity> = emptyList(),
    val completedTasksToday: Int = 0,
    val dailyTaskGoal: Int = 4,
    val weeklySeries: List<DailyFocusPoint> = emptyList(),
    val timerState: TimerState = TimerState(),
    val blockingActiveAndReady: Boolean = false
)

class DashboardViewModel(private val container: AppContainer) : ViewModel() {

    private val usageStatsState = MutableStateFlow<UsageStatsResult>(UsageStatsResult.PermissionMissing)
    private val accessibilityReady = MutableStateFlow(false)

    init {
        refreshSystemTelemetry()
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        container.focusRepository.allSessions,
        container.taskRepository.allTasks,
        container.preferencesRepository.preferences,
        container.timerStateHolder.state,
        usageStatsState
    ) { sessions, tasks, prefs, timer, usage ->
        buildState(sessions, tasks, prefs, timer, usage, accessibilityReady.value)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState()
    )

    private fun buildState(
        sessions: List<com.example.data.local.FocusSessionEntity>,
        tasks: List<TaskEntity>,
        prefs: UserPreferences,
        timer: TimerState,
        usage: UsageStatsResult,
        isAccessibilityReady: Boolean
    ): DashboardUiState {
        val todayKey = DateUtils.todayKey()
        val todayWorkSessions = sessions.filter {
            it.dateKey == todayKey && container.focusRepository.isWorkSession(it)
        }
        val todayFocusMinutes = todayWorkSessions.sumOf { it.actualSeconds } / 60
        val completedTodayCount = tasks.count { task ->
            task.isCompleted && (task.completedAtEpochMs?.let { DateUtils.dateKeyFor(it) == todayKey } ?: (task.dateKey == todayKey))
        }
        val todayTasks = tasks.filter { !it.isCompleted || it.dateKey == todayKey }.take(5)
        val streaks = container.focusRepository.computeStreaks(sessions)
        val score = container.focusRepository.computeProductivityScore(
            todayFocusMinutes = todayFocusMinutes,
            focusGoalMinutes = prefs.dailyFocusGoalMinutes,
            completedTasksToday = completedTodayCount,
            dailyTaskGoal = prefs.dailyTaskGoal
        )

        return DashboardUiState(
            todayFocusMinutes = todayFocusMinutes,
            dailyFocusGoalMinutes = prefs.dailyFocusGoalMinutes,
            todaySessionsCompleted = todayWorkSessions.size,
            productivityScore = score,
            currentStreak = streaks.currentStreak,
            dailyScreenTimeLimitMinutes = prefs.dailyScreenTimeLimitMinutes,
            usageStatsResult = usage,
            todayTasks = todayTasks,
            completedTasksToday = completedTodayCount,
            dailyTaskGoal = prefs.dailyTaskGoal,
            weeklySeries = container.focusRepository.computeDailySeries(sessions, 7),
            timerState = timer,
            blockingActiveAndReady = prefs.blockingEnabled && prefs.blockingConsentGiven && isAccessibilityReady
        )
    }

    fun refreshSystemTelemetry() {
        viewModelScope.launch {
            accessibilityReady.value = container.blockerRepository.isAccessibilityServiceEnabled()
            usageStatsState.value = container.blockerRepository.queryTodayUsageStats()
        }
    }

    fun quickStartFocus() {
        container.timerStateHolder.quickStartFocus(25)
    }

    fun toggleTaskComplete(task: TaskEntity) {
        viewModelScope.launch {
            container.taskRepository.toggleComplete(task)
        }
    }
}
