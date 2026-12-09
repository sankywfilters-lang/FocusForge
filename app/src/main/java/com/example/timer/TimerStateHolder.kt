package com.example.timer

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.data.local.SessionMode
import com.example.data.preferences.PreferencesRepository
import com.example.data.preferences.UserPreferences
import com.example.data.repository.FocusRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class TimerState(
    val mode: SessionMode = SessionMode.FOCUS,
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val endEpochMs: Long = 0L,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val linkedTaskId: Long? = null,
    val linkedTaskTitle: String? = null,
    val lastCompletedMessage: String? = null
)

class TimerStateHolder(
    private val context: Context,
    private val preferencesRepository: PreferencesRepository,
    private val focusRepository: FocusRepository,
    private val notificationHelper: NotificationHelper
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(TimerState())
    val state: StateFlow<TimerState> = _state.asStateFlow()

    init {
        scope.launch {
            val prefs = preferencesRepository.preferences.first()
            restoreFromPrefs(prefs)
        }
    }

    private suspend fun restoreFromPrefs(prefs: UserPreferences) {
        val mode = runCatching { SessionMode.valueOf(prefs.activeTimerMode) }.getOrDefault(SessionMode.FOCUS)
        val total = prefs.activeTimerTotalSeconds.coerceAtLeast(60)
        val taskId = if (prefs.activeTimerTaskId > 0L) prefs.activeTimerTaskId else null
        val taskTitle = prefs.activeTimerTaskTitle.ifBlank { null }

        if (prefs.activeTimerRunning && prefs.activeTimerEndEpochMs > 0L) {
            val now = System.currentTimeMillis()
            val remaining = ((prefs.activeTimerEndEpochMs - now + 999L) / 1000L).toInt()
            if (remaining > 0) {
                _state.value = TimerState(
                    mode = mode,
                    totalSeconds = total,
                    remainingSeconds = remaining,
                    endEpochMs = prefs.activeTimerEndEpochMs,
                    isRunning = true,
                    isPaused = false,
                    linkedTaskId = taskId,
                    linkedTaskTitle = taskTitle
                )
                startServiceAction(FocusTimerService.ACTION_SYNC)
            } else {
                // Completed while app/service was dead
                completeSession(mode = mode, totalSeconds = total, taskId = taskId, taskTitle = taskTitle, prefs = prefs)
            }
        } else {
            val rem = prefs.activeTimerRemainingSeconds.coerceIn(0, total)
            val isPaused = rem in 1 until total
            _state.value = TimerState(
                mode = mode,
                totalSeconds = total,
                remainingSeconds = if (rem == 0) defaultDurationSeconds(mode, prefs) else rem,
                endEpochMs = 0L,
                isRunning = false,
                isPaused = isPaused,
                linkedTaskId = taskId,
                linkedTaskTitle = taskTitle
            )
        }
    }

    fun selectMode(mode: SessionMode, customMinutesOverride: Int? = null) {
        if (_state.value.isRunning) return
        scope.launch {
            val prefs = preferencesRepository.preferences.first()
            val seconds = if (customMinutesOverride != null) {
                customMinutesOverride.coerceIn(1, 180) * 60
            } else {
                defaultDurationSeconds(mode, prefs)
            }
            _state.value = _state.value.copy(
                mode = mode,
                totalSeconds = seconds,
                remainingSeconds = seconds,
                endEpochMs = 0L,
                isRunning = false,
                isPaused = false,
                lastCompletedMessage = null
            )
            persistState()
        }
    }

    fun linkTask(taskId: Long?, taskTitle: String?) {
        _state.value = _state.value.copy(
            linkedTaskId = taskId,
            linkedTaskTitle = taskTitle
        )
        scope.launch { persistState() }
    }

    fun startOrResume() {
        val current = _state.value
        if (current.isRunning) return
        val remaining = if (current.remainingSeconds <= 0) current.totalSeconds else current.remainingSeconds
        val endMs = System.currentTimeMillis() + remaining * 1000L
        _state.value = current.copy(
            remainingSeconds = remaining,
            endEpochMs = endMs,
            isRunning = true,
            isPaused = false,
            lastCompletedMessage = null
        )
        scope.launch { persistState() }
        startServiceAction(FocusTimerService.ACTION_START)
    }

    fun quickStartFocus(minutes: Int = 25) {
        val seconds = minutes.coerceIn(1, 180) * 60
        val endMs = System.currentTimeMillis() + seconds * 1000L
        _state.value = _state.value.copy(
            mode = SessionMode.FOCUS,
            totalSeconds = seconds,
            remainingSeconds = seconds,
            endEpochMs = endMs,
            isRunning = true,
            isPaused = false,
            lastCompletedMessage = null
        )
        scope.launch { persistState() }
        startServiceAction(FocusTimerService.ACTION_START)
    }

    fun pause() {
        val current = _state.value
        if (!current.isRunning) return
        val remaining = ((current.endEpochMs - System.currentTimeMillis() + 999L) / 1000L)
            .toInt()
            .coerceIn(1, current.totalSeconds)
        _state.value = current.copy(
            remainingSeconds = remaining,
            endEpochMs = 0L,
            isRunning = false,
            isPaused = true
        )
        scope.launch { persistState() }
        startServiceAction(FocusTimerService.ACTION_PAUSE)
    }

    fun reset() {
        val current = _state.value
        _state.value = current.copy(
            remainingSeconds = current.totalSeconds,
            endEpochMs = 0L,
            isRunning = false,
            isPaused = false,
            lastCompletedMessage = null
        )
        scope.launch { persistState() }
        startServiceAction(FocusTimerService.ACTION_RESET)
    }

    fun clearCompletedMessage() {
        _state.value = _state.value.copy(lastCompletedMessage = null)
    }

    internal suspend fun onTick() {
        val current = _state.value
        if (!current.isRunning || current.endEpochMs <= 0L) return
        val remaining = ((current.endEpochMs - System.currentTimeMillis() + 999L) / 1000L).toInt()
        if (remaining > 0) {
            if (remaining != current.remainingSeconds) {
                _state.value = current.copy(remainingSeconds = remaining)
            }
        } else {
            val prefs = preferencesRepository.preferences.first()
            completeSession(
                mode = current.mode,
                totalSeconds = current.totalSeconds,
                taskId = current.linkedTaskId,
                taskTitle = current.linkedTaskTitle,
                prefs = prefs
            )
        }
    }

    private suspend fun completeSession(
        mode: SessionMode,
        totalSeconds: Int,
        taskId: Long?,
        taskTitle: String?,
        prefs: UserPreferences
    ) {
        val plannedMinutes = (totalSeconds / 60).coerceAtLeast(1)
        focusRepository.recordSession(
            mode = mode,
            plannedMinutes = plannedMinutes,
            actualSeconds = totalSeconds,
            taskId = taskId,
            taskTitle = taskTitle
        )
        if (prefs.notificationsEnabled) {
            notificationHelper.showSessionCompleteNotification(
                mode = mode,
                plannedMinutes = plannedMinutes,
                vibrationEnabled = prefs.vibrationEnabled
            )
        }

        val nextMode = when (mode) {
            SessionMode.FOCUS, SessionMode.CUSTOM -> SessionMode.SHORT_BREAK
            SessionMode.SHORT_BREAK, SessionMode.LONG_BREAK -> SessionMode.FOCUS
        }
        val nextSeconds = defaultDurationSeconds(nextMode, prefs)

        _state.value = _state.value.copy(
            mode = nextMode,
            totalSeconds = nextSeconds,
            remainingSeconds = nextSeconds,
            endEpochMs = 0L,
            isRunning = false,
            isPaused = false,
            lastCompletedMessage = "${mode.label} (${plannedMinutes}m) saved!"
        )
        persistState()
    }

    private suspend fun persistState() {
        val s = _state.value
        preferencesRepository.saveTimerState(
            mode = s.mode.name,
            totalSeconds = s.totalSeconds,
            remainingSeconds = s.remainingSeconds,
            endEpochMs = s.endEpochMs,
            isRunning = s.isRunning,
            taskId = s.linkedTaskId,
            taskTitle = s.linkedTaskTitle
        )
    }

    private fun defaultDurationSeconds(mode: SessionMode, prefs: UserPreferences): Int {
        return when (mode) {
            SessionMode.FOCUS -> prefs.defaultFocusMinutes * 60
            SessionMode.SHORT_BREAK -> prefs.defaultShortBreakMinutes * 60
            SessionMode.LONG_BREAK -> prefs.defaultLongBreakMinutes * 60
            SessionMode.CUSTOM -> prefs.customMinutes * 60
        }
    }

    private fun startServiceAction(action: String) {
        val intent = Intent(context, FocusTimerService::class.java).apply {
            this.action = action
        }
        if (action == FocusTimerService.ACTION_START || action == FocusTimerService.ACTION_SYNC) {
            ContextCompat.startForegroundService(context, intent)
        } else {
            runCatching { context.startService(intent) }
        }
    }
}
