package com.vertex.terminal.data.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.vertex.terminal.core.api.result.errorOrNull
import com.vertex.terminal.core.api.result.valueOrNull
import com.vertex.terminal.data.database.api.model.PackageIndexEntry
import com.vertex.terminal.data.database.api.model.RepositoryDraft
import com.vertex.terminal.data.database.api.model.TransactionKind
import com.vertex.terminal.data.database.api.model.TransactionOrigin
import com.vertex.terminal.data.database.api.model.TransactionOutcome
import com.vertex.terminal.data.database.api.store.PackageTransactionStore
import com.vertex.terminal.data.database.api.store.RepositoryError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

@RunWith(AndroidJUnit4::class)
class PackageStoresTest {

    @get:Rule
    val database = InMemoryDatabaseRule()

    private val fingerprint = "0123 4567 89AB CDEF 0123 4567 89ab cdef 0123 4567"

    private fun repository(name: String, builtIn: Boolean = false) = RepositoryDraft(
        name = name,
        baseUrl = "https://packages.example.org/vertex/",
        suite = "stable",
        components = listOf("main"),
        signingKeyFingerprint = fingerprint,
        priority = 0,
        builtIn = builtIn,
    )

    private fun entry(repositoryId: Long, name: String, description: String) = PackageIndexEntry(
        repositoryId = repositoryId,
        name = name,
        version = "1.0",
        architecture = "aarch64",
        description = description,
        section = null,
        installedSizeKib = 10,
        downloadSizeBytes = 4_096,
        depends = null,
        homepage = null,
    )

    @Test
    fun addNormalizesUrlAndFingerprint() = runTest {
        val added = database.access.repositories.add(repository("Vertex")).valueOrNull()!!
        assertEquals("https://packages.example.org/vertex", added.baseUrl)
        assertEquals("0123456789ABCDEF0123456789ABCDEF01234567", added.signingKeyFingerprint)
        assertEquals(listOf("main"), added.components)
    }

    @Test
    fun addRefusesInsecureUrlsBadFingerprintsAndDuplicates() = runTest {
        val store = database.access.repositories
        store.add(repository("Vertex"))
        assertEquals(RepositoryError.NameInUse("vertex"), store.add(repository("vertex")).errorOrNull())
        assertEquals(
            RepositoryError.InsecureOrInvalidUrl("http://packages.example.org"),
            store.add(repository("Plain").copy(baseUrl = "http://packages.example.org")).errorOrNull(),
        )
        assertEquals(
            RepositoryError.InvalidFingerprint("ABC"),
            store.add(repository("Short").copy(signingKeyFingerprint = "ABC")).errorOrNull(),
        )
        assertEquals(
            RepositoryError.InvalidSuiteOrComponents,
            store.add(repository("Comp").copy(components = listOf("main extra"))).errorOrNull(),
        )
    }

    @Test
    fun builtInRepositoriesCannotBeDeleted() = runTest {
        val store = database.access.repositories
        val builtIn = store.add(repository("Vertex", builtIn = true)).valueOrNull()!!
        val custom = store.add(repository("Custom")).valueOrNull()!!

        assertEquals(RepositoryError.BuiltInRepository, store.delete(builtIn.id).errorOrNull())
        assertEquals(null, store.delete(custom.id).errorOrNull())
        assertEquals(listOf("Vertex"), store.observeRepositories().first().map { it.name })
    }

    @Test
    fun indexReplacementIsPerRepositoryAndSearchable() = runTest {
        val repoId = database.access.repositories.add(repository("Vertex")).valueOrNull()!!.id
        val index = database.access.packageIndex

        index.replaceForRepository(
            repoId,
            listOf(entry(repoId, "vim", "Vi IMproved"), entry(repoId, "neovim", "Fork of vim"), entry(repoId, "git", "VCS")),
        )
        assertEquals(3, index.observeCount().first())
        assertEquals(listOf("neovim", "vim"), index.search("VIM", limit = 10).first().map { it.name }.sorted())

        index.replaceForRepository(repoId, listOf(entry(repoId, "git", "VCS")))
        assertEquals(listOf("git"), index.search("", limit = 10).first().map { it.name })
    }

    @Test
    fun searchTreatsWildcardsLiterally() = runTest {
        val repoId = database.access.repositories.add(repository("Vertex")).valueOrNull()!!.id
        val index = database.access.packageIndex
        index.replaceForRepository(repoId, listOf(entry(repoId, "libc++", "C++ library"), entry(repoId, "abc", "letters")))

        assertEquals(emptyList(), index.search("%", limit = 10).first())
        assertEquals(listOf("libc++"), index.search("c+", limit = 10).first().map { it.name })
    }

    @Test
    fun deletingRepositoryDropsItsIndex() = runTest {
        val repoId = database.access.repositories.add(repository("Custom")).valueOrNull()!!.id
        database.access.packageIndex.replaceForRepository(repoId, listOf(entry(repoId, "vim", "editor")))

        database.access.repositories.delete(repoId)

        assertEquals(0, database.access.packageIndex.observeCount().first())
    }

    @Test
    fun entriesMustBelongToTheRepositoryBeingReplaced() = runTest {
        assertFailsWith<IllegalArgumentException> {
            database.access.packageIndex.replaceForRepository(1, listOf(entry(2, "vim", "editor")))
        }
    }

    @Test
    fun transactionsRecordLifecycleAndTruncateLogs() = runTest {
        val store = database.access.packageTransactions
        val id = store.begin(TransactionKind.INSTALL, listOf("vim", "git"), TransactionOrigin.UI)
        database.clock.advanceBy(500)

        assertTrue(store.finish(id, TransactionOutcome.SUCCEEDED, 0, "x".repeat(20_000)))

        val record = store.get(id)!!
        assertEquals(listOf("vim", "git"), record.packages)
        assertEquals(TransactionOutcome.SUCCEEDED, record.outcome)
        assertEquals(record.startedAtEpochMillis + 500, record.finishedAtEpochMillis)
        assertEquals(PackageTransactionStore.MAX_LOG_EXCERPT_CHARS, record.logExcerpt!!.length)
    }

    @Test
    fun interruptedTransactionsAreCancelled() = runTest {
        val store = database.access.packageTransactions
        val running = store.begin(TransactionKind.UPGRADE, emptyList(), TransactionOrigin.UPDATE_CHECK)
        val done = store.begin(TransactionKind.REMOVE, listOf("vim"), TransactionOrigin.CLI_BRIDGE)
        store.finish(done, TransactionOutcome.FAILED, 100, null)

        assertEquals(1, store.cancelInterrupted())
        assertEquals(TransactionOutcome.CANCELLED, store.get(running)!!.outcome)
        assertEquals(TransactionOutcome.FAILED, store.get(done)!!.outcome)
    }

    @Test
    fun historyIsTrimmedToItsCap() = runTest {
        val store = database.access.packageTransactions
        repeat(PackageTransactionStore.MAX_HISTORY + 5) {
            database.clock.advanceBy(1)
            store.begin(TransactionKind.UPDATE_INDEX, emptyList(), TransactionOrigin.UPDATE_CHECK)
        }
        assertEquals(PackageTransactionStore.MAX_HISTORY, store.observeRecent(Int.MAX_VALUE).first().size)
    }
}
