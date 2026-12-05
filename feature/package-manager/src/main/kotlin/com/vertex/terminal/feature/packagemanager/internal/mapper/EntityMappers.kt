package com.vertex.terminal.feature.packagemanager.internal.mapper

import com.vertex.terminal.data.database.internal.entity.PackageIndexEntryEntity
import com.vertex.terminal.data.database.internal.entity.PackageTransactionEntity
import com.vertex.terminal.data.database.internal.entity.RepositoryEntity
import com.vertex.terminal.feature.packagemanager.api.model.FetchStatus
import com.vertex.terminal.feature.packagemanager.api.model.Package
import com.vertex.terminal.feature.packagemanager.api.model.PackageTransaction
import com.vertex.terminal.feature.packagemanager.api.model.Repository
import com.vertex.terminal.feature.packagemanager.api.model.TransactionOperation
import com.vertex.terminal.feature.packagemanager.api.model.TransactionStatus
import com.vertex.terminal.feature.packagemanager.api.model.TransactionTrigger
import org.json.JSONArray

internal fun RepositoryEntity.toRepository(): Repository = Repository(
    id = id,
    name = name,
    url = url,
    components = components.split(" ").filter { it.isNotBlank() },
    isEnabled = isEnabled,
    priority = priority,
    lastFetchStatus = when (lastFetchStatus) {
        "success" -> FetchStatus.SUCCESS
        "failed" -> FetchStatus.FAILED
        else -> FetchStatus.NEVER
    },
    lastFetchAtMs = lastFetchAtMs,
)

internal fun PackageIndexEntryEntity.toPackage(): Package = Package(
    name = packageName,
    version = version,
    repositoryId = repositoryId,
    architecture = architecture,
    installedSize = installedSize,
    downloadSize = downloadSize,
    section = section,
    description = description,
    longDescription = longDescription,
    depends = JSONArray(depends).toStringList(),
    conflicts = JSONArray(conflicts).toStringList(),
    replaces = JSONArray(replaces).toStringList(),
    provides = JSONArray(provides).toStringList(),
    homepage = homepage,
    filename = filename,
    sha256 = sha256,
)

internal fun PackageTransactionEntity.toTransaction(): PackageTransaction = PackageTransaction(
    id = id,
    operation = when (operation) {
        "install" -> TransactionOperation.INSTALL
        "remove" -> TransactionOperation.REMOVE
        "upgrade" -> TransactionOperation.UPGRADE
        "purge" -> TransactionOperation.PURGE
        else -> TransactionOperation.INSTALL
    },
    packages = JSONArray(packages).toStringList(),
    triggeredBy = when (triggeredBy) {
        "ui" -> TransactionTrigger.UI
        "cli" -> TransactionTrigger.CLI
        "auto-update" -> TransactionTrigger.AUTO_UPDATE
        else -> TransactionTrigger.UI
    },
    startedAtMs = startedAtMs,
    completedAtMs = completedAtMs,
    status = when (status) {
        "running" -> TransactionStatus.RUNNING
        "success" -> TransactionStatus.SUCCESS
        "failed" -> TransactionStatus.FAILED
        "cancelled" -> TransactionStatus.CANCELLED
        else -> TransactionStatus.FAILED
    },
    logExcerpt = logExcerpt,
    errorMessage = errorMessage,
)

private fun JSONArray.toStringList(): List<String> = (0 until length()).map { getString(it) }
