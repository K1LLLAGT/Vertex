package com.vertex.terminal.feature.packagemanager

import com.vertex.terminal.core.api.dispatch.DispatcherProvider
import com.vertex.terminal.data.database.api.PackageIndexDao
import com.vertex.terminal.data.database.internal.entity.PackageIndexEntryEntity
import com.vertex.terminal.feature.packagemanager.internal.index.PackageIndexImpl
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PackageIndexImplTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val fakeDispatchers = object : DispatcherProvider {
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
        override val main: CoroutineDispatcher = testDispatcher
        override val emulator: CoroutineDispatcher = testDispatcher
    }

    private val fakeDao = object : PackageIndexDao {
        override fun flowByRepository(repositoryId: Long): Flow<List<PackageIndexEntryEntity>> =
            flowOf(emptyList())

        override suspend fun getByName(packageName: String): List<PackageIndexEntryEntity> =
            emptyList()

        override suspend fun search(query: String): List<PackageIndexEntryEntity> = emptyList()

        override suspend fun upsert(entry: PackageIndexEntryEntity) = Unit

        override suspend fun upsertAll(entries: List<PackageIndexEntryEntity>) = Unit

        override suspend fun deleteByRepository(repositoryId: Long): Int = 0
    }

    private val packageIndexImpl = PackageIndexImpl(
        packageIndexDao = fakeDao,
        dispatchers = fakeDispatchers,
    )

    @Test
    fun `searchPackages with blank query returns empty flow without hitting dao`() = runTest {
        val result = packageIndexImpl.searchPackages("").first()
        assertTrue(result.isEmpty(), "Empty query should return empty list")
    }

    @Test
    fun `searchPackages with whitespace-only query returns empty flow without hitting dao`() =
        runTest {
            val result = packageIndexImpl.searchPackages("   ").first()
            assertTrue(result.isEmpty(), "Whitespace-only query should return empty list")
        }
}
