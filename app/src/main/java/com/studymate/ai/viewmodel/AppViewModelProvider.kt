package com.studymate.ai.viewmodel

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.studymate.ai.StudyMateApp

/**
 * Builds every ViewModel with its dependencies. Kept in one file so it is easy
 * to see how the app is wired without a DI framework.
 */
object AppViewModelProvider {

    private val CreationExtras.app: StudyMateApp
        get() = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as StudyMateApp

    val factory = viewModelFactory {
        initializer { SplashViewModel(app.container.profileRepository) }
        initializer { OnboardingViewModel(app.container.profileRepository) }
        initializer {
            DashboardViewModel(
                profileRepository = app.container.profileRepository,
                plannerRepository = app.container.plannerRepository,
            )
        }
        initializer {
            ChatViewModel(
                aiService = app.container.aiService,
                settingsRepository = app.container.settingsRepository,
            )
        }
        initializer {
            QuizViewModel(
                aiService = app.container.aiService,
                settingsRepository = app.container.settingsRepository,
            )
        }
        initializer {
            SettingsViewModel(
                application = app,
                settingsRepository = app.container.settingsRepository,
                plannerRepository = app.container.plannerRepository,
                notesRepository = app.container.notesRepository,
            )
        }
        initializer {
            PlannerViewModel(
                plannerRepository = app.container.plannerRepository,
                profileRepository = app.container.profileRepository,
            )
        }
        initializer { NotesViewModel(app.container.notesRepository) }
        initializer {
            ProfileViewModel(
                profileRepository = app.container.profileRepository,
                aiService = app.container.aiService,
            )
        }
    }

    /** Editor ViewModels depend on the note being edited, so they need a key. */
    fun noteEditorFactory(noteId: Long): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            NoteEditorViewModel(
                noteId = noteId,
                notesRepository = app.container.notesRepository,
                aiService = app.container.aiService,
            )
        }
    }
}
