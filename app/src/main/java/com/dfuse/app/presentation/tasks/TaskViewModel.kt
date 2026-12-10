package com.dfuse.app.presentation.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dfuse.app.domain.model.ReminderConfig
import com.dfuse.app.domain.model.Task
import com.dfuse.app.domain.repository.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TaskViewModel(
    private val repository: TaskRepository
) : ViewModel() {

    private val selectedTaskId = MutableStateFlow<String?>(null)
    private val collapsedTaskIds = MutableStateFlow<Set<String>>(emptySet())
    private val errorState = MutableStateFlow<String?>(null)

    val uiState: StateFlow<TaskUiState> = combine(
        repository.observeAllTasks(),
        selectedTaskId,
        collapsedTaskIds,
        errorState
    ) { tasks, selectedId, collapsedIds, error ->
        buildCanvasUiState(
            tasks = tasks,
            selectedId = selectedId,
            collapsedIds = collapsedIds,
            error = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TaskUiState()
    )

    fun selectTask(id: String?) {
        selectedTaskId.value = id
    }

    fun toggleBranchCollapse(id: String) {
        val current = collapsedTaskIds.value
        collapsedTaskIds.value = if (id in current) current - id else current + id
    }

    fun createTask(
        text: String,
        parentId: String? = null,
        canvasX: Float? = null,
        canvasY: Float? = null
    ) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                val created = repository.createTask(
                    text = trimmed,
                    parentId = parentId,
                    canvasX = canvasX,
                    canvasY = canvasY
                )
                if (parentId != null && parentId in collapsedTaskIds.value) {
                    collapsedTaskIds.value = collapsedTaskIds.value - parentId
                }
                selectedTaskId.value = created.id
            }.onFailure { throwable ->
                errorState.value = throwable.message ?: "Failed to create task."
            }
        }
    }

    fun updateTaskText(id: String, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                repository.updateTaskText(id = id, text = trimmed)
            }.onFailure { throwable ->
                errorState.value = throwable.message ?: "Failed to update task."
            }
        }
    }

    fun toggleCompletion(id: String) {
        viewModelScope.launch {
            runCatching {
                repository.toggleCompletion(id)
            }.onFailure { throwable ->
                errorState.value = throwable.message ?: "Failed to update completion."
            }
        }
    }

    fun updateCanvasPosition(id: String, canvasX: Float, canvasY: Float) {
        viewModelScope.launch {
            runCatching {
                repository.updateCanvasPosition(id = id, canvasX = canvasX, canvasY = canvasY)
            }.onFailure { throwable ->
                errorState.value = throwable.message ?: "Failed to save node position."
            }
        }
    }

    fun updateReminder(id: String, reminder: ReminderConfig?) {
        viewModelScope.launch {
            runCatching {
                repository.updateReminder(id = id, reminder = reminder)
            }.onFailure { throwable ->
                errorState.value = throwable.message ?: "Failed to update reminder."
            }
        }
    }

    fun deleteTask(id: String) {
        viewModelScope.launch {
            runCatching {
                repository.deleteTask(id)
                if (selectedTaskId.value == id) {
                    selectedTaskId.value = null
                }
                collapsedTaskIds.value = collapsedTaskIds.value - id
            }.onFailure { throwable ->
                errorState.value = throwable.message ?: "Failed to delete task."
            }
        }
    }

    fun clearError() {
        errorState.value = null
    }

    private fun buildCanvasUiState(
        tasks: List<Task>,
        selectedId: String?,
        collapsedIds: Set<String>,
        error: String?
    ): TaskUiState {
        if (tasks.isEmpty()) {
            return TaskUiState(
                isLoading = false,
                errorMessage = error
            )
        }

        val tasksById = tasks.associateBy { it.id }
        val childrenByParent = tasks.groupBy { it.parentId }

        fun countDescendants(id: String, visited: MutableSet<String> = mutableSetOf()): Int {
            val children = childrenByParent[id].orEmpty()
            var count = 0
            for (child in children) {
                if (visited.add(child.id)) {
                    count += 1 + countDescendants(child.id, visited)
                }
            }
            return count
        }

        val visibleNodes = mutableListOf<CanvasTaskNode>()
        val visibleEdges = mutableListOf<CanvasEdge>()
        val visited = mutableSetOf<String>()

        fun traverse(parentId: String?) {
            val children = childrenByParent[parentId]
                ?.sortedWith(compareBy<Task> { it.position }.thenBy { it.createdAt })
                ?: return

            for (task in children) {
                if (!visited.add(task.id)) continue
                val directChildren = childrenByParent[task.id].orEmpty()
                val isCollapsed = task.id in collapsedIds
                visibleNodes.add(
                    CanvasTaskNode(
                        task = task,
                        directChildCount = directChildren.size,
                        totalDescendantCount = countDescendants(task.id),
                        isCollapsed = isCollapsed
                    )
                )
                if (parentId != null) {
                    visibleEdges.add(CanvasEdge(parentId = parentId, childId = task.id))
                }
                if (!isCollapsed) {
                    traverse(task.id)
                }
            }
        }

        traverse(parentId = null)

        val selectedTask = selectedId?.let { tasksById[it] }
        val selectedParentText = selectedTask?.parentId?.let { tasksById[it]?.text }
        val selectedDirectChildren = selectedTask?.let { childrenByParent[it.id]?.size ?: 0 } ?: 0
        val selectedDescendants = selectedTask?.let { countDescendants(it.id) } ?: 0

        return TaskUiState(
            visibleNodes = visibleNodes,
            visibleEdges = visibleEdges,
            selectedTask = selectedTask,
            selectedParentText = selectedParentText,
            selectedDirectChildCount = selectedDirectChildren,
            selectedDescendantCount = selectedDescendants,
            selectedIsCollapsed = selectedTask?.id in collapsedIds,
            totalCount = tasks.size,
            completedCount = tasks.count { it.isCompleted },
            isLoading = false,
            errorMessage = error
        )
    }

    class Factory(
        private val repository: TaskRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(TaskViewModel::class.java)) {
                return TaskViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
