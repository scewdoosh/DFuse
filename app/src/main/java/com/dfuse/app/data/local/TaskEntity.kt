package com.dfuse.app.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.dfuse.app.domain.model.ReminderConfig

/**
 * Room entity representing a single task node in SQLite.
 *
 * Self-referencing [ForeignKey] with [ForeignKey.CASCADE] ensures deleting a task
 * cascades through its entire descendant subtree.
 */
@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["parent_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["parent_id"]),
        Index(value = ["parent_id", "position"])
    ]
)
data class TaskEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "parent_id")
    val parentId: String?,

    @ColumnInfo(name = "text")
    val text: String,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,

    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean,

    @ColumnInfo(name = "completed_at")
    val completedAt: Long?,

    @ColumnInfo(name = "notify_after")
    val reminder: ReminderConfig?,

    @ColumnInfo(name = "position")
    val position: Int,

    @ColumnInfo(name = "canvas_x", defaultValue = "0.0")
    val canvasX: Float = 0f,

    @ColumnInfo(name = "canvas_y", defaultValue = "0.0")
    val canvasY: Float = 0f
)
