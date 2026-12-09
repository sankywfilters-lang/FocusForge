package com.example.blocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.example.FocusForgeApplication
import com.example.data.local.SessionMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class FocusBlockerAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastBlockedPackage: String? = null
    private var lastBlockedTimeMs: Long = 0L

    @Volatile
    private var blockedAppsMap: Map<String, String> = emptyMap()

    override fun onServiceConnected() {
        super.onServiceConnected()
        val app = application as? FocusForgeApplication ?: return
        serviceScope.launch {
            app.container.blockerRepository.blockedApps.collect { apps ->
                blockedAppsMap = apps.filter { it.isBlocked }.associate { it.packageName to it.appName }
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName || pkg == "com.android.systemui" || pkg == "com.android.settings") return

        val appName = blockedAppsMap[pkg] ?: return
        val app = application as? FocusForgeApplication ?: return

        val now = System.currentTimeMillis()
        if (pkg == lastBlockedPackage && (now - lastBlockedTimeMs) < 1500L) return

        serviceScope.launch {
            val prefs = app.container.preferencesRepository.preferences.first()
            if (!prefs.blockingEnabled || !prefs.blockingConsentGiven) return@launch

            if (prefs.blockOnlyDuringFocus) {
                val timerState = app.container.timerStateHolder.state.value
                val isFocusActive = timerState.isRunning &&
                    (timerState.mode == SessionMode.FOCUS || timerState.mode == SessionMode.CUSTOM)
                if (!isFocusActive) return@launch
            }

            lastBlockedPackage = pkg
            lastBlockedTimeMs = System.currentTimeMillis()
            app.container.blockerRepository.logBlockEvent(pkg, appName)

            val intent = Intent(this@FocusBlockerAccessibilityService, BlockerOverlayActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra(BlockerOverlayActivity.EXTRA_APP_NAME, appName)
                putExtra(BlockerOverlayActivity.EXTRA_PACKAGE_NAME, pkg)
            }
            startActivity(intent)
        }
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}
