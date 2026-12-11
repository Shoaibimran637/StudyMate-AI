package com.studymate.ai.ui.screens.notes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.studymate.ai.R
import com.studymate.ai.ui.components.AiFailureDialog
import com.studymate.ai.ui.components.StudyMateTopBar
import com.studymate.ai.ui.theme.StudyMateTheme
import com.studymate.ai.viewmodel.AppViewModelProvider
import com.studymate.ai.viewmodel.EditorEvent
import com.studymate.ai.viewmodel.NoteEditorUiState
import com.studymate.ai.viewmodel.NoteEditorViewModel

/**
 * Full-screen note editor. New notes are created when the user first saves.
 * "Summarize with AI" opens a sheet with the summary and an option to append it.
 */
@Composable
fun NoteEditorScreen(
    noteId: Long,
    onBack: () -> Unit,
    viewModel: NoteEditorViewModel = viewModel(
        key = "note_editor_$noteId",
        factory = AppViewModelProvider.noteEditorFactory(noteId),
    ),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                EditorEvent.Saved -> snackbarHostState.showSnackbar(
                    context.getString(R.string.notes_saved),
                )

                EditorEvent.SummaryAdded -> snackbarHostState.showSnackbar(
                    context.getString(R.string.notes_summary_added),
                )

                EditorEvent.Deleted -> onBack()
            }
        }
    }

    NoteEditorScreenContent(
        state = state,
        onBack = onBack,
        onTitleChange = viewModel::onTitleChange,
        onContentChange = viewModel::onContentChange,
        onSave = viewModel::save,
        onSummarize = viewModel::summarize,
        onAppendSummary = { heading -> viewModel.appendSummaryToNote(heading) },
        onDismissSummary = viewModel::dismissSummary,
        onDeleteNote = viewModel::deleteNote,
        onDismissFailure = viewModel::dismissFailure,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreenContent(
    state: NoteEditorUiState,
    onBack: () -> Unit,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onSave: () -> Unit,
    onSummarize: () -> Unit,
    onAppendSummary: (String) -> Unit,
    onDismissSummary: () -> Unit,
    onDeleteNote: () -> Unit,
    onDismissFailure: () -> Unit,
) {
    val summarySheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val summaryHeading = stringResource(R.string.notes_ai_summary_heading)

    var showDiscardDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    // Intercept system back when there are unsaved edits.
    BackHandler(enabled = state.hasChanges) { showDiscardDialog = true }

    Scaffold(
        modifier = Modifier.imePadding(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            StudyMateTopBar(
                title = stringResource(
                    if (state.noteId == 0L) R.string.notes_new else R.string.notes_edit
                ),
                onBack = {
                    if (state.hasChanges) showDiscardDialog = true else onBack()
                },
                actions = {
                    if (state.noteId != 0L) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.action_delete),
                            )
                        }
                    }
                    TextButton(
                        onClick = onSave,
                        enabled = !state.isSaving,
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                },
            )
        },
    ) { padding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                OutlinedTextField(
                    value = state.title,
                    onValueChange = onTitleChange,
                    placeholder = { Text(stringResource(R.string.notes_editor_title_hint)) },
                    singleLine = true,
                    isError = state.titleError,
                    supportingText = {
                        if (state.titleError) {
                            Text(stringResource(R.string.notes_title_required))
                        }
                    },
                    textStyle = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.content,
                    onValueChange = onContentChange,
                    placeholder = { Text(stringResource(R.string.notes_editor_content_hint)) },
                    isError = state.emptyContentError,
                    supportingText = {
                        if (state.emptyContentError) {
                            Text(stringResource(R.string.notes_empty_error))
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onSummarize,
                    enabled = !state.isSummarizing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    if (state.isSummarizing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.notes_summarizing))
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.notes_summarize))
                    }
                }
            }
        }
    }

    // Summary bottom sheet
    val summary = state.summary
    if (summary != null) {
        ModalBottomSheet(
            onDismissRequest = onDismissSummary,
            sheetState = summarySheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.notes_summary_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = { onAppendSummary(summaryHeading) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text(stringResource(R.string.notes_insert_summary))
                }
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = onDismissSummary,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.action_close))
                }
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(stringResource(R.string.notes_discard_title)) },
            text = { Text(stringResource(R.string.notes_discard_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onBack()
                }) {
                    Text(stringResource(R.string.action_discard))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.notes_delete_title)) },
            text = { Text(stringResource(R.string.notes_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDeleteNote()
                }) {
                    Text(stringResource(R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    AiFailureDialog(
        failure = state.failure,
        onDismiss = onDismissFailure,
        onRetry = onSummarize,
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun NoteEditorScreenPreview() {
    StudyMateTheme {
        NoteEditorScreenContent(
            state = NoteEditorUiState(
                noteId = 1L,
                title = "Biology Lecture Notes",
                content = "Photosynthesis converts light energy into chemical energy.",
                isLoading = false,
            ),
            onBack = {},
            onTitleChange = {},
            onContentChange = {},
            onSave = {},
            onSummarize = {},
            onAppendSummary = {},
            onDismissSummary = {},
            onDeleteNote = {},
            onDismissFailure = {},
        )
    }
}
