package com.studymate.ai.data.remote

import kotlinx.serialization.Serializable

/*
 * These DTOs mirror exactly the JSON schema we ask the AI model to return.
 * Defaults are defensive: a missing field falls back to an obviously invalid
 * value (-1 index, empty strings) which the parser then rejects.
 */

@Serializable
internal data class QuizResponseDto(
    val questions: List<QuizQuestionDto> = emptyList(),
)

@Serializable
internal data class QuizQuestionDto(
    val question: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Int = -1,
    val explanation: String = "",
)

@Serializable
internal data class FlashcardResponseDto(
    val flashcards: List<FlashcardDto> = emptyList(),
)

@Serializable
internal data class FlashcardDto(
    val front: String = "",
    val back: String = "",
)
