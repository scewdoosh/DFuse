package com.dfuse.app.domain.model

import java.util.UUID

/**
 * Core domain model representing any node in the task hierarchy.
 *
 * Everything is a task: root items and nested subtasks share this single model,
 * linked via [parentId] with no predefined nesting depth limit.
 */
data class Task(
    val id: String = UUID.randomUUID().toString(),
    val parentId: String? = null,
    val text: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val reminder: ReminderConfig? = null,
    val position: Int = 0,
    val canvasX: Float = 0f,
    val canvasY: Float = 0f
)
