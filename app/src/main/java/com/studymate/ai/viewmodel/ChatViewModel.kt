package com.studymate.ai.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studymate.ai.data.remote.AiService
import com.studymate.ai.data.repository.SettingsRepository
import com.studymate.ai.model.AiFailure
import com.studymate.ai.model.AiResponseStyle
import com.studymate.ai.model.ChatMessage
import com.studymate.ai.model.ChatRole
import com.studymate.ai.model.toAiFailure
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val input: String = "",
    val isSending: Boolean = false,
    val failure: AiFailure? = null,
    val isConfigured: Boolean = false,
) {
    val canSend: Boolean get() = input.isNotBlank() && !isSending
}

/**
 * Owns the conversation. The AI is stateless, so the ViewModel sends the prior
 * messages with each request to preserve context.
 *
 * The response style is mirrored from Settings so a change applies to the next
 * reply without clearing the conversation.
 */
class ChatViewModel(
    private val aiService: AiService,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState(isConfigured = aiService.isConfigured))
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var responseStyle: AiResponseStyle = AiResponseStyle.BALANCED

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                responseStyle = settings.aiResponseStyle
            }
        }
    }

    fun onInputChange(value: String) {
        _uiState.update { it.copy(input = value) }
    }

    /** Called by the send button or a suggestion chip. */
    fun sendMessage(textOverride: String? = null) {
        val state = _uiState.value
        if (state.isSending) return
        val text = (textOverride ?: state.input).trim()
        if (text.isEmpty()) return

        val history = state.messages
        _uiState.update {
            it.copy(
                messages = it.messages + ChatMessage(ChatRole.USER, text),
                input = "",
                isSending = true,
                failure = null,
            )
        }
        requestReply(history = history, prompt = text)
    }

    /** Retries the last question after a failure, without duplicating bubbles. */
    fun retry() {
        val state = _uiState.value
        if (state.isSending) return
        val lastUserIndex = state.messages.indexOfLast { it.role == ChatRole.USER }
        if (lastUserIndex == -1) return

        val history = state.messages.take(lastUserIndex)
        val prompt = state.messages[lastUserIndex].text
        _uiState.update {
            it.copy(
                messages = it.messages.take(lastUserIndex + 1),
                isSending = true,
                failure = null,
            )
        }
        requestReply(history = history, prompt = prompt)
    }

    private fun requestReply(history: List<ChatMessage>, prompt: String) {
        viewModelScope.launch {
            try {
                val reply = aiService.chat(history, prompt, responseStyle)
                _uiState.update {
                    it.copy(
                        messages = it.messages + ChatMessage(ChatRole.ASSISTANT, reply),
                        isSending = false,
                    )
                }
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(isSending = false, failure = error.toAiFailure())
                }
            }
        }
    }

    fun dismissFailure() {
        _uiState.update { it.copy(failure = null) }
    }

    fun clearChat() {
        _uiState.update { it.copy(messages = emptyList(), input = "", failure = null) }
    }
}
