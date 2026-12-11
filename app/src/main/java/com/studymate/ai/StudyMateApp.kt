package com.studymate.ai

import android.app.Application
import android.content.Context
import com.studymate.ai.data.local.AppDatabase
import com.studymate.ai.data.remote.AiService
import com.studymate.ai.data.repository.NotesRepository
import com.studymate.ai.data.repository.PlannerRepository
import com.studymate.ai.data.repository.ProfileRepository
import com.studymate.ai.data.repository.SettingsRepository

/**
 * Application entry point.
 *
 * We create one shared "container" of dependencies here. Every ViewModel gets
 * its repositories from this container, which keeps the app simple to test and
 * avoids creating a new database connection for every screen.
 */
class StudyMateApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/**
 * Manual dependency container (no third-party DI framework needed).
 */
class AppContainer(context: Context) {

    private val database: AppDatabase = AppDatabase.getInstance(context)

    val profileRepository: ProfileRepository = ProfileRepository(context)

    /** Theme, accent, study, AI and reminder preferences. */
    val settingsRepository: SettingsRepository = SettingsRepository(context)

    val notesRepository: NotesRepository = NotesRepository(database.noteDao())

    val plannerRepository: PlannerRepository = PlannerRepository(
        taskDao = database.taskDao(),
        subjectDao = database.subjectDao(),
        profileRepository = profileRepository,
    )

    /**
     * Reads the key injected by Gradle from local.properties.
     * See app/build.gradle.kts and README.md.
     */
    val aiService: AiService = AiService(apiKey = BuildConfig.AI_API_KEY)
}
