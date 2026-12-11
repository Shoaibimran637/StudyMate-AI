package com.studymate.ai.data.remote

import com.studymate.ai.model.AiResponseStyle
import com.studymate.ai.model.ChatMessage
import com.studymate.ai.model.ChatRole
import com.studymate.ai.model.DifficultyLevel
import com.studymate.ai.utils.AppConstants

/**
 * All AI instructions in one place. Good prompts are the most important part of
 * an AI feature, so each one is explicit about format and tone.
 */
object AiPrompts {

    /** Sent as the system message with every request. */
    val SYSTEM_INSTRUCTION = """
        You are StudyMate AI, a patient, encouraging tutor for school and university students.
        Follow these rules:
        - Answer accurately, in plain language, and stay focused on the question.
        - Reply in the same language the student uses.
        - Use short paragraphs and bullet points. Simple Markdown is allowed, but never tables.
        - When the student pastes notes and asks for a summary, reply with "Summary" followed by 3 to 7 bullets, plus a "Key terms" section when useful.
        - Explain technical terms with a short analogy when it helps.
        - If you are not sure about a fact, say so instead of inventing details.
        - If a request is unrelated to studying, politely redirect to study topics.
        - Never ask for or repeat personal information.
    """.trimIndent()

    /**
     * The base instruction plus the length the learner chose in Settings.
     * Chat reads this on every message, so a style change applies to the next
     * reply without restarting the conversation.
     */
    fun systemInstruction(style: AiResponseStyle): String = buildString {
        appendLine(SYSTEM_INSTRUCTION)
        appendLine(
            when (style) {
                AiResponseStyle.CONCISE ->
                    "- Keep replies short: one to three sentences, or at most three bullets."

                AiResponseStyle.BALANCED ->
                    "- Aim for a short paragraph or a compact bullet list of about five lines."

                AiResponseStyle.DETAILED ->
                    "- Explain fully, step by step, with a worked example when it helps."
            }
        )
    }.trimIndent()

    /**
     * Builds a stateless prompt containing the conversation so far.
     * The system instruction is sent separately (see [AiService]), so it is
     * not repeated here.
     */
    fun chat(history: List<ChatMessage>, newMessage: String): String = buildString {
        appendLine("Conversation so far:")
        history.forEach { message ->
            val speaker = if (message.role == ChatRole.USER) "Student" else "StudyMate"
            appendLine("$speaker: ${message.text}")
        }
        appendLine("Student: $newMessage")
        append("StudyMate:")
    }

    /** Bulleted summary for the notes screen. */
    fun summarize(text: String): String = buildString {
        appendLine("Summarize the study notes below for quick revision.")
        appendLine("Format:")
        appendLine("- A one-sentence overview.")
        appendLine("- 3 to 6 bullet points with the most important facts.")
        appendLine("- A short \"Key terms\" list if the notes contain technical vocabulary.")
        appendLine("Keep it under 180 words. Do not add facts that are not in the notes.")
        appendLine()
        appendLine("Notes:")
        append(text.take(AppConstants.MAX_AI_INPUT_CHARS))
    }

    /** Strict JSON quiz prompt, shaped by the difficulty and explanation settings. */
    fun quiz(
        topic: String,
        notes: String,
        count: Int,
        difficulty: DifficultyLevel = DifficultyLevel.BALANCED,
        explain: Boolean = true,
    ): String = buildString {
        appendLine("You are an exam writer creating a multiple-choice quiz for a student.")
        appendLine("Create exactly $count questions about: \"${topic.ifBlank { "the provided notes" }}\".")
        appendLine("Each question must have exactly 4 options with exactly one correct answer.")
        appendLine("Vary the position of the correct answer.")
        appendLine(
            when (difficulty) {
                DifficultyLevel.EASY ->
                    "Difficulty: easy. Test recall of core definitions and facts."

                DifficultyLevel.BALANCED ->
                    "Difficulty: balanced. Mix recall with questions that need a little reasoning."

                DifficultyLevel.HARD ->
                    "Difficulty: hard. Use applied questions, edge cases and distinctions between similar ideas."
            }
        )
        if (explain) {
            appendLine("Write a short explanation (max 25 words) for each answer.")
        } else {
            appendLine("Do not explain the answers: return an empty string for every explanation field.")
        }
        appendLine("Use the student's notes as the main source when they are provided.")
        if (notes.isNotBlank()) {
            appendLine()
            appendLine("STUDENT NOTES:")
            appendLine(notes.take(AppConstants.MAX_AI_INPUT_CHARS))
        }
        appendLine()
        appendLine("Respond with ONLY valid JSON, no Markdown, no commentary, using this exact schema:")
        appendLine("""{"questions":[{"question":"...","options":["...","...","...","..."],"correctIndex":0,"explanation":"..."}]}""")
    }

    /** Strict JSON flashcards prompt. */
    fun flashcards(topic: String, notes: String, count: Int): String = buildString {
        appendLine("You create study flashcards for active recall.")
        appendLine("Create exactly $count flashcards about: \"${topic.ifBlank { "the provided notes" }}\".")
        appendLine("The front should be a concise term, question, or prompt.")
        appendLine("The back should be a clear answer in 1 to 3 sentences.")
        appendLine("Use the student's notes as the main source when they are provided.")
        if (notes.isNotBlank()) {
            appendLine()
            appendLine("STUDENT NOTES:")
            appendLine(notes.take(AppConstants.MAX_AI_INPUT_CHARS))
        }
        appendLine()
        appendLine("Respond with ONLY valid JSON, no Markdown, no commentary, using this exact schema:")
        appendLine("""{"flashcards":[{"front":"...","back":"..."}]}""")
    }
}
