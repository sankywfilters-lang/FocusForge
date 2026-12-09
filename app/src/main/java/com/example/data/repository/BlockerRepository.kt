package com.example.data.repository

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Process
import android.provider.Settings
import com.example.blocker.FocusBlockerAccessibilityService
import com.example.data.local.BlockEventEntity
import com.example.data.local.BlockedAppEntity
import com.example.data.local.BlockerDao
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

data class InstalledAppInfo(
    val packageName: String,
    val appName: String
)

data class AppUsageEntry(
    val packageName: String,
    val appName: String,
    val foregroundMinutes: Int
)

sealed class UsageStatsResult {
    data object PermissionMissing : UsageStatsResult()
    data class Available(
        val totalScreenTimeMinutes: Int,
        val usageByPackageMinutes: Map<String, Int>,
        val topApps: List<AppUsageEntry>
    ) : UsageStatsResult()
}

class BlockerRepository(
    private val context: Context,
    private val blockerDao: BlockerDao
) {
    val blockedApps: Flow<List<BlockedAppEntity>> = blockerDao.getAllBlockedApps()
    val recentBlockEvents: Flow<List<BlockEventEntity>> = blockerDao.getRecentBlockEvents()
    val todayBlockCount: Flow<Int> = blockerDao.getBlockCountForDate(DateUtils.todayKey())

    suspend fun setAppBlocked(packageName: String, appName: String, blocked: Boolean, dailyLimitMinutes: Int = 0) {
        if (blocked) {
            blockerDao.upsertBlockedApp(
                BlockedAppEntity(
                    packageName = packageName,
                    appName = appName,
                    isBlocked = true,
                    dailyLimitMinutes = dailyLimitMinutes
                )
            )
        } else {
            blockerDao.removeBlockedApp(packageName)
        }
    }

    suspend fun updateDailyLimit(app: BlockedAppEntity, limitMinutes: Int) {
        blockerDao.upsertBlockedApp(app.copy(dailyLimitMinutes = limitMinutes.coerceAtLeast(0)))
    }

    suspend fun logBlockEvent(packageName: String, appName: String) {
        blockerDao.insertBlockEvent(
            BlockEventEntity(
                packageName = packageName,
                appName = appName,
                dateKey = DateUtils.todayKey()
            )
        )
    }

    suspend fun getActiveBlockedPackages(): Set<String> = withContext(Dispatchers.IO) {
        blockerDao.getActiveBlockedAppsSync().map { it.packageName }.toSet()
    }

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun isAccessibilityServiceEnabled(): Boolean {
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val expectedComponent = ComponentName(context, FocusBlockerAccessibilityService::class.java)
        return enabledServices.split(':').any { entry ->
            val component = ComponentName.unflattenFromString(entry)
            component == expectedComponent
        }
    }

    suspend fun loadLaunchableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        val excludedPackages = setOf(
            context.packageName,
            "com.android.settings"
        )
        resolveInfos
            .asSequence()
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg in excludedPackages) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                if (label.isEmpty()) return@mapNotNull null
                InstalledAppInfo(packageName = pkg, appName = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.appName.lowercase() }
            .toList()
    }

    suspend fun queryTodayUsageStats(): UsageStatsResult = withContext(Dispatchers.IO) {
        if (!hasUsageStatsPermission()) {
            return@withContext UsageStatsResult.PermissionMissing
        }
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val start = DateUtils.startOfTodayEpochMs()
        val end = System.currentTimeMillis()
        val aggregated = usageStatsManager.queryAndAggregateUsageStats(start, end)
        if (aggregated.isNullOrEmpty()) {
            return@withContext UsageStatsResult.Available(
                totalScreenTimeMinutes = 0,
                usageByPackageMinutes = emptyMap(),
                topApps = emptyList()
            )
        }

        val pm = context.packageManager
        val usageByPackage = mutableMapOf<String, Int>()
        val entries = mutableListOf<AppUsageEntry>()
        var totalMs = 0L

        for ((pkg, stats) in aggregated) {
            val fgMs = stats.totalTimeInForeground
            if (fgMs < 60_000L) continue
            totalMs += fgMs
            val mins = (fgMs / 60_000L).toInt()
            usageByPackage[pkg] = mins
            val appName = runCatching {
                val appInfo = pm.getApplicationInfo(pkg, 0)
                pm.getApplicationLabel(appInfo).toString()
            }.getOrDefault(pkg)
            entries.add(AppUsageEntry(packageName = pkg, appName = appName, foregroundMinutes = mins))
        }

        UsageStatsResult.Available(
            totalScreenTimeMinutes = (totalMs / 60_000L).toInt(),
            usageByPackageMinutes = usageByPackage,
            topApps = entries.sortedByDescending { it.foregroundMinutes }.take(12)
        )
    }
}
