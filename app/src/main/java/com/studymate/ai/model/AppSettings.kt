package com.studymate.ai.model

/** How the app decides between the light and dark color scheme. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Brand accent the user can pick. Colors live in ui/theme/AccentColors.kt. */
enum class AccentPalette { INDIGO, VIOLET, TEAL, AMBER, ROSE }

/** Text scale applied to every screen through the theme. */
enum class FontSizeOption(val scale: Float) {
    SMALL(0.88f),
    DEFAULT(1f),
    LARGE(1.15f),
}

/** Preferred challenge level, forwarded to the AI when writing questions. */
enum class DifficultyLevel { EASY, BALANCED, HARD }

/** How talkative the tutor should be in chat replies. */
enum class AiResponseStyle { CONCISE, BALANCED, DETAILED }

/**
 * Every user preference in one immutable object.
 *
 * It is read from DataStore by `SettingsRepository`. Adding a preference means
 * adding a field here, a key in the repository, and one control on the settings
 * screen.
 */
data class AppSettings(
    // Appearance
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accent: AccentPalette = AccentPalette.INDIGO,
    val fontSize: FontSizeOption = FontSizeOption.DEFAULT,
    // Study preferences
    val preferredSubjects: Set<String> = emptySet(),
    val difficulty: DifficultyLevel = DifficultyLevel.BALANCED,
    val defaultQuestionCount: Int = 5,
    // AI preferences
    val explainAnswers: Boolean = true,
    val aiResponseStyle: AiResponseStyle = AiResponseStyle.BALANCED,
    // Notifications
    val remindersEnabled: Boolean = false,
    val reminderHour: Int = 19,
    val reminderMinute: Int = 0,
    val studyReminders: Boolean = true,
    val quizReminders: Boolean = false,
    val dailyLearningTips: Boolean = false,
) {
    /** True when at least one notification type is switched on. */
    val anyReminderTypeEnabled: Boolean
        get() = studyReminders || quizReminders || dailyLearningTips
}
