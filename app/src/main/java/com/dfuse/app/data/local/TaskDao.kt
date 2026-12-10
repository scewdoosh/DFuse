package com.dfuse.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.dfuse.app.domain.model.ReminderConfig
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskEntity)

    @Update
    suspend fun update(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: String): TaskEntity?

    @Query("SELECT * FROM tasks WHERE parent_id IS NULL ORDER BY position ASC, created_at ASC")
    fun observeRootTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE parent_id = :parentId ORDER BY position ASC, created_at ASC")
    fun observeChildTasks(parentId: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY position ASC, created_at ASC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY position ASC, created_at ASC")
    suspend fun getAllTasksSnapshot(): List<TaskEntity>

    @Query(
        """
        UPDATE tasks
        SET notify_after = :reminder,
            updated_at = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateReminder(
        id: String,
        reminder: ReminderConfig?,
        updatedAt: Long
    )

    @Query("SELECT * FROM tasks WHERE parent_id IS NULL ORDER BY position ASC, created_at ASC")
    suspend fun getRootTasks(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE parent_id = :parentId ORDER BY position ASC, created_at ASC")
    suspend fun getChildTasks(parentId: String): List<TaskEntity>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM tasks WHERE parent_id IS NULL")
    suspend fun getNextRootPosition(): Int

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM tasks WHERE parent_id = :parentId")
    suspend fun getNextChildPosition(parentId: String): Int

    @Query(
        """
        UPDATE tasks
        SET text = :text,
            updated_at = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateText(
        id: String,
        text: String,
        updatedAt: Long
    )

    @Query(
        """
        UPDATE tasks
        SET is_completed = :isCompleted,
            completed_at = :completedAt,
            updated_at = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateCompletion(
        id: String,
        isCompleted: Boolean,
        completedAt: Long?,
        updatedAt: Long
    )

    @Query(
        """
        UPDATE tasks
        SET position = :position,
            updated_at = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updatePosition(
        id: String,
        position: Int,
        updatedAt: Long
    )

    @Query(
        """
        UPDATE tasks
        SET canvas_x = :canvasX,
            canvas_y = :canvasY,
            updated_at = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateCanvasPosition(
        id: String,
        canvasX: Float,
        canvasY: Float,
        updatedAt: Long
    )

    @Query(
        """
        UPDATE tasks
        SET parent_id = :newParentId,
            position = :newPosition,
            updated_at = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateParentAndPosition(
        id: String,
        newParentId: String?,
        newPosition: Int,
        updatedAt: Long
    )

    @Query("SELECT parent_id FROM tasks WHERE id = :id")
    suspend fun getParentId(id: String): String?

    @Query("SELECT id FROM tasks WHERE parent_id = :parentId")
    suspend fun getChildIds(parentId: String): List<String>

    @Transaction
    suspend fun deleteSubtree(id: String) {
        val childIds = getChildIds(id)
        for (childId in childIds) {
            deleteSubtree(childId)
        }
        deleteById(id)
    }

    @Transaction
    suspend fun reorderSiblings(orderedIds: List<String>, updatedAt: Long) {
        orderedIds.forEachIndexed { index, taskId ->
            updatePosition(id = taskId, position = index, updatedAt = updatedAt)
        }
    }
}
