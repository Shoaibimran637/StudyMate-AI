package com.studymate.ai.model

/**
 * A single multiple-choice question produced by the AI.
 * [correctIndex] always points at a valid option after validation.
 */
data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String = "",
)

/** A two-sided study card. [front] is the prompt, [back] is the answer. */
data class Flashcard(
    val front: String,
    val back: String,
)
