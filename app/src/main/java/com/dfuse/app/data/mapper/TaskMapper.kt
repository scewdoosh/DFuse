package com.dfuse.app.data.mapper

import com.dfuse.app.data.local.TaskEntity
import com.dfuse.app.domain.model.Task

fun TaskEntity.toDomain(): Task = Task(
    id = id,
    parentId = parentId,
    text = text,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isCompleted = isCompleted,
    completedAt = completedAt,
    reminder = reminder,
    position = position,
    canvasX = canvasX,
    canvasY = canvasY
)

fun Task.toEntity(): TaskEntity = TaskEntity(
    id = id,
    parentId = parentId,
    text = text,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isCompleted = isCompleted,
    completedAt = completedAt,
    reminder = reminder,
    position = position,
    canvasX = canvasX,
    canvasY = canvasY
)
