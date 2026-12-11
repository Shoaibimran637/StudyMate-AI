package com.studymate.ai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studymate.ai.data.remote.AiService
import com.studymate.ai.data.repository.ProfileRepository
import com.studymate.ai.model.UserProfile
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val profile: UserProfile = UserProfile(),
    val nameDraft: String = "",
    val goalDraft: Int = 60,
    val isAiConfigured: Boolean = false,
    val nameError: Boolean = false,
    val isSaving: Boolean = false,
)

/** Edits the learner name and daily goal and exposes AI key status. */
class ProfileViewModel(
    private val profileRepository: ProfileRepository,
    aiService: AiService,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ProfileUiState(isAiConfigured = aiService.isConfigured)
    )
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _saved = Channel<Unit>(Channel.BUFFERED)
    val saved = _saved.receiveAsFlow()

    private var hasLoadedOnce = false

    init {
        viewModelScope.launch {
            profileRepository.profile.collect { profile ->
                _uiState.update { state ->
                    state.copy(
                        profile = profile,
                        nameDraft = if (hasLoadedOnce) state.nameDraft else profile.name,
                        goalDraft = if (hasLoadedOnce) state.goalDraft else profile.dailyGoalMinutes,
                    )
                }
                hasLoadedOnce = true
            }
        }
        viewModelScope.launch { profileRepository.refreshDailyState() }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(nameDraft = value.take(40), nameError = false) }
    }

    fun onGoalChange(minutes: Int) {
        _uiState.update { it.copy(goalDraft = minutes) }
    }

    fun save() {
        val state = _uiState.value
        if (state.nameDraft.isBlank()) {
            _uiState.update { it.copy(nameError = true) }
            return
        }
        if (state.isSaving) return
        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            profileRepository.updateName(state.nameDraft)
            profileRepository.updateDailyGoal(state.goalDraft)
            _uiState.update { it.copy(isSaving = false) }
            _saved.send(Unit)
        }
    }
}
