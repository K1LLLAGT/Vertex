package com.vertex.terminal.feature.packagemanager.api

import com.vertex.terminal.core.api.result.Outcome
import com.vertex.terminal.feature.packagemanager.api.model.PackageTransaction
import kotlinx.coroutines.flow.Flow

public interface PackageInstaller {
    public suspend fun install(packageName: String): Outcome<Unit, InstallError>

    public suspend fun remove(packageName: String): Outcome<Unit, InstallError>

    public suspend fun upgrade(packageName: String): Outcome<Unit, InstallError>

    public fun getTransactions(): Flow<List<PackageTransaction>>

    public suspend fun getTransaction(id: Long): PackageTransaction?
}
