package com.vertex.terminal.data.database.internal.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.vertex.terminal.data.database.internal.entity.SessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
internal interface SessionDao {

    @Query("SELECT * FROM sessions ORDER BY sort_order, created_at")
    fun observeAll(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions ORDER BY sort_order, created_at")
    suspend fun getAllOrdered(): List<SessionEntity>

    @Query("SELECT * FROM sessions WHERE id = :id")
    suspend fun getById(id: String): SessionEntity?

    @Query("SELECT COALESCE(MAX(sort_order), -1) FROM sessions")
    suspend fun maxSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(session: SessionEntity)

    @Query("UPDATE sessions SET title = :title, last_active_at = :now WHERE id = :id")
    suspend fun updateTitle(id: String, title: String, now: Long): Int

    @Query("UPDATE sessions SET working_directory = :workingDirectory, last_active_at = :now WHERE id = :id")
    suspend fun updateWorkingDirectory(id: String, workingDirectory: String?, now: Long): Int

    @Query("UPDATE sessions SET state = :state, exit_code = :exitCode, last_active_at = :now WHERE id = :id")
    suspend fun updateState(id: String, state: String, exitCode: Int?, now: Long): Int

    @Query("UPDATE sessions SET sort_order = :sortOrder WHERE id = :id")
    suspend fun updateSortOrder(id: String, sortOrder: Int): Int

    @Query("UPDATE sessions SET state = :killedState, last_active_at = :now WHERE state IN (:liveStates)")
    suspend fun markLiveSessions(killedState: String, liveStates: List<String>, now: Long): Int

    @Query("DELETE FROM sessions WHERE id = :id")
    suspend fun deleteById(id: String): Int
}
