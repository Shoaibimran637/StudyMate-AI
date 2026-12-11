package com.studymate.ai.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.studymate.ai.model.UserProfile
import com.studymate.ai.utils.StreakCalculator
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** One DataStore file for the whole app profile. */
private val Context.profileDataStore: DataStore<Preferences> by preferencesDataStore(name = "profile")

/**
 * Stores the learner's name, daily goal, streak, and focus statistics.
 *
 * DataStore is a modern, coroutine-friendly replacement for SharedPreferences.
 * Every write is atomic and changes are exposed as a [Flow], so the dashboard
 * updates itself when a focus session finishes.
 */
class ProfileRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val NAME = stringPreferencesKey("display_name")
        val DAILY_GOAL = intPreferencesKey("daily_goal_minutes")
        val STREAK = intPreferencesKey("streak")
        val LAST_STUDY_DAY = longPreferencesKey("last_study_epoch_day")
        val LAST_GOAL_DAY = longPreferencesKey("last_goal_epoch_day")
        val MINUTES_TODAY = intPreferencesKey("minutes_today")
        val TOTAL_MINUTES = intPreferencesKey("total_minutes")
        val SESSIONS = intPreferencesKey("sessions_completed")
    }

    /** Stream of the complete profile. Emits defaults if the file is unreadable. */
    val profile: Flow<UserProfile> = context.profileDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            UserProfile(
                name = prefs[Keys.NAME].orEmpty(),
                onboardingComplete = prefs[Keys.ONBOARDING_COMPLETE] ?: false,
                dailyGoalMinutes = prefs[Keys.DAILY_GOAL] ?: 60,
                streak = prefs[Keys.STREAK] ?: 0,
                minutesToday = prefs[Keys.MINUTES_TODAY] ?: 0,
                totalMinutes = prefs[Keys.TOTAL_MINUTES] ?: 0,
                sessionsCompleted = prefs[Keys.SESSIONS] ?: 0,
            )
        }

    suspend fun completeOnboarding(name: String, dailyGoalMinutes: Int) {
        context.profileDataStore.edit { prefs ->
            prefs[Keys.NAME] = name.trim()
            prefs[Keys.DAILY_GOAL] = dailyGoalMinutes.coerceIn(15, 240)
            prefs[Keys.ONBOARDING_COMPLETE] = true
        }
    }

    suspend fun updateName(name: String) {
        context.profileDataStore.edit { prefs ->
            prefs[Keys.NAME] = name.trim()
        }
    }

    suspend fun updateDailyGoal(minutes: Int) {
        context.profileDataStore.edit { prefs ->
            prefs[Keys.DAILY_GOAL] = minutes.coerceIn(15, 240)
        }
    }

    /**
     * Called when the app opens: resets today's minutes on a new day and lets a
     * missed streak expire. Yesterday's streak is kept alive until the end of
     * today, giving the learner a chance to continue it.
     */
    suspend fun refreshDailyState() {
        val today = LocalDate.now().toEpochDay()
        context.profileDataStore.edit { prefs ->
            val lastGoalDay = prefs[Keys.LAST_GOAL_DAY] ?: -1L
            if (lastGoalDay != today) {
                prefs[Keys.MINUTES_TODAY] = 0
                prefs[Keys.LAST_GOAL_DAY] = today
            }
            val lastStudyDay = prefs[Keys.LAST_STUDY_DAY] ?: -1L
            val streak = prefs[Keys.STREAK] ?: 0
            if (lastStudyDay in 0 until today - 1) {
                prefs[Keys.STREAK] = 0
            } else if (streak < 0) {
                prefs[Keys.STREAK] = 0
            }
        }
    }

    /**
     * Adds minutes from a completed focus session and updates the streak.
     * Called from the pomodoro timer in PlannerViewModel.
     */
    suspend fun recordFocusSession(minutes: Int) {
        if (minutes <= 0) return
        val today = LocalDate.now().toEpochDay()
        context.profileDataStore.edit { prefs ->
            val lastGoalDay = prefs[Keys.LAST_GOAL_DAY] ?: -1L
            val minutesToday = if (lastGoalDay == today) prefs[Keys.MINUTES_TODAY] ?: 0 else 0

            val lastStudyDay = prefs[Keys.LAST_STUDY_DAY]?.takeIf { it >= 0 }
            val newStreak = StreakCalculator.nextStreak(
                currentStreak = prefs[Keys.STREAK] ?: 0,
                lastStudyEpochDay = lastStudyDay,
                todayEpochDay = today,
            )

            prefs[Keys.MINUTES_TODAY] = minutesToday + minutes
            prefs[Keys.LAST_GOAL_DAY] = today
            prefs[Keys.TOTAL_MINUTES] = (prefs[Keys.TOTAL_MINUTES] ?: 0) + minutes
            prefs[Keys.SESSIONS] = (prefs[Keys.SESSIONS] ?: 0) + 1
            prefs[Keys.STREAK] = newStreak
            prefs[Keys.LAST_STUDY_DAY] = today
        }
    }
}
