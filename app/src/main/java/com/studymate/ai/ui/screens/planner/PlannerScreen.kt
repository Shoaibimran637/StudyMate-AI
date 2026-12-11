package com.studymate.ai.ui.screens.planner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.studymate.ai.R
import com.studymate.ai.data.local.entity.SubjectEntity
import com.studymate.ai.data.local.entity.TaskEntity
import com.studymate.ai.model.TaskPriority
import com.studymate.ai.ui.components.EmptyState
import com.studymate.ai.ui.components.SectionHeader
import com.studymate.ai.ui.components.StudyMateTopBar
import com.studymate.ai.ui.theme.Amber500
import com.studymate.ai.ui.theme.SubjectColors
import com.studymate.ai.ui.theme.Teal500
import com.studymate.ai.utils.DateUtils
import com.studymate.ai.viewmodel.AppViewModelProvider
import com.studymate.ai.viewmodel.PlannerEvent
import com.studymate.ai.viewmodel.PlannerUiState
import com.studymate.ai.viewmodel.PlannerViewModel
import com.studymate.ai.viewmodel.TimerPhase
import java.util.Locale

private data class TaskSection(
    val key: String,
    val title: String,
    val tasks: List<TaskEntity>,
)

/**
 * Planner screen: pomodoro timer on top, subject filters, and tasks grouped by
 * urgency. Tasks and subjects persist in Room.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannerScreen(
    viewModel: PlannerViewModel = viewModel(factory = AppViewModelProvider.factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddTask by rememberSaveable { mutableStateOf(false) }
    var showSubjects by rememberSaveable { mutableStateOf(false) }
    var taskToDelete by remember { mutableStateOf<TaskEntity?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            val message = when (event) {
                is PlannerEvent.FocusComplete -> context.getString(
                    R.string.planner_pomodoro_complete,
                    event.minutes,
                )

                PlannerEvent.BreakComplete -> context.getString(
                    R.string.planner_pomodoro_break_complete,
                )

                PlannerEvent.SubjectAdded -> context.getString(R.string.planner_subject_added)
                PlannerEvent.SubjectDuplicate -> context.getString(R.string.planner_subject_exists)
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    val today = DateUtils.todayEpochDay()
    val pending = state.visibleTasks.filter { !it.isDone }
    val overdue = pending
        .filter { it.dueAt != null && DateUtils.dueDay(it.dueAt) < today }
        .sortedBy { it.dueAt }
    val dueToday = pending
        .filter { it.dueAt != null && DateUtils.dueDay(it.dueAt) == today }
        .sortedBy { it.dueAt }
    val upcoming = pending
        .filter { it.dueAt == null || DateUtils.dueDay(it.dueAt) > today }
        .sortedWith(compareBy<TaskEntity>({ it.dueAt == null }, { it.dueAt }))
    val completed = state.visibleTasks.filter { it.isDone }.sortedByDescending { it.createdAt }

    val sections = listOf(
        TaskSection("overdue", stringResource(R.string.planner_section_overdue), overdue),
        TaskSection("today", stringResource(R.string.planner_section_today), dueToday),
        TaskSection("upcoming", stringResource(R.string.planner_section_upcoming), upcoming),
        TaskSection("completed", stringResource(R.string.planner_section_completed), completed),
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            StudyMateTopBar(
                title = stringResource(R.string.planner_title),
                subtitle = stringResource(R.string.planner_subtitle),
                actions = {
                    IconButton(onClick = { showSubjects = true }) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = stringResource(R.string.cd_manage_subjects),
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddTask = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.planner_add_task)) },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 8.dp,
                bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "pomodoro") {
                PomodoroCard(
                    state = state,
                    onToggle = viewModel::toggleTimer,
                    onReset = viewModel::resetTimer,
                )
            }

            item(key = "filters") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(key = "all") {
                        FilterChip(
                            selected = state.selectedSubjectId == null,
                            onClick = { viewModel.onSubjectFilterChange(null) },
                            label = { Text(stringResource(R.string.planner_filter_all)) },
                        )
                    }
                    items(state.subjects, key = { "subject_${it.id}" }) { subject ->
                        FilterChip(
                            selected = state.selectedSubjectId == subject.id,
                            onClick = { viewModel.onSubjectFilterChange(subject.id) },
                            label = { Text(subject.name) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(Color(subject.colorArgb)),
                                )
                            },
                        )
                    }
                }
            }

            if (state.visibleTasks.isEmpty()) {
                item(key = "empty") {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    ) {
                        EmptyState(
                            icon = Icons.Rounded.EventAvailable,
                            title = stringResource(R.string.planner_empty_title),
                            body = stringResource(R.string.planner_empty_body),
                            actionLabel = stringResource(R.string.planner_add_task),
                            onAction = { showAddTask = true },
                        )
                    }
                }
            }

            sections.forEach { section ->
                if (section.tasks.isNotEmpty()) {
                    item(key = "header_${section.key}") {
                        SectionHeader(
                            title = stringResource(
                                R.string.planner_section_title,
                                section.title,
                                section.tasks.size,
                            ),
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                    items(section.tasks, key = { "task_${it.id}" }) { task ->
                        val subject = state.subjects.firstOrNull { it.id == task.subjectId }
                        PlannerTaskRow(
                            task = task,
                            subject = subject,
                            onToggle = { viewModel.toggleTask(task) },
                            onDelete = { taskToDelete = task },
                        )
                    }
                }
            }
        }
    }

    if (showAddTask) {
        AddTaskSheet(
            subjects = state.subjects,
            onDismiss = { showAddTask = false },
            onSave = { title, subjectId, dueAt, priority ->
                viewModel.addTask(title, subjectId, dueAt, priority)
                showAddTask = false
            },
        )
    }

    if (showSubjects) {
        SubjectsDialog(
            subjects = state.subjects,
            onDismiss = { showSubjects = false },
            onAddSubject = { name ->
                val color = SubjectColors[state.subjects.size % SubjectColors.size]
                viewModel.addSubject(name, color.toArgb())
            },
        )
    }

    taskToDelete?.let { task ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { taskToDelete = null },
            title = { Text(stringResource(R.string.planner_delete_task_title)) },
            text = { Text(stringResource(R.string.planner_delete_task_body)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteTask(task)
                    taskToDelete = null
                }) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { taskToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

/** Circular 25/5 minute pomodoro timer with start/pause and reset. */
@Composable
private fun PomodoroCard(
    state: PlannerUiState,
    onToggle: () -> Unit,
    onReset: () -> Unit,
) {
    val phaseColor = if (state.timerPhase == TimerPhase.FOCUS) {
        MaterialTheme.colorScheme.primary
    } else {
        Teal500
    }
    val phaseLabel = stringResource(
        if (state.timerPhase == TimerPhase.FOCUS) {
            R.string.planner_pomodoro_focus
        } else {
            R.string.planner_pomodoro_break
        }
    )
    val startLabel = when {
        state.isTimerRunning -> stringResource(R.string.action_pause)
        state.timerSecondsRemaining < state.focusDurationSeconds -> stringResource(R.string.action_resume)
        else -> stringResource(R.string.action_start)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.planner_pomodoro_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = phaseColor.copy(alpha = 0.12f),
                ) {
                    Text(
                        text = phaseLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = phaseColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Box(
                modifier = Modifier.size(176.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    progress = { state.timerProgress },
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 10.dp,
                    color = phaseColor,
                    trackColor = phaseColor.copy(alpha = 0.12f),
                    strokeCap = StrokeCap.Round,
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatSeconds(state.timerSecondsRemaining),
                        style = MaterialTheme.typography.displaySmall,
                    )
                    Text(
                        text = phaseLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onToggle,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Icon(
                        imageVector = if (state.isTimerRunning) {
                            Icons.Rounded.Pause
                        } else {
                            Icons.Rounded.PlayArrow
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(startLabel)
                }
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_reset))
                }
            }
        }
    }
}

/** A single task card with checkbox, subject dot, due date, and delete action. */
@Composable
private fun PlannerTaskRow(
    task: TaskEntity,
    subject: SubjectEntity?,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    val dueAt = task.dueAt
    val overdue = dueAt != null && DateUtils.isOverdue(dueAt)
    val dueText = if (dueAt == null) {
        stringResource(R.string.planner_no_due_date)
    } else {
        when {
            overdue -> stringResource(
                R.string.planner_overdue_date,
                DateUtils.formatDueDate(dueAt),
            )

            DateUtils.isToday(dueAt) -> stringResource(R.string.planner_due_today)
            DateUtils.isTomorrow(dueAt) -> stringResource(R.string.planner_due_tomorrow)
            else -> stringResource(R.string.planner_due_date, DateUtils.formatDueDate(dueAt))
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = task.isDone, onCheckedChange = { onToggle() })
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
                    color = if (task.isDone) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (subject != null) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(subject.colorArgb)),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = subject.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = dueText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (overdue) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(priorityColor(task.priority)),
            )
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** Bottom sheet for creating a task. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddTaskSheet(
    subjects: List<SubjectEntity>,
    onDismiss: () -> Unit,
    onSave: (title: String, subjectId: Long?, dueAt: Long?, priority: Int) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by rememberSaveable { mutableStateOf("") }
    var subjectId by remember { mutableStateOf<Long?>(null) }
    var priority by rememberSaveable { mutableIntStateOf(TaskPriority.MEDIUM) }
    var dueAt by remember { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTitleError by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = stringResource(R.string.planner_add_task),
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    showTitleError = false
                },
                label = { Text(stringResource(R.string.planner_task_title_label)) },
                placeholder = { Text(stringResource(R.string.planner_task_title_hint)) },
                singleLine = true,
                isError = showTitleError,
                supportingText = {
                    if (showTitleError) {
                        Text(stringResource(R.string.planner_task_title_required))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.planner_subject_label),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "general") {
                    FilterChip(
                        selected = subjectId == null,
                        onClick = { subjectId = null },
                        label = { Text(stringResource(R.string.planner_no_subject)) },
                    )
                }
                items(subjects, key = { it.id }) { subject ->
                    FilterChip(
                        selected = subjectId == subject.id,
                        onClick = { subjectId = subject.id },
                        label = { Text(subject.name) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(subject.colorArgb)),
                            )
                        },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.planner_due_date_label),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { showDatePicker = true }) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = dueAt?.let { DateUtils.formatDueDate(it) }
                            ?: stringResource(R.string.planner_pick_date),
                    )
                }
                if (dueAt != null) {
                    TextButton(onClick = { dueAt = null }) {
                        Text(stringResource(R.string.planner_clear_date))
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.planner_priority_label),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PriorityChip(
                    selected = priority == TaskPriority.LOW,
                    label = stringResource(R.string.planner_priority_low),
                    color = Teal500,
                    onClick = { priority = TaskPriority.LOW },
                )
                PriorityChip(
                    selected = priority == TaskPriority.MEDIUM,
                    label = stringResource(R.string.planner_priority_medium),
                    color = Amber500,
                    onClick = { priority = TaskPriority.MEDIUM },
                )
                PriorityChip(
                    selected = priority == TaskPriority.HIGH,
                    label = stringResource(R.string.planner_priority_high),
                    color = MaterialTheme.colorScheme.error,
                    onClick = { priority = TaskPriority.HIGH },
                )
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = {
                    if (title.isBlank()) {
                        showTitleError = true
                    } else {
                        onSave(title.trim(), subjectId, dueAt, priority)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text(stringResource(R.string.action_save))
            }
            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = dueAt?.let { DateUtils.toDatePickerMillis(it) },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let {
                        dueAt = DateUtils.fromDatePickerMillis(it)
                    }
                    showDatePicker = false
                }) {
                    Text(stringResource(R.string.action_done))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState, showModeToggle = false)
        }
    }
}

@Composable
private fun PriorityChip(
    selected: Boolean,
    label: String,
    color: Color,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        leadingIcon = {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        },
    )
}

/** Dialog listing subjects and allowing a new one to be added. */
@Composable
private fun SubjectsDialog(
    subjects: List<SubjectEntity>,
    onDismiss: () -> Unit,
    onAddSubject: (String) -> Unit,
) {
    var newName by rememberSaveable { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.planner_subjects_title)) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                subjects.forEach { subject ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(subject.colorArgb)),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(subject.name, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 10.dp))
                OutlinedTextField(
                    value = newName,
                    onValueChange = {
                        newName = it
                        showError = false
                    },
                    label = { Text(stringResource(R.string.planner_new_subject)) },
                    placeholder = { Text(stringResource(R.string.planner_subject_name_hint)) },
                    isError = showError,
                    singleLine = true,
                    supportingText = {
                        if (showError) {
                            Text(stringResource(R.string.planner_subject_name_required))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (newName.isBlank()) {
                            showError = true
                        } else {
                            onAddSubject(newName.trim())
                            newName = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_add))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        },
    )
}

private fun formatSeconds(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
}

@Composable
private fun priorityColor(priority: Int): Color = when (priority) {
    TaskPriority.HIGH -> MaterialTheme.colorScheme.error
    TaskPriority.LOW -> Teal500
    else -> Amber500
}
