package com.studymate.ai.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/**
 * The AI can wrap JSON in Markdown or add commentary, so these tests lock down
 * the tolerant parsing behavior that keeps the app from crashing.
 */
class AiJsonParserTest {

    @Test
    fun parsesQuizWrappedInMarkdownFences() {
        val raw = """
            ```json
            {
              "questions": [
                {
                  "question": "What is 2 + 2?",
                  "options": ["3", "4", "5", "6"],
                  "correctIndex": 1,
                  "explanation": "Basic addition."
                }
              ]
            }
            ```
        """.trimIndent()

        val questions = AiJsonParser.parseQuiz(raw)

        assertEquals(1, questions.size)
        assertEquals("What is 2 + 2?", questions.first().question)
        assertEquals(4, questions.first().options.size)
        assertEquals(1, questions.first().correctIndex)
        assertEquals("Basic addition.", questions.first().explanation)
    }

    @Test
    fun parsesBareQuizArray() {
        val raw = """
            [
              {
                "question": "Capital of France?",
                "options": ["Paris", "Rome"],
                "correctIndex": 0
              }
            ]
        """.trimIndent()

        val questions = AiJsonParser.parseQuiz(raw)

        assertEquals(1, questions.size)
        assertEquals("Paris", questions.first().options[0])
    }

    @Test
    fun dropsQuestionsWithAnInvalidCorrectIndex() {
        val raw = """
            {
              "questions": [
                {
                  "question": "Valid question",
                  "options": ["A", "B", "C", "D"],
                  "correctIndex": 2
                },
                {
                  "question": "Broken question",
                  "options": ["A", "B"],
                  "correctIndex": 9
                }
              ]
            }
        """.trimIndent()

        val questions = AiJsonParser.parseQuiz(raw)

        assertEquals(1, questions.size)
        assertEquals("Valid question", questions.first().question)
    }

    @Test
    fun throwsWhenNoUsableQuizQuestionsRemain() {
        val raw = """{"questions":[{"question":"","options":[],"correctIndex":-1}]}"""

        assertThrows(AiException.InvalidResponse::class.java) {
            AiJsonParser.parseQuiz(raw)
        }
    }

    @Test
    fun parsesFlashcardsFromObjectAndRemovesDuplicateFronts() {
        val raw = """
            {
              "flashcards": [
                {"front": "Photosynthesis", "back": "Plants turn light into energy."},
                {"front": "Photosynthesis", "back": "Duplicate front."},
                {"front": "Mitochondria", "back": "The powerhouse of the cell."}
              ]
            }
        """.trimIndent()

        val cards = AiJsonParser.parseFlashcards(raw)

        assertEquals(2, cards.size)
        assertEquals("Photosynthesis", cards[0].front)
        assertEquals("Mitochondria", cards[1].front)
    }

    @Test
    fun parsesBareFlashcardArray() {
        val raw = """[{"front":"Q","back":"A"}]"""

        val cards = AiJsonParser.parseFlashcards(raw)

        assertEquals(1, cards.size)
        assertEquals("Q", cards.first().front)
        assertEquals("A", cards.first().back)
    }

    @Test
    fun extractJsonFindsJsonInsideProse() {
        val raw = "Sure! Here is your quiz: {\"questions\":[]} I hope it helps."

        assertEquals("{\"questions\":[]}", AiJsonParser.extractJson(raw))
    }

    @Test
    fun throwsWhenResponseIsNotJson() {
        assertThrows(AiException.InvalidResponse::class.java) {
            AiJsonParser.parseFlashcards("I cannot help with that.")
        }
    }
}
