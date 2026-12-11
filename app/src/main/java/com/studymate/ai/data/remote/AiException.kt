package com.studymate.ai.data.remote

/**
 * Errors raised by the AI layer. They carry no user-facing English text; the UI
 * maps each type to a string resource (so translated builds work correctly).
 */
sealed class AiException(message: String = "") : Exception(message) {
    /** local.properties has no key yet, or the key was rejected by the API. */
    class MissingApiKey : AiException("AI API key is missing or not accepted")

    /** The model returned nothing usable. */
    class EmptyResponse : AiException("Empty AI response")

    /** The model returned JSON that did not match the requested schema. */
    class InvalidResponse : AiException("Invalid AI response")

    /** The request was blocked by the model's safety settings. */
    class Safety : AiException("Blocked by AI safety filter")

    /** Any other API error (quota, server error, etc.). */
    class Generic(detail: String = "") : AiException(detail)
}
