package com.vertex.terminal.feature.packagemanager.api

import com.vertex.terminal.core.api.result.Outcome
import com.vertex.terminal.feature.packagemanager.api.model.Repository
import kotlinx.coroutines.flow.Flow

public interface RepositoryManager {
    public fun getRepositories(): Flow<List<Repository>>

    public suspend fun addRepository(
        name: String,
        url: String,
        components: String,
    ): Outcome<Repository, RepositoryError>

    public suspend fun removeRepository(id: Long): Outcome<Unit, RepositoryError>

    public suspend fun setEnabled(id: Long, enabled: Boolean)

    /** Fetches and rebuilds the package index for one repository. Returns count of packages indexed. */
    public suspend fun fetchIndex(id: Long): Outcome<Int, RepositoryError>

    /** Fetches indexes for all enabled repositories. Returns a map from repository ID to outcome. */
    public suspend fun fetchAllIndexes(): Map<Long, Outcome<Int, RepositoryError>>
}
