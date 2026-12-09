package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.preferences.AppThemeStyle
import com.example.ui.components.FocusForgeCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.SettingsUiState
import com.example.util.DateUtils
import com.example.util.SystemIntentHelper
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onUpdateGoals: (focus: Int, screenTimeLimit: Int, taskGoal: Int) -> Unit,
    onUpdateTimerDurations: (focus: Int, shortBreak: Int, longBreak: Int, custom: Int) -> Unit,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onSetVibrationEnabled: (Boolean) -> Unit,
    onSelectTheme: (String) -> Unit,
    onOpenSubscription: () -> Unit,
    onReplayOnboarding: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val prefs = state.preferences

    var focusGoal by remember(prefs.dailyFocusGoalMinutes) { mutableFloatStateOf(prefs.dailyFocusGoalMinutes.toFloat()) }
    var screenGoal by remember(prefs.dailyScreenTimeLimitMinutes) { mutableFloatStateOf(prefs.dailyScreenTimeLimitMinutes.toFloat()) }
    var taskGoal by remember(prefs.dailyTaskGoal) { mutableFloatStateOf(prefs.dailyTaskGoal.toFloat()) }

    var pomodoroFocus by remember(prefs.defaultFocusMinutes) { mutableFloatStateOf(prefs.defaultFocusMinutes.toFloat()) }
    var shortBreak by remember(prefs.defaultShortBreakMinutes) { mutableFloatStateOf(prefs.defaultShortBreakMinutes.toFloat()) }
    var longBreak by remember(prefs.defaultLongBreakMinutes) { mutableFloatStateOf(prefs.defaultLongBreakMinutes.toFloat()) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> onSetNotificationsEnabled(granted) }
    )

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) onRefreshPermissions()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Premium Membership Banner
                item {
                    FocusForgeCard(onClick = onOpenSubscription) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(30.dp)
                                )
                                Column {
                                    Text(
                                        text = if (prefs.isPremiumEntitled) "FocusForge Pro Active" else "Upgrade to FocusForge Pro",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (prefs.isPremiumEntitled) {
                                            "All analytics, custom themes & unlimited presets unlocked."
                                        } else {
                                            "Unlock monthly analytics, strict blocker, themes & reports."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Daily Goals
                item {
                    FocusForgeCard {
                        Text("Daily Goals", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(10.dp))

                        Text("Focus Goal: ${DateUtils.formatDurationMinutes(focusGoal.roundToInt())}")
                        Slider(value = focusGoal, onValueChange = { focusGoal = it }, valueRange = 30f..360f)

                        Text("Screen-Time Ceiling: ${DateUtils.formatDurationMinutes(screenGoal.roundToInt())}")
                        Slider(value = screenGoal, onValueChange = { screenGoal = it }, valueRange = 30f..360f)

                        Text("Tasks Goal: ${taskGoal.roundToInt()} tasks")
                        Slider(value = taskGoal, onValueChange = { taskGoal = it }, valueRange = 1f..12f)

                        Button(
                            onClick = {
                                onUpdateGoals(focusGoal.roundToInt(), screenGoal.roundToInt(), taskGoal.roundToInt())
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Save Daily Goals")
                        }
                    }
                }

                // Pomodoro Timer Defaults
                item {
                    FocusForgeCard {
                        Text("Pomodoro Durations", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(10.dp))

                        Text("Focus Length: ${pomodoroFocus.roundToInt()} min")
                        Slider(value = pomodoroFocus, onValueChange = { pomodoroFocus = it }, valueRange = 10f..90f)

                        Text("Short Break: ${shortBreak.roundToInt()} min")
                        Slider(value = shortBreak, onValueChange = { shortBreak = it }, valueRange = 2f..20f)

                        Text("Long Break: ${longBreak.roundToInt()} min")
                        Slider(value = longBreak, onValueChange = { longBreak = it }, valueRange = 10f..45f)

                        Button(
                            onClick = {
                                onUpdateTimerDurations(
                                    pomodoroFocus.roundToInt(),
                                    shortBreak.roundToInt(),
                                    longBreak.roundToInt(),
                                    prefs.customMinutes
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Save Timer Defaults")
                        }
                    }
                }

                // Notifications
                item {
                    FocusForgeCard {
                        Text("Alerts & Feedback", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Session Completion Notifications")
                            Switch(
                                checked = prefs.notificationsEnabled,
                                onCheckedChange = { wantEnable ->
                                    if (wantEnable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onSetNotificationsEnabled(wantEnable)
                                    }
                                }
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Vibrate on Completion")
                            Switch(
                                checked = prefs.vibrationEnabled,
                                onCheckedChange = onSetVibrationEnabled
                            )
                        }
                    }
                }

                // Custom Themes
                item {
                    FocusForgeCard {
                        Text("Appearance & Themes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppThemeStyle.entries.forEach { theme ->
                                val locked = theme.isPremium && !prefs.isPremiumEntitled
                                FilterChip(
                                    selected = prefs.selectedThemeId == theme.id,
                                    onClick = {
                                        if (locked) onOpenSubscription() else onSelectTheme(theme.id)
                                    },
                                    label = {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(theme.displayName)
                                            if (locked) Icon(Icons.Rounded.Lock, contentDescription = "Pro", modifier = Modifier.size(14.dp))
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                // System Permissions Shortcuts
                item {
                    FocusForgeCard {
                        Text("System Permissions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { SystemIntentHelper.openUsageAccessSettings(context) }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Usage Access")
                            StatusPill(
                                label = if (state.hasUsagePermission) "Granted" else "Not Granted",
                                color = if (state.hasUsagePermission) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { SystemIntentHelper.openAccessibilitySettings(context) }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Accessibility Blocker Service")
                            StatusPill(
                                label = if (state.isAccessibilityEnabled) "Enabled" else "Disabled",
                                color = if (state.isAccessibilityEnabled) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { SystemIntentHelper.openNotificationSettings(context) }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("App Notification Channels")
                            Text("Open", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = onReplayOnboarding,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("Replay Onboarding Guide")
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}
