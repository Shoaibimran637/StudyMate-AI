package com.studymate.ai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studymate.ai.data.remote.AiService
import com.studymate.ai.data.repository.SettingsRepository
import com.studymate.ai.model.AiFailure
import com.studymate.ai.model.DifficultyLevel
import com.studymate.ai.model.Flashcard
import com.studymate.ai.model.QuizQuestion
import com.studymate.ai.model.toAiFailure
import com.studymate.ai.utils.AppConstants
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class StudyMode { QUIZ, FLASHCARDS }

data class QuizUiState(
    val mode: StudyMode = StudyMode.QUIZ,
    val topic: String = "",
    val notes: String = "",
    val count: Int = 5,
    val isGenerating: Boolean = false,
    val generatedCount: Int = 0,
    val questions: List<QuizQuestion> = emptyList(),
    val flashcards: List<Flashcard> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAnswers: Map<Int, Int> = emptyMap(),
    val isFinished: Boolean = false,
    val emptyInputError: Boolean = false,
    val failure: AiFailure? = null,
    val isConfigured: Boolean = false,
) {
    val hasQuiz: Boolean get() = questions.isNotEmpty()
    val hasFlashcards: Boolean get() = flashcards.isNotEmpty()
    val currentQuestion: QuizQuestion? get() = questions.getOrNull(currentIndex)
    val currentFlashcard: Flashcard? get() = flashcards.getOrNull(currentIndex)
    val currentAnswer: Int? get() = selectedAnswers[currentIndex]
    val score: Int
        get() = selectedAnswers.count { (index, answer) ->
            questions.getOrNull(index)?.correctIndex == answer
        }
}

/**
 * Generates study material with the AI service and tracks answers in memory.
 * A correct score is only counted when every question has been answered.
 *
 * Settings supply the starting question count, the topic hint from preferred
 * subjects, and the difficulty/explanation flags sent with each request.
 */
class QuizViewModel(
    private val aiService: AiService,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        QuizUiState(
            isConfigured = aiService.isConfigured,
            count = DEFAULT_COUNT,
        )
    )
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private var difficulty: DifficultyLevel = DifficultyLevel.BALANCED
    private var explainAnswers: Boolean = true

    init {
        // Starting values come from Settings once; after that the screen owns them.
        viewModelScope.launch {
            val settings = settingsRepository.settings.first()
            difficulty = settings.difficulty
            explainAnswers = settings.explainAnswers
            _uiState.update { state ->
                state.copy(
                    count = settings.defaultQuestionCount.coerceIn(MIN_COUNT, MAX_COUNT),
                    topic = state.topic.ifBlank { settings.preferredSubjects.firstOrNull().orEmpty() },
                )
            }
        }
        // Later edits (difficulty, explanations) apply to the next generation.
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                difficulty = settings.difficulty
                explainAnswers = settings.explainAnswers
            }
        }
    }

    fun onModeChange(mode: StudyMode) {
        if (mode == _uiState.value.mode) return
        _uiState.update {
            it.copy(
                mode = mode,
                questions = emptyList(),
                flashcards = emptyList(),
                currentIndex = 0,
                selectedAnswers = emptyMap(),
                isFinished = false,
                failure = null,
                emptyInputError = false,
            )
        }
    }

    fun onTopicChange(value: String) {
        _uiState.update { it.copy(topic = value, emptyInputError = false) }
    }

    fun onNotesChange(value: String) {
        _uiState.update { it.copy(notes = value, emptyInputError = false) }
    }

    fun onCountChange(value: Int) {
        _uiState.update { it.copy(count = value.coerceIn(MIN_COUNT, MAX_COUNT)) }
    }

    /** Calls the AI service for the selected mode. */
    fun generate() {
        val state = _uiState.value
        if (state.isGenerating) return
        if (state.topic.isBlank() && state.notes.isBlank()) {
            _uiState.update { it.copy(emptyInputError = true) }
            return
        }

        _uiState.update {
            it.copy(
                isGenerating = true,
                generatedCount = 0,
                failure = null,
                emptyInputError = false,
                questions = emptyList(),
                flashcards = emptyList(),
                currentIndex = 0,
                selectedAnswers = emptyMap(),
                isFinished = false,
            )
        }

        viewModelScope.launch {
            try {
                if (state.mode == StudyMode.QUIZ) {
                    val questions = aiService.generateQuiz(
                        topic = state.topic,
                        notes = state.notes,
                        count = state.count,
                        difficulty = difficulty,
                        explain = explainAnswers,
                        onProgress = { currentGenerated ->
                            _uiState.update { it.copy(generatedCount = currentGenerated) }
                        },
                    )
                    _uiState.update { it.copy(questions = questions, isGenerating = false) }
                } else {
                    val cards = aiService.generateFlashcards(
                        topic = state.topic,
                        notes = state.notes,
                        count = state.count,
                        onProgress = { currentGenerated ->
                            _uiState.update { it.copy(generatedCount = currentGenerated) }
                        },
                    )
                    _uiState.update { it.copy(flashcards = cards, isGenerating = false) }
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(isGenerating = false, failure = error.toAiFailure())
                }
            }
        }
    }

    /** Records an answer instantly so the score updates immediately. */
    fun selectAnswer(optionIndex: Int) {
        val state = _uiState.value
        val question = state.questions.getOrNull(state.currentIndex) ?: return
        if (state.selectedAnswers.containsKey(state.currentIndex)) return
        if (optionIndex !in question.options.indices) return

        _uiState.update {
            it.copy(selectedAnswers = it.selectedAnswers + (state.currentIndex to optionIndex))
        }
    }

    fun nextQuestion() {
        val state = _uiState.value
        if (state.questions.isEmpty()) return
        if (state.currentIndex >= state.questions.lastIndex) {
            _uiState.update { it.copy(isFinished = true) }
        } else {
            _uiState.update { it.copy(currentIndex = it.currentIndex + 1) }
        }
    }

    fun nextFlashcard() {
        val state = _uiState.value
        if (state.currentIndex < state.flashcards.lastIndex) {
            _uiState.update { it.copy(currentIndex = it.currentIndex + 1) }
        }
    }

    fun previousFlashcard() {
        val state = _uiState.value
        if (state.currentIndex > 0) {
            _uiState.update { it.copy(currentIndex = it.currentIndex - 1) }
        }
    }

    fun retryQuiz() {
        _uiState.update {
            it.copy(
                currentIndex = 0,
                selectedAnswers = emptyMap(),
                isFinished = false,
            )
        }
    }

    /** Clears generated material but keeps the topic/notes for quick iteration. */
    fun newStudySet() {
        _uiState.update {
            it.copy(
                questions = emptyList(),
                flashcards = emptyList(),
                currentIndex = 0,
                selectedAnswers = emptyMap(),
                isFinished = false,
                failure = null,
            )
        }
    }

    fun dismissFailure() {
        _uiState.update { it.copy(failure = null) }
    }

    private companion object {
        const val DEFAULT_COUNT = 5
        const val MIN_COUNT = 1
        const val MAX_COUNT = 100
    }
}
