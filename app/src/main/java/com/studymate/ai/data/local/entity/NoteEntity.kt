package com.studymate.ai.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A note saved on the device. `id = 0` means "not yet inserted"; Room assigns
 * the real id automatically.
 */
@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis(),
)
