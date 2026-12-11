package com.studymate.ai.ui.screens.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.studymate.ai.BuildConfig
import com.studymate.ai.R
import com.studymate.ai.data.repository.SettingsRepository
import com.studymate.ai.model.AccentPalette
import com.studymate.ai.model.AiResponseStyle
import com.studymate.ai.model.AppSettings
import com.studymate.ai.model.DifficultyLevel
import com.studymate.ai.model.FontSizeOption
import com.studymate.ai.model.ThemeMode
import com.studymate.ai.notifications.ReminderScheduler
import com.studymate.ai.ui.components.StudyMateTopBar
import com.studymate.ai.ui.theme.AccentColors
import com.studymate.ai.ui.theme.accentColors
import com.studymate.ai.utils.AppConstants
import com.studymate.ai.utils.openUrl
import com.studymate.ai.utils.shareText
import com.studymate.ai.viewmodel.AppViewModelProvider
import com.studymate.ai.viewmodel.SettingsViewModel
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.roundToInt

/** Which modal is showing. Kept in the screen because it is transient UI state. */
private enum class SettingsDialog { ABOUT, TERMS, HELP, TIME, RESET, DELETE }

/**
 * The Settings screen. Every control writes to [SettingsViewModel] and nothing
 * here keeps a copy of a preference, so what you see is always what DataStore
 * holds. Theme, accent and text size repaint the whole app because the root
 * NavHost collects the same flow.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenProfile: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = AppViewModelProvider.factory),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var dialog by remember { mutableStateOf<SettingsDialog?>(null) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { messageRes ->
            snackbarHostState.showSnackbar(context.getString(messageRes))
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        // Only keep reminders on when Android actually allows notifications.
        if (granted) viewModel.setRemindersEnabled(true)
    }

    val notificationsAllowed = ReminderScheduler.canPostNotifications(context)

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            StudyMateTopBar(
                title = stringResource(R.string.settings_title),
                subtitle = stringResource(R.string.settings_subtitle),
                onBack = onBack,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                AppearanceSection(
                    settings = settings,
                    onThemeMode = viewModel::setThemeMode,
                    onAccent = viewModel::setAccent,
                    onFontSize = viewModel::setFontSize,
                )
            }

            item {
                StudySection(
                    settings = settings,
                    subjects = subjects.map { it.name },
                    onToggleSubject = viewModel::togglePreferredSubject,
                    onDifficulty = viewModel::setDifficulty,
                    onQuestionCount = viewModel::setDefaultQuestionCount,
                )
            }

            item {
                NotificationsSection(
                    settings = settings,
                    notificationsAllowed = notificationsAllowed,
                    onEnabledChange = { enabled ->
                        if (enabled && !notificationsAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.setRemindersEnabled(enabled)
                        }
                    },
                    onStudyChange = viewModel::setStudyReminders,
                    onQuizChange = viewModel::setQuizReminders,
                    onTipsChange = viewModel::setDailyLearningTips,
                    onPickTime = { dialog = SettingsDialog.TIME },
                )
            }

            item {
                AiSection(
                    settings = settings,
                    onExplainAnswers = viewModel::setExplainAnswers,
                    onStyle = viewModel::setAiResponseStyle,
                )
            }

            item {
                AboutSection(
                    onOpenDialog = { dialog = it },
                    onPrivacy = { openUrl(context, AppConstants.PRIVACY_URL) },
                    onFeedback = {
                        shareText(
                            context = context,
                            subject = context.getString(R.string.settings_feedback_subject),
                            text = context.getString(R.string.settings_feedback_body),
                        )
                    },
                )
            }

            item {
                DataSection(
                    onOpenProfile = onOpenProfile,
                    onClearCache = viewModel::clearCache,
                    onReset = { dialog = SettingsDialog.RESET },
                    onDeleteData = { dialog = SettingsDialog.DELETE },
                )
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    when (dialog) {
        SettingsDialog.ABOUT -> InfoDialog(
            title = stringResource(R.string.settings_about),
            body = stringResource(R.string.profile_about_body) + "\n\n" +
                stringResource(R.string.settings_open_source) + "\n\n" +
                stringResource(R.string.settings_version) + ": " + BuildConfig.VERSION_NAME,
            onDismiss = { dialog = null },
        )

        SettingsDialog.TERMS -> InfoDialog(
            title = stringResource(R.string.settings_terms),
            body = stringResource(R.string.settings_terms_body),
            onDismiss = { dialog = null },
        )

        SettingsDialog.HELP -> InfoDialog(
            title = stringResource(R.string.settings_help),
            body = stringResource(R.string.settings_help_body),
            onDismiss = { dialog = null },
        )

        SettingsDialog.TIME -> TimeDialog(
            hour = settings.reminderHour,
            minute = settings.reminderMinute,
            onConfirm = { hour, minute ->
                viewModel.setReminderTime(hour, minute)
                dialog = null
            },
            onDismiss = { dialog = null },
        )

        SettingsDialog.RESET -> ConfirmDialog(
            title = stringResource(R.string.settings_reset_title),
            body = stringResource(R.string.settings_reset_confirm_body),
            confirmLabel = stringResource(R.string.settings_reset_preferences),
            onConfirm = {
                viewModel.resetPreferences()
                dialog = null
            },
            onDismiss = { dialog = null },
        )

        SettingsDialog.DELETE -> ConfirmDialog(
            title = stringResource(R.string.settings_delete_title),
            body = stringResource(R.string.settings_delete_confirm_body),
            confirmLabel = stringResource(R.string.action_delete),
            onConfirm = {
                viewModel.deleteAllData()
                dialog = null
            },
            onDismiss = { dialog = null },
        )

        null -> Unit
    }
}

// ---------------------------------------------------------------------------
// Sections
// ---------------------------------------------------------------------------

@Composable
private fun AppearanceSection(
    settings: AppSettings,
    onThemeMode: (ThemeMode) -> Unit,
    onAccent: (AccentPalette) -> Unit,
    onFontSize: (FontSizeOption) -> Unit,
) {
    SettingsCard(
        icon = Icons.Rounded.Palette,
        title = stringResource(R.string.settings_section_appearance),
    ) {
        Text(
            text = stringResource(R.string.settings_theme),
            style = MaterialTheme.typography.labelLarge,
        )
        ChipRow {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = settings.themeMode == mode,
                    onClick = { onThemeMode(mode) },
                    label = { Text(mode.label()) },
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.settings_accent),
            style = MaterialTheme.typography.labelLarge,
        )
        AccentRow(selected = settings.accent, onAccent = onAccent)

        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.settings_font_size),
            style = MaterialTheme.typography.labelLarge,
        )
        ChipRow {
            FontSizeOption.entries.forEach { option ->
                FilterChip(
                    selected = settings.fontSize == option,
                    onClick = { onFontSize(option) },
                    label = { Text(option.label()) },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccentRow(selected: AccentPalette, onAccent: (AccentPalette) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AccentPalette.entries.forEach { palette ->
            val colors: AccentColors = accentColors(palette)
            val isSelected = palette == selected
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.lightPrimary)
                    .border(
                        width = if (isSelected) 3.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape,
                    )
                    .clickable { onAccent(palette) },
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = colors.lightOnPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudySection(
    settings: AppSettings,
    subjects: List<String>,
    onToggleSubject: (String) -> Unit,
    onDifficulty: (DifficultyLevel) -> Unit,
    onQuestionCount: (Int) -> Unit,
) {
    SettingsCard(
        icon = Icons.Rounded.School,
        title = stringResource(R.string.settings_section_study),
    ) {
        Text(
            text = stringResource(R.string.settings_preferred_subjects),
            style = MaterialTheme.typography.labelLarge,
        )
        if (subjects.isEmpty()) {
            Text(
                text = stringResource(R.string.settings_no_subjects),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                subjects.forEach { name ->
                    FilterChip(
                        selected = name in settings.preferredSubjects,
                        onClick = { onToggleSubject(name) },
                        label = { Text(name) },
                    )
                }
            }
        }
        Text(
            text = stringResource(R.string.settings_preferred_subjects_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
        )

        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.settings_difficulty),
            style = MaterialTheme.typography.labelLarge,
        )
        ChipRow {
            DifficultyLevel.entries.forEach { level ->
                FilterChip(
                    selected = settings.difficulty == level,
                    onClick = { onDifficulty(level) },
                    label = { Text(level.label()) },
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.settings_default_questions),
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = stringResource(
                    R.string.settings_default_questions_value,
                    settings.defaultQuestionCount,
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = settings.defaultQuestionCount.toFloat(),
            onValueChange = { onQuestionCount(it.roundToInt()) },
            valueRange = SettingsRepository.MIN_QUESTIONS.toFloat()..SettingsRepository.MAX_QUESTIONS.toFloat(),
            steps = SettingsRepository.MAX_QUESTIONS - SettingsRepository.MIN_QUESTIONS - 1,
        )
    }
}

@Composable
private fun NotificationsSection(
    settings: AppSettings,
    notificationsAllowed: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onStudyChange: (Boolean) -> Unit,
    onQuizChange: (Boolean) -> Unit,
    onTipsChange: (Boolean) -> Unit,
    onPickTime: () -> Unit,
) {
    SettingsCard(
        icon = Icons.Rounded.NotificationsActive,
        title = stringResource(R.string.settings_section_notifications),
    ) {
        SettingSwitchRow(
            title = stringResource(R.string.settings_reminders_enabled),
            description = stringResource(R.string.settings_reminders_enabled_desc),
            checked = settings.remindersEnabled,
            onCheckedChange = onEnabledChange,
        )

        if (settings.remindersEnabled && !notificationsAllowed) {
            Text(
                text = stringResource(R.string.settings_notifications_blocked),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        }

        if (settings.remindersEnabled) {
            SettingsActionRow(
                title = stringResource(R.string.settings_reminder_time),
                value = formatTime(settings.reminderHour, settings.reminderMinute),
                onClick = onPickTime,
            )
            SettingSwitchRow(
                title = stringResource(R.string.settings_study_reminders),
                description = null,
                checked = settings.studyReminders,
                onCheckedChange = onStudyChange,
            )
            SettingSwitchRow(
                title = stringResource(R.string.settings_quiz_reminders),
                description = null,
                checked = settings.quizReminders,
                onCheckedChange = onQuizChange,
            )
            SettingSwitchRow(
                title = stringResource(R.string.settings_daily_tips),
                description = null,
                checked = settings.dailyLearningTips,
                onCheckedChange = onTipsChange,
            )
        }
    }
}

@Composable
private fun AiSection(
    settings: AppSettings,
    onExplainAnswers: (Boolean) -> Unit,
    onStyle: (AiResponseStyle) -> Unit,
) {
    SettingsCard(
        icon = Icons.Rounded.SmartToy,
        title = stringResource(R.string.settings_section_ai),
    ) {
        SettingSwitchRow(
            title = stringResource(R.string.settings_explain_answers),
            description = stringResource(R.string.settings_explain_answers_desc),
            checked = settings.explainAnswers,
            onCheckedChange = onExplainAnswers,
        )

        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.settings_response_style),
            style = MaterialTheme.typography.labelLarge,
        )
        ChipRow {
            AiResponseStyle.entries.forEach { style ->
                FilterChip(
                    selected = settings.aiResponseStyle == style,
                    onClick = { onStyle(style) },
                    label = { Text(style.label()) },
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.settings_active_model),
            style = MaterialTheme.typography.labelLarge,
        )
        Text(
            text = AppConstants.AI_MODEL,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 2.dp),
        )
        Text(
            text = stringResource(R.string.settings_active_model_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AboutSection(
    onOpenDialog: (SettingsDialog) -> Unit,
    onPrivacy: () -> Unit,
    onFeedback: () -> Unit,
) {
    SettingsCard(
        icon = Icons.Rounded.Info,
        title = stringResource(R.string.settings_section_about),
    ) {
        SettingsActionRow(
            title = stringResource(R.string.settings_about),
            value = null,
            onClick = { onOpenDialog(SettingsDialog.ABOUT) },
        )
        SettingsActionRow(
            title = stringResource(R.string.settings_version),
            value = BuildConfig.VERSION_NAME,
            onClick = { onOpenDialog(SettingsDialog.ABOUT) },
        )
        SettingsActionRow(
            title = stringResource(R.string.settings_privacy),
            value = null,
            onClick = onPrivacy,
        )
        SettingsActionRow(
            title = stringResource(R.string.settings_terms),
            value = null,
            onClick = { onOpenDialog(SettingsDialog.TERMS) },
        )
        SettingsActionRow(
            title = stringResource(R.string.settings_help),
            value = null,
            onClick = { onOpenDialog(SettingsDialog.HELP) },
        )
        SettingsActionRow(
            title = stringResource(R.string.settings_feedback),
            value = null,
            icon = Icons.Rounded.Share,
            onClick = onFeedback,
        )
    }
}

@Composable
private fun DataSection(
    onOpenProfile: () -> Unit,
    onClearCache: () -> Unit,
    onReset: () -> Unit,
    onDeleteData: () -> Unit,
) {
    SettingsCard(
        icon = Icons.Rounded.Storage,
        title = stringResource(R.string.settings_section_data),
    ) {
        SettingsActionRow(
            title = stringResource(R.string.settings_profile),
            value = stringResource(R.string.settings_profile_desc),
            icon = Icons.Rounded.Person,
            onClick = onOpenProfile,
        )
        SettingsActionRow(
            title = stringResource(R.string.settings_clear_cache),
            value = stringResource(R.string.settings_clear_cache_desc),
            onClick = onClearCache,
        )
        SettingsActionRow(
            title = stringResource(R.string.settings_reset_preferences),
            value = stringResource(R.string.settings_reset_preferences_desc),
            icon = Icons.Rounded.RestartAlt,
            onClick = onReset,
        )
        SettingsActionRow(
            title = stringResource(R.string.settings_delete_data),
            value = stringResource(R.string.settings_delete_data_desc),
            icon = Icons.Rounded.DeleteForever,
            tint = MaterialTheme.colorScheme.error,
            onClick = onDeleteData,
        )
    }
}

// ---------------------------------------------------------------------------
// Small building blocks
// ---------------------------------------------------------------------------

@Composable
private fun SettingsCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(text = title, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content()
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    description: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (description != null) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    value: String?,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            if (value != null) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun InfoDialog(title: String, body: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        },
    )
}

@Composable
private fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun TimeDialog(
    hour: Int,
    minute: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedHour by remember { mutableStateOf(hour) }
    var selectedMinute by remember { mutableStateOf(minute) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_pick_time)) },
        text = {
            Column {
                Text(
                    text = formatTime(selectedHour, selectedMinute),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.settings_hour),
                    style = MaterialTheme.typography.labelMedium,
                )
                Slider(
                    value = selectedHour.toFloat(),
                    onValueChange = { selectedHour = it.roundToInt() },
                    valueRange = 0f..23f,
                    steps = 22,
                )
                Text(
                    text = stringResource(R.string.settings_minute),
                    style = MaterialTheme.typography.labelMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 15, 30, 45).forEach { option ->
                        FilterChip(
                            selected = selectedMinute == option,
                            onClick = { selectedMinute = option },
                            label = { Text("%02d".format(option)) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedHour, selectedMinute) }) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

// ---------------------------------------------------------------------------
// Labels and formatting
// ---------------------------------------------------------------------------

@Composable
private fun ThemeMode.label(): String = stringResource(
    when (this) {
        ThemeMode.SYSTEM -> R.string.settings_theme_system
        ThemeMode.LIGHT -> R.string.settings_theme_light
        ThemeMode.DARK -> R.string.settings_theme_dark
    }
)

@Composable
private fun FontSizeOption.label(): String = stringResource(
    when (this) {
        FontSizeOption.SMALL -> R.string.settings_font_small
        FontSizeOption.DEFAULT -> R.string.settings_font_default
        FontSizeOption.LARGE -> R.string.settings_font_large
    }
)

@Composable
private fun DifficultyLevel.label(): String = stringResource(
    when (this) {
        DifficultyLevel.EASY -> R.string.settings_difficulty_easy
        DifficultyLevel.BALANCED -> R.string.settings_difficulty_balanced
        DifficultyLevel.HARD -> R.string.settings_difficulty_hard
    }
)

@Composable
private fun AiResponseStyle.label(): String = stringResource(
    when (this) {
        AiResponseStyle.CONCISE -> R.string.settings_style_concise
        AiResponseStyle.BALANCED -> R.string.settings_style_balanced
        AiResponseStyle.DETAILED -> R.string.settings_style_detailed
    }
)

/** Formats 19:00 as "7:00 PM" in the device locale. */
private fun formatTime(hour: Int, minute: Int): String =
    LocalTime.of(hour, minute).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))

@androidx.compose.ui.tooling.preview.Preview(showBackground = true, showSystemUi = true)
@Composable
fun SettingsScreenPreview() {
    com.studymate.ai.ui.theme.StudyMateTheme {
        SettingsCard(
            title = "Appearance",
            icon = Icons.Rounded.Palette,
        ) {
            SettingsActionRow(
                title = "Theme",
                value = "System default",
                onClick = {},
            )
        }
    }
}
