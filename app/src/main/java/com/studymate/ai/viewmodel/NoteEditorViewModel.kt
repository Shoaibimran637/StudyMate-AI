package com.studymate.ai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studymate.ai.data.remote.AiService
import com.studymate.ai.data.repository.NotesRepository
import com.studymate.ai.model.AiFailure
import com.studymate.ai.model.toAiFailure
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface EditorEvent {
    data object Saved : EditorEvent
    data object SummaryAdded : EditorEvent
    data object Deleted : EditorEvent
}

data class NoteEditorUiState(
    val noteId: Long = 0,
    val title: String = "",
    val content: String = "",
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isSummarizing: Boolean = false,
    val summary: String? = null,
    val failure: AiFailure? = null,
    val titleError: Boolean = false,
    val emptyContentError: Boolean = false,
    val hasChanges: Boolean = false,
)

/**
 * Loads one note, saves changes, and asks the AI service for a summary.
 * [noteId] of 0 means a brand-new note.
 */
class NoteEditorViewModel(
    private val noteId: Long,
    private val notesRepository: NotesRepository,
    private val aiService: AiService,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NoteEditorUiState(noteId = noteId))
    val uiState: StateFlow<NoteEditorUiState> = _uiState.asStateFlow()

    private val _events = Channel<EditorEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        if (noteId == 0L) {
            _uiState.update { it.copy(isLoading = false) }
        } else {
            viewModelScope.launch {
                val note = notesRepository.getNote(noteId)
                _uiState.update {
                    it.copy(
                        title = note?.title.orEmpty(),
                        content = note?.content.orEmpty(),
                        isLoading = false,
                    )
                }
            }
        }
    }

    fun onTitleChange(value: String) {
        _uiState.update { it.copy(title = value, titleError = false, hasChanges = true) }
    }

    fun onContentChange(value: String) {
        _uiState.update { it.copy(content = value, emptyContentError = false, hasChanges = true) }
    }

    /** Saves and returns through [events] so the UI can show a confirmation. */
    fun save(showEvent: Boolean = true) {
        val state = _uiState.value
        if (state.isSaving) return
        if (state.title.isBlank()) {
            _uiState.update { it.copy(titleError = true) }
            return
        }
        _uiState.update { it.copy(isSaving = true) }

        viewModelScope.launch {
            val newId = notesRepository.saveNote(
                noteId = state.noteId,
                title = state.title,
                content = state.content,
            )
            _uiState.update {
                it.copy(
                    noteId = if (it.noteId == 0L) newId else it.noteId,
                    isSaving = false,
                    hasChanges = false,
                )
            }
            if (showEvent) _events.send(EditorEvent.Saved)
        }
    }

    /** Calls the AI service and shows the result in a bottom sheet. */
    fun summarize() {
        val state = _uiState.value
        if (state.isSummarizing) return
        if (state.content.isBlank()) {
            _uiState.update { it.copy(emptyContentError = true) }
            return
        }

        _uiState.update { it.copy(isSummarizing = true, failure = null) }
        viewModelScope.launch {
            try {
                val summary = aiService.summarize(state.content)
                _uiState.update { it.copy(isSummarizing = false, summary = summary) }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(isSummarizing = false, failure = error.toAiFailure())
                }
            }
        }
    }

    /**
     * Appends the AI summary to the note body and marks the note dirty.
     * [heading] is supplied by the UI so the inserted text is localized.
     */
    fun appendSummaryToNote(heading: String) {
        val summary = _uiState.value.summary ?: return
        _uiState.update { state ->
            state.copy(
                content = buildString {
                    append(state.content.trimEnd())
                    if (state.content.isNotBlank()) append("\n\n")
                    append(heading)
                    append('\n')
                    append(summary)
                },
                summary = null,
                hasChanges = true,
            )
        }
        viewModelScope.launch {
            _events.send(EditorEvent.SummaryAdded)
        }
    }

    fun dismissSummary() {
        _uiState.update { it.copy(summary = null) }
    }

    /** Deletes the saved note and lets the screen navigate back. */
    fun deleteNote() {
        val id = _uiState.value.noteId
        if (id == 0L) return
        viewModelScope.launch {
            notesRepository.deleteNote(id)
            _events.send(EditorEvent.Deleted)
        }
    }

    fun dismissFailure() {
        _uiState.update { it.copy(failure = null) }
    }
}
