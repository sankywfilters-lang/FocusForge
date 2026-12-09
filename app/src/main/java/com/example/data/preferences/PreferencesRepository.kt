package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.SessionMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "focusforge_prefs")

enum class AppThemeStyle(
    val id: String,
    val displayName: String,
    val isPremium: Boolean
) {
    MIDNIGHT_NAVY("midnight_navy", "Midnight Navy", false),
    COSMIC_VIOLET("cosmic_violet", "Cosmic Violet", true),
    ELECTRIC_OBSIDIAN("electric_obsidian", "Electric Obsidian", true),
    AURORA_CYAN("aurora_cyan", "Aurora Cyan", true)
}

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val dailyFocusGoalMinutes: Int = 120,
    val dailyScreenTimeLimitMinutes: Int = 120,
    val dailyTaskGoal: Int = 4,
    val defaultFocusMinutes: Int = 25,
    val defaultShortBreakMinutes: Int = 5,
    val defaultLongBreakMinutes: Int = 15,
    val customMinutes: Int = 40,
    val notificationsEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val blockingEnabled: Boolean = false,
    val blockingConsentGiven: Boolean = false,
    val blockOnlyDuringFocus: Boolean = true,
    val selectedThemeId: String = AppThemeStyle.MIDNIGHT_NAVY.id,
    val isPremiumEntitled: Boolean = false,
    val activeTimerMode: String = SessionMode.FOCUS.name,
    val activeTimerTotalSeconds: Int = 25 * 60,
    val activeTimerRemainingSeconds: Int = 25 * 60,
    val activeTimerEndEpochMs: Long = 0L,
    val activeTimerRunning: Boolean = false,
    val activeTimerTaskId: Long = -1L,
    val activeTimerTaskTitle: String = ""
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DAILY_FOCUS_GOAL_MINUTES = intPreferencesKey("daily_focus_goal_minutes")
        val DAILY_SCREEN_TIME_LIMIT_MINUTES = intPreferencesKey("daily_screen_time_limit_minutes")
        val DAILY_TASK_GOAL = intPreferencesKey("daily_task_goal")
        val DEFAULT_FOCUS_MINUTES = intPreferencesKey("default_focus_minutes")
        val DEFAULT_SHORT_BREAK_MINUTES = intPreferencesKey("default_short_break_minutes")
        val DEFAULT_LONG_BREAK_MINUTES = intPreferencesKey("default_long_break_minutes")
        val CUSTOM_MINUTES = intPreferencesKey("custom_minutes")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val BLOCKING_ENABLED = booleanPreferencesKey("blocking_enabled")
        val BLOCKING_CONSENT_GIVEN = booleanPreferencesKey("blocking_consent_given")
        val BLOCK_ONLY_DURING_FOCUS = booleanPreferencesKey("block_only_during_focus")
        val SELECTED_THEME_ID = stringPreferencesKey("selected_theme_id")
        val IS_PREMIUM_ENTITLED = booleanPreferencesKey("is_premium_entitled")
        val ACTIVE_TIMER_MODE = stringPreferencesKey("active_timer_mode")
        val ACTIVE_TIMER_TOTAL_SECONDS = intPreferencesKey("active_timer_total_seconds")
        val ACTIVE_TIMER_REMAINING_SECONDS = intPreferencesKey("active_timer_remaining_seconds")
        val ACTIVE_TIMER_END_EPOCH_MS = longPreferencesKey("active_timer_end_epoch_ms")
        val ACTIVE_TIMER_RUNNING = booleanPreferencesKey("active_timer_running")
        val ACTIVE_TIMER_TASK_ID = longPreferencesKey("active_timer_task_id")
        val ACTIVE_TIMER_TASK_TITLE = stringPreferencesKey("active_timer_task_title")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            dailyFocusGoalMinutes = prefs[Keys.DAILY_FOCUS_GOAL_MINUTES] ?: 120,
            dailyScreenTimeLimitMinutes = prefs[Keys.DAILY_SCREEN_TIME_LIMIT_MINUTES] ?: 120,
            dailyTaskGoal = prefs[Keys.DAILY_TASK_GOAL] ?: 4,
            defaultFocusMinutes = prefs[Keys.DEFAULT_FOCUS_MINUTES] ?: 25,
            defaultShortBreakMinutes = prefs[Keys.DEFAULT_SHORT_BREAK_MINUTES] ?: 5,
            defaultLongBreakMinutes = prefs[Keys.DEFAULT_LONG_BREAK_MINUTES] ?: 15,
            customMinutes = prefs[Keys.CUSTOM_MINUTES] ?: 40,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            blockingEnabled = prefs[Keys.BLOCKING_ENABLED] ?: false,
            blockingConsentGiven = prefs[Keys.BLOCKING_CONSENT_GIVEN] ?: false,
            blockOnlyDuringFocus = prefs[Keys.BLOCK_ONLY_DURING_FOCUS] ?: true,
            selectedThemeId = prefs[Keys.SELECTED_THEME_ID] ?: AppThemeStyle.MIDNIGHT_NAVY.id,
            isPremiumEntitled = prefs[Keys.IS_PREMIUM_ENTITLED] ?: false,
            activeTimerMode = prefs[Keys.ACTIVE_TIMER_MODE] ?: SessionMode.FOCUS.name,
            activeTimerTotalSeconds = prefs[Keys.ACTIVE_TIMER_TOTAL_SECONDS] ?: (25 * 60),
            activeTimerRemainingSeconds = prefs[Keys.ACTIVE_TIMER_REMAINING_SECONDS] ?: (25 * 60),
            activeTimerEndEpochMs = prefs[Keys.ACTIVE_TIMER_END_EPOCH_MS] ?: 0L,
            activeTimerRunning = prefs[Keys.ACTIVE_TIMER_RUNNING] ?: false,
            activeTimerTaskId = prefs[Keys.ACTIVE_TIMER_TASK_ID] ?: -1L,
            activeTimerTaskTitle = prefs[Keys.ACTIVE_TIMER_TASK_TITLE] ?: ""
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun updateGoals(focusMinutes: Int, screenTimeLimitMinutes: Int, taskGoal: Int) {
        context.dataStore.edit {
            it[Keys.DAILY_FOCUS_GOAL_MINUTES] = focusMinutes.coerceIn(15, 720)
            it[Keys.DAILY_SCREEN_TIME_LIMIT_MINUTES] = screenTimeLimitMinutes.coerceIn(15, 720)
            it[Keys.DAILY_TASK_GOAL] = taskGoal.coerceIn(1, 30)
        }
    }

    suspend fun updateTimerDurations(focus: Int, shortBreak: Int, longBreak: Int, custom: Int) {
        context.dataStore.edit {
            it[Keys.DEFAULT_FOCUS_MINUTES] = focus.coerceIn(5, 180)
            it[Keys.DEFAULT_SHORT_BREAK_MINUTES] = shortBreak.coerceIn(1, 60)
            it[Keys.DEFAULT_LONG_BREAK_MINUTES] = longBreak.coerceIn(5, 90)
            it[Keys.CUSTOM_MINUTES] = custom.coerceIn(1, 180)
        }
    }

    suspend fun setCustomMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.CUSTOM_MINUTES] = minutes.coerceIn(1, 180) }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.VIBRATION_ENABLED] = enabled }
    }

    suspend fun setBlockingConsentGiven(given: Boolean) {
        context.dataStore.edit { it[Keys.BLOCKING_CONSENT_GIVEN] = given }
    }

    suspend fun setBlockingEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BLOCKING_ENABLED] = enabled }
    }

    suspend fun setBlockOnlyDuringFocus(onlyDuringFocus: Boolean) {
        context.dataStore.edit { it[Keys.BLOCK_ONLY_DURING_FOCUS] = onlyDuringFocus }
    }

    suspend fun setSelectedThemeId(themeId: String) {
        context.dataStore.edit { it[Keys.SELECTED_THEME_ID] = themeId }
    }

    suspend fun setPremiumEntitled(entitled: Boolean) {
        context.dataStore.edit { it[Keys.IS_PREMIUM_ENTITLED] = entitled }
    }

    suspend fun saveTimerState(
        mode: String,
        totalSeconds: Int,
        remainingSeconds: Int,
        endEpochMs: Long,
        isRunning: Boolean,
        taskId: Long?,
        taskTitle: String?
    ) {
        context.dataStore.edit {
            it[Keys.ACTIVE_TIMER_MODE] = mode
            it[Keys.ACTIVE_TIMER_TOTAL_SECONDS] = totalSeconds
            it[Keys.ACTIVE_TIMER_REMAINING_SECONDS] = remainingSeconds
            it[Keys.ACTIVE_TIMER_END_EPOCH_MS] = endEpochMs
            it[Keys.ACTIVE_TIMER_RUNNING] = isRunning
            it[Keys.ACTIVE_TIMER_TASK_ID] = taskId ?: -1L
            it[Keys.ACTIVE_TIMER_TASK_TITLE] = taskTitle ?: ""
        }
    }
}
