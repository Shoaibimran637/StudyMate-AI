package com.studymate.ai.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A homework / revision task. [dueAt] is midnight of the chosen day or null when
 * the learner did not set a date. [priority] uses the constants in TaskPriority.
 */
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subjectId: Long? = null,
    val dueAt: Long? = null,
    val priority: Int = 1,
    val isDone: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)
