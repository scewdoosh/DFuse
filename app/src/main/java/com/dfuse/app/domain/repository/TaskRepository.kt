package com.dfuse.app.domain.repository

import com.dfuse.app.domain.model.ReminderConfig
import com.dfuse.app.domain.model.Task
import kotlinx.coroutines.flow.Flow

/**
 * Persistence contract for hierarchical tasks.
 * Kept independent of Room and Android UI so business logic remains portable.
 */
interface TaskRepository {
    fun observeAllTasks(): Flow<List<Task>>

    fun observeRootTasks(): Flow<List<Task>>

    fun observeChildTasks(parentId: String): Flow<List<Task>>

    suspend fun getTaskById(id: String): Task?

    suspend fun createTask(
        text: String,
        parentId: String? = null,
        canvasX: Float? = null,
        canvasY: Float? = null
    ): Task

    suspend fun insertTask(task: Task)

    suspend fun updateTask(task: Task)

    suspend fun updateTaskText(id: String, text: String)

    suspend fun toggleCompletion(id: String)

    suspend fun deleteTask(id: String)

    suspend fun updateCompletion(
        id: String,
        isCompleted: Boolean,
        completedAt: Long?,
        updatedAt: Long = System.currentTimeMillis()
    )

    suspend fun updatePosition(
        id: String,
        position: Int,
        updatedAt: Long = System.currentTimeMillis()
    )

    suspend fun updateCanvasPosition(
        id: String,
        canvasX: Float,
        canvasY: Float
    )

    suspend fun updateReminder(
        id: String,
        reminder: ReminderConfig?
    )

    suspend fun rescheduleAllReminders()

    suspend fun moveSibling(id: String, moveUp: Boolean)

    suspend fun moveTask(
        id: String,
        newParentId: String?,
        newPosition: Int,
        updatedAt: Long = System.currentTimeMillis()
    )
}
