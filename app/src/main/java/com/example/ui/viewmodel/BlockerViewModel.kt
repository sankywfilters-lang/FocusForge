package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.local.BlockEventEntity
import com.example.data.local.BlockedAppEntity
import com.example.data.preferences.UserPreferences
import com.example.data.repository.InstalledAppInfo
import com.example.data.repository.UsageStatsResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppBlockerItemUi(
    val packageName: String,
    val appName: String,
    val isBlocked: Boolean,
    val dailyLimitMinutes: Int,
    val todayUsageMinutes: Int?
)

data class BlockerUiState(
    val apps: List<AppBlockerItemUi> = emptyList(),
    val recentEvents: List<BlockEventEntity> = emptyList(),
    val todayBlockCount: Int = 0,
    val hasUsagePermission: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val blockingEnabled: Boolean = false,
    val blockingConsentGiven: Boolean = false,
    val blockOnlyDuringFocus: Boolean = true,
    val isPremium: Boolean = false,
    val searchQuery: String = "",
    val isLoadingApps: Boolean = true
) {
    val isTrulyActive: Boolean
        get() = blockingEnabled && blockingConsentGiven && isAccessibilityEnabled
}

class BlockerViewModel(private val container: AppContainer) : ViewModel() {

    private val installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val isLoadingApps = MutableStateFlow(true)
    private val usageStats = MutableStateFlow<UsageStatsResult>(UsageStatsResult.PermissionMissing)
    private val hasUsagePerm = MutableStateFlow(false)
    private val hasAccessibilityPerm = MutableStateFlow(false)
    private val searchQuery = MutableStateFlow("")

    init {
        loadAppsAndStatus()
    }

    private data class SystemStatusSnapshot(
        val usage: UsageStatsResult,
        val hasUsage: Boolean,
        val hasAccessibility: Boolean,
        val query: String,
        val loading: Boolean
    )

    private val systemStatusFlow = combine(
        usageStats,
        hasUsagePerm,
        hasAccessibilityPerm,
        searchQuery,
        isLoadingApps
    ) { usage, hasUsage, hasAcc, query, loading ->
        SystemStatusSnapshot(usage, hasUsage, hasAcc, query, loading)
    }

    val uiState: StateFlow<BlockerUiState> = combine(
        installedApps,
        container.blockerRepository.blockedApps,
        container.blockerRepository.recentBlockEvents,
        container.blockerRepository.todayBlockCount,
        container.preferencesRepository.preferences,
        systemStatusFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val installed = values[0] as List<InstalledAppInfo>
        @Suppress("UNCHECKED_CAST")
        val blockedList = values[1] as List<BlockedAppEntity>
        @Suppress("UNCHECKED_CAST")
        val events = values[2] as List<BlockEventEntity>
        val blockCount = values[3] as Int
        val prefs = values[4] as UserPreferences
        val sys = values[5] as SystemStatusSnapshot

        val blockedMap = blockedList.associateBy { it.packageName }
        val usageMap = (sys.usage as? UsageStatsResult.Available)?.usageByPackageMinutes.orEmpty()
        val q = sys.query.trim().lowercase()

        val items = installed
            .filter { q.isEmpty() || it.appName.lowercase().contains(q) }
            .map { app ->
                val blockedEntity = blockedMap[app.packageName]
                AppBlockerItemUi(
                    packageName = app.packageName,
                    appName = app.appName,
                    isBlocked = blockedEntity?.isBlocked == true,
                    dailyLimitMinutes = blockedEntity?.dailyLimitMinutes ?: 0,
                    todayUsageMinutes = if (sys.hasUsage) usageMap[app.packageName] ?: 0 else null
                )
            }
            .sortedWith(compareByDescending<AppBlockerItemUi> { it.isBlocked }.thenByDescending { it.todayUsageMinutes ?: 0 }.thenBy { it.appName.lowercase() })

        BlockerUiState(
            apps = items,
            recentEvents = events,
            todayBlockCount = blockCount,
            hasUsagePermission = sys.hasUsage,
            isAccessibilityEnabled = sys.hasAccessibility,
            blockingEnabled = prefs.blockingEnabled,
            blockingConsentGiven = prefs.blockingConsentGiven,
            blockOnlyDuringFocus = prefs.blockOnlyDuringFocus,
            isPremium = prefs.isPremiumEntitled,
            searchQuery = sys.query,
            isLoadingApps = sys.loading
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = BlockerUiState()
    )

    fun loadAppsAndStatus() {
        viewModelScope.launch {
            isLoadingApps.value = true
            refreshPermissionsAndUsage()
            installedApps.value = container.blockerRepository.loadLaunchableApps()
            isLoadingApps.value = false
        }
    }

    fun refreshPermissionsAndUsage() {
        viewModelScope.launch {
            hasUsagePerm.value = container.blockerRepository.hasUsageStatsPermission()
            hasAccessibilityPerm.value = container.blockerRepository.isAccessibilityServiceEnabled()
            usageStats.value = container.blockerRepository.queryTodayUsageStats()
        }
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun grantConsentAndEnable(enable: Boolean) {
        viewModelScope.launch {
            container.preferencesRepository.setBlockingConsentGiven(true)
            container.preferencesRepository.setBlockingEnabled(enable)
        }
    }

    fun setBlockingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.preferencesRepository.setBlockingEnabled(enabled)
        }
    }

    fun setBlockOnlyDuringFocus(onlyDuringFocus: Boolean) {
        viewModelScope.launch {
            container.preferencesRepository.setBlockOnlyDuringFocus(onlyDuringFocus)
        }
    }

    fun toggleAppBlocked(item: AppBlockerItemUi) {
        viewModelScope.launch {
            container.blockerRepository.setAppBlocked(
                packageName = item.packageName,
                appName = item.appName,
                blocked = !item.isBlocked,
                dailyLimitMinutes = item.dailyLimitMinutes
            )
        }
    }
}
