package com.vertex.terminal.feature.packagemanager.api

import com.vertex.terminal.feature.packagemanager.api.model.Package
import kotlinx.coroutines.flow.Flow

public interface PackageIndex {
    public fun searchPackages(query: String): Flow<List<Package>>

    public suspend fun getPackage(name: String): Package?

    public fun getPackagesByRepository(repositoryId: Long): Flow<List<Package>>
}
