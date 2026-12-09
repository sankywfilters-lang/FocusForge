package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.AppContainer

class AppViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(DashboardViewModel::class.java) -> DashboardViewModel(container) as T
            modelClass.isAssignableFrom(TimerViewModel::class.java) -> TimerViewModel(container) as T
            modelClass.isAssignableFrom(TasksViewModel::class.java) -> TasksViewModel(container) as T
            modelClass.isAssignableFrom(BlockerViewModel::class.java) -> BlockerViewModel(container) as T
            modelClass.isAssignableFrom(StatsViewModel::class.java) -> StatsViewModel(container) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(container) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
