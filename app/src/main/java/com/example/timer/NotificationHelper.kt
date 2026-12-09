package com.example.timer

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.SessionMode
import com.example.util.DateUtils

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ONGOING = "focus_timer_ongoing"
        const val CHANNEL_ALERTS = "focus_timer_alerts"
        const val ONGOING_NOTIFICATION_ID = 1001
        const val COMPLETE_NOTIFICATION_ID = 1002
    }

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun ensureChannels() {
        val ongoingChannel = NotificationChannel(
            CHANNEL_ONGOING,
            context.getString(R.string.timer_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.timer_notification_channel_desc)
            setShowBadge(false)
        }

        val alertsChannel = NotificationChannel(
            CHANNEL_ALERTS,
            context.getString(R.string.timer_alert_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.timer_alert_channel_desc)
            enableVibration(true)
        }

        notificationManager.createNotificationChannel(ongoingChannel)
        notificationManager.createNotificationChannel(alertsChannel)
    }

    fun canPostNotifications(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun buildOngoingNotification(
        mode: SessionMode,
        remainingSeconds: Int,
        isRunning: Boolean,
        taskTitle: String?
    ): Notification {
        ensureChannels()
        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleActionIntent = PendingIntent.getService(
            context,
            1,
            Intent(context, FocusTimerService::class.java).apply {
                action = if (isRunning) FocusTimerService.ACTION_PAUSE else FocusTimerService.ACTION_RESUME
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val resetActionIntent = PendingIntent.getService(
            context,
            2,
            Intent(context, FocusTimerService::class.java).apply {
                action = FocusTimerService.ACTION_RESET
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val clock = DateUtils.formatTimerClock(remainingSeconds)
        val statusLabel = if (isRunning) "${mode.label} • $clock" else "${mode.label} (Paused) • $clock"
        val contentText = if (!taskTitle.isNullOrBlank()) {
            "Task: $taskTitle"
        } else {
            if (isRunning) "Stay locked in. FocusForge is tracking your session." else "Session paused."
        }

        return NotificationCompat.Builder(context, CHANNEL_ONGOING)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(statusLabel)
            .setContentText(contentText)
            .setContentIntent(openAppIntent)
            .setOngoing(isRunning)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .addAction(
                0,
                if (isRunning) "Pause" else "Resume",
                toggleActionIntent
            )
            .addAction(
                0,
                "Reset",
                resetActionIntent
            )
            .build()
    }

    fun showSessionCompleteNotification(
        mode: SessionMode,
        plannedMinutes: Int,
        vibrationEnabled: Boolean
    ) {
        if (!canPostNotifications()) return
        ensureChannels()
        val openAppIntent = PendingIntent.getActivity(
            context,
            10,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when (mode) {
            SessionMode.FOCUS, SessionMode.CUSTOM -> "Focus Session Complete!"
            SessionMode.SHORT_BREAK -> "Short Break Finished"
            SessionMode.LONG_BREAK -> "Long Break Finished"
        }
        val body = when (mode) {
            SessionMode.FOCUS, SessionMode.CUSTOM ->
                "You completed $plannedMinutes minutes of deep focus. Take a well-earned break."
            SessionMode.SHORT_BREAK, SessionMode.LONG_BREAK ->
                "Your ${plannedMinutes}-minute break is up. Ready for the next focus block?"
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openAppIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)

        if (!vibrationEnabled) {
            builder.setSilent(true)
        }

        NotificationManagerCompat.from(context).notify(COMPLETE_NOTIFICATION_ID, builder.build())
    }
}
