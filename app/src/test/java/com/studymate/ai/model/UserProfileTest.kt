package com.studymate.ai.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserProfileTest {

    @Test
    fun goalProgressIsCappedAtOne() {
        val profile = UserProfile(dailyGoalMinutes = 60, minutesToday = 90)

        assertEquals(1f, profile.goalProgress, 0.0001f)
        assertTrue(profile.isGoalReached)
    }

    @Test
    fun goalProgressHandlesZeroGoalWithoutDividingByZero() {
        val profile = UserProfile(dailyGoalMinutes = 0, minutesToday = 10)

        assertEquals(0f, profile.goalProgress, 0.0001f)
    }

    @Test
    fun partialGoalIsNotComplete() {
        val profile = UserProfile(dailyGoalMinutes = 60, minutesToday = 15)

        assertEquals(0.25f, profile.goalProgress, 0.0001f)
        assertFalse(profile.isGoalReached)
    }

    @Test
    fun firstNameUsesTheFirstWord() {
        val profile = UserProfile(name = "Ada Lovelace")

        assertEquals("Ada", profile.firstName)
    }
}
