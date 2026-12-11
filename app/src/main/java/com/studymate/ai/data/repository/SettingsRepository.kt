package com.studymate.ai.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.studymate.ai.model.AccentPalette
import com.studymate.ai.model.AiResponseStyle
import com.studymate.ai.model.AppSettings
import com.studymate.ai.model.DifficultyLevel
import com.studymate.ai.model.FontSizeOption
import com.studymate.ai.model.ThemeMode
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** One DataStore file for every setting, separate from the profile file. */
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * The single owner of persisted settings.
 *
 * Enums are stored as their `name` strings, which keeps the file readable and
 * survives adding new enum values. Unreadable values fall back to the default
 * instead of crashing the app.
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT = stringPreferencesKey("accent")
        val FONT_SIZE = stringPreferencesKey("font_size")
        val PREFERRED_SUBJECTS = stringSetPreferencesKey("preferred_subjects")
        val DIFFICULTY = stringPreferencesKey("difficulty")
        val QUESTION_COUNT = intPreferencesKey("default_question_count")
        val EXPLAIN_ANSWERS = booleanPreferencesKey("explain_answers")
        val AI_STYLE = stringPreferencesKey("ai_response_style")
        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val STUDY_REMINDERS = booleanPreferencesKey("study_reminders")
        val QUIZ_REMINDERS = booleanPreferencesKey("quiz_reminders")
        val DAILY_TIPS = booleanPreferencesKey("daily_tips")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { prefs ->
            val defaults = AppSettings()
            AppSettings(
                themeMode = prefs[Keys.THEME_MODE].toEnum(defaults.themeMode),
                accent = prefs[Keys.ACCENT].toEnum(defaults.accent),
                fontSize = prefs[Keys.FONT_SIZE].toEnum(defaults.fontSize),
                preferredSubjects = prefs[Keys.PREFERRED_SUBJECTS].orEmpty(),
                difficulty = prefs[Keys.DIFFICULTY].toEnum(defaults.difficulty),
                defaultQuestionCount = (prefs[Keys.QUESTION_COUNT] ?: defaults.defaultQuestionCount)
                    .coerceIn(MIN_QUESTIONS, MAX_QUESTIONS),
                explainAnswers = prefs[Keys.EXPLAIN_ANSWERS] ?: defaults.explainAnswers,
                aiResponseStyle = prefs[Keys.AI_STYLE].toEnum(defaults.aiResponseStyle),
                remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: defaults.remindersEnabled,
                reminderHour = (prefs[Keys.REMINDER_HOUR] ?: defaults.reminderHour).coerceIn(0, 23),
                reminderMinute = (prefs[Keys.REMINDER_MINUTE] ?: defaults.reminderMinute)
                    .coerceIn(0, 59),
                studyReminders = prefs[Keys.STUDY_REMINDERS] ?: defaults.studyReminders,
                quizReminders = prefs[Keys.QUIZ_REMINDERS] ?: defaults.quizReminders,
                dailyLearningTips = prefs[Keys.DAILY_TIPS] ?: defaults.dailyLearningTips,
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) = put { it[Keys.THEME_MODE] = mode.name }

    suspend fun setAccent(accent: AccentPalette) = put { it[Keys.ACCENT] = accent.name }

    suspend fun setFontSize(fontSize: FontSizeOption) = put { it[Keys.FONT_SIZE] = fontSize.name }

    /** Replaces the whole preferred-subject set; the settings screen owns the list. */
    suspend fun setPreferredSubjects(subjects: Set<String>) = put {
        it[Keys.PREFERRED_SUBJECTS] = subjects
    }

    suspend fun setDifficulty(level: DifficultyLevel) = put { it[Keys.DIFFICULTY] = level.name }

    suspend fun setDefaultQuestionCount(count: Int) = put {
        it[Keys.QUESTION_COUNT] = count.coerceIn(MIN_QUESTIONS, MAX_QUESTIONS)
    }

    suspend fun setExplainAnswers(enabled: Boolean) = put { it[Keys.EXPLAIN_ANSWERS] = enabled }

    suspend fun setAiResponseStyle(style: AiResponseStyle) = put { it[Keys.AI_STYLE] = style.name }

    suspend fun setRemindersEnabled(enabled: Boolean) = put { it[Keys.REMINDERS_ENABLED] = enabled }

    suspend fun setReminderTime(hour: Int, minute: Int) = put {
        it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
        it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
    }

    suspend fun setStudyReminders(enabled: Boolean) = put { it[Keys.STUDY_REMINDERS] = enabled }

    suspend fun setQuizReminders(enabled: Boolean) = put { it[Keys.QUIZ_REMINDERS] = enabled }

    suspend fun setDailyLearningTips(enabled: Boolean) = put { it[Keys.DAILY_TIPS] = enabled }

    /** Puts every setting back to its default without touching notes or tasks. */
    suspend fun resetToDefaults() {
        context.settingsDataStore.edit { prefs -> prefs.clear() }
    }

    private suspend fun put(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        context.settingsDataStore.edit(block)
    }

    /** Reads a stored enum name, falling back to the default on unknown values. */
    private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T =
        this?.let { name -> enumValues<T>().firstOrNull { it.name == name } } ?: default

    companion object {
        const val MIN_QUESTIONS = 1
        const val MAX_QUESTIONS = 100
    }
}
