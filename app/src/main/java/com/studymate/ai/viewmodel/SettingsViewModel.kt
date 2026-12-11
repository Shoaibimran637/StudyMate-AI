package com.studymate.ai.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.studymate.ai.R
import com.studymate.ai.data.local.entity.SubjectEntity
import com.studymate.ai.data.repository.NotesRepository
import com.studymate.ai.data.repository.PlannerRepository
import com.studymate.ai.data.repository.SettingsRepository
import com.studymate.ai.model.AccentPalette
import com.studymate.ai.model.AiResponseStyle
import com.studymate.ai.model.AppSettings
import com.studymate.ai.model.DifficultyLevel
import com.studymate.ai.model.FontSizeOption
import com.studymate.ai.model.ThemeMode
import com.studymate.ai.notifications.ReminderScheduler
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Owns the settings screen state.
 *
 * Every setter writes straight to [SettingsRepository], which is the only
 * place preferences are persisted. Because the root theme collects the same
 * flow, appearance changes repaint the whole app immediately. Notification
 * changes re-arm the daily alarm in the same step, so a switch is never just
 * cosmetic.
 */
class SettingsViewModel(
    application: Application,
    private val settingsRepository: SettingsRepository,
    private val plannerRepository: PlannerRepository,
    private val notesRepository: NotesRepository,
) : AndroidViewModel(application) {

    val settings: StateFlow<AppSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppSettings(),
    )

    /** Subject names offered as "preferred study subjects". */
    val subjects: StateFlow<List<SubjectEntity>> = plannerRepository.subjects.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    private val _messages = Channel<Int>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    init {
        // Alarms do not survive an app data clear or a reinstall; re-arm on start.
        viewModelScope.launch { syncReminders() }
    }

    fun setThemeMode(mode: ThemeMode) = update { settingsRepository.setThemeMode(mode) }

    fun setAccent(accent: AccentPalette) = update { settingsRepository.setAccent(accent) }

    fun setFontSize(fontSize: FontSizeOption) = update { settingsRepository.setFontSize(fontSize) }

    /** Adds the subject when missing, removes it when already selected. */
    fun togglePreferredSubject(subject: String) = update {
        val current = settingsRepository.settings.first().preferredSubjects
        val next = if (subject in current) current - subject else current + subject
        settingsRepository.setPreferredSubjects(next)
    }

    fun setDifficulty(level: DifficultyLevel) = update {
        settingsRepository.setDifficulty(level)
    }

    fun setDefaultQuestionCount(count: Int) = update {
        settingsRepository.setDefaultQuestionCount(count)
    }

    fun setExplainAnswers(enabled: Boolean) = update {
        settingsRepository.setExplainAnswers(enabled)
    }

    fun setAiResponseStyle(style: AiResponseStyle) = update {
        settingsRepository.setAiResponseStyle(style)
    }

    fun setRemindersEnabled(enabled: Boolean) = update {
        settingsRepository.setRemindersEnabled(enabled)
        if (enabled) _messages.trySend(R.string.settings_reminders_on)
    }

    fun setReminderTime(hour: Int, minute: Int) = update {
        settingsRepository.setReminderTime(hour, minute)
    }

    fun setStudyReminders(enabled: Boolean) = update {
        settingsRepository.setStudyReminders(enabled)
    }

    fun setQuizReminders(enabled: Boolean) = update {
        settingsRepository.setQuizReminders(enabled)
    }

    fun setDailyLearningTips(enabled: Boolean) = update {
        settingsRepository.setDailyLearningTips(enabled)
    }

    /** Empties the app cache directory. Notes and tasks live in Room, so they stay. */
    fun clearCache() {
        viewModelScope.launch {
            runCatching { getApplication<Application>().cacheDir?.listFiles()?.forEach { it.deleteRecursively() } }
            _messages.send(R.string.settings_cache_cleared)
        }
    }

    /** Puts every preference back to its default and re-arms (or cancels) alarms. */
    fun resetPreferences() {
        viewModelScope.launch {
            settingsRepository.resetToDefaults()
            syncReminders()
            _messages.send(R.string.settings_preferences_reset)
        }
    }

    /** Deletes every note and task. Subjects and the profile are kept. */
    fun deleteAllData() {
        viewModelScope.launch {
            notesRepository.deleteAll()
            plannerRepository.deleteAllTasks()
            _messages.send(R.string.settings_data_deleted)
        }
    }

    /** Persists a change, then keeps the scheduled alarm in sync with it. */
    private fun update(block: suspend () -> Unit) {
        viewModelScope.launch {
            block()
            syncReminders()
        }
    }

    private suspend fun syncReminders() {
        ReminderScheduler.sync(
            context = getApplication(),
            settings = settingsRepository.settings.first(),
        )
    }
}
