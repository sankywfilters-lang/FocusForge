package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FocusForgeCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseAlert
import com.example.ui.viewmodel.AppBlockerItemUi
import com.example.ui.viewmodel.BlockerUiState
import com.example.util.DateUtils
import com.example.util.SystemIntentHelper

@Composable
fun BlockerScreen(
    state: BlockerUiState,
    onRefreshStatus: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onGrantConsentAndEnable: (Boolean) -> Unit,
    onSetBlockingEnabled: (Boolean) -> Unit,
    onSetBlockOnlyDuringFocus: (Boolean) -> Unit,
    onToggleAppBlocked: (AppBlockerItemUi) -> Unit,
    onOpenPremium: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showConsentDialog by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "App Blocker",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            // Honest Status & Consent Card
            item {
                val (statusLabel, statusColor, statusIcon) = when {
                    !state.blockingConsentGiven -> Triple("Consent Required", AmberWarning, Icons.Rounded.WarningAmber)
                    !state.isAccessibilityEnabled -> Triple("Permission Missing • Inactive", RoseAlert, Icons.Rounded.WarningAmber)
                    !state.blockingEnabled -> Triple("Paused", MaterialTheme.colorScheme.onSurfaceVariant, Icons.Rounded.Shield)
                    else -> Triple("Blocking Active", EmeraldSuccess, Icons.Rounded.CheckCircle)
                }

                FocusForgeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(label = statusLabel, color = statusColor, icon = statusIcon)
                        Text(
                            text = "${state.todayBlockCount} blocked today",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Enable App Blocker",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (!state.isAccessibilityEnabled) {
                                    "Requires FocusForge Accessibility Service to detect foreground distracting apps."
                                } else if (state.blockOnlyDuringFocus) {
                                    "Blocks selected apps while a Focus timer is running."
                                } else {
                                    "Always blocks selected apps."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.blockingEnabled && state.blockingConsentGiven,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable && !state.blockingConsentGiven) {
                                    showConsentDialog = true
                                } else {
                                    onSetBlockingEnabled(wantEnable)
                                }
                            },
                            modifier = Modifier.testTag("blocker_master_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Strict Always-On Mode",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                if (!state.isPremium) {
                                    StatusPill(label = "PRO", color = MaterialTheme.colorScheme.secondary, icon = Icons.Rounded.Lock)
                                }
                            }
                            Text(
                                text = "Block selected apps even outside active Pomodoro sprints.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = !state.blockOnlyDuringFocus,
                            onCheckedChange = { strict ->
                                if (strict && !state.isPremium) {
                                    onOpenPremium()
                                } else {
                                    onSetBlockOnlyDuringFocus(!strict)
                                }
                            }
                        )
                    }
                }
            }

            // System Permissions Checklist
            item {
                FocusForgeCard {
                    Text(
                        text = "System Permissions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    PermissionActionRow(
                        title = "Accessibility Service",
                        subtitle = if (state.isAccessibilityEnabled) {
                            "Enabled — FocusForge can redirect blocked apps."
                        } else {
                            "Required for blocking. Tap to enable in Android Settings."
                        },
                        isGranted = state.isAccessibilityEnabled,
                        buttonLabel = if (state.isAccessibilityEnabled) "Manage" else "Enable",
                        onClick = {
                            if (!state.blockingConsentGiven) {
                                showConsentDialog = true
                            } else {
                                SystemIntentHelper.openAccessibilitySettings(context)
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    PermissionActionRow(
                        title = "Usage Access",
                        subtitle = if (state.hasUsagePermission) {
                            "Enabled — showing real daily app usage."
                        } else {
                            "Optional — enables real per-app screen-time counters."
                        },
                        isGranted = state.hasUsagePermission,
                        buttonLabel = if (state.hasUsagePermission) "Manage" else "Grant",
                        onClick = { SystemIntentHelper.openUsageAccessSettings(context) }
                    )
                }
            }

            // Search Installed Apps
            item {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text("Search installed apps...") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (state.isLoadingApps) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (state.apps.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.Apps,
                        title = "No matching apps found",
                        subtitle = "Try clearing your search filter to see installed launchable apps."
                    )
                }
            } else {
                items(state.apps, key = { it.packageName }) { app ->
                    FocusForgeCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.appName,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val usageLabel = app.todayUsageMinutes?.let {
                                    "Used today: ${DateUtils.formatDurationMinutes(it)}"
                                } ?: "Grant Usage Access to view screen time"
                                Text(
                                    text = usageLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = app.isBlocked,
                                onCheckedChange = { onToggleAppBlocked(app) }
                            )
                        }
                    }
                }
            }

            if (state.recentEvents.isNotEmpty()) {
                item {
                    Text(
                        text = "Recent Intercepts",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                items(state.recentEvents.take(10), key = { it.id }) { event ->
                    FocusForgeCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(event.appName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            Text(
                                text = DateUtils.formatDateTime(event.timestampEpochMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showConsentDialog) {
        AlertDialog(
            onDismissRequest = { showConsentDialog = false },
            title = { Text("App Blocker Permission & Consent") },
            text = {
                Text(
                    "To pause distracting apps, FocusForge uses Android's Accessibility Service solely to check the package name of the app currently opening on screen and display a FocusForge reminder screen.\n\n" +
                        "FocusForge never reads screen text, keystrokes, or personal messages, and all block rules stay locally on your device. You can revoke this anytime in Android Settings."
                )
            },
            confirmButton = {
                Button(onClick = {
                    onGrantConsentAndEnable(true)
                    showConsentDialog = false
                    if (!state.isAccessibilityEnabled) {
                        SystemIntentHelper.openAccessibilitySettings(context)
                    }
                }) {
                    Text("I Consent & Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConsentDialog = false }) {
                    Text("Not Now")
                }
            }
        )
    }
}

@Composable
private fun PermissionActionRow(
    title: String,
    subtitle: String,
    isGranted: Boolean,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                StatusPill(
                    label = if (isGranted) "Granted" else "Missing",
                    color = if (isGranted) EmeraldSuccess else AmberWarning
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        OutlinedButton(
            onClick = onClick,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.height(48.dp)
        ) {
            Text(buttonLabel)
        }
    }
}
