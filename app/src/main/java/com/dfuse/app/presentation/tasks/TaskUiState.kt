package com.dfuse.app.presentation.tasks

import com.dfuse.app.domain.model.Task

/**
 * Visible node on the workflow canvas.
 */
data class CanvasTaskNode(
    val task: Task,
    val directChildCount: Int,
    val totalDescendantCount: Int,
    val isCollapsed: Boolean
)

/**
 * Directed edge connecting a parent task node to a child task node.
 */
data class CanvasEdge(
    val parentId: String,
    val childId: String
)

/**
 * Immutable UI state for the Excalidraw-inspired workflow canvas.
 */
data class TaskUiState(
    val visibleNodes: List<CanvasTaskNode> = emptyList(),
    val visibleEdges: List<CanvasEdge> = emptyList(),
    val selectedTask: Task? = null,
    val selectedParentText: String? = null,
    val selectedDirectChildCount: Int = 0,
    val selectedDescendantCount: Int = 0,
    val selectedIsCollapsed: Boolean = false,
    val totalCount: Int = 0,
    val completedCount: Int = 0,
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)
