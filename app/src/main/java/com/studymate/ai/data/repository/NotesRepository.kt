package com.studymate.ai.data.repository

import com.studymate.ai.data.local.dao.NoteDao
import com.studymate.ai.data.local.entity.NoteEntity
import kotlinx.coroutines.flow.Flow

/** Single source of truth for saved notes. */
class NotesRepository(private val noteDao: NoteDao) {

    val notes: Flow<List<NoteEntity>> = noteDao.observeAll()

    suspend fun getNote(noteId: Long): NoteEntity? = noteDao.getById(noteId)

    /**
     * Inserts a new note (when [noteId] is 0) or updates an existing one.
     * Returns the row id.
     */
    suspend fun saveNote(noteId: Long, title: String, content: String): Long {
        val note = NoteEntity(
            id = noteId,
            title = title.trim(),
            content = content,
            updatedAt = System.currentTimeMillis(),
        )
        return noteDao.upsert(note)
    }

    suspend fun deleteNote(note: NoteEntity) = noteDao.delete(note)

    suspend fun deleteNote(noteId: Long) = noteDao.deleteById(noteId)

    /** Used by "Delete all local data" in Settings. */
    suspend fun deleteAll() = noteDao.deleteAll()
}
