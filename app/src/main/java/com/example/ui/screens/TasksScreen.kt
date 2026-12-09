package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FocusForgeCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseAlert
import com.example.ui.viewmodel.TaskFilter
import com.example.ui.viewmodel.TasksUiState
import com.example.util.DateUtils
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    state: TasksUiState,
    onSetFilter: (TaskFilter) -> Unit,
    onAddTask: (title: String, notes: String, category: String, priority: TaskPriority, deadline: Long?) -> Unit,
    onUpdateTask: (TaskEntity) -> Unit,
    onToggleComplete: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var showTaskSheet by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTask = null
                    showTaskSheet = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("add_task_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add Task")
            }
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
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text(
                        text = "Tasks & Daily Goals",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Daily Goal Progress Card
                item {
                    val progress = if (state.dailyTaskGoal > 0) {
                        (state.completedTodayCount.toFloat() / state.dailyTaskGoal).coerceIn(0f, 1f)
                    } else 0f

                    FocusForgeCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Today's Completion",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${state.completedTodayCount} of ${state.dailyTaskGoal} goal tasks",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            StatusPill(
                                label = "${state.totalActiveCount} active",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            strokeCap = StrokeCap.Round
                        )
                    }
                }

                // Filter Chips
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TaskFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = state.filter == filter,
                                onClick = { onSetFilter(filter) },
                                label = { Text(filter.label) }
                            )
                        }
                    }
                }

                if (state.tasks.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.TaskAlt,
                            title = "No tasks in this view",
                            subtitle = "Create a task with an optional deadline to track your daily progress.",
                            actionLabel = "Create Task",
                            onAction = {
                                editingTask = null
                                showTaskSheet = true
                            }
                        )
                    }
                } else {
                    items(state.tasks, key = { it.id }) { task ->
                        val priorityColor = when (task.priority) {
                            TaskPriority.HIGH.name -> RoseAlert
                            TaskPriority.MEDIUM.name -> AmberWarning
                            else -> MaterialTheme.colorScheme.primary
                        }
                        FocusForgeCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                IconButton(
                                    onClick = { onToggleComplete(task) },
                                    modifier = Modifier.testTag("task_toggle_${task.id}")
                                ) {
                                    Icon(
                                        imageVector = if (task.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = if (task.isCompleted) "Mark incomplete" else "Mark complete",
                                        tint = if (task.isCompleted) EmeraldSuccess else MaterialTheme.colorScheme.primary
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            editingTask = task
                                            showTaskSheet = true
                                        }
                                ) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                                        color = if (task.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (task.notes.isNotBlank()) {
                                        Text(
                                            text = task.notes,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        StatusPill(label = task.priority, color = priorityColor)
                                        task.deadlineEpochMs?.let { deadline ->
                                            StatusPill(
                                                label = DateUtils.formatDateTime(deadline),
                                                color = if (deadline < System.currentTimeMillis() && !task.isCompleted) RoseAlert else MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                    }
                                }

                                IconButton(onClick = {
                                    editingTask = task
                                    showTaskSheet = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit task")
                                }
                                IconButton(onClick = { onDeleteTask(task) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete task")
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(72.dp)) }
            }
        }
    }

    if (showTaskSheet) {
        TaskEditorSheet(
            initialTask = editingTask,
            onDismiss = { showTaskSheet = false },
            onSave = { title, notes, category, priority, deadline ->
                val existing = editingTask
                if (existing == null) {
                    onAddTask(title, notes, category, priority, deadline)
                } else {
                    onUpdateTask(
                        existing.copy(
                            title = title,
                            notes = notes,
                            category = category,
                            priority = priority.name,
                            deadlineEpochMs = deadline
                        )
                    )
                }
                showTaskSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskEditorSheet(
    initialTask: TaskEntity?,
    onDismiss: () -> Unit,
    onSave: (title: String, notes: String, category: String, priority: TaskPriority, deadline: Long?) -> Unit
) {
    var title by remember { mutableStateOf(initialTask?.title.orEmpty()) }
    var notes by remember { mutableStateOf(initialTask?.notes.orEmpty()) }
    var category by remember { mutableStateOf(initialTask?.category ?: "Focus") }
    var priority by remember {
        mutableStateOf(
            runCatching { TaskPriority.valueOf(initialTask?.priority ?: TaskPriority.MEDIUM.name) }
                .getOrDefault(TaskPriority.MEDIUM)
        )
    }
    var deadlineEpochMs by remember { mutableStateOf(initialTask?.deadlineEpochMs) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var pendingDateMillis by remember { mutableStateOf<Long?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initialTask == null) "New Task" else "Edit Task",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Task Title") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_title_input")
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskPriority.entries.forEach { p ->
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(p.label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null)
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = deadlineEpochMs?.let { DateUtils.formatDateTime(it) } ?: "Set Deadline"
                    )
                }
                if (deadlineEpochMs != null) {
                    TextButton(onClick = { deadlineEpochMs = null }) {
                        Text("Clear")
                    }
                }
            }

            Button(
                onClick = { onSave(title, notes, category, priority, deadlineEpochMs) },
                enabled = title.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_task_button")
            ) {
                Text(if (initialTask == null) "Add Task" else "Save Changes")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = deadlineEpochMs ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pendingDateMillis = datePickerState.selectedDateMillis
                    showDatePicker = false
                    if (pendingDateMillis != null) showTimePicker = true
                }) {
                    Text("Next")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val timePickerState = rememberTimePickerState(initialHour = 18, initialMinute = 0)
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Deadline Time") },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(onClick = {
                    val baseDate = Instant.ofEpochMilli(pendingDateMillis ?: System.currentTimeMillis())
                        .atZone(ZoneId.of("UTC"))
                        .toLocalDate()
                    val combined = LocalDateTime.of(
                        baseDate,
                        LocalTime.of(timePickerState.hour, timePickerState.minute)
                    )
                    deadlineEpochMs = combined.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    showTimePicker = false
                }) {
                    Text("Set")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }
}
