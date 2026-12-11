package com.studymate.ai.model

import com.studymate.ai.data.remote.AiException
import java.io.IOException
import kotlinx.coroutines.CancellationException

/**
 * ViewModels never hold raw exception text: they expose one of these reasons
 * and the Compose screen maps it to a localized string from strings.xml.
 */
enum class AiFailure {
    MISSING_API_KEY,
    NETWORK,
    SAFETY,
    EMPTY_RESPONSE,
    INVALID_RESPONSE,
    GENERIC,
}

/**
 * Converts any throwable from the AI layer into a user-presentable reason.
 * Coroutine cancellation is rethrown so a closed screen never reports an error.
 */
fun Throwable.toAiFailure(): AiFailure {
    if (this is CancellationException) throw this
    return when (this) {
        is AiException.MissingApiKey -> AiFailure.MISSING_API_KEY
        is AiException.Safety -> AiFailure.SAFETY
        is AiException.EmptyResponse -> AiFailure.EMPTY_RESPONSE
        is AiException.InvalidResponse -> AiFailure.INVALID_RESPONSE
        is IOException -> AiFailure.NETWORK
        is AiException -> AiFailure.GENERIC
        else -> AiFailure.GENERIC
    }
}
