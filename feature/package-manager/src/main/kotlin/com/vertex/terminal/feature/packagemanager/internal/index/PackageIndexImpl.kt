package com.vertex.terminal.feature.packagemanager.internal.index

import com.vertex.terminal.core.api.dispatch.DispatcherProvider
import com.vertex.terminal.data.database.api.PackageIndexDao
import com.vertex.terminal.feature.packagemanager.api.PackageIndex
import com.vertex.terminal.feature.packagemanager.api.model.Package
import com.vertex.terminal.feature.packagemanager.internal.mapper.toPackage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class PackageIndexImpl @Inject constructor(
    private val packageIndexDao: PackageIndexDao,
    private val dispatchers: DispatcherProvider,
) : PackageIndex {

    override fun searchPackages(query: String): Flow<List<Package>> {
        if (query.isBlank()) return flowOf(emptyList())
        val escaped = PackageIndexDao.escapeForLike(query)
        return flow {
            emit(packageIndexDao.search(escaped))
        }
            .map { list -> list.map { it.toPackage() } }
            .flowOn(dispatchers.io)
    }

    override suspend fun getPackage(name: String): Package? = withContext(dispatchers.io) {
        packageIndexDao.getByName(name).firstOrNull()?.toPackage()
    }

    override fun getPackagesByRepository(repositoryId: Long): Flow<List<Package>> =
        packageIndexDao.flowByRepository(repositoryId)
            .map { list -> list.map { it.toPackage() } }
            .flowOn(dispatchers.io)
}
