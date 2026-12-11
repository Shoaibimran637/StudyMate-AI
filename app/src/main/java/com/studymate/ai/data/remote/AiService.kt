package com.studymate.ai.data.remote

import android.util.Log
import com.studymate.ai.model.AiResponseStyle
import com.studymate.ai.model.ChatMessage
import com.studymate.ai.model.DifficultyLevel
import com.studymate.ai.model.Flashcard
import com.studymate.ai.model.QuizQuestion
import com.studymate.ai.utils.AppConstants
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

// ---------------------------------------------------------------------------
// Request / response shapes of the OpenAI-compatible chat completions API.
// Only the fields the app actually uses are declared; everything else is
// ignored by the JSON parser.
// ---------------------------------------------------------------------------

@Serializable
private data class CompletionRequest(
    val model: String,
    val messages: List<MessageDto>,
    val temperature: Double,
    @SerialName("max_tokens") val maxTokens: Int,
    @SerialName("response_format") val responseFormat: ResponseFormatDto? = null,
)

@Serializable
private data class MessageDto(
    val role: String,
    val content: String,
)

@Serializable
private data class ResponseFormatDto(
    val type: String,
)

@Serializable
private data class CompletionResponse(
    val choices: List<ChoiceDto>? = null,
    val error: ErrorDto? = null,
)

@Serializable
private data class ChoiceDto(
    val message: MessageDto? = null,
    @SerialName("finish_reason") val finishReason: String? = null,
)

@Serializable
private data class ErrorDto(
    val message: String? = null,
    val code: String? = null,
)

/**
 * The single door between the app and the AI provider.
 *
 * It talks to Groq's OpenAI-compatible endpoint over plain HTTPS, so no vendor
 * SDK is needed and the app stays small. Every AI feature (chat, summary,
 * quiz, flashcards) goes through [generateText], which adds three safety nets:
 *
 *  1. **Model fallback** - models are tried in order. If a model is retired or
 *     the account loses access (HTTP 404 / `model_not_found`), the next one is
 *     used instead of failing the student's request.
 *  2. **Transient retry** - a busy model (HTTP 429 / 5xx) is retried once.
 *  3. **Error translation** - failures become [AiException] types, which the UI
 *     maps to friendly, localized messages.
 */
class AiService(
    private val apiKey: String,
    private val models: List<String> = AppConstants.AI_MODELS,
) {

    /** True when a key was supplied at build time. The key itself is never shown. */
    val isConfigured: Boolean
        get() = apiKey.isNotBlank() &&
            !apiKey.contains("PASTE_YOUR", ignoreCase = true) &&
            !apiKey.contains("YOUR_KEY", ignoreCase = true)

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    /**
     * Sends the conversation plus the new question and returns the reply text.
     * [style] comes from Settings, so the reply length follows the learner's
     * choice on the very next message.
     */
    suspend fun chat(
        history: List<ChatMessage>,
        newMessage: String,
        style: AiResponseStyle = AiResponseStyle.BALANCED,
    ): String {
        requireConfigured()
        val prompt = AiPrompts.chat(history, newMessage)
        return generateText(
            prompt = prompt,
            temperature = 0.7,
            maxTokens = 2048,
            isJson = false,
            systemInstruction = AiPrompts.systemInstruction(style),
        )
    }

    /** Returns a bulleted revision summary of the supplied notes. */
    suspend fun summarize(text: String): String {
        requireConfigured()
        if (text.isBlank()) throw AiException.EmptyResponse()
        return generateText(AiPrompts.summarize(text), temperature = 0.6, maxTokens = 1024, isJson = false)
    }

    /** Generates and validates a multiple-choice quiz with automatic batching for custom question counts. */
    suspend fun generateQuiz(
        topic: String,
        notes: String,
        count: Int,
        difficulty: DifficultyLevel = DifficultyLevel.BALANCED,
        explain: Boolean = true,
        onProgress: ((Int) -> Unit)? = null,
    ): List<QuizQuestion> {
        requireConfigured()
        val targetCount = count.coerceAtLeast(1)
        val chunkSize = 10
        if (targetCount <= chunkSize) {
            val prompt = AiPrompts.quiz(topic, notes, targetCount, difficulty, explain)
            val raw = generateText(prompt, temperature = 0.8, maxTokens = 4096, isJson = true)
            val questions = AiJsonParser.parseQuiz(raw)
            onProgress?.invoke(questions.size)
            return questions
        }

        val allQuestions = mutableListOf<QuizQuestion>()
        var remaining = targetCount
        var batchIndex = 1

        while (remaining > 0) {
            val currentChunk = remaining.coerceAtMost(chunkSize)
            val batchTopic = if (allQuestions.isEmpty()) topic else "$topic (Section $batchIndex)"
            val prompt = AiPrompts.quiz(batchTopic, notes, currentChunk, difficulty, explain)
            val raw = generateText(prompt, temperature = 0.8, maxTokens = 4096, isJson = true)
            val parsed = AiJsonParser.parseQuiz(raw)
            allQuestions.addAll(parsed)
            onProgress?.invoke(allQuestions.size)
            remaining -= currentChunk
            batchIndex++
        }
        return allQuestions
    }

    /** Generates and validates flashcards with automatic batching for custom counts. */
    suspend fun generateFlashcards(
        topic: String,
        notes: String,
        count: Int,
        onProgress: ((Int) -> Unit)? = null,
    ): List<Flashcard> {
        requireConfigured()
        val targetCount = count.coerceAtLeast(1)
        val chunkSize = 10
        if (targetCount <= chunkSize) {
            val prompt = AiPrompts.flashcards(topic, notes, targetCount)
            val raw = generateText(prompt, temperature = 0.8, maxTokens = 4096, isJson = true)
            val cards = AiJsonParser.parseFlashcards(raw)
            onProgress?.invoke(cards.size)
            return cards
        }

        val allCards = mutableListOf<Flashcard>()
        var remaining = targetCount
        var batchIndex = 1

        while (remaining > 0) {
            val currentChunk = remaining.coerceAtMost(chunkSize)
            val batchTopic = if (allCards.isEmpty()) topic else "$topic (Part $batchIndex)"
            val prompt = AiPrompts.flashcards(batchTopic, notes, currentChunk)
            val raw = generateText(prompt, temperature = 0.8, maxTokens = 4096, isJson = true)
            val parsed = AiJsonParser.parseFlashcards(raw)
            allCards.addAll(parsed)
            onProgress?.invoke(allCards.size)
            remaining -= currentChunk
            batchIndex++
        }
        return allCards
    }

    // -----------------------------------------------------------------------
    // Networking
    // -----------------------------------------------------------------------

    /**
     * Tries each configured model until one answers. [ModelUnavailable] moves on
     * to the next model, [ServiceBusy] retries the same one once.
     */
    private suspend fun generateText(
        prompt: String,
        temperature: Double,
        maxTokens: Int,
        isJson: Boolean,
        systemInstruction: String = AiPrompts.SYSTEM_INSTRUCTION,
    ): String = withContext(Dispatchers.IO) {
        var lastProblem: Throwable? = null

        for (model in models) {
            var attempt = 0
            while (attempt < MAX_ATTEMPTS_PER_MODEL) {
                try {
                    return@withContext requestCompletion(
                        model = model,
                        prompt = prompt,
                        temperature = temperature,
                        maxTokens = maxTokens,
                        isJson = isJson,
                        systemInstruction = systemInstruction,
                    )
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (gone: ModelUnavailable) {
                    Log.w(TAG, "Model $model is unavailable, trying the next model.")
                    lastProblem = gone
                    break
                } catch (busy: ServiceBusy) {
                    lastProblem = busy
                    attempt++
                    if (attempt < MAX_ATTEMPTS_PER_MODEL) delay(RETRY_DELAY_MS)
                } catch (error: Exception) {
                    throw error.toAiException()
                }
            }
        }

        throw (lastProblem ?: AiException.Generic("No AI model is available")).toAiException()
    }

    /** Performs one HTTP round trip and returns the assistant's text. */
    private fun requestCompletion(
        model: String,
        prompt: String,
        temperature: Double,
        maxTokens: Int,
        isJson: Boolean,
        systemInstruction: String,
    ): String {
        val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            doOutput = true
            connectTimeout = 30_000
            readTimeout = 60_000
        }

        val body = CompletionRequest(
            model = model,
            messages = listOf(
                MessageDto("system", systemInstruction),
                MessageDto("user", prompt),
            ),
            temperature = temperature,
            maxTokens = maxTokens,
            responseFormat = if (isJson) ResponseFormatDto("json_object") else null,
        )

        try {
            connection.outputStream.use { stream ->
                stream.write(json.encodeToString(CompletionRequest.serializer(), body).toByteArray(Charsets.UTF_8))
            }

            val code = connection.responseCode
            val raw = (if (code in 200..299) connection.inputStream else connection.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()

            if (code !in 200..299) {
                Log.e(TAG, "AI request failed ($code): ${raw.take(300)}")
                throw when {
                    isModelProblem(code, raw) -> ModelUnavailable(raw.take(200))
                    code == 429 || code >= 500 -> ServiceBusy(raw.take(200))
                    code == 401 || code == 403 -> AiException.MissingApiKey()
                    else -> AiException.Generic("HTTP $code: ${raw.take(200)}")
                }
            }

            val parsed = json.decodeFromString(CompletionResponse.serializer(), raw)
            parsed.error?.let { error ->
                throw if (isModelProblem(code, error.message.orEmpty())) {
                    ModelUnavailable(error.message.orEmpty())
                } else {
                    AiException.Generic(error.message.orEmpty())
                }
            }

            val choice = parsed.choices?.firstOrNull()
            val text = choice?.message?.content?.trim()
            if (text.isNullOrEmpty()) {
                Log.w(TAG, "Empty reply. finish_reason=${choice?.finishReason}")
                throw AiException.EmptyResponse()
            }
            return text
        } finally {
            connection.disconnect()
        }
    }

    /** A retired model or a model this account cannot use. */
    private fun isModelProblem(code: Int, body: String): Boolean =
        code == 404 ||
            body.contains("model_not_found", ignoreCase = true) ||
            body.contains("does not exist", ignoreCase = true) ||
            body.contains("decommissioned", ignoreCase = true) ||
            body.contains("no longer supported", ignoreCase = true)

    private fun requireConfigured() {
        if (!isConfigured) throw AiException.MissingApiKey()
    }

    /** Network failures stay [IOException] so the UI can say "check connection". */
    private fun Throwable.toAiException(): Throwable {
        if (this is IOException || cause is IOException) return IOException(message, this)
        if (this is AiException) return this
        if (this is ModelUnavailable || this is ServiceBusy) {
            return AiException.Generic(message.orEmpty())
        }
        return AiException.Generic(message.orEmpty())
    }

    private class ModelUnavailable(message: String) : Exception(message)

    private class ServiceBusy(message: String) : Exception(message)

    private companion object {
        const val TAG = "AiService"
        const val ENDPOINT = "https://api.groq.com/openai/v1/chat/completions"
        const val MAX_ATTEMPTS_PER_MODEL = 2
        const val RETRY_DELAY_MS = 900L
    }
}
