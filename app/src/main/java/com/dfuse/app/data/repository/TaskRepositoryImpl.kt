package com.dfuse.app.data.repository

import com.dfuse.app.data.local.TaskDao
import com.dfuse.app.data.mapper.toDomain
import com.dfuse.app.data.mapper.toEntity
import com.dfuse.app.domain.model.ReminderConfig
import com.dfuse.app.domain.model.Task
import com.dfuse.app.domain.reminder.NoOpReminderScheduler
import com.dfuse.app.domain.reminder.ReminderScheduler
import com.dfuse.app.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class TaskRepositoryImpl(
    private val taskDao: TaskDao,
    private val reminderScheduler: ReminderScheduler = NoOpReminderScheduler,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : TaskRepository {

    override fun observeAllTasks(): Flow<List<Task>> =
        taskDao.observeAllTasks().map { entities -> entities.map { it.toDomain() } }

    override fun observeRootTasks(): Flow<List<Task>> =
        taskDao.observeRootTasks().map { entities -> entities.map { it.toDomain() } }

    override fun observeChildTasks(parentId: String): Flow<List<Task>> =
        taskDao.observeChildTasks(parentId).map { entities -> entities.map { it.toDomain() } }

    override suspend fun getTaskById(id: String): Task? =
        taskDao.getById(id)?.toDomain()

    override suspend fun createTask(
        text: String,
        parentId: String?,
        canvasX: Float?,
        canvasY: Float?
    ): Task {
        val trimmedText = text.trim()
        require(trimmedText.isNotEmpty()) { "Task text cannot be blank." }
        val parent = if (parentId != null) {
            requireNotNull(taskDao.getById(parentId)) {
                "Parent task does not exist (parentId=$parentId)."
            }
        } else {
            null
        }

        val now = clock()
        val nextPosition = if (parentId == null) {
            taskDao.getNextRootPosition()
        } else {
            taskDao.getNextChildPosition(parentId)
        }

        val defaultX = canvasX ?: if (parent == null) {
            80f
        } else {
            parent.canvasX + 340f
        }
        val defaultY = canvasY ?: if (parent == null) {
            120f + nextPosition * 180f
        } else {
            parent.canvasY + nextPosition * 150f
        }

        val task = Task(
            id = UUID.randomUUID().toString(),
            parentId = parentId,
            text = trimmedText,
            createdAt = now,
            updatedAt = now,
            isCompleted = false,
            completedAt = null,
            reminder = null,
            position = nextPosition,
            canvasX = defaultX,
            canvasY = defaultY
        )
        taskDao.insert(task.toEntity())
        return task
    }

    override suspend fun insertTask(task: Task) {
        validateHierarchy(taskId = task.id, candidateParentId = task.parentId)
        taskDao.insert(task.toEntity())
        if (task.reminder != null && task.reminder.enabled) {
            reminderScheduler.schedule(task)
        }
    }

    override suspend fun updateTask(task: Task) {
        validateHierarchy(taskId = task.id, candidateParentId = task.parentId)
        taskDao.update(task.toEntity())
        if (task.reminder != null && task.reminder.enabled) {
            reminderScheduler.schedule(task)
        } else {
            reminderScheduler.cancel(task.id)
        }
    }

    override suspend fun updateTaskText(id: String, text: String) {
        val trimmedText = text.trim()
        require(trimmedText.isNotEmpty()) { "Task text cannot be blank." }
        taskDao.updateText(id = id, text = trimmedText, updatedAt = clock())
        // Refresh reminder notification title if a reminder is active
        val updated = taskDao.getById(id)?.toDomain() ?: return
        if (updated.reminder != null && updated.reminder.enabled) {
            reminderScheduler.schedule(updated)
        }
    }

    override suspend fun toggleCompletion(id: String) {
        val existing = taskDao.getById(id) ?: return
        val now = clock()
        val nextCompleted = !existing.isCompleted
        taskDao.updateCompletion(
            id = id,
            isCompleted = nextCompleted,
            completedAt = if (nextCompleted) now else null,
            updatedAt = now
        )
    }

    override suspend fun deleteTask(id: String) {
        val subtreeIds = collectSubtreeIds(id)
        taskDao.deleteSubtree(id)
        for (deletedId in subtreeIds) {
            reminderScheduler.cancel(deletedId)
        }
    }

    override suspend fun updateCompletion(
        id: String,
        isCompleted: Boolean,
        completedAt: Long?,
        updatedAt: Long
    ) {
        taskDao.updateCompletion(
            id = id,
            isCompleted = isCompleted,
            completedAt = completedAt,
            updatedAt = updatedAt
        )
    }

    override suspend fun updatePosition(
        id: String,
        position: Int,
        updatedAt: Long
    ) {
        taskDao.updatePosition(
            id = id,
            position = position,
            updatedAt = updatedAt
        )
    }

    override suspend fun updateCanvasPosition(
        id: String,
        canvasX: Float,
        canvasY: Float
    ) {
        taskDao.updateCanvasPosition(
            id = id,
            canvasX = canvasX,
            canvasY = canvasY,
            updatedAt = clock()
        )
    }

    override suspend fun updateReminder(id: String, reminder: ReminderConfig?) {
        taskDao.updateReminder(id = id, reminder = reminder, updatedAt = clock())
        val updated = taskDao.getById(id)?.toDomain()
        if (updated == null || reminder == null || !reminder.enabled) {
            reminderScheduler.cancel(id)
        } else {
            reminderScheduler.schedule(updated)
        }
    }

    override suspend fun rescheduleAllReminders() {
        val tasks = taskDao.getAllTasksSnapshot().map { it.toDomain() }
        reminderScheduler.rescheduleAll(tasks)
    }

    override suspend fun moveSibling(id: String, moveUp: Boolean) {
        val task = taskDao.getById(id) ?: return
        val siblings = if (task.parentId == null) {
            taskDao.getRootTasks()
        } else {
            taskDao.getChildTasks(task.parentId)
        }
        val currentIndex = siblings.indexOfFirst { it.id == id }
        if (currentIndex == -1) return

        val targetIndex = if (moveUp) currentIndex - 1 else currentIndex + 1
        if (targetIndex !in siblings.indices) return

        val reordered = siblings.map { it.id }.toMutableList()
        val movedId = reordered.removeAt(currentIndex)
        reordered.add(targetIndex, movedId)
        taskDao.reorderSiblings(orderedIds = reordered, updatedAt = clock())
    }

    override suspend fun moveTask(
        id: String,
        newParentId: String?,
        newPosition: Int,
        updatedAt: Long
    ) {
        validateHierarchy(taskId = id, candidateParentId = newParentId)
        taskDao.updateParentAndPosition(
            id = id,
            newParentId = newParentId,
            newPosition = newPosition,
            updatedAt = updatedAt
        )
    }

    private suspend fun collectSubtreeIds(rootId: String): List<String> {
        val collected = mutableListOf<String>()
        val queue = ArrayDeque<String>()
        queue.add(rootId)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            collected.add(current)
            queue.addAll(taskDao.getChildIds(current))
        }
        return collected
    }

    /**
     * Prevents a task from becoming its own parent or creating a circular hierarchy
     * by walking up the ancestor chain of [candidateParentId].
     */
    private suspend fun validateHierarchy(taskId: String, candidateParentId: String?) {
        if (candidateParentId == null) return
        require(candidateParentId != taskId) {
            "A task cannot be its own parent (id=$taskId)."
        }

        val visited = HashSet<String>()
        var currentParentId: String? = candidateParentId
        while (currentParentId != null) {
            require(currentParentId != taskId) {
                "Circular hierarchy detected: task $taskId cannot be moved under descendant $candidateParentId."
            }
            if (!visited.add(currentParentId)) {
                throw IllegalStateException("Existing cycle detected in task hierarchy at $currentParentId.")
            }
            currentParentId = taskDao.getParentId(currentParentId)
        }
    }
}
