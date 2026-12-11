package com.studymate.ai.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.studymate.ai.data.local.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

/**
 * Database operations for planner tasks.
 * The ORDER BY keeps uncompleted tasks first, sorts dated tasks before
 * undated ones, and shows completed tasks at the bottom.
 */
@Dao
interface TaskDao {

    @Query(
        """
        SELECT * FROM tasks
        ORDER BY isDone ASC,
                 CASE WHEN dueAt IS NULL THEN 1 ELSE 0 END ASC,
                 dueAt ASC,
                 createdAt DESC
        """
    )
    fun observeAll(): Flow<List<TaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Delete
    suspend fun delete(task: TaskEntity)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()
}
