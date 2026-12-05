package com.vertex.terminal.feature.packagemanager.internal.install

import android.content.Context
import com.vertex.terminal.core.api.dispatch.DispatcherProvider
import com.vertex.terminal.core.api.result.Outcome
import com.vertex.terminal.core.api.result.outcomeFailure
import com.vertex.terminal.core.api.result.outcomeSuccess
import com.vertex.terminal.core.api.time.Clock
import com.vertex.terminal.data.database.api.PackageIndexDao
import com.vertex.terminal.data.database.api.PackageTransactionDao
import com.vertex.terminal.data.database.api.RepositoryDao
import com.vertex.terminal.data.database.internal.entity.PackageTransactionEntity
import com.vertex.terminal.feature.packagemanager.api.InstallError
import com.vertex.terminal.feature.packagemanager.api.PackageInstaller
import com.vertex.terminal.feature.packagemanager.api.model.PackageTransaction
import com.vertex.terminal.feature.packagemanager.internal.mapper.toTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class PackageInstallerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val packageIndexDao: PackageIndexDao,
    private val repositoryDao: RepositoryDao,
    private val transactionDao: PackageTransactionDao,
    private val okHttpClient: OkHttpClient,
    private val dispatchers: DispatcherProvider,
    private val clock: Clock,
) : PackageInstaller {

    private val dpkgPath = "/data/data/com.vertex.terminal/files/usr/bin/dpkg"

    override suspend fun install(packageName: String): Outcome<Unit, InstallError> =
        withContext(dispatchers.io) {
            val entries = packageIndexDao.getByName(packageName)
            if (entries.isEmpty()) {
                return@withContext outcomeFailure(InstallError.PackageNotFound(packageName))
            }
            val entry = entries.first()
            val repo = repositoryDao.getById(entry.repositoryId)
                ?: return@withContext outcomeFailure(
                    InstallError.DownloadFailure("Repository ${entry.repositoryId} not found for package $packageName"),
                )
            val downloadUrl = "${repo.url}/${entry.filename}"

            runInstallOperation(
                packageName = packageName,
                downloadUrl = downloadUrl,
                expectedSha256 = entry.sha256,
                operation = "install",
                dpkgArgs = listOf(dpkgPath, "--install"),
            )
        }

    override suspend fun remove(packageName: String): Outcome<Unit, InstallError> =
        withContext(dispatchers.io) {
            val transactionId = createTransaction(packageName, "remove")
            runDpkg(
                args = listOf(dpkgPath, "--remove", packageName),
                transactionId = transactionId,
                packageName = packageName,
            )
        }

    override suspend fun upgrade(packageName: String): Outcome<Unit, InstallError> =
        withContext(dispatchers.io) {
            val entries = packageIndexDao.getByName(packageName)
            if (entries.isEmpty()) {
                return@withContext outcomeFailure(InstallError.PackageNotFound(packageName))
            }
            val entry = entries.first()
            val repo = repositoryDao.getById(entry.repositoryId)
                ?: return@withContext outcomeFailure(
                    InstallError.DownloadFailure("Repository ${entry.repositoryId} not found for package $packageName"),
                )
            val downloadUrl = "${repo.url}/${entry.filename}"

            runInstallOperation(
                packageName = packageName,
                downloadUrl = downloadUrl,
                expectedSha256 = entry.sha256,
                operation = "upgrade",
                dpkgArgs = listOf(dpkgPath, "--install"),
            )
        }

    override fun getTransactions(): Flow<List<PackageTransaction>> =
        transactionDao.flowRecent(50).map { list -> list.map { it.toTransaction() } }

    override suspend fun getTransaction(id: Long): PackageTransaction? =
        withContext(dispatchers.io) {
            transactionDao.getById(id)?.toTransaction()
        }

    private suspend fun runInstallOperation(
        packageName: String,
        downloadUrl: String,
        expectedSha256: String,
        operation: String,
        dpkgArgs: List<String>,
    ): Outcome<Unit, InstallError> {
        val transactionId = createTransaction(packageName, operation)

        val debFile = File(context.cacheDir, "$packageName.deb")
        val downloadResult = downloadFile(downloadUrl, debFile)
        if (downloadResult is Outcome.Failure) {
            updateTransactionFailed(transactionId, "", downloadResult.error.message)
            return downloadResult
        }

        if (!verifyChecksum(debFile, expectedSha256)) {
            debFile.delete()
            updateTransactionFailed(transactionId, "", "SHA-256 checksum mismatch")
            return outcomeFailure(InstallError.ChecksumMismatch(packageName))
        }

        return runDpkg(
            args = dpkgArgs + listOf(debFile.absolutePath),
            transactionId = transactionId,
            packageName = packageName,
        ).also { debFile.delete() }
    }

    private fun downloadFile(url: String, dest: File): Outcome<Unit, InstallError> {
        val request = Request.Builder().url(url).build()
        return try {
            val response = okHttpClient.newCall(request).execute()
            if (!response.isSuccessful) {
                return outcomeFailure(InstallError.DownloadFailure("HTTP ${response.code} from $url"))
            }
            val body = response.body
                ?: return outcomeFailure(InstallError.DownloadFailure("Empty response body from $url"))
            body.byteStream().use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            outcomeSuccess(Unit)
        } catch (e: IOException) {
            outcomeFailure(InstallError.DownloadFailure("Download failed: ${e.message}"))
        }
    }

    private fun verifyChecksum(file: File, expectedSha256: String): Boolean {
        if (expectedSha256.isBlank()) return true
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { stream ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var read = stream.read(buffer)
            while (read != -1) {
                digest.update(buffer, 0, read)
                read = stream.read(buffer)
            }
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        return actual.equals(expectedSha256, ignoreCase = true)
    }

    private suspend fun runDpkg(
        args: List<String>,
        transactionId: Long,
        packageName: String,
    ): Outcome<Unit, InstallError> {
        return try {
            val process = ProcessBuilder(args)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().readText()
            val exitCode = process.waitFor()

            val logExcerpt = output.takeLast(MAX_LOG_EXCERPT_CHARS)

            if (exitCode == 0) {
                transactionDao.updateStatus(
                    id = transactionId,
                    status = "success",
                    completedAtMs = clock.nowMillis(),
                    logExcerpt = logExcerpt,
                    errorMessage = null,
                )
                outcomeSuccess(Unit)
            } else {
                val errorMessage = "dpkg exited with code $exitCode for package $packageName"
                updateTransactionFailed(transactionId, logExcerpt, errorMessage)
                outcomeFailure(InstallError.ExecutionFailure(errorMessage))
            }
        } catch (e: IOException) {
            val errorMessage = "Failed to execute dpkg: ${e.message}"
            updateTransactionFailed(transactionId, "", errorMessage)
            outcomeFailure(InstallError.ExecutionFailure(errorMessage))
        }
    }

    private suspend fun createTransaction(packageName: String, operation: String): Long {
        val packagesJson = JSONArray().apply { put(packageName) }.toString()
        val entity = PackageTransactionEntity(
            operation = operation,
            packages = packagesJson,
            triggeredBy = "ui",
            startedAtMs = clock.nowMillis(),
            completedAtMs = null,
            status = "running",
            logExcerpt = "",
            errorMessage = null,
        )
        return transactionDao.insert(entity)
    }

    private suspend fun updateTransactionFailed(
        transactionId: Long,
        logExcerpt: String,
        errorMessage: String?,
    ) {
        transactionDao.updateStatus(
            id = transactionId,
            status = "failed",
            completedAtMs = clock.nowMillis(),
            logExcerpt = logExcerpt,
            errorMessage = errorMessage,
        )
    }

    private companion object {
        private const val MAX_LOG_EXCERPT_CHARS = 4096
    }
}
