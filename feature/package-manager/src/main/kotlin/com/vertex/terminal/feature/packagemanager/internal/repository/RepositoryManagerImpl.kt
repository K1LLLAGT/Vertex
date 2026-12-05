package com.vertex.terminal.feature.packagemanager.internal.repository

import com.vertex.terminal.core.api.dispatch.DispatcherProvider
import com.vertex.terminal.core.api.result.Outcome
import com.vertex.terminal.core.api.result.outcomeFailure
import com.vertex.terminal.core.api.result.outcomeSuccess
import com.vertex.terminal.core.api.time.Clock
import com.vertex.terminal.data.database.api.PackageIndexDao
import com.vertex.terminal.data.database.api.RepositoryDao
import com.vertex.terminal.data.database.internal.entity.PackageIndexEntryEntity
import com.vertex.terminal.data.database.internal.entity.RepositoryEntity
import com.vertex.terminal.feature.packagemanager.api.RepositoryError
import com.vertex.terminal.feature.packagemanager.api.RepositoryManager
import com.vertex.terminal.feature.packagemanager.api.model.Repository
import com.vertex.terminal.feature.packagemanager.internal.mapper.toRepository
import com.vertex.terminal.feature.packagemanager.internal.parser.PackagesControlParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.IOException
import java.io.InputStream
import java.util.zip.GZIPInputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class RepositoryManagerImpl @Inject constructor(
    private val repositoryDao: RepositoryDao,
    private val packageIndexDao: PackageIndexDao,
    private val okHttpClient: OkHttpClient,
    private val dispatchers: DispatcherProvider,
    private val clock: Clock,
) : RepositoryManager {

    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)
    private val parser = PackagesControlParser()

    init {
        scope.launch {
            val repos = repositoryDao.flowAll().first()
            if (repos.isEmpty()) {
                repositoryDao.insert(
                    RepositoryEntity(
                        name = "Termux Main",
                        url = "https://packages.termux.dev/apt/termux-main",
                        components = "stable",
                        isEnabled = true,
                        priority = 0,
                        signingKeyFingerprint = null,
                        lastFetchAtMs = null,
                        lastFetchStatus = "never",
                        createdAtMs = clock.nowMillis(),
                    ),
                )
            }
        }
    }

    override fun getRepositories(): Flow<List<Repository>> =
        repositoryDao.flowAll().map { list -> list.map { it.toRepository() } }

    override suspend fun addRepository(
        name: String,
        url: String,
        components: String,
    ): Outcome<Repository, RepositoryError> = withContext(dispatchers.io) {
        if (url.isBlank() || (!url.startsWith("http://") && !url.startsWith("https://"))) {
            return@withContext outcomeFailure(RepositoryError.InvalidUrl(url))
        }

        val existing = repositoryDao.flowAll().first()
        if (existing.any { it.url == url }) {
            return@withContext outcomeFailure(RepositoryError.AlreadyExists)
        }

        val entity = RepositoryEntity(
            name = name,
            url = url.trimEnd('/'),
            components = components,
            isEnabled = true,
            priority = existing.size,
            signingKeyFingerprint = null,
            lastFetchAtMs = null,
            lastFetchStatus = "never",
            createdAtMs = clock.nowMillis(),
        )
        val id = repositoryDao.insert(entity)
        val inserted = repositoryDao.getById(id) ?: return@withContext outcomeFailure(
            RepositoryError.NotFound(id),
        )
        outcomeSuccess(inserted.toRepository())
    }

    override suspend fun removeRepository(id: Long): Outcome<Unit, RepositoryError> =
        withContext(dispatchers.io) {
            val deleted = repositoryDao.deleteById(id)
            if (deleted == 0) {
                outcomeFailure(RepositoryError.NotFound(id))
            } else {
                packageIndexDao.deleteByRepository(id)
                outcomeSuccess(Unit)
            }
        }

    override suspend fun setEnabled(id: Long, enabled: Boolean) = withContext(dispatchers.io) {
        val entity = repositoryDao.getById(id) ?: return@withContext
        repositoryDao.update(entity.copy(isEnabled = enabled))
    }

    override suspend fun fetchIndex(id: Long): Outcome<Int, RepositoryError> =
        withContext(dispatchers.io) {
            val repo = repositoryDao.getById(id)
                ?: return@withContext outcomeFailure(RepositoryError.NotFound(id))

            val components = repo.components.split(" ").filter { it.isNotBlank() }
            val allEntries = mutableListOf<PackageIndexEntryEntity>()

            for (component in components) {
                val url = "${repo.url}/dists/$component/binary-arm64/Packages.gz"
                val fetchResult = fetchAndParsePackages(url, repo.id, repo.url)
                when (fetchResult) {
                    is Outcome.Failure -> {
                        repositoryDao.updateLastFetch(id, clock.nowMillis(), "failed")
                        return@withContext outcomeFailure(fetchResult.error)
                    }
                    is Outcome.Success -> allEntries.addAll(fetchResult.value)
                }
            }

            packageIndexDao.deleteByRepository(id)
            packageIndexDao.upsertAll(allEntries)
            repositoryDao.updateLastFetch(id, clock.nowMillis(), "success")

            outcomeSuccess(allEntries.size)
        }

    override suspend fun fetchAllIndexes(): Map<Long, Outcome<Int, RepositoryError>> =
        withContext(dispatchers.io) {
            val enabled = repositoryDao.flowEnabled().first()
            enabled.associate { repo ->
                repo.id to fetchIndex(repo.id)
            }
        }

    private fun fetchAndParsePackages(
        url: String,
        repositoryId: Long,
        baseUrl: String,
    ): Outcome<List<PackageIndexEntryEntity>, RepositoryError> {
        val request = Request.Builder().url(url).build()

        val responseBody = try {
            val response = okHttpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                return outcomeFailure(
                    RepositoryError.NetworkFailure("HTTP ${response.code} fetching $url"),
                )
            }
            response.body ?: return outcomeFailure(
                RepositoryError.NetworkFailure("Empty response body from $url"),
            )
        } catch (e: IOException) {
            return outcomeFailure(RepositoryError.NetworkFailure("Network error fetching $url: ${e.message}"))
        }

        val text = try {
            decompressGzip(responseBody.byteStream())
        } catch (e: IOException) {
            return outcomeFailure(RepositoryError.ParseFailure("Failed to decompress Packages.gz from $url: ${e.message}"))
        }

        return try {
            val stanzas = parser.parse(text)
            val nowMs = clock.nowMillis()
            val entries = stanzas.mapNotNull { stanza ->
                stanzaToEntity(stanza, repositoryId, baseUrl, nowMs)
            }
            outcomeSuccess(entries)
        } catch (e: Exception) {
            outcomeFailure(RepositoryError.ParseFailure("Failed to parse Packages from $url: ${e.message}"))
        }
    }

    private fun decompressGzip(stream: InputStream): String =
        GZIPInputStream(stream).bufferedReader(Charsets.UTF_8).readText()

    private fun stanzaToEntity(
        stanza: Map<String, String>,
        repositoryId: Long,
        baseUrl: String,
        nowMs: Long,
    ): PackageIndexEntryEntity? {
        val packageName = stanza["Package"] ?: return null
        val version = stanza["Version"] ?: return null
        val architecture = stanza["Architecture"] ?: ""
        val filename = stanza["Filename"] ?: return null

        val installedSizeKb = stanza["Installed-Size"]?.toLongOrNull() ?: 0L
        val downloadSize = stanza["Size"]?.toLongOrNull() ?: 0L

        val descriptionRaw = stanza["Description"] ?: ""
        val descriptionLines = descriptionRaw.split("\n")
        val description = descriptionLines.firstOrNull() ?: ""
        val longDescription = descriptionLines.drop(1).joinToString("\n")

        return PackageIndexEntryEntity(
            repositoryId = repositoryId,
            packageName = packageName,
            version = version,
            architecture = architecture,
            installedSize = installedSizeKb * 1024L,
            downloadSize = downloadSize,
            section = stanza["Section"] ?: "",
            priority = stanza["Priority"] ?: "",
            maintainer = stanza["Maintainer"] ?: "",
            homepage = stanza["Homepage"] ?: "",
            description = description,
            longDescription = longDescription,
            depends = parseDependencyField(stanza["Depends"]),
            conflicts = parseDependencyField(stanza["Conflicts"]),
            replaces = parseDependencyField(stanza["Replaces"]),
            provides = parseDependencyField(stanza["Provides"]),
            filename = filename,
            sha256 = stanza["SHA256"] ?: "",
            indexedAtMs = nowMs,
        )
    }

    private fun parseDependencyField(raw: String?): String {
        if (raw.isNullOrBlank()) return "[]"
        val deps = raw.split(", ").map { dep ->
            dep.replace(Regex("""\s*\([^)]*\)"""), "").trim()
        }.filter { it.isNotBlank() }
        val array = JSONArray()
        deps.forEach { array.put(it) }
        return array.toString()
    }
}
