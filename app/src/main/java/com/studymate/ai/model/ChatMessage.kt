package com.studymate.ai.model

/** Who wrote a chat bubble. */
enum class ChatRole { USER, ASSISTANT }

/**
 * One message in the AI study chat. Chat history is kept in the ViewModel for
 * the lifetime of the conversation (and is intentionally not uploaded/stored).
 */
data class ChatMessage(
    val role: ChatRole,
    val text: String,
)
