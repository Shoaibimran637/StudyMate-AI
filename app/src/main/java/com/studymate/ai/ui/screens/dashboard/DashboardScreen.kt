package com.studymate.ai.ui.screens.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.studymate.ai.R
import com.studymate.ai.data.local.entity.SubjectEntity
import com.studymate.ai.data.local.entity.TaskEntity
import com.studymate.ai.model.UserProfile
import com.studymate.ai.ui.components.QuickActionCard
import com.studymate.ai.ui.components.SectionHeader
import com.studymate.ai.ui.theme.Amber500
import com.studymate.ai.ui.theme.Indigo500
import com.studymate.ai.ui.theme.StudyMateTheme
import com.studymate.ai.ui.theme.Teal500
import com.studymate.ai.ui.theme.Violet500
import com.studymate.ai.utils.DateUtils
import com.studymate.ai.viewmodel.AppViewModelProvider
import com.studymate.ai.viewmodel.DashboardUiState
import com.studymate.ai.viewmodel.DashboardViewModel
import java.time.LocalDate

/**
 * The home screen: a friendly greeting, streak and goal stats, shortcuts to
 * every feature, today's tasks, and a rotating study tip.
 */
@Composable
fun DashboardScreen(
    onOpenChat: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: DashboardViewModel = viewModel(factory = AppViewModelProvider.factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardScreenContent(
        state = state,
        onOpenChat = onOpenChat,
        onOpenQuiz = onOpenQuiz,
        onOpenPlanner = onOpenPlanner,
        onOpenNotes = onOpenNotes,
        onOpenProfile = onOpenProfile,
        onOpenSettings = onOpenSettings,
        onToggleTask = viewModel::toggleTask,
    )
}

@Composable
fun DashboardScreenContent(
    state: DashboardUiState,
    onOpenChat: () -> Unit,
    onOpenQuiz: () -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
) {
    val profile = state.profile
    val tips = stringArrayResource(R.array.study_tips)
    val tip = tips[LocalDate.now().dayOfYear % tips.size]

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Greeting + profile shortcut
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (profile.firstName.isBlank()) {
                            stringResource(R.string.dashboard_greeting_guest)
                        } else {
                            stringResource(R.string.dashboard_greeting, profile.firstName)
                        },
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.dashboard_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(46.dp)
                        .clickable(onClick = onOpenSettings),
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .size(46.dp)
                        .clickable(onClick = onOpenProfile),
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = stringResource(R.string.cd_profile),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Streak + daily goal
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.large)
                        .background(Brush.linearGradient(listOf(Indigo500, Violet500)))
                        .padding(16.dp),
                ) {
                    Column {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = stringResource(R.string.cd_streak),
                            tint = Color(0xFFFDE68A),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.dashboard_streak_days, profile.streak),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                        )
                        Text(
                            text = stringResource(R.string.dashboard_streak_title),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f),
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    progress = { profile.goalProgress },
                                    modifier = Modifier.size(46.dp),
                                    strokeWidth = 5.dp,
                                    color = Teal500,
                                    trackColor = Teal500.copy(alpha = 0.15f),
                                    strokeCap = StrokeCap.Round,
                                )
                                Text(
                                    text = "${(profile.goalProgress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.dashboard_daily_goal),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = stringResource(
                                        R.string.dashboard_goal_progress,
                                        profile.minutesToday,
                                        profile.dailyGoalMinutes,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (profile.isGoalReached) {
                                stringResource(R.string.dashboard_goal_reached)
                            } else {
                                stringResource(R.string.dashboard_focus_minutes)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (profile.isGoalReached) Teal500
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Quick actions
        item {
            SectionHeader(title = stringResource(R.string.dashboard_quick_actions))
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickActionCard(
                    icon = Icons.Rounded.ChatBubble,
                    title = stringResource(R.string.dashboard_action_chat),
                    description = stringResource(R.string.dashboard_action_chat_desc),
                    accent = Indigo500,
                    onClick = onOpenChat,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 148.dp),
                )
                QuickActionCard(
                    icon = Icons.Rounded.Quiz,
                    title = stringResource(R.string.dashboard_action_quiz),
                    description = stringResource(R.string.dashboard_action_quiz_desc),
                    accent = Amber500,
                    onClick = onOpenQuiz,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 148.dp),
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                QuickActionCard(
                    icon = Icons.Rounded.CalendarMonth,
                    title = stringResource(R.string.dashboard_action_planner),
                    description = stringResource(R.string.dashboard_action_planner_desc),
                    accent = Teal500,
                    onClick = onOpenPlanner,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 148.dp),
                )
                QuickActionCard(
                    icon = Icons.Rounded.Description,
                    title = stringResource(R.string.dashboard_action_notes),
                    description = stringResource(R.string.dashboard_action_notes_desc),
                    accent = Violet500,
                    onClick = onOpenNotes,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 148.dp),
                )
            }
        }

        // Today's tasks
        item {
            SectionHeader(
                title = stringResource(R.string.dashboard_today_tasks),
                actionLabel = stringResource(R.string.dashboard_view_all),
                onAction = onOpenPlanner,
            )
        }
        item {
            if (state.dueTodayTasks.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = stringResource(R.string.dashboard_no_tasks),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Column {
                        state.dueTodayTasks.forEachIndexed { index, task ->
                            DashboardTaskRow(
                                task = task,
                                subject = state.subjectName(task.subjectId),
                                onToggle = { onToggleTask(task) },
                            )
                            if (index < state.dueTodayTasks.lastIndex) {
                                androidx.compose.material3.HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Study tip
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.tertiaryContainer,
            ) {
                Row(Modifier.padding(16.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.dashboard_study_tip_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = tip,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(8.dp)) }
    }
}

/** A compact task row with checkbox, subject, and due date. */
@Composable
private fun DashboardTaskRow(
    task: TaskEntity,
    subject: String?,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = task.isDone,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(checkedColor = Teal500),
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textDecoration = if (task.isDone) TextDecoration.LineThrough else null,
            )
            val dueText = task.dueAt?.let { dueAt ->
                if (DateUtils.isOverdue(dueAt)) {
                    stringResource(R.string.planner_overdue_date, DateUtils.formatDueDate(dueAt))
                } else {
                    stringResource(R.string.planner_due_today)
                }
            } ?: stringResource(R.string.planner_no_due_date)
            Text(
                text = listOfNotNull(subject, dueText).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (task.isDone) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = Teal500,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        when (task.priority) {
                            2 -> MaterialTheme.colorScheme.error
                            0 -> Teal500
                            else -> Amber500
                        }
                    ),
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun DashboardScreenPreview() {
    StudyMateTheme {
        DashboardScreenContent(
            state = DashboardUiState(
                profile = UserProfile(
                    name = "Alex Johnson",
                    dailyGoalMinutes = 60,
                    streak = 5,
                    minutesToday = 45,
                ),
                dueTodayTasks = listOf(
                    TaskEntity(
                        id = 1,
                        title = "Complete Calculus Assignment",
                        subjectId = 1,
                        dueAt = System.currentTimeMillis(),
                        priority = 2,
                        isDone = false,
                    ),
                    TaskEntity(
                        id = 2,
                        title = "Read Chapter 4 Biology",
                        subjectId = 2,
                        dueAt = System.currentTimeMillis(),
                        priority = 1,
                        isDone = true,
                    ),
                ),
                subjects = listOf(
                    SubjectEntity(id = 1, name = "Mathematics", colorArgb = 0xFF4F46E5.toInt()),
                    SubjectEntity(id = 2, name = "Biology", colorArgb = 0xFF10B981.toInt()),
                ),
                isLoading = false,
            ),
            onOpenChat = {},
            onOpenQuiz = {},
            onOpenPlanner = {},
            onOpenNotes = {},
            onOpenProfile = {},
            onOpenSettings = {},
            onToggleTask = {},
        )
    }
}
