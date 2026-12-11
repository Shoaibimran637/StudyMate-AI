package com.studymate.ai.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class StreakCalculatorTest {

    private val today = 20_000L

    @Test
    fun firstEverSessionStartsAtOne() {
        assertEquals(1, StreakCalculator.nextStreak(0, null, today))
    }

    @Test
    fun studyingTwiceInOneDayDoesNotDoubleCount() {
        assertEquals(4, StreakCalculator.nextStreak(4, today, today))
    }

    @Test
    fun consecutiveDayIncrementsTheStreak() {
        assertEquals(5, StreakCalculator.nextStreak(4, today - 1, today))
    }

    @Test
    fun missedDayResetsTheStreak() {
        assertEquals(1, StreakCalculator.nextStreak(9, today - 3, today))
    }

    @Test
    fun storedNegativeDayIsTreatedAsFirstSession() {
        assertEquals(1, StreakCalculator.nextStreak(0, -1L, today))
    }
}
