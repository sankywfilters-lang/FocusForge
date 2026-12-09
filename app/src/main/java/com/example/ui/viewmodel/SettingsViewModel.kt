package com.example.ui.viewmodel

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.billing.BillingState
import com.example.billing.PlayProductOffer
import com.example.data.preferences.UserPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val billingState: BillingState = BillingState(),
    val hasUsagePermission: Boolean = false,
    val isAccessibilityEnabled: Boolean = false
)

class SettingsViewModel(private val container: AppContainer) : ViewModel() {

    private val hasUsage = MutableStateFlow(false)
    private val hasAccessibility = MutableStateFlow(false)

    init {
        refreshPermissions()
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        container.preferencesRepository.preferences,
        container.billingManager.state,
        hasUsage,
        hasAccessibility
    ) { prefs, billing, usage, acc ->
        SettingsUiState(
            preferences = prefs,
            billingState = billing,
            hasUsagePermission = usage,
            isAccessibilityEnabled = acc
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    fun refreshPermissions() {
        hasUsage.value = container.blockerRepository.hasUsageStatsPermission()
        hasAccessibility.value = container.blockerRepository.isAccessibilityServiceEnabled()
    }

    fun completeOnboarding(focusGoal: Int, screenTimeLimit: Int, taskGoal: Int) {
        viewModelScope.launch {
            container.preferencesRepository.updateGoals(focusGoal, screenTimeLimit, taskGoal)
            container.preferencesRepository.setOnboardingCompleted(true)
        }
    }

    fun reopenOnboarding() {
        viewModelScope.launch {
            container.preferencesRepository.setOnboardingCompleted(false)
        }
    }

    fun updateGoals(focusMinutes: Int, screenTimeLimitMinutes: Int, taskGoal: Int) {
        viewModelScope.launch {
            container.preferencesRepository.updateGoals(focusMinutes, screenTimeLimitMinutes, taskGoal)
        }
    }

    fun updateTimerDurations(focus: Int, shortBreak: Int, longBreak: Int, custom: Int) {
        viewModelScope.launch {
            container.preferencesRepository.updateTimerDurations(focus, shortBreak, longBreak, custom)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setNotificationsEnabled(enabled) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        viewModelScope.launch { container.preferencesRepository.setVibrationEnabled(enabled) }
    }

    fun setSelectedTheme(themeId: String) {
        viewModelScope.launch { container.preferencesRepository.setSelectedThemeId(themeId) }
    }

    fun refreshBilling() = container.billingManager.queryProductsAndPurchases()
    fun restorePurchases() = container.billingManager.restorePurchases()
    fun purchaseOffer(activity: Activity, offer: PlayProductOffer) =
        container.billingManager.launchPurchase(activity, offer)
}
