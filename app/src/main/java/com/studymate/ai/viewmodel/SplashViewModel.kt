package com.studymate.ai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studymate.ai.data.repository.ProfileRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class SplashUiState(
    val ready: Boolean = false,
    val onboardingComplete: Boolean = false,
)

/**
 * Splash logic: read onboarding status once, but keep the logo on screen for at
 * least 1.4 seconds so the launch does not feel like a flash.
 */
class SplashViewModel(private val profileRepository: ProfileRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(SplashUiState())
    val uiState: StateFlow<SplashUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val startedAt = System.currentTimeMillis()
            val profile = profileRepository.profile.first()
            val elapsed = System.currentTimeMillis() - startedAt
            if (elapsed < MIN_SPLASH_MILLIS) delay(MIN_SPLASH_MILLIS - elapsed)
            _uiState.value = SplashUiState(
                ready = true,
                onboardingComplete = profile.onboardingComplete,
            )
        }
    }

    private companion object {
        const val MIN_SPLASH_MILLIS = 1_400L
    }
}
