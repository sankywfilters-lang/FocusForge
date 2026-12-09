package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.preferences.UserPreferences
import com.example.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TaskFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    COMPLETED("Done")
}

data class TasksUiState(
    val tasks: List<TaskEntity> = emptyList(),
    val filter: TaskFilter = TaskFilter.ALL,
    val completedTodayCount: Int = 0,
    val dailyTaskGoal: Int = 4,
    val totalActiveCount: Int = 0
)

class TasksViewModel(private val container: AppContainer) : ViewModel() {

    private val selectedFilter = MutableStateFlow(TaskFilter.ALL)

    val uiState: StateFlow<TasksUiState> = combine(
        container.taskRepository.allTasks,
        container.preferencesRepository.preferences,
        selectedFilter
    ) { allTasks, prefs: UserPreferences, filter ->
        val todayKey = DateUtils.todayKey()
        val completedToday = allTasks.count { task ->
            task.isCompleted && (task.completedAtEpochMs?.let { DateUtils.dateKeyFor(it) == todayKey } ?: (task.dateKey == todayKey))
        }
        val filtered = when (filter) {
            TaskFilter.ALL -> allTasks
            TaskFilter.ACTIVE -> allTasks.filter { !it.isCompleted }
            TaskFilter.COMPLETED -> allTasks.filter { it.isCompleted }
        }
        TasksUiState(
            tasks = filtered,
            filter = filter,
            completedTodayCount = completedToday,
            dailyTaskGoal = prefs.dailyTaskGoal,
            totalActiveCount = allTasks.count { !it.isCompleted }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TasksUiState()
    )

    fun setFilter(filter: TaskFilter) {
        selectedFilter.value = filter
    }

    fun addTask(
        title: String,
        notes: String,
        category: String,
        priority: TaskPriority,
        deadlineEpochMs: Long?
    ) {
        viewModelScope.launch {
            container.taskRepository.addTask(title, notes, category, priority, deadlineEpochMs)
        }
    }

    fun updateTask(task: TaskEntity) {
        viewModelScope.launch {
            container.taskRepository.updateTask(task)
        }
    }

    fun toggleComplete(task: TaskEntity) {
        viewModelScope.launch {
            container.taskRepository.toggleComplete(task)
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            container.taskRepository.deleteTask(task)
        }
    }

    fun updateDailyTaskGoal(goal: Int) {
        viewModelScope.launch {
            val current = container.preferencesRepository.preferences.first()
            container.preferencesRepository.updateGoals(
                focusMinutes = current.dailyFocusGoalMinutes,
                screenTimeLimitMinutes = current.dailyScreenTimeLimitMinutes,
                taskGoal = goal
            )
        }
    }
}
