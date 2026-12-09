package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.CustomTimerPresetEntity
import com.example.data.local.SessionMode
import com.example.data.local.TaskEntity
import com.example.data.preferences.UserPreferences
import com.example.timer.TimerState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TimerUiState(
    val timerState: TimerState = TimerState(),
    val preferences: UserPreferences = UserPreferences(),
    val presets: List<CustomTimerPresetEntity> = emptyList(),
    val incompleteTasks: List<TaskEntity> = emptyList()
)

class TimerViewModel(private val container: AppContainer) : ViewModel() {

    val uiState: StateFlow<TimerUiState> = combine(
        container.timerStateHolder.state,
        container.preferencesRepository.preferences,
        container.focusRepository.allPresets,
        container.taskRepository.allTasks
    ) { timer, prefs, presets, tasks ->
        TimerUiState(
            timerState = timer,
            preferences = prefs,
            presets = presets,
            incompleteTasks = tasks.filter { !it.isCompleted }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TimerUiState()
    )

    fun selectMode(mode: SessionMode) {
        container.timerStateHolder.selectMode(mode)
    }

    fun setCustomMinutes(minutes: Int) {
        viewModelScope.launch {
            container.preferencesRepository.setCustomMinutes(minutes)
            container.timerStateHolder.selectMode(SessionMode.CUSTOM, minutes)
        }
    }

    fun applyPreset(preset: CustomTimerPresetEntity) {
        viewModelScope.launch {
            container.preferencesRepository.setCustomMinutes(preset.focusMinutes)
            container.timerStateHolder.selectMode(SessionMode.CUSTOM, preset.focusMinutes)
        }
    }

    fun savePreset(name: String, focusMinutes: Int, shortBreak: Int, longBreak: Int) {
        if (name.isBlank()) return
        viewModelScope.launch {
            container.focusRepository.savePreset(name, focusMinutes, shortBreak, longBreak)
        }
    }

    fun deletePreset(preset: CustomTimerPresetEntity) {
        viewModelScope.launch {
            container.focusRepository.deletePreset(preset)
        }
    }

    fun linkTask(task: TaskEntity?) {
        container.timerStateHolder.linkTask(task?.id, task?.title)
    }

    fun startOrResume() = container.timerStateHolder.startOrResume()
    fun pause() = container.timerStateHolder.pause()
    fun reset() = container.timerStateHolder.reset()
    fun clearCompletedMessage() = container.timerStateHolder.clearCompletedMessage()
}
