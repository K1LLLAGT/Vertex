package com.vertex.terminal.data.database.internal.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.vertex.terminal.data.database.internal.entity.PackageIndexEntity
import com.vertex.terminal.data.database.internal.entity.PackageTransactionEntity
import com.vertex.terminal.data.database.internal.entity.RepositoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
internal interface RepositoryDao {

    @Query("SELECT * FROM repositories ORDER BY priority, name COLLATE NOCASE")
    fun observeAll(): Flow<List<RepositoryEntity>>

    @Query("SELECT * FROM repositories WHERE id = :id")
    suspend fun getById(id: Long): RepositoryEntity?

    @Query("SELECT id FROM repositories WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findIdByName(name: String): Long?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(repository: RepositoryEntity): Long

    @Query("UPDATE repositories SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean): Int

    @Query("UPDATE repositories SET signing_key_fingerprint = :fingerprint WHERE id = :id")
    suspend fun setSigningKeyFingerprint(id: Long, fingerprint: String): Int

    @Query("UPDATE repositories SET last_fetched_at = :fetchedAt WHERE id = :id")
    suspend fun setLastFetchedAt(id: Long, fetchedAt: Long): Int

    @Query("DELETE FROM repositories WHERE id = :id AND built_in = 0")
    suspend fun deleteNonBuiltIn(id: Long): Int
}

@Dao
internal interface PackageIndexDao {

    @Query("SELECT * FROM package_index_cache WHERE name = :name ORDER BY repository_id")
    suspend fun getByName(name: String): List<PackageIndexEntity>

    @Query(
        """
        SELECT * FROM package_index_cache
        WHERE name LIKE :pattern ESCAPE '\' OR description LIKE :pattern ESCAPE '\'
        ORDER BY CASE WHEN name LIKE :pattern ESCAPE '\' THEN 0 ELSE 1 END, name
        LIMIT :limit
        """,
    )
    fun observeSearch(pattern: String, limit: Int): Flow<List<PackageIndexEntity>>

    @Query("SELECT COUNT(*) FROM package_index_cache")
    fun observeCount(): Flow<Int>

    @Query("DELETE FROM package_index_cache WHERE repository_id = :repositoryId")
    suspend fun deleteForRepository(repositoryId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<PackageIndexEntity>)
}

@Dao
internal interface PackageTransactionDao {

    @Query("SELECT * FROM package_transactions ORDER BY started_at DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<PackageTransactionEntity>>

    @Query("SELECT * FROM package_transactions WHERE id = :id")
    suspend fun getById(id: Long): PackageTransactionEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(transaction: PackageTransactionEntity): Long

    @Query(
        """
        UPDATE package_transactions
        SET outcome = :outcome, finished_at = :finishedAt, exit_code = :exitCode, log_excerpt = :logExcerpt
        WHERE id = :id
        """,
    )
    suspend fun finish(id: Long, outcome: String, finishedAt: Long, exitCode: Int?, logExcerpt: String?): Int

    @Query("UPDATE package_transactions SET outcome = :cancelled, finished_at = :now WHERE outcome = :running")
    suspend fun cancelRunning(running: String, cancelled: String, now: Long): Int

    @Query(
        """
        DELETE FROM package_transactions WHERE id NOT IN (
            SELECT id FROM package_transactions ORDER BY started_at DESC, id DESC LIMIT :keep
        )
        """,
    )
    suspend fun trimTo(keep: Int)
}
