package com.dfuse.app.presentation.tasks

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.core.content.ContextCompat
import com.dfuse.app.DFuseApplication
import com.dfuse.app.R
import com.dfuse.app.data.reminder.AlarmSoundResolver
import com.dfuse.app.domain.model.DefaultAlarmSound
import com.dfuse.app.domain.model.RecurrenceType
import com.dfuse.app.domain.model.ReminderAlertType
import com.dfuse.app.domain.model.ReminderConfig
import com.dfuse.app.domain.model.Task
import com.dfuse.app.presentation.theme.DFuseTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val NODE_WIDTH_DP = 216.dp
private val DEFAULT_NODE_HEIGHT_DP = 76.dp
private const val MIN_ZOOM = 0.35f
private const val MAX_ZOOM = 2.5f

@Composable
fun WorkflowCanvasScreen(
    modifier: Modifier = Modifier
) {
    val application = LocalContext.current.applicationContext as DFuseApplication
    val viewModel: TaskViewModel = viewModel(
        factory = TaskViewModel.Factory(application.taskRepository)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    WorkflowCanvasContent(
        uiState = uiState,
        onSelectTask = viewModel::selectTask,
        onToggleCollapse = viewModel::toggleBranchCollapse,
        onCreateTask = viewModel::createTask,
        onUpdateTaskText = viewModel::updateTaskText,
        onToggleCompletion = viewModel::toggleCompletion,
        onUpdateCanvasPosition = viewModel::updateCanvasPosition,
        onUpdateReminder = viewModel::updateReminder,
        onDeleteTask = viewModel::deleteTask,
        onDismissError = viewModel::clearError,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkflowCanvasContent(
    uiState: TaskUiState,
    onSelectTask: (String?) -> Unit,
    onToggleCollapse: (String) -> Unit,
    onCreateTask: (text: String, parentId: String?, canvasX: Float?, canvasY: Float?) -> Unit,
    onUpdateTaskText: (id: String, text: String) -> Unit,
    onToggleCompletion: (String) -> Unit,
    onUpdateCanvasPosition: (id: String, canvasX: Float, canvasY: Float) -> Unit,
    onUpdateReminder: (id: String, reminder: ReminderConfig?) -> Unit,
    onDeleteTask: (String) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val defaultNodeWidthPx = with(density) { NODE_WIDTH_DP.toPx() }
    val defaultNodeHeightPx = with(density) { DEFAULT_NODE_HEIGHT_DP.toPx() }
    val gridStepPx = with(density) { 36.dp.toPx() }
    val horizontalStepPx = with(density) { (NODE_WIDTH_DP + 64.dp).toPx() }
    val verticalStepPx = with(density) { (DEFAULT_NODE_HEIGHT_DP + 36.dp).toPx() }

    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var zoomScale by remember { mutableFloatStateOf(1f) }

    val nodeSizes = remember { mutableStateMapOf<String, IntSize>() }
    // Live world positions prevent snap-back flicker between drag-end and Room Flow emission
    val livePositions = remember { mutableStateMapOf<String, Offset>() }

    var showCreateRootDialog by remember { mutableStateOf(false) }
    var createChildParent by remember { mutableStateOf<Task?>(null) }
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var reminderTask by remember { mutableStateOf<Task?>(null) }
    var pendingDeleteTarget by remember { mutableStateOf<Pair<Task, Int>?>(null) }

    val context = LocalContext.current
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Permission result handled gracefully; alarm still persists */ }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissError()
    }

    // Clear live override once Room emits the matching persisted coordinates
    LaunchedEffect(uiState.visibleNodes) {
        for (node in uiState.visibleNodes) {
            val task = node.task
            val live = livePositions[task.id] ?: continue
            if (abs(live.x - task.canvasX) < 1f && abs(live.y - task.canvasY) < 1f) {
                livePositions.remove(task.id)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_dfuse_logo),
                                contentDescription = "DFuse logo",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = "DFUSE",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "[${uiState.completedCount}/${uiState.totalCount}]",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        Surface(
                            onClick = {
                                panOffset = Offset.Zero
                                zoomScale = 1f
                            },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = "${(zoomScale * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            onClick = { showCreateRootDialog = true },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "New root task",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "ROOT",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .clipToBounds()
                .background(MaterialTheme.colorScheme.background)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { onSelectTask(null) }
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val oldScale = zoomScale
                        val newScale = (oldScale * zoom).coerceIn(MIN_ZOOM, MAX_ZOOM)
                        val scaleFactor = newScale / oldScale
                        panOffset = (panOffset - centroid) * scaleFactor + centroid + pan
                        zoomScale = newScale
                    }
                }
        ) {
            val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            val edgeColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            val selectedEdgeColor = MaterialTheme.colorScheme.primary
            val nodeById = remember(uiState.visibleNodes) {
                uiState.visibleNodes.associateBy { it.task.id }
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                val scaledStep = (gridStepPx * zoomScale).coerceAtLeast(12f)
                val startX = ((panOffset.x % scaledStep) + scaledStep) % scaledStep
                val startY = ((panOffset.y % scaledStep) + scaledStep) % scaledStep

                var gx = startX
                while (gx < size.width) {
                    var gy = startY
                    while (gy < size.height) {
                        drawCircle(
                            color = gridColor,
                            radius = (1.2f * zoomScale).coerceIn(0.8f, 2.2f),
                            center = Offset(gx, gy)
                        )
                        gy += scaledStep
                    }
                    gx += scaledStep
                }

                for (edge in uiState.visibleEdges) {
                    val parentNode = nodeById[edge.parentId] ?: continue
                    val childNode = nodeById[edge.childId] ?: continue

                    val parentPos = livePositions[parentNode.task.id]
                        ?: Offset(parentNode.task.canvasX, parentNode.task.canvasY)
                    val childPos = livePositions[childNode.task.id]
                        ?: Offset(childNode.task.canvasX, childNode.task.canvasY)

                    val parentSize = nodeSizes[parentNode.task.id]
                    val childSize = nodeSizes[childNode.task.id]

                    val parentW = parentSize?.width?.toFloat() ?: defaultNodeWidthPx
                    val parentH = parentSize?.height?.toFloat() ?: defaultNodeHeightPx
                    val childH = childSize?.height?.toFloat() ?: defaultNodeHeightPx

                    val startWorld = Offset(
                        x = parentPos.x + parentW,
                        y = parentPos.y + parentH / 2f
                    )
                    val endWorld = Offset(
                        x = childPos.x,
                        y = childPos.y + childH / 2f
                    )

                    val startScreen = startWorld * zoomScale + panOffset
                    val endScreen = endWorld * zoomScale + panOffset

                    val isHighlighted = uiState.selectedTask?.id == edge.parentId ||
                        uiState.selectedTask?.id == edge.childId
                    val strokeColor = if (isHighlighted) selectedEdgeColor else edgeColor
                    val strokeWidth = (if (isHighlighted) 2.2f else 1.5f) * zoomScale.coerceIn(0.75f, 1.5f)

                    val dx = ((endScreen.x - startScreen.x) * 0.45f).coerceAtLeast(32f * zoomScale)
                    val path = Path().apply {
                        moveTo(startScreen.x, startScreen.y)
                        cubicTo(
                            startScreen.x + dx,
                            startScreen.y,
                            endScreen.x - dx,
                            endScreen.y,
                            endScreen.x,
                            endScreen.y
                        )
                    }
                    drawPath(
                        path = path,
                        color = strokeColor,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Square)
                    )

                    val angle = atan2(0.0, dx.toDouble())
                    val arrowLen = 9f * zoomScale.coerceIn(0.7f, 1.4f)
                    val arrowSpread = Math.toRadians(28.0)

                    val p1 = Offset(
                        x = endScreen.x - (arrowLen * cos(angle - arrowSpread)).toFloat(),
                        y = endScreen.y - (arrowLen * sin(angle - arrowSpread)).toFloat()
                    )
                    val p2 = Offset(
                        x = endScreen.x - (arrowLen * cos(angle + arrowSpread)).toFloat(),
                        y = endScreen.y - (arrowLen * sin(angle + arrowSpread)).toFloat()
                    )
                    drawLine(color = strokeColor, start = endScreen, end = p1, strokeWidth = strokeWidth)
                    drawLine(color = strokeColor, start = endScreen, end = p2, strokeWidth = strokeWidth)
                }
            }

            // World-transformed node layer
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = panOffset.x
                        translationY = panOffset.y
                        scaleX = zoomScale
                        scaleY = zoomScale
                        transformOrigin = TransformOrigin(0f, 0f)
                    }
            ) {
                for (node in uiState.visibleNodes) {
                    val task = node.task
                    val worldPos = livePositions[task.id] ?: Offset(task.canvasX, task.canvasY)
                    val isSelected = uiState.selectedTask?.id == task.id

                    WorkflowNodeCard(
                        node = node,
                        isSelected = isSelected,
                        onSelect = { onSelectTask(task.id) },
                        onToggleCompletion = { onToggleCompletion(task.id) },
                        onToggleCollapse = { onToggleCollapse(task.id) },
                        onDragDelta = { delta ->
                            val current = livePositions[task.id] ?: Offset(task.canvasX, task.canvasY)
                            livePositions[task.id] = current + delta
                        },
                        onDragEnd = {
                            val finalPos = livePositions[task.id]
                            if (finalPos != null) {
                                onUpdateCanvasPosition(task.id, finalPos.x, finalPos.y)
                            }
                        },
                        onSizeMeasured = { size -> nodeSizes[task.id] = size },
                        modifier = Modifier.offset {
                            IntOffset(
                                x = worldPos.x.roundToInt(),
                                y = worldPos.y.roundToInt()
                            )
                        }
                    )
                }
            }

            if (uiState.visibleNodes.isEmpty() && !uiState.isLoading) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_dfuse_logo),
                            contentDescription = "DFuse logo",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "// EMPTY WORKFLOW",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tap + ROOT to place your first task node on the canvas.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Surface(
                            onClick = { showCreateRootDialog = true },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Text(
                                text = "+ CREATE ROOT TASK",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = uiState.selectedTask != null,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                uiState.selectedTask?.let { selected ->
                    SelectedTaskInspector(
                        task = selected,
                        parentText = uiState.selectedParentText,
                        directChildCount = uiState.selectedDirectChildCount,
                        descendantCount = uiState.selectedDescendantCount,
                        isCollapsed = uiState.selectedIsCollapsed,
                        onClose = { onSelectTask(null) },
                        onToggleCompletion = { onToggleCompletion(selected.id) },
                        onAddChild = { createChildParent = selected },
                        onEdit = { editingTask = selected },
                        onConfigureReminder = { reminderTask = selected },
                        onToggleCollapse = { onToggleCollapse(selected.id) },
                        onRequestDelete = {
                            pendingDeleteTarget = selected to uiState.selectedDescendantCount
                        }
                    )
                }
            }
        }
    }

    if (showCreateRootDialog) {
        TaskTextDialog(
            title = "NEW ROOT TASK",
            subtitle = "Placed on the workflow canvas",
            initialText = "",
            confirmLabel = "CREATE",
            onDismiss = { showCreateRootDialog = false },
            onConfirm = { text ->
                val rootCount = uiState.visibleNodes.count { it.task.parentId == null }
                val spawnX = with(density) { 24.dp.toPx() }
                val spawnY = with(density) { 32.dp.toPx() } + rootCount * verticalStepPx
                onCreateTask(text, null, spawnX, spawnY)
                showCreateRootDialog = false
            }
        )
    }

    createChildParent?.let { parent ->
        TaskTextDialog(
            title = "NEW CHILD TASK",
            subtitle = "Parent: ${parent.text}",
            initialText = "",
            confirmLabel = "CREATE",
            onDismiss = { createChildParent = null },
            onConfirm = { text ->
                val siblingCount = uiState.visibleNodes.count { it.task.parentId == parent.id }
                val spawnX = parent.canvasX + horizontalStepPx
                val spawnY = parent.canvasY + siblingCount * verticalStepPx
                onCreateTask(text, parent.id, spawnX, spawnY)
                createChildParent = null
            }
        )
    }

    editingTask?.let { target ->
        TaskTextDialog(
            title = "EDIT TASK",
            subtitle = null,
            initialText = target.text,
            confirmLabel = "SAVE",
            onDismiss = { editingTask = null },
            onConfirm = { text ->
                onUpdateTaskText(target.id, text)
                editingTask = null
            }
        )
    }

    reminderTask?.let { target ->
        ReminderConfigDialog(
            taskText = target.text,
            initialConfig = target.reminder,
            onDismiss = { reminderTask = null },
            onClear = {
                onUpdateReminder(target.id, null)
                reminderTask = null
            },
            onSave = { config ->
                if (config.enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                onUpdateReminder(target.id, config)
                reminderTask = null
            }
        )
    }

    pendingDeleteTarget?.let { (target, descendantCount) ->
        DeleteConfirmationDialog(
            taskText = target.text,
            descendantCount = descendantCount,
            onDismiss = { pendingDeleteTarget = null },
            onConfirmDelete = {
                onDeleteTask(target.id)
                pendingDeleteTarget = null
            }
        )
    }
}

@Composable
private fun WorkflowNodeCard(
    node: CanvasTaskNode,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onToggleCompletion: () -> Unit,
    onToggleCollapse: () -> Unit,
    onDragDelta: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onSizeMeasured: (IntSize) -> Unit,
    modifier: Modifier = Modifier
) {
    val task = node.task
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnDragDelta by rememberUpdatedState(onDragDelta)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)

    val borderColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        task.isCompleted -> MaterialTheme.colorScheme.outlineVariant
        else -> MaterialTheme.colorScheme.outline
    }
    val borderWidth = if (isSelected) 2.dp else 1.dp
    val containerColor = if (task.isCompleted) {
        MaterialTheme.colorScheme.surfaceContainerLow
    } else {
        MaterialTheme.colorScheme.surface
    }

    Surface(
        modifier = modifier
            .width(NODE_WIDTH_DP)
            .onSizeChanged(onSizeMeasured)
            .pointerInput(task.id) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var dragged = false
                    var totalMoved = Offset.Zero
                    val touchSlop = viewConfiguration.touchSlop

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            if (dragged) {
                                latestOnDragEnd()
                            } else {
                                latestOnSelect()
                            }
                            break
                        }

                        val delta = change.positionChange()
                        if (delta != Offset.Zero) {
                            totalMoved += delta
                            if (!dragged && totalMoved.getDistance() > touchSlop) {
                                dragged = true
                                latestOnSelect()
                            }
                            if (dragged) {
                                change.consume()
                                latestOnDragDelta(delta)
                            }
                        }
                    }
                }
            },
        shape = MaterialTheme.shapes.small,
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (task.isCompleted) {
                        Icons.Rounded.CheckBox
                    } else {
                        Icons.Rounded.CheckBoxOutlineBlank
                    },
                    contentDescription = if (task.isCompleted) "Completed" else "Incomplete",
                    tint = if (task.isCompleted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(onClick = onToggleCompletion)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = task.text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        textDecoration = if (task.isCompleted) {
                            TextDecoration.LineThrough
                        } else {
                            TextDecoration.None
                        }
                    ),
                    color = if (task.isCompleted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            val activeReminder = task.reminder?.takeIf { it.enabled }
            if (node.directChildCount > 0 || task.isCompleted || activeReminder != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (task.isCompleted) {
                            Text(
                                text = "DONE",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (activeReminder != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = if (activeReminder.alertType == ReminderAlertType.ALARM) {
                                        Icons.Rounded.Alarm
                                    } else {
                                        Icons.Rounded.NotificationsActive
                                    },
                                    contentDescription = "Reminder active",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = activeReminder.formattedTime(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (node.directChildCount > 0) {
                        Surface(
                            onClick = onToggleCollapse,
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = if (node.isCollapsed) {
                                    "[+ ${node.totalDescendantCount}]"
                                } else {
                                    "[- ${node.directChildCount}]"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedTaskInspector(
    task: Task,
    parentText: String?,
    directChildCount: Int,
    descendantCount: Int,
    isCollapsed: Boolean,
    onClose: () -> Unit,
    onToggleCompletion: () -> Unit,
    onAddChild: () -> Unit,
    onEdit: () -> Unit,
    onConfigureReminder: () -> Unit,
    onToggleCollapse: () -> Unit,
    onRequestDelete: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .navigationBarsPadding(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.text,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    val metaParts = buildList {
                        add(if (task.isCompleted) "STATUS: DONE" else "STATUS: ACTIVE")
                        if (parentText != null) add("PARENT: $parentText")
                        if (descendantCount > 0) add("CHILDREN: $directChildCount ($descendantCount total)")
                    }
                    Text(
                        text = metaParts.joinToString(" • "),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    task.reminder?.let { reminder ->
                        Text(
                            text = "REMINDER: ${formatReminderSummary(reminder)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (reminder.enabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close details",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InspectorActionButton(
                    label = if (task.isCompleted) "REOPEN" else "DONE",
                    icon = {
                        Icon(
                            imageVector = if (task.isCompleted) {
                                Icons.Rounded.CheckBoxOutlineBlank
                            } else {
                                Icons.Rounded.CheckBox
                            },
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    onClick = onToggleCompletion
                )

                InspectorActionButton(
                    label = "CHILD",
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    onClick = onAddChild
                )

                InspectorActionButton(
                    label = "EDIT",
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    onClick = onEdit
                )

                InspectorActionButton(
                    label = "REMIND",
                    icon = {
                        Icon(
                            imageVector = if (task.reminder?.enabled == true) {
                                Icons.Rounded.NotificationsActive
                            } else {
                                Icons.Rounded.NotificationsNone
                            },
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    onClick = onConfigureReminder
                )

                if (directChildCount > 0) {
                    InspectorActionButton(
                        label = if (isCollapsed) "EXPAND" else "COLLAPSE",
                        icon = {
                            Icon(
                                imageVector = if (isCollapsed) {
                                    Icons.Rounded.UnfoldMore
                                } else {
                                    Icons.Rounded.UnfoldLess
                                },
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        onClick = onToggleCollapse
                    )
                }

                InspectorActionButton(
                    label = "DELETE",
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    onClick = onRequestDelete
                )
            }
        }
    }
}

@Composable
private fun InspectorActionButton(
    label: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon()
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DeleteConfirmationDialog(
    taskText: String,
    descendantCount: Int,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    val message = if (descendantCount > 0) {
        "Deleting \"$taskText\" will also permanently delete $descendantCount nested descendant task(s)."
    } else {
        "Are you sure you want to delete \"$taskText\"?"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.medium,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "DELETE TASK?",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirmDelete) {
                Text(
                    text = "DELETE",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "CANCEL",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

@Composable
private fun TaskTextDialog(
    title: String,
    subtitle: String?,
    initialText: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.medium,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    placeholder = {
                        Text(
                            text = "Task description...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { if (text.isNotBlank()) onConfirm(text) },
                enabled = text.isNotBlank()
            ) {
                Text(text = confirmLabel, style = MaterialTheme.typography.labelMedium)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "CANCEL", style = MaterialTheme.typography.labelMedium)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReminderConfigDialog(
    taskText: String,
    initialConfig: ReminderConfig?,
    onDismiss: () -> Unit,
    onClear: () -> Unit,
    onSave: (ReminderConfig) -> Unit
) {
    val context = LocalContext.current
    val defaultConfig = initialConfig ?: ReminderConfig()
    var enabled by remember(initialConfig) {
        mutableStateOf(
            if (initialConfig == null || (!initialConfig.enabled && initialConfig.recurrence == RecurrenceType.ONCE)) {
                true
            } else {
                defaultConfig.enabled
            }
        )
    }
    var hour24 by remember(initialConfig) { mutableStateOf(defaultConfig.hour) }
    var minute by remember(initialConfig) { mutableStateOf(defaultConfig.minute) }
    var is24Hour by remember { mutableStateOf(true) }
    var useCursorInput by remember { mutableStateOf(false) }
    var recurrence by remember(initialConfig) { mutableStateOf(defaultConfig.recurrence) }
    var alertType by remember(initialConfig) { mutableStateOf(defaultConfig.alertType) }
    var alarmSoundId by remember(initialConfig) { mutableStateOf(defaultConfig.alarmSoundId) }
    var alarmSoundLabel by remember(initialConfig) { mutableStateOf(defaultConfig.alarmSoundLabel) }
    var selectedWeekdays by remember(initialConfig) {
        mutableStateOf(
            defaultConfig.weekdays.ifEmpty { setOf(LocalDate.now().dayOfWeek) }
        )
    }

    var previewPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPreviewPlaying by remember { mutableStateOf(false) }

    fun stopPreview() {
        previewPlayer?.run {
            runCatching { if (isPlaying) stop() }
            runCatching { release() }
        }
        previewPlayer = null
        isPreviewPlaying = false
    }

    fun playPreview(targetSoundId: String) {
        stopPreview()
        runCatching {
            val player = AlarmSoundResolver.createAlarmMediaPlayer(
                context = context,
                soundId = targetSoundId,
                looping = true
            ).apply {
                start()
            }
            previewPlayer = player
            isPreviewPlaying = true
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                stopPreview()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            stopPreview()
        }
    }

    val customAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val displayName = queryAudioDisplayName(context, uri) ?: "Custom Audio"
            alarmSoundId = uri.toString()
            alarmSoundLabel = displayName
            playPreview(alarmSoundId)
        }
    }

    val canSave = !enabled || recurrence != RecurrenceType.WEEKLY || selectedWeekdays.isNotEmpty()

    AlertDialog(
        onDismissRequest = {
            stopPreview()
            onDismiss()
        },
        shape = MaterialTheme.shapes.medium,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = "REMINDER",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = taskText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (enabled) "ENABLED" else "DISABLED",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it }
                    )
                }

                // Alert type toggle: NOTIFICATION vs ALARM
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReminderAlertType.entries.forEach { option ->
                        val isSelected = alertType == option
                        Surface(
                            onClick = {
                                alertType = option
                                if (option == ReminderAlertType.NOTIFICATION) {
                                    stopPreview()
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.small,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = option.name,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }

                // Mode toggles: 24H/12H clock + Swipe Wheel / Cursor Type
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { is24Hour = !is24Hour },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (is24Hour) "CLOCK: 24H" else "CLOCK: 12H",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Surface(
                        onClick = { useCursorInput = !useCursorInput },
                        modifier = Modifier.weight(1f),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (useCursorInput) "MODE: WHEEL" else "MODE: TYPE",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                val isPm = hour24 >= 12
                val displayHour = if (is24Hour) {
                    hour24
                } else {
                    when (val h = hour24 % 12) {
                        0 -> 12
                        else -> h
                    }
                }

                fun updateDisplayHour(newDisplayHour: Int, pm: Boolean) {
                    hour24 = if (is24Hour) {
                        newDisplayHour.coerceIn(0, 23)
                    } else {
                        val h12 = newDisplayHour.coerceIn(1, 12) % 12
                        if (pm) h12 + 12 else h12
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (useCursorInput) {
                        CursorNumberField(
                            value = displayHour,
                            minValue = if (is24Hour) 0 else 1,
                            maxValue = if (is24Hour) 23 else 12,
                            onValueChange = { updateDisplayHour(it, isPm) }
                        )
                        Text(
                            text = ":",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        CursorNumberField(
                            value = minute,
                            minValue = 0,
                            maxValue = 59,
                            onValueChange = { minute = it }
                        )
                    } else {
                        val hourOptions = remember(is24Hour) {
                            if (is24Hour) (0..23).toList() else (1..12).toList()
                        }
                        val minuteOptions = remember { (0..59).toList() }

                        SwipeWheelPicker(
                            values = hourOptions,
                            selectedValue = displayHour,
                            onValueSelected = { updateDisplayHour(it, isPm) }
                        )
                        Text(
                            text = ":",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        SwipeWheelPicker(
                            values = minuteOptions,
                            selectedValue = minute,
                            onValueSelected = { minute = it }
                        )
                    }

                    if (!is24Hour) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("AM" to false, "PM" to true).forEach { (label, targetPm) ->
                                val selected = isPm == targetPm
                                Surface(
                                    onClick = { updateDisplayHour(displayHour, targetPm) },
                                    shape = MaterialTheme.shapes.small,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    contentColor = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RecurrenceType.entries.forEach { option ->
                        val isSelected = recurrence == option
                        Surface(
                            onClick = { recurrence = option },
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.small,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = if (isSelected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = option.name,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }

                if (recurrence == RecurrenceType.WEEKLY) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DayOfWeek.entries.forEach { day ->
                            val isSelected = day in selectedWeekdays
                            Surface(
                                onClick = {
                                    selectedWeekdays = if (isSelected) {
                                        selectedWeekdays - day
                                    } else {
                                        selectedWeekdays + day
                                    }
                                },
                                shape = MaterialTheme.shapes.small,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                contentColor = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = day.getDisplayName(TextStyle.SHORT, Locale.US)
                                        .uppercase(Locale.US),
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                if (alertType == ReminderAlertType.ALARM) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "ALARM SOUND",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DefaultAlarmSound.entries.forEach { sound ->
                                val isSelected = alarmSoundId == sound.id
                                Surface(
                                    onClick = {
                                        if (isSelected && isPreviewPlaying) {
                                            stopPreview()
                                        } else {
                                            alarmSoundId = sound.id
                                            alarmSoundLabel = null
                                            playPreview(sound.id)
                                        }
                                    },
                                    shape = MaterialTheme.shapes.small,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    contentColor = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Text(
                                        text = sound.label.uppercase(Locale.US),
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            val isCustom = DefaultAlarmSound.fromId(alarmSoundId) == null
                            Surface(
                                onClick = { customAudioLauncher.launch(arrayOf("audio/*")) },
                                shape = MaterialTheme.shapes.small,
                                color = if (isCustom) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                contentColor = if (isCustom) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = if (isCustom) {
                                        "CUSTOM: ${(alarmSoundLabel ?: "AUDIO").take(14)}"
                                    } else {
                                        "CUSTOM FILE..."
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                if (isPreviewPlaying) {
                                    stopPreview()
                                } else {
                                    playPreview(alarmSoundId)
                                }
                            },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = if (isPreviewPlaying) "STOP PREVIEW" else "TEST SOUND",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initialConfig != null) {
                    TextButton(
                        onClick = {
                            stopPreview()
                            onClear()
                        }
                    ) {
                        Text(
                            text = "CLEAR",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(
                    enabled = canSave,
                    onClick = {
                        stopPreview()
                        onSave(
                            ReminderConfig(
                                enabled = enabled,
                                hour = hour24,
                                minute = minute,
                                recurrence = recurrence,
                                weekdays = if (recurrence == RecurrenceType.WEEKLY) {
                                    selectedWeekdays
                                } else {
                                    emptySet()
                                },
                                alertType = alertType,
                                alarmSoundId = alarmSoundId,
                                alarmSoundLabel = alarmSoundLabel
                            )
                        )
                    }
                ) {
                    Text(text = "SAVE", style = MaterialTheme.typography.labelMedium)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    stopPreview()
                    onDismiss()
                }
            ) {
                Text(text = "CANCEL", style = MaterialTheme.typography.labelMedium)
            }
        }
    )
}

private fun queryAudioDisplayName(context: android.content.Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else {
                null
            }
        }
    }.getOrNull()
}

@Composable
private fun SwipeWheelPicker(
    values: List<Int>,
    selectedValue: Int,
    onValueSelected: (Int) -> Unit
) {
    val itemHeight = 36.dp
    val initialIndex = values.indexOf(selectedValue).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val snapLayoutInfoProvider = remember(listState) {
        SnapLayoutInfoProvider(listState, SnapPosition.Center)
    }
    val flingBehavior = rememberSnapFlingBehavior(snapLayoutInfoProvider = snapLayoutInfoProvider)
    val latestOnValueSelected by rememberUpdatedState(onValueSelected)

    val centeredIndex by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) {
                initialIndex
            } else {
                val viewportCenter =
                    (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                visibleItems.minByOrNull { item ->
                    abs((item.offset + item.size / 2) - viewportCenter)
                }?.index?.coerceIn(0, values.lastIndex) ?: initialIndex
            }
        }
    }

    LaunchedEffect(centeredIndex, listState.isScrollInProgress) {
        if (!listState.isScrollInProgress) {
            val picked = values[centeredIndex]
            if (picked != selectedValue) {
                latestOnValueSelected(picked)
            }
        }
    }

    LaunchedEffect(values, selectedValue) {
        val targetIndex = values.indexOf(selectedValue)
        if (targetIndex >= 0 && !listState.isScrollInProgress && centeredIndex != targetIndex) {
            listState.scrollToItem(targetIndex)
        }
    }

    Box(
        modifier = Modifier
            .width(68.dp)
            .height(itemHeight * 3),
        contentAlignment = Alignment.Center
    ) {
        // Center selection highlight box
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(itemHeight),
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
        ) {}

        LazyColumn(
            state = listState,
            flingBehavior = flingBehavior,
            contentPadding = PaddingValues(vertical = itemHeight),
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items(values.size) { index ->
                val value = values[index]
                val isCentered = index == centeredIndex
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "%02d".format(value),
                        style = if (isCentered) {
                            MaterialTheme.typography.titleLarge
                        } else {
                            MaterialTheme.typography.bodyMedium
                        },
                        color = if (isCentered) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CursorNumberField(
    value: Int,
    minValue: Int,
    maxValue: Int,
    onValueChange: (Int) -> Unit
) {
    var text by remember(value) { mutableStateOf("%02d".format(value)) }

    Surface(
        modifier = Modifier
            .width(68.dp)
            .height(52.dp),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
    ) {
        Box(contentAlignment = Alignment.Center) {
            BasicTextField(
                value = text,
                onValueChange = { raw ->
                    val digits = raw.filter { it.isDigit() }.take(2)
                    text = digits
                    digits.toIntOrNull()?.let { parsed ->
                        if (parsed in minValue..maxValue) {
                            onValueChange(parsed)
                        }
                    }
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun formatReminderSummary(config: ReminderConfig): String {
    val state = if (config.enabled) "" else " (OFF)"
    val mode = if (config.alertType == ReminderAlertType.ALARM) {
        " • ALARM (${config.resolvedAlarmLabel()})"
    } else {
        ""
    }
    val schedule = when (config.recurrence) {
        RecurrenceType.ONCE -> "${config.formattedTime()} ONCE"
        RecurrenceType.DAILY -> "${config.formattedTime()} DAILY"
        RecurrenceType.WEEKLY -> {
            val days = config.weekdays
                .sortedBy { it.value }
                .joinToString(",") {
                    it.getDisplayName(TextStyle.SHORT, Locale.US).uppercase(Locale.US)
                }
            "${config.formattedTime()} $days"
        }
    }
    return "$schedule$mode$state"
}

@Preview(showBackground = true)
@Composable
private fun WorkflowCanvasPreview() {
    val java = Task(id = "1", text = "Java", canvasX = 40f, canvasY = 120f)
    val collections = Task(id = "2", parentId = "1", text = "Collections", isCompleted = true, canvasX = 360f, canvasY = 60f)
    val multithreading = Task(id = "3", parentId = "1", text = "Multithreading", canvasX = 360f, canvasY = 220f)
    DFuseTheme {
        WorkflowCanvasContent(
            uiState = TaskUiState(
                visibleNodes = listOf(
                    CanvasTaskNode(java, directChildCount = 2, totalDescendantCount = 2, isCollapsed = false),
                    CanvasTaskNode(collections, directChildCount = 0, totalDescendantCount = 0, isCollapsed = false),
                    CanvasTaskNode(multithreading, directChildCount = 0, totalDescendantCount = 0, isCollapsed = false)
                ),
                visibleEdges = listOf(
                    CanvasEdge(parentId = "1", childId = "2"),
                    CanvasEdge(parentId = "1", childId = "3")
                ),
                selectedTask = java,
                selectedDirectChildCount = 2,
                selectedDescendantCount = 2,
                totalCount = 3,
                completedCount = 1,
                isLoading = false
            ),
            onSelectTask = {},
            onToggleCollapse = {},
            onCreateTask = { _, _, _, _ -> },
            onUpdateTaskText = { _, _ -> },
            onToggleCompletion = {},
            onUpdateCanvasPosition = { _, _, _ -> },
            onUpdateReminder = { _, _ -> },
            onDeleteTask = {},
            onDismissError = {}
        )
    }
}
