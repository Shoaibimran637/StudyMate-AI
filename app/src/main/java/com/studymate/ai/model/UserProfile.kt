package com.studymate.ai.model

/**
 * Everything we know about the learner. Stored in DataStore (not Room) because
 * it is a small set of preferences.
 */
data class UserProfile(
    val name: String = "",
    val onboardingComplete: Boolean = false,
    val dailyGoalMinutes: Int = 60,
    val streak: Int = 0,
    val minutesToday: Int = 0,
    val totalMinutes: Int = 0,
    val sessionsCompleted: Int = 0,
) {
    /** Fraction between 0 and 1 used by progress bars. */
    val goalProgress: Float
        get() = if (dailyGoalMinutes <= 0) 0f
        else (minutesToday.toFloat() / dailyGoalMinutes).coerceIn(0f, 1f)

    val isGoalReached: Boolean
        get() = minutesToday >= dailyGoalMinutes

    /** First name only keeps the dashboard greeting friendly. */
    val firstName: String
        get() = name.trim().substringBefore(' ').ifBlank { "" }
}
