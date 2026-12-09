package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.FocusForgeCard
import com.example.util.DateUtils
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun OnboardingScreen(
    onComplete: (focusGoalMinutes: Int, screenTimeLimitMinutes: Int, taskGoal: Int) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()

    var focusGoal by remember { mutableFloatStateOf(120f) }
    var screenTimeLimit by remember { mutableFloatStateOf(120f) }
    var taskGoal by remember { mutableFloatStateOf(4f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FocusForge",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                TextButton(
                    onClick = {
                        onComplete(focusGoal.roundToInt(), screenTimeLimit.roundToInt(), taskGoal.roundToInt())
                    },
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text("Skip")
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                when (page) {
                    0 -> OnboardingHeroPage()
                    1 -> OnboardingGoalsPage(
                        focusGoal = focusGoal,
                        onFocusGoalChange = { focusGoal = it },
                        screenTimeLimit = screenTimeLimit,
                        onScreenTimeLimitChange = { screenTimeLimit = it },
                        taskGoal = taskGoal,
                        onTaskGoalChange = { taskGoal = it }
                    )
                    else -> OnboardingPermissionsPage()
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 16.dp)
            ) {
                repeat(3) { index ->
                    val selected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .size(width = if (selected) 24.dp else 8.dp, height = 8.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline
                            )
                    )
                }
            }

            Button(
                onClick = {
                    if (pagerState.currentPage < 2) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        onComplete(focusGoal.roundToInt(), screenTimeLimit.roundToInt(), taskGoal.roundToInt())
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_continue_button")
            ) {
                Text(
                    text = if (pagerState.currentPage < 2) "Continue" else "Enter FocusForge",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun OnboardingHeroPage() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_onboarding_focus_1796825316191),
            contentDescription = "FocusForge deep work visual",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(28.dp))
        )
        Spacer(modifier = Modifier.height(28.dp))
        Text(
            text = "Reclaim Your Attention",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Build deep work momentum with background-resilient Pomodoro sprints, real screen-time awareness, and intentional app blocking.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun OnboardingGoalsPage(
    focusGoal: Float,
    onFocusGoalChange: (Float) -> Unit,
    screenTimeLimit: Float,
    onScreenTimeLimitChange: (Float) -> Unit,
    taskGoal: Float,
    onTaskGoalChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Set Your Daily Targets",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Every score and progress bar adapts to your real targets.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))

        FocusForgeCard {
            Text(
                text = "Daily Focus Goal: ${DateUtils.formatDurationMinutes(focusGoal.roundToInt())}",
                style = MaterialTheme.typography.titleMedium
            )
            Slider(
                value = focusGoal,
                onValueChange = onFocusGoalChange,
                valueRange = 30f..360f,
                steps = 10
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Screen-Time Ceiling: ${DateUtils.formatDurationMinutes(screenTimeLimit.roundToInt())}",
                style = MaterialTheme.typography.titleMedium
            )
            Slider(
                value = screenTimeLimit,
                onValueChange = onScreenTimeLimitChange,
                valueRange = 30f..360f,
                steps = 10
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Daily Tasks Goal: ${taskGoal.roundToInt()} tasks",
                style = MaterialTheme.typography.titleMedium
            )
            Slider(
                value = taskGoal,
                onValueChange = onTaskGoalChange,
                valueRange = 1f..12f,
                steps = 10
            )
        }
    }
}

@Composable
private fun OnboardingPermissionsPage() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Private, Local & Transparent",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "All sessions, tasks, and blocker rules stay on your device. System permissions are always optional and only activated by you.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PermissionOverviewRow(
                icon = Icons.Rounded.NotificationsActive,
                title = "Timer Alerts",
                desc = "Shows live countdowns and notifies when a focus block finishes."
            )
            PermissionOverviewRow(
                icon = Icons.Rounded.Timer,
                title = "Usage Access (Optional)",
                desc = "Measures real daily screen time across your installed apps."
            )
            PermissionOverviewRow(
                icon = Icons.Rounded.Shield,
                title = "App Blocker Service (Optional)",
                desc = "Redirects you back to FocusForge when opening selected distracting apps."
            )
            PermissionOverviewRow(
                icon = Icons.Rounded.Bolt,
                title = "100% On-Device",
                desc = "Zero tracking or fake metrics — your numbers reflect real activity."
            )
        }
    }
}

@Composable
private fun PermissionOverviewRow(
    icon: ImageVector,
    title: String,
    desc: String
) {
    FocusForgeCard {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
