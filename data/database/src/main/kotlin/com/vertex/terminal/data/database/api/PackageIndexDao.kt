package com.vertex.terminal.data.database.api

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.vertex.terminal.data.database.internal.entity.PackageIndexEntryEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data-access interface for [PackageIndexEntryEntity].
 *
 * The package index is rebuilt on each repository fetch; individual entries
 * are upserted (insert-or-replace on the unique [PackageIndexEntryEntity.packageName]
 * + [PackageIndexEntryEntity.repositoryId] pair) rather than wiped-and-rebuilt to
 * avoid invalidating observers for packages that have not changed.
 */
@Dao
public interface PackageIndexDao {

    // -------------------------------------------------------------------------
    // Reactive queries
    // -------------------------------------------------------------------------

    /**
     * Returns a [Flow] of all index entries for the given [repositoryId],
     * ordered by package name ascending.
     */
    @Query(
        "SELECT * FROM package_index WHERE repositoryId = :repositoryId ORDER BY packageName ASC",
    )
    public fun flowByRepository(repositoryId: Long): Flow<List<PackageIndexEntryEntity>>

    // -------------------------------------------------------------------------
    // One-shot reads
    // -------------------------------------------------------------------------

    /**
     * Returns all index entries with the given [packageName], across all repositories.
     * Multiple entries may be returned when the same package is available from
     * more than one repository.
     */
    @Query("SELECT * FROM package_index WHERE packageName = :packageName ORDER BY repositoryId ASC")
    public suspend fun getByName(packageName: String): List<PackageIndexEntryEntity>

    /**
     * Full-text search over package names and descriptions.
     *
     * [query] must already be escaped: `%` → `\%`, `_` → `\_`. The caller
     * (typically a ViewModel or use-case) is responsible for calling
     * [escapeForLike] before passing the user's input here. The SQL uses
     * `ESCAPE '\'` so SQLite treats the backslash-prefixed characters literally.
     *
     * For large indexes this is acceptable because:
     * - The package index is small (< 10 000 rows on typical setups)
     * - The [PackageIndexEntryEntity.packageName] column is indexed
     *
     * Results are ordered by exact package-name match first, then alphabetically.
     *
     * @param query escaped search term (see [escapeForLike])
     */
    @Query(
        """
        SELECT * FROM package_index
        WHERE packageName LIKE '%' || :query || '%' ESCAPE '\'
           OR description LIKE '%' || :query || '%' ESCAPE '\'
        ORDER BY
            CASE WHEN packageName = :query THEN 0 ELSE 1 END,
            packageName ASC
        """,
    )
    public suspend fun search(query: String): List<PackageIndexEntryEntity>

    public companion object {
        /** Escapes SQLite LIKE wildcards in [raw] so they match literally. */
        public fun escapeForLike(raw: String): String =
            raw.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
    }

    // -------------------------------------------------------------------------
    // Mutations
    // -------------------------------------------------------------------------

    /**
     * Upserts a single index entry. If a row with the same primary key already
     * exists it is replaced; otherwise a new row is inserted.
     */
    @Upsert
    public suspend fun upsert(entry: PackageIndexEntryEntity)

    /**
     * Upserts a batch of index entries in a single transaction.
     */
    @Upsert
    public suspend fun upsertAll(entries: List<PackageIndexEntryEntity>)

    /**
     * Deletes all index entries belonging to the repository with the given [repositoryId].
     * Called before re-indexing a repository to remove stale entries for packages
     * that are no longer published.
     *
     * @return the number of rows deleted.
     */
    @Query("DELETE FROM package_index WHERE repositoryId = :repositoryId")
    public suspend fun deleteByRepository(repositoryId: Long): Int
}
