package com.dfuse.app.data

import com.dfuse.app.data.local.TaskDao
import com.dfuse.app.data.local.TaskEntity
import com.dfuse.app.data.repository.TaskRepositoryImpl
import com.dfuse.app.domain.model.RecurrenceType
import com.dfuse.app.domain.model.ReminderConfig
import com.dfuse.app.domain.model.Task
import com.dfuse.app.domain.reminder.ReminderScheduler
import com.dfuse.app.domain.repository.TaskRepository
import java.time.DayOfWeek
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TaskRepositoryTest {

    private var fakeTime = 1_000L
    private lateinit var dao: InMemoryTaskDao
    private lateinit var scheduler: RecordingReminderScheduler
    private lateinit var repository: TaskRepository

    @Before
    fun setUp() {
        fakeTime = 1_000L
        dao = InMemoryTaskDao()
        scheduler = RecordingReminderScheduler()
        repository = TaskRepositoryImpl(dao, reminderScheduler = scheduler, clock = { fakeTime })
    }

    @Test
    fun createRootTasks_assignsUuidTimestampsAndSequentialPositions() = runTest {
        val first = repository.createTask(text = "  Java  ")
        fakeTime = 2_000L
        val second = repository.createTask(text = "Kotlin")

        assertNotEquals(first.id, second.id)
        assertNull(first.parentId)
        assertEquals("Java", first.text)
        assertEquals(1_000L, first.createdAt)
        assertEquals(1_000L, first.updatedAt)
        assertEquals(0, first.position)
        assertEquals(1, second.position)

        val roots = repository.observeRootTasks().first()
        assertEquals(listOf(first.id, second.id), roots.map { it.id })
    }

    @Test
    fun createNestedTasks_preservesHierarchyAndSiblingPositions() = runTest {
        val java = repository.createTask("Java")
        val collections = repository.createTask("Collections", parentId = java.id)
        val multithreading = repository.createTask("Multithreading", parentId = java.id)
        val hashMap = repository.createTask("HashMap", parentId = collections.id)
        val internalWorking = repository.createTask("Internal Working", parentId = hashMap.id)

        assertEquals(0, collections.position)
        assertEquals(1, multithreading.position)
        assertEquals(0, hashMap.position)
        assertEquals(0, internalWorking.position)

        assertEquals(listOf(collections.id, multithreading.id), repository.observeChildTasks(java.id).first().map { it.id })
        assertEquals(listOf(hashMap.id), repository.observeChildTasks(collections.id).first().map { it.id })
        assertEquals(listOf(internalWorking.id), repository.observeChildTasks(hashMap.id).first().map { it.id })
    }

    @Test
    fun updateTaskText_updatesTextAndTimestampPreservingOtherFields() = runTest {
        val root = repository.createTask("Initial")
        fakeTime = 5_000L
        repository.toggleCompletion(root.id)
        fakeTime = 9_000L
        repository.updateTaskText(root.id, "  Updated Title  ")

        val updated = repository.getTaskById(root.id)!!
        assertEquals("Updated Title", updated.text)
        assertEquals(1_000L, updated.createdAt)
        assertEquals(9_000L, updated.updatedAt)
        assertTrue(updated.isCompleted)
        assertEquals(5_000L, updated.completedAt)
        assertEquals(0, updated.position)
    }

    @Test
    fun toggleCompletion_completesAndReopensIndependently() = runTest {
        val parent = repository.createTask("Parent")
        val child = repository.createTask("Child", parentId = parent.id)

        fakeTime = 5_000L
        repository.toggleCompletion(parent.id)

        val completedParent = repository.getTaskById(parent.id)!!
        val untouchedChild = repository.getTaskById(child.id)!!
        assertTrue(completedParent.isCompleted)
        assertEquals(5_000L, completedParent.completedAt)
        assertFalse(untouchedChild.isCompleted)
        assertNull(untouchedChild.completedAt)

        fakeTime = 8_000L
        repository.toggleCompletion(parent.id)

        val reopenedParent = repository.getTaskById(parent.id)!!
        assertFalse(reopenedParent.isCompleted)
        assertNull(reopenedParent.completedAt)
        assertEquals(8_000L, reopenedParent.updatedAt)
    }

    @Test
    fun deleteTask_recursivelyDeletesDescendantsWithNoOrphans() = runTest {
        val root = repository.createTask("Root")
        val child = repository.createTask("Child", parentId = root.id)
        val grandchild = repository.createTask("Grandchild", parentId = child.id)
        val otherRoot = repository.createTask("Other")

        repository.deleteTask(root.id)

        assertNull(repository.getTaskById(root.id))
        assertNull(repository.getTaskById(child.id))
        assertNull(repository.getTaskById(grandchild.id))
        assertNotNull(repository.getTaskById(otherRoot.id))
        assertEquals(listOf(otherRoot.id), repository.observeAllTasks().first().map { it.id })
    }

    @Test
    fun moveSibling_reordersSiblingTasks() = runTest {
        val parent = repository.createTask("Parent")
        val first = repository.createTask("First", parentId = parent.id)
        val second = repository.createTask("Second", parentId = parent.id)
        val third = repository.createTask("Third", parentId = parent.id)

        repository.moveSibling(third.id, moveUp = true)
        repository.moveSibling(third.id, moveUp = true)

        val ordered = repository.observeChildTasks(parent.id).first()
        assertEquals(listOf(third.id, first.id, second.id), ordered.map { it.id })
        assertEquals(listOf(0, 1, 2), ordered.map { it.position })
    }

    @Test(expected = IllegalArgumentException::class)
    fun moveTask_rejectsSelfParenting() = runTest {
        val task = repository.createTask("Self")
        repository.moveTask(id = task.id, newParentId = task.id, newPosition = 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun moveTask_rejectsCircularHierarchy() = runTest {
        val root = repository.createTask("Root")
        val child = repository.createTask("Child", parentId = root.id)
        val grandchild = repository.createTask("Grandchild", parentId = child.id)

        repository.moveTask(id = root.id, newParentId = grandchild.id, newPosition = 0)
    }

    @Test
    fun persistence_preservedAcrossRepositoryReinstantiation() = runTest {
        val store = MutableStateFlow<Map<String, TaskEntity>>(emptyMap())
        val firstSessionRepo = TaskRepositoryImpl(InMemoryTaskDao(store), clock = { fakeTime })

        val root = firstSessionRepo.createTask("Persisted Root")
        val child = firstSessionRepo.createTask("Persisted Child", parentId = root.id)
        firstSessionRepo.toggleCompletion(child.id)
        firstSessionRepo.updateCanvasPosition(root.id, canvasX = 420f, canvasY = 260f)

        val restartedSessionRepo = TaskRepositoryImpl(InMemoryTaskDao(store), clock = { fakeTime })
        val restoredRoot = restartedSessionRepo.getTaskById(root.id)
        val restoredChild = restartedSessionRepo.getTaskById(child.id)

        assertNotNull(restoredRoot)
        assertEquals(420f, restoredRoot!!.canvasX)
        assertEquals(260f, restoredRoot.canvasY)
        assertNotNull(restoredChild)
        assertEquals(root.id, restoredChild!!.parentId)
        assertTrue(restoredChild.isCompleted)
    }

    @Test
    fun updateReminder_editsReplacesScheduleAndDisablingCancels() = runTest {
        val task = repository.createTask("Study Room")
        val initialReminder = ReminderConfig(
            enabled = true,
            hour = 9,
            minute = 0,
            recurrence = RecurrenceType.DAILY
        )
        repository.updateReminder(task.id, initialReminder)
        assertEquals(1, scheduler.scheduled.size)
        assertEquals(9, scheduler.scheduled.last().reminder?.hour)

        val editedReminder = ReminderConfig(
            enabled = true,
            hour = 19,
            minute = 30,
            recurrence = RecurrenceType.WEEKLY,
            weekdays = setOf(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY)
        )
        repository.updateReminder(task.id, editedReminder)
        assertEquals(2, scheduler.scheduled.size)
        assertEquals(19, scheduler.scheduled.last().reminder?.hour)
        assertEquals(editedReminder, repository.getTaskById(task.id)?.reminder)

        repository.updateReminder(task.id, editedReminder.copy(enabled = false))
        assertTrue(task.id in scheduler.cancelled)
        assertFalse(repository.getTaskById(task.id)?.reminder?.enabled ?: true)
    }

    @Test
    fun toggleCompletion_preservesReminderConfiguration() = runTest {
        val task = repository.createTask("Daily Review")
        val reminder = ReminderConfig(enabled = true, hour = 21, minute = 0, recurrence = RecurrenceType.DAILY)
        repository.updateReminder(task.id, reminder)

        repository.toggleCompletion(task.id)

        val completed = repository.getTaskById(task.id)!!
        assertTrue(completed.isCompleted)
        assertEquals(reminder, completed.reminder)
    }

    @Test
    fun deleteTask_cancelsRemindersForTaskAndAllDescendants() = runTest {
        val root = repository.createTask("Root")
        val child = repository.createTask("Child", parentId = root.id)
        repository.updateReminder(root.id, ReminderConfig(enabled = true, hour = 8, minute = 0))
        repository.updateReminder(child.id, ReminderConfig(enabled = true, hour = 10, minute = 0))

        repository.deleteTask(root.id)

        assertTrue(root.id in scheduler.cancelled)
        assertTrue(child.id in scheduler.cancelled)
    }

    @Test
    fun rescheduleAllReminders_restoresOnlyEnabledTasksAfterRestart() = runTest {
        val store = MutableStateFlow<Map<String, TaskEntity>>(emptyMap())
        val firstRepo = TaskRepositoryImpl(InMemoryTaskDao(store), NoOpReminderSchedulerForTest)
        val enabledTask = firstRepo.createTask("Enabled")
        val disabledTask = firstRepo.createTask("Disabled")
        val noReminderTask = firstRepo.createTask("Plain")

        val expectedReminder = ReminderConfig(enabled = true, hour = 7, minute = 30)
        firstRepo.updateReminder(enabledTask.id, expectedReminder)
        firstRepo.updateReminder(disabledTask.id, ReminderConfig(enabled = false, hour = 8, minute = 30))

        val restartedScheduler = RecordingReminderScheduler()
        val restartedRepo = TaskRepositoryImpl(InMemoryTaskDao(store), restartedScheduler)
        restartedRepo.rescheduleAllReminders()

        assertEquals(1, restartedScheduler.rescheduledBatches.size)
        assertEquals(3, restartedScheduler.rescheduledBatches.first().size)
        assertEquals(
            expectedReminder,
            restartedRepo.getTaskById(enabledTask.id)?.reminder
        )
        assertNull(restartedRepo.getTaskById(noReminderTask.id)?.reminder)
    }
}

private object NoOpReminderSchedulerForTest : ReminderScheduler {
    override fun schedule(task: Task) = Unit
    override fun cancel(taskId: String) = Unit
    override fun rescheduleAll(tasks: List<Task>) = Unit
}

private class RecordingReminderScheduler : ReminderScheduler {
    val scheduled = mutableListOf<Task>()
    val cancelled = mutableListOf<String>()
    val rescheduledBatches = mutableListOf<List<Task>>()

    override fun schedule(task: Task) {
        scheduled.add(task)
    }

    override fun cancel(taskId: String) {
        cancelled.add(taskId)
    }

    override fun rescheduleAll(tasks: List<Task>) {
        rescheduledBatches.add(tasks)
    }
}

private class InMemoryTaskDao(
    private val tasks: MutableStateFlow<Map<String, TaskEntity>> = MutableStateFlow(emptyMap())
) : TaskDao {

    override suspend fun insert(task: TaskEntity) {
        tasks.value = tasks.value + (task.id to task)
    }

    override suspend fun update(task: TaskEntity) {
        if (tasks.value.containsKey(task.id)) {
            tasks.value = tasks.value + (task.id to task)
        }
    }

    override suspend fun deleteById(id: String) {
        tasks.value = tasks.value - id
    }

    override suspend fun getById(id: String): TaskEntity? = tasks.value[id]

    override fun observeRootTasks(): Flow<List<TaskEntity>> =
        tasks.map { map ->
            map.values
                .filter { it.parentId == null }
                .sortedWith(compareBy<TaskEntity> { it.position }.thenBy { it.createdAt })
        }

    override fun observeChildTasks(parentId: String): Flow<List<TaskEntity>> =
        tasks.map { map ->
            map.values
                .filter { it.parentId == parentId }
                .sortedWith(compareBy<TaskEntity> { it.position }.thenBy { it.createdAt })
        }

    override fun observeAllTasks(): Flow<List<TaskEntity>> =
        tasks.map { map ->
            map.values
                .sortedWith(compareBy<TaskEntity> { it.position }.thenBy { it.createdAt })
        }

    override suspend fun getAllTasksSnapshot(): List<TaskEntity> =
        tasks.value.values
            .sortedWith(compareBy<TaskEntity> { it.position }.thenBy { it.createdAt })

    override suspend fun updateReminder(id: String, reminder: ReminderConfig?, updatedAt: Long) {
        val current = tasks.value[id] ?: return
        tasks.value = tasks.value + (id to current.copy(reminder = reminder, updatedAt = updatedAt))
    }

    override suspend fun getRootTasks(): List<TaskEntity> =
        tasks.value.values
            .filter { it.parentId == null }
            .sortedWith(compareBy<TaskEntity> { it.position }.thenBy { it.createdAt })

    override suspend fun getChildTasks(parentId: String): List<TaskEntity> =
        tasks.value.values
            .filter { it.parentId == parentId }
            .sortedWith(compareBy<TaskEntity> { it.position }.thenBy { it.createdAt })

    override suspend fun getNextRootPosition(): Int =
        (tasks.value.values.filter { it.parentId == null }.maxOfOrNull { it.position } ?: -1) + 1

    override suspend fun getNextChildPosition(parentId: String): Int =
        (tasks.value.values.filter { it.parentId == parentId }.maxOfOrNull { it.position } ?: -1) + 1

    override suspend fun updateText(id: String, text: String, updatedAt: Long) {
        val current = tasks.value[id] ?: return
        tasks.value = tasks.value + (id to current.copy(text = text, updatedAt = updatedAt))
    }

    override suspend fun updateCompletion(
        id: String,
        isCompleted: Boolean,
        completedAt: Long?,
        updatedAt: Long
    ) {
        val current = tasks.value[id] ?: return
        tasks.value = tasks.value + (
            id to current.copy(
                isCompleted = isCompleted,
                completedAt = completedAt,
                updatedAt = updatedAt
            )
        )
    }

    override suspend fun updatePosition(id: String, position: Int, updatedAt: Long) {
        val current = tasks.value[id] ?: return
        tasks.value = tasks.value + (
            id to current.copy(position = position, updatedAt = updatedAt)
        )
    }

    override suspend fun updateCanvasPosition(
        id: String,
        canvasX: Float,
        canvasY: Float,
        updatedAt: Long
    ) {
        val current = tasks.value[id] ?: return
        tasks.value = tasks.value + (
            id to current.copy(canvasX = canvasX, canvasY = canvasY, updatedAt = updatedAt)
        )
    }

    override suspend fun updateParentAndPosition(
        id: String,
        newParentId: String?,
        newPosition: Int,
        updatedAt: Long
    ) {
        val current = tasks.value[id] ?: return
        tasks.value = tasks.value + (
            id to current.copy(
                parentId = newParentId,
                position = newPosition,
                updatedAt = updatedAt
            )
        )
    }

    override suspend fun getParentId(id: String): String? = tasks.value[id]?.parentId

    override suspend fun getChildIds(parentId: String): List<String> =
        tasks.value.values.filter { it.parentId == parentId }.map { it.id }
}
