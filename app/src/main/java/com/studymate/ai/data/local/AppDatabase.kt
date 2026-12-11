package com.studymate.ai.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.studymate.ai.data.local.dao.NoteDao
import com.studymate.ai.data.local.dao.SubjectDao
import com.studymate.ai.data.local.dao.TaskDao
import com.studymate.ai.data.local.entity.NoteEntity
import com.studymate.ai.data.local.entity.SubjectEntity
import com.studymate.ai.data.local.entity.TaskEntity
import com.studymate.ai.utils.AppConstants

/**
 * The on-device SQLite database. It holds notes, tasks, and subjects only.
 * Profile statistics live in DataStore because they are simple preferences.
 */
@Database(
    entities = [NoteEntity::class, TaskEntity::class, SubjectEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun noteDao(): NoteDao
    abstract fun taskDao(): TaskDao
    abstract fun subjectDao(): SubjectDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        /** Returns the single shared database instance (thread-safe). */
        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    AppConstants.DATABASE_NAME,
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
    }
}
