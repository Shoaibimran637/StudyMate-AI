package com.studymate.ai.ui.screens.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.studymate.ai.BuildConfig
import com.studymate.ai.R
import com.studymate.ai.ui.components.StatTile
import com.studymate.ai.ui.components.StudyMateTopBar
import com.studymate.ai.ui.theme.Amber500
import com.studymate.ai.ui.theme.Indigo500
import com.studymate.ai.ui.theme.StudyMateTheme
import com.studymate.ai.ui.theme.Teal500
import com.studymate.ai.ui.theme.Violet500
import com.studymate.ai.utils.AppConstants
import com.studymate.ai.utils.openUrl
import com.studymate.ai.viewmodel.AppViewModelProvider
import com.studymate.ai.viewmodel.ProfileUiState
import com.studymate.ai.viewmodel.ProfileViewModel
import kotlin.math.roundToInt

/**
 * Shows the learner's identity and goals, their accumulated focus statistics,
 * and whether the free AI key has been configured.
 */
@Composable
fun ProfileScreen(
    onBack: () -> Unit,
    viewModel: ProfileViewModel = viewModel(factory = AppViewModelProvider.factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.saved.collect {
            snackbarHostState.showSnackbar(context.getString(R.string.profile_saved))
        }
    }

    ProfileScreenContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onNameChange = viewModel::onNameChange,
        onGoalChange = viewModel::onGoalChange,
        onSave = viewModel::save,
    )
}

@Composable
fun ProfileScreenContent(
    state: ProfileUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onGoalChange: (Int) -> Unit,
    onSave: () -> Unit,
) {
    val context = LocalContext.current

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            StudyMateTopBar(
                title = stringResource(R.string.profile_title),
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Avatar with initial
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .background(
                            brush = Brush.linearGradient(listOf(Indigo500, Violet500)),
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    val initial = state.nameDraft.trim().take(1).uppercase()
                    Text(
                        text = initial.ifBlank { "S" },
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = state.profile.name.ifBlank { stringResource(R.string.profile_default_name) },
                    style = MaterialTheme.typography.titleLarge,
                )
            }

            OutlinedTextField(
                value = state.nameDraft,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.profile_name_label)) },
                singleLine = true,
                isError = state.nameError,
                supportingText = {
                    if (state.nameError) {
                        Text(stringResource(R.string.onboarding_name_required))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.profile_goal_label),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = stringResource(R.string.profile_goal_minutes, state.goalDraft),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Slider(
                value = state.goalDraft.toFloat(),
                onValueChange = { onGoalChange(it.roundToInt()) },
                valueRange = 15f..240f,
                steps = 14,
            )
            Text(
                text = stringResource(R.string.profile_goal_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(
                onClick = onSave,
                enabled = !state.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Text(stringResource(R.string.action_save))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    value = state.profile.streak.toString(),
                    label = stringResource(R.string.profile_streak),
                    icon = Icons.Rounded.LocalFireDepartment,
                    accent = Amber500,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    value = stringResource(R.string.profile_minutes, state.profile.totalMinutes),
                    label = stringResource(R.string.profile_total_minutes),
                    icon = Icons.Rounded.Timer,
                    accent = Indigo500,
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    value = state.profile.sessionsCompleted.toString(),
                    label = stringResource(R.string.profile_sessions),
                    icon = Icons.Rounded.Schedule,
                    accent = Teal500,
                    modifier = Modifier.weight(1f),
                )
            }

            // AI API key status
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (state.isAiConfigured) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    },
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = if (state.isAiConfigured) {
                            Icons.Rounded.CheckCircle
                        } else {
                            Icons.Rounded.Key
                        },
                        contentDescription = null,
                        tint = if (state.isAiConfigured) Teal500 else Amber500,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.profile_api_key_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(
                                if (state.isAiConfigured) {
                                    R.string.profile_api_key_connected
                                } else {
                                    R.string.profile_api_key_missing
                                }
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (!state.isAiConfigured) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.profile_api_key_help),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            TextButton(
                                onClick = { openUrl(context, AppConstants.AI_KEY_URL) },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    horizontal = 0.dp,
                                    vertical = 4.dp,
                                ),
                            ) {
                                Text(stringResource(R.string.profile_get_key))
                            }
                        }
                    }
                }
            }

            // About
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.profile_about),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.profile_about_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.profile_version, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun ProfileScreenPreview() {
    StudyMateTheme {
        ProfileScreenContent(
            state = ProfileUiState(
                nameDraft = "Alex Johnson",
                goalDraft = 60,
                isAiConfigured = true,
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onNameChange = {},
            onGoalChange = {},
            onSave = {},
        )
    }
}
