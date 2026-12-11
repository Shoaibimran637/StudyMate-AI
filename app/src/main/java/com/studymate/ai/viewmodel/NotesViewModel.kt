package com.studymate.ai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studymate.ai.data.local.entity.NoteEntity
import com.studymate.ai.data.repository.NotesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotesUiState(
    val notes: List<NoteEntity> = emptyList(),
    val query: String = "",
    val hasAnyNotes: Boolean = false,
)

/** Keeps the notes list filtered as the student types in the search field. */
class NotesViewModel(
    private val notesRepository: NotesRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")

    val uiState: StateFlow<NotesUiState> = combine(
        notesRepository.notes,
        query,
    ) { notes, search ->
        val filtered = if (search.isBlank()) {
            notes
        } else {
            notes.filter {
                it.title.contains(search, ignoreCase = true) ||
                    it.content.contains(search, ignoreCase = true)
            }
        }
        NotesUiState(
            notes = filtered,
            query = search,
            hasAnyNotes = notes.isNotEmpty(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NotesUiState(),
    )

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun deleteNote(note: NoteEntity) {
        viewModelScope.launch {
            notesRepository.deleteNote(note)
        }
    }
}
