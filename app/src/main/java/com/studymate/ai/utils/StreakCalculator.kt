package com.studymate.ai.utils

/**
 * Pure logic for study streaks. Epoch days come from
 * `LocalDate.now().toEpochDay()` so time zones are handled by the caller.
 */
object StreakCalculator {

    /**
     * Returns the streak to show after [minutes] were studied today.
     *
     * - First ever session -> 1
     * - Already studied today -> unchanged (only one increment per day)
     * - Studied yesterday -> +1
     * - Missed a day -> restart at 1
     */
    fun nextStreak(
        currentStreak: Int,
        lastStudyEpochDay: Long?,
        todayEpochDay: Long,
    ): Int {
        if (lastStudyEpochDay == null || lastStudyEpochDay < 0) return 1
        return when {
            lastStudyEpochDay == todayEpochDay -> currentStreak.coerceAtLeast(1)
            lastStudyEpochDay == todayEpochDay - 1 -> currentStreak.coerceAtLeast(0) + 1
            else -> 1
        }
    }
}
