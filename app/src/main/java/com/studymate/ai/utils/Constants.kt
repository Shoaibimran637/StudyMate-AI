package com.studymate.ai.utils

/** App-wide constants. Keeping them here avoids "magic numbers" in screens. */
object AppConstants {

    /** Room database file name. */
    const val DATABASE_NAME = "studymate.db"

    /**
     * AI models tried in order. The API is OpenAI-compatible (Groq).
     *
     * If the first model is ever retired or removed from the account, the app
     * silently falls back to the next one, so the chat keeps working. Update
     * this list if the provider changes its catalogue.
     */
    const val AI_MODEL = "openai/gpt-oss-120b"
    val AI_MODELS = listOf(AI_MODEL, "openai/gpt-oss-20b", "qwen/qwen3.8-27b")

    /** Long notes are trimmed before being sent to the model to control cost/latency. */
    const val MAX_AI_INPUT_CHARS = 12_000

    /** Daily goal limits used by the onboarding and profile sliders. */
    const val MIN_DAILY_GOAL = 15
    const val MAX_DAILY_GOAL = 240
    const val DEFAULT_DAILY_GOAL = 60

    /** Pomodoro durations in seconds (25 minutes focus, 5 minutes break). */
    const val FOCUS_DURATION_SECONDS = 25 * 60
    const val BREAK_DURATION_SECONDS = 5 * 60

    /** Links shown in the profile screen and error dialogs. */
    const val AI_KEY_URL = "https://console.groq.com/keys"
    const val PRIVACY_URL = "https://groq.com/privacy-policy/"

    /** Version of the AI prompt set; bump when prompts change substantially. */
    const val PROMPT_VERSION = 1
}
