package com.studymate.ai.data.remote

import com.studymate.ai.model.Flashcard
import com.studymate.ai.model.QuizQuestion
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

/**
 * The model usually returns pure JSON when asked, but it may wrap the payload in
 * Markdown code fences. This parser strips fences, finds the JSON body, decodes
 * it, and throws away malformed entries instead of crashing the app.
 *
 * It has no Android dependencies, so it is covered by plain JUnit tests.
 */
object AiJsonParser {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    /** Extracts a JSON object/array from a possibly fenced model response. */
    fun extractJson(raw: String): String {
        var cleaned = raw.trim()

        // Remove ```json ... ``` or ``` ... ``` wrappers.
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.removePrefix("```json")
                .removePrefix("```JSON")
                .removePrefix("```")
            val closingFence = cleaned.indexOf("```")
            if (closingFence >= 0) cleaned = cleaned.substring(0, closingFence)
            cleaned = cleaned.trim()
        }

        val objectStart = cleaned.indexOf('{')
        val arrayStart = cleaned.indexOf('[')
        val start = when {
            objectStart == -1 -> arrayStart
            arrayStart == -1 -> objectStart
            else -> minOf(objectStart, arrayStart)
        }
        if (start == -1) return cleaned

        val closing = if (cleaned[start] == '{') '}' else ']'
        val end = cleaned.lastIndexOf(closing)
        return if (end > start) cleaned.substring(start, end + 1) else cleaned.substring(start)
    }

    /**
     * Parses quiz questions from a raw model reply.
     * @throws AiException.InvalidResponse when no usable question remains.
     */
    fun parseQuiz(raw: String): List<QuizQuestion> {
        val payload = extractJson(raw)

        val dtos: List<QuizQuestionDto> = runCatching {
            json.decodeFromString<QuizResponseDto>(payload).questions
        }.getOrElse {
            runCatching { json.decodeFromString<List<QuizQuestionDto>>(payload) }
                .getOrElse { throw AiException.InvalidResponse() }
        }

        val questions = dtos.mapNotNull { dto ->
            val questionText = dto.question.trim()
            val options = dto.options.map { it.trim() }
            val valid = questionText.isNotEmpty() &&
                options.size in 2..6 &&
                options.all { it.isNotEmpty() } &&
                dto.correctIndex in options.indices
            if (!valid) return@mapNotNull null

            QuizQuestion(
                question = questionText,
                options = options,
                correctIndex = dto.correctIndex,
                explanation = dto.explanation.trim(),
            )
        }

        if (questions.isEmpty()) throw AiException.InvalidResponse()
        return questions
    }

    /**
     * Parses flashcards from a raw model reply.
     * @throws AiException.InvalidResponse when no usable card remains.
     */
    fun parseFlashcards(raw: String): List<Flashcard> {
        val payload = extractJson(raw)

        val dtos: List<FlashcardDto> = runCatching {
            json.decodeFromString<FlashcardResponseDto>(payload).flashcards
        }.getOrElse {
            runCatching { json.decodeFromString<List<FlashcardDto>>(payload) }
                .getOrElse { throw AiException.InvalidResponse() }
        }

        val cards = dtos.mapNotNull { dto ->
            val front = dto.front.trim()
            val back = dto.back.trim()
            if (front.isEmpty() || back.isEmpty()) null else Flashcard(front = front, back = back)
        }.distinctBy { it.front }

        if (cards.isEmpty()) throw AiException.InvalidResponse()
        return cards
    }
}
