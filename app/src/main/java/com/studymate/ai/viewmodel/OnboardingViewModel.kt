package com.studymate.ai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studymate.ai.data.repository.ProfileRepository
import com.studymate.ai.utils.AppConstants
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val name: String = "",
    val goalMinutes: Int = AppConstants.DEFAULT_DAILY_GOAL,
    val isSaving: Boolean = false,
    val nameError: Boolean = false,
    val finished: Boolean = false,
)

/** Saves the onboarding answers into DataStore, then signals navigation. */
class OnboardingViewModel(
    private val profileRepository: ProfileRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value.take(40), nameError = false) }
    }

    fun onGoalChange(minutes: Int) {
        _uiState.update { it.copy(goalMinutes = minutes) }
    }

    fun finish() {
        val current = _uiState.value
        if (current.name.isBlank()) {
            _uiState.update { it.copy(nameError = true) }
            return
        }
        if (current.isSaving) return

        _uiState.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            profileRepository.completeOnboarding(
                name = current.name,
                dailyGoalMinutes = current.goalMinutes,
            )
            _uiState.update { it.copy(isSaving = false, finished = true) }
        }
    }
}
