package com.example.data.repository

import com.example.data.local.TaskDao
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow

class TaskRepository(private val taskDao: TaskDao) {
    val allTasks: Flow<List<TaskEntity>> = taskDao.getAllTasks()

    suspend fun addTask(
        title: String,
        notes: String,
        category: String,
        priority: TaskPriority,
        deadlineEpochMs: Long?
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        taskDao.insertTask(
            TaskEntity(
                title = cleanTitle,
                notes = notes.trim(),
                category = category.trim().ifEmpty { "Focus" },
                priority = priority.name,
                isCompleted = false,
                deadlineEpochMs = deadlineEpochMs,
                dateKey = DateUtils.todayKey()
            )
        )
    }

    suspend fun updateTask(task: TaskEntity) {
        taskDao.updateTask(task)
    }

    suspend fun toggleComplete(task: TaskEntity) {
        val nowCompleted = !task.isCompleted
        taskDao.updateTask(
            task.copy(
                isCompleted = nowCompleted,
                completedAtEpochMs = if (nowCompleted) System.currentTimeMillis() else null
            )
        )
    }

    suspend fun deleteTask(task: TaskEntity) {
        taskDao.deleteTask(task)
    }
}
