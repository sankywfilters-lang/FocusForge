package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.preferences.UserPreferences
import com.example.ui.navigation.RouteBlocker
import com.example.ui.navigation.RouteDashboard
import com.example.ui.navigation.RouteOnboarding
import com.example.ui.navigation.RouteSettings
import com.example.ui.navigation.RouteStats
import com.example.ui.navigation.RouteSubscription
import com.example.ui.navigation.RouteTasks
import com.example.ui.navigation.RouteTimer
import com.example.ui.screens.BlockerScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.SubscriptionScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.theme.FocusForgeTheme
import com.example.ui.viewmodel.AppViewModelFactory
import com.example.ui.viewmodel.BlockerViewModel
import com.example.ui.viewmodel.DashboardViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.StatsViewModel
import com.example.ui.viewmodel.TasksViewModel
import com.example.ui.viewmodel.TimerViewModel

private data class BottomNavTab(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as FocusForgeApplication
        val factory = AppViewModelFactory(app.container)

        setContent {
            val prefsOrNull by app.container.preferencesRepository.preferences
                .collectAsStateWithLifecycle(initialValue = null)

            val loadedPrefs = prefsOrNull
            FocusForgeTheme(themeId = loadedPrefs?.selectedThemeId ?: com.example.data.preferences.AppThemeStyle.MIDNIGHT_NAVY.id) {
                if (loadedPrefs == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background)
                    )
                } else {
                    FocusForgeApp(
                        prefs = loadedPrefs,
                        factory = factory
                    )
                }
            }
        }
    }
}

@Composable
private fun FocusForgeApp(
    prefs: UserPreferences,
    factory: AppViewModelFactory
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val tabs = listOf(
        BottomNavTab(RouteDashboard, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
        BottomNavTab(RouteTimer, "Timer", Icons.Rounded.Timer, Icons.Outlined.Timer),
        BottomNavTab(RouteTasks, "Tasks", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle),
        BottomNavTab(RouteBlocker, "Blocker", Icons.Rounded.Shield, Icons.Outlined.Shield),
        BottomNavTab(RouteStats, "Stats", Icons.Rounded.BarChart, Icons.Outlined.BarChart)
    )

    val showChrome = currentDestination != null &&
        !currentDestination.hasRoute(RouteOnboarding::class) &&
        !currentDestination.hasRoute(RouteSettings::class) &&
        !currentDestination.hasRoute(RouteSubscription::class)

    val navigateToTab: (Any) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val backgroundBrush = Brush.verticalGradient(
        listOf(
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.surface
        )
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showChrome && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f)
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    val startDest: Any = if (prefs.onboardingCompleted) RouteDashboard else RouteOnboarding

                    NavHost(
                        navController = navController,
                        startDestination = startDest
                    ) {
                        composable<RouteOnboarding> {
                            val settingsVm: SettingsViewModel = viewModel(factory = factory)
                            OnboardingScreen(
                                onComplete = { focusGoal, screenLimit, taskGoal ->
                                    settingsVm.completeOnboarding(focusGoal, screenLimit, taskGoal)
                                    navController.navigate(RouteDashboard) {
                                        popUpTo<RouteOnboarding> { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable<RouteDashboard> {
                            val vm: DashboardViewModel = viewModel(factory = factory)
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            DashboardScreen(
                                state = state,
                                onQuickStartFocus = vm::quickStartFocus,
                                onOpenTimer = { navigateToTab(RouteTimer) },
                                onToggleTask = vm::toggleTaskComplete,
                                onOpenTasks = { navigateToTab(RouteTasks) },
                                onOpenBlocker = { navigateToTab(RouteBlocker) },
                                onOpenStats = { navigateToTab(RouteStats) },
                                onOpenSettings = { navController.navigate(RouteSettings) },
                                onRefreshTelemetry = vm::refreshSystemTelemetry
                            )
                        }

                        composable<RouteTimer> {
                            val vm: TimerViewModel = viewModel(factory = factory)
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            TimerScreen(
                                state = state,
                                onSelectMode = vm::selectMode,
                                onSetCustomMinutes = vm::setCustomMinutes,
                                onApplyPreset = vm::applyPreset,
                                onSavePreset = vm::savePreset,
                                onDeletePreset = vm::deletePreset,
                                onLinkTask = vm::linkTask,
                                onStartOrResume = vm::startOrResume,
                                onPause = vm::pause,
                                onReset = vm::reset,
                                onClearCompletedMessage = vm::clearCompletedMessage,
                                onOpenPremium = { navController.navigate(RouteSubscription) }
                            )
                        }

                        composable<RouteTasks> {
                            val vm: TasksViewModel = viewModel(factory = factory)
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            TasksScreen(
                                state = state,
                                onSetFilter = vm::setFilter,
                                onAddTask = vm::addTask,
                                onUpdateTask = vm::updateTask,
                                onToggleComplete = vm::toggleComplete,
                                onDeleteTask = vm::deleteTask
                            )
                        }

                        composable<RouteBlocker> {
                            val vm: BlockerViewModel = viewModel(factory = factory)
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            BlockerScreen(
                                state = state,
                                onRefreshStatus = vm::refreshPermissionsAndUsage,
                                onSearchQueryChange = vm::setSearchQuery,
                                onGrantConsentAndEnable = vm::grantConsentAndEnable,
                                onSetBlockingEnabled = vm::setBlockingEnabled,
                                onSetBlockOnlyDuringFocus = vm::setBlockOnlyDuringFocus,
                                onToggleAppBlocked = vm::toggleAppBlocked,
                                onOpenPremium = { navController.navigate(RouteSubscription) }
                            )
                        }

                        composable<RouteStats> {
                            val vm: StatsViewModel = viewModel(factory = factory)
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            StatsScreen(
                                state = state,
                                dailyFocusGoalMinutes = prefs.dailyFocusGoalMinutes,
                                onSelectRange = vm::selectRange,
                                onDeleteSession = vm::deleteSession,
                                onRefreshUsageStats = vm::refreshUsageStats,
                                onOpenPremium = { navController.navigate(RouteSubscription) },
                                onBuildReport = vm::buildShareableReport
                            )
                        }

                        composable<RouteSettings> {
                            val vm: SettingsViewModel = viewModel(factory = factory)
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            SettingsScreen(
                                state = state,
                                onBack = { navController.popBackStack() },
                                onRefreshPermissions = vm::refreshPermissions,
                                onUpdateGoals = vm::updateGoals,
                                onUpdateTimerDurations = vm::updateTimerDurations,
                                onSetNotificationsEnabled = vm::setNotificationsEnabled,
                                onSetVibrationEnabled = vm::setVibrationEnabled,
                                onSelectTheme = vm::setSelectedTheme,
                                onOpenSubscription = { navController.navigate(RouteSubscription) },
                                onReplayOnboarding = {
                                    vm.reopenOnboarding()
                                    navController.navigate(RouteOnboarding) {
                                        popUpTo<RouteDashboard> { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable<RouteSubscription> {
                            val vm: SettingsViewModel = viewModel(factory = factory)
                            val state by vm.uiState.collectAsStateWithLifecycle()
                            SubscriptionScreen(
                                isPremiumEntitled = state.preferences.isPremiumEntitled,
                                billingState = state.billingState,
                                onBack = { navController.popBackStack() },
                                onRefreshBilling = vm::refreshBilling,
                                onRestorePurchases = vm::restorePurchases,
                                onPurchaseOffer = vm::purchaseOffer
                            )
                        }
                    }
                }
            }
        }
    }
}
