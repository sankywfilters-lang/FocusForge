package com.example.timer

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.example.FocusForgeApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class FocusTimerService : Service() {

    companion object {
        const val ACTION_START = "com.example.timer.ACTION_START"
        const val ACTION_SYNC = "com.example.timer.ACTION_SYNC"
        const val ACTION_PAUSE = "com.example.timer.ACTION_PAUSE"
        const val ACTION_RESUME = "com.example.timer.ACTION_RESUME"
        const val ACTION_RESET = "com.example.timer.ACTION_RESET"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null

    private val container get() = (application as FocusForgeApplication).container
    private val timerStateHolder get() = container.timerStateHolder
    private val notificationHelper get() = container.notificationHelper

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START, ACTION_SYNC -> {
                promoteToForeground()
                startTicker()
            }
            ACTION_RESUME -> {
                timerStateHolder.startOrResume()
                promoteToForeground()
                startTicker()
            }
            ACTION_PAUSE -> {
                timerStateHolder.pause()
                stopTicker()
                updatePausedNotification()
            }
            ACTION_RESET -> {
                timerStateHolder.reset()
                stopTicker()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            else -> {
                if (timerStateHolder.state.value.isRunning) {
                    promoteToForeground()
                    startTicker()
                } else {
                    stopSelf()
                }
            }
        }
        return START_STICKY
    }

    private fun promoteToForeground() {
        val state = timerStateHolder.state.value
        val notification = notificationHelper.buildOngoingNotification(
            mode = state.mode,
            remainingSeconds = state.remainingSeconds,
            isRunning = state.isRunning,
            taskTitle = state.linkedTaskTitle
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NotificationHelper.ONGOING_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NotificationHelper.ONGOING_NOTIFICATION_ID, notification)
        }
    }

    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = serviceScope.launch {
            var lastNotifiedSecond = -1
            while (isActive) {
                timerStateHolder.onTick()
                val state = timerStateHolder.state.value
                if (!state.isRunning) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }
                if (state.remainingSeconds != lastNotifiedSecond) {
                    lastNotifiedSecond = state.remainingSeconds
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(
                        NotificationHelper.ONGOING_NOTIFICATION_ID,
                        notificationHelper.buildOngoingNotification(
                            mode = state.mode,
                            remainingSeconds = state.remainingSeconds,
                            isRunning = true,
                            taskTitle = state.linkedTaskTitle
                        )
                    )
                }
                delay(400L)
            }
        }
    }

    private fun updatePausedNotification() {
        val state = timerStateHolder.state.value
        if (state.isPaused) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(
                NotificationHelper.ONGOING_NOTIFICATION_ID,
                notificationHelper.buildOngoingNotification(
                    mode = state.mode,
                    remainingSeconds = state.remainingSeconds,
                    isRunning = false,
                    taskTitle = state.linkedTaskTitle
                )
            )
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    override fun onDestroy() {
        stopTicker()
        serviceScope.cancel()
        super.onDestroy()
    }
}
