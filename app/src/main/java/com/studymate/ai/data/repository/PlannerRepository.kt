package com.studymate.ai.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.studymate.ai.data.local.dao.SubjectDao
import com.studymate.ai.data.local.dao.TaskDao
import com.studymate.ai.data.local.entity.SubjectEntity
import com.studymate.ai.data.local.entity.TaskEntity
import com.studymate.ai.model.TaskPriority
import kotlinx.coroutines.flow.Flow

/**
 * Connects planner screens to the task/subject tables. Completing a pomodoro
 * also writes the study minutes into [ProfileRepository] so the dashboard and
 * streak stay in sync.
 */
class PlannerRepository(
    private val taskDao: TaskDao,
    private val subjectDao: SubjectDao,
    private val profileRepository: ProfileRepository,
) {

    val tasks: Flow<List<TaskEntity>> = taskDao.observeAll()
    val subjects: Flow<List<SubjectEntity>> = subjectDao.observeAll()

    suspend fun addTask(
        title: String,
        subjectId: Long?,
        dueAt: Long?,
        priority: Int = TaskPriority.MEDIUM,
    ) {
        if (title.isBlank()) return
        taskDao.upsert(
            TaskEntity(
                title = title.trim(),
                subjectId = subjectId,
                dueAt = dueAt,
                priority = priority,
            )
        )
    }

    suspend fun updateTask(task: TaskEntity) = taskDao.update(task)

    suspend fun setTaskDone(task: TaskEntity, done: Boolean) {
        taskDao.update(task.copy(isDone = done))
    }

    suspend fun deleteTask(task: TaskEntity) = taskDao.delete(task)

    /** Used by "Delete all local data" in Settings. Subjects are kept on purpose. */
    suspend fun deleteAllTasks() = taskDao.deleteAll()

    /** Adds a subject and returns false if a subject with that name exists. */
    suspend fun addSubject(name: String, colorArgb: Int): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return false
        return try {
            subjectDao.insert(SubjectEntity(name = trimmed, colorArgb = colorArgb))
            true
        } catch (duplicate: SQLiteConstraintException) {
            false
        }
    }

    /**
     * On first launch the planner is pre-filled with a few subjects so the app
     * feels ready to use. Users can add more from the subjects dialog.
     */
    suspend fun ensureDefaultSubjects() {
        if (subjectDao.count() > 0) return
        val defaults = listOf(
            SubjectEntity(name = "Mathematics", colorArgb = 0xFF6366F1.toInt()),
            SubjectEntity(name = "Science", colorArgb = 0xFF10B981.toInt()),
            SubjectEntity(name = "Languages", colorArgb = 0xFFF59E0B.toInt()),
            SubjectEntity(name = "History", colorArgb = 0xFFEC4899.toInt()),
        )
        defaults.forEach { subject ->
            try {
                subjectDao.insert(subject)
            } catch (ignored: SQLiteConstraintException) {
                // If two coroutines seed at once, the unique index wins.
            }
        }
    }

    /** Logs a completed focus session so streaks and daily goals update. */
    suspend fun recordFocusSession(minutes: Int) = profileRepository.recordFocusSession(minutes)
}
