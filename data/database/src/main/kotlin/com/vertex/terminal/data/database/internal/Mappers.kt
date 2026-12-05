package com.vertex.terminal.data.database.internal

import com.vertex.terminal.core.api.id.ProfileId
import com.vertex.terminal.core.api.id.SessionId
import com.vertex.terminal.data.database.api.model.AuditCategory
import com.vertex.terminal.data.database.api.model.AuditEventRecord
import com.vertex.terminal.data.database.api.model.AuditOutcome
import com.vertex.terminal.data.database.api.model.CapabilityGrantRecord
import com.vertex.terminal.data.database.api.model.EnvironmentVariable
import com.vertex.terminal.data.database.api.model.PackageIndexEntry
import com.vertex.terminal.data.database.api.model.PackageTransactionRecord
import com.vertex.terminal.data.database.api.model.PluginRecord
import com.vertex.terminal.data.database.api.model.PluginState
import com.vertex.terminal.data.database.api.model.ProfileRecord
import com.vertex.terminal.data.database.api.model.RepositoryRecord
import com.vertex.terminal.data.database.api.model.SessionRecord
import com.vertex.terminal.data.database.api.model.SessionState
import com.vertex.terminal.data.database.api.model.TransactionKind
import com.vertex.terminal.data.database.api.model.TransactionOrigin
import com.vertex.terminal.data.database.api.model.TransactionOutcome
import com.vertex.terminal.data.database.internal.entity.AuditEventEntity
import com.vertex.terminal.data.database.internal.entity.CapabilityGrantEntity
import com.vertex.terminal.data.database.internal.entity.PackageIndexEntity
import com.vertex.terminal.data.database.internal.entity.PackageTransactionEntity
import com.vertex.terminal.data.database.internal.entity.PluginEntity
import com.vertex.terminal.data.database.internal.entity.ProfileWithEnvironment
import com.vertex.terminal.data.database.internal.entity.RepositoryEntity
import com.vertex.terminal.data.database.internal.entity.SessionEntity

/** Separator for list columns whose items can never contain a space (apt components, package names). */
internal const val LIST_SEPARATOR: String = " "

internal fun List<String>.joinToColumn(): String = joinToString(LIST_SEPARATOR)

internal fun String.splitColumn(): List<String> =
    if (isEmpty()) emptyList() else split(LIST_SEPARATOR)

internal fun ProfileWithEnvironment.toRecord(): ProfileRecord = ProfileRecord(
    id = ProfileId(profile.id),
    name = profile.name,
    shellPath = profile.shellPath,
    workingDirectory = profile.workingDirectory,
    loginShell = profile.loginShell,
    isDefault = profile.isDefault,
    environment = environment
        .sortedBy { it.position }
        .map { EnvironmentVariable(name = it.name, value = it.value) },
    createdAtEpochMillis = profile.createdAt,
    updatedAtEpochMillis = profile.updatedAt,
)

internal fun SessionEntity.toRecord(): SessionRecord = SessionRecord(
    id = SessionId(id),
    profileId = profileId?.let(::ProfileId),
    title = title,
    workingDirectory = workingDirectory,
    state = SessionState.valueOf(state),
    exitCode = exitCode,
    sortOrder = sortOrder,
    createdAtEpochMillis = createdAt,
    lastActiveAtEpochMillis = lastActiveAt,
)

internal fun RepositoryEntity.toRecord(): RepositoryRecord = RepositoryRecord(
    id = id,
    name = name,
    baseUrl = baseUrl,
    suite = suite,
    components = components.splitColumn(),
    signingKeyFingerprint = signingKeyFingerprint,
    enabled = enabled,
    priority = priority,
    builtIn = builtIn,
    lastFetchedAtEpochMillis = lastFetchedAt,
)

internal fun PackageIndexEntity.toEntry(): PackageIndexEntry = PackageIndexEntry(
    repositoryId = repositoryId,
    name = name,
    version = version,
    architecture = architecture,
    description = description,
    section = section,
    installedSizeKib = installedSizeKib,
    downloadSizeBytes = downloadSizeBytes,
    depends = depends,
    homepage = homepage,
)

internal fun PackageIndexEntry.toEntity(): PackageIndexEntity = PackageIndexEntity(
    repositoryId = repositoryId,
    name = name,
    version = version,
    architecture = architecture,
    description = description,
    section = section,
    installedSizeKib = installedSizeKib,
    downloadSizeBytes = downloadSizeBytes,
    depends = depends,
    homepage = homepage,
)

internal fun PackageTransactionEntity.toRecord(): PackageTransactionRecord = PackageTransactionRecord(
    id = id,
    kind = TransactionKind.valueOf(kind),
    packages = packages.splitColumn(),
    origin = TransactionOrigin.valueOf(origin),
    outcome = TransactionOutcome.valueOf(outcome),
    startedAtEpochMillis = startedAt,
    finishedAtEpochMillis = finishedAt,
    exitCode = exitCode,
    logExcerpt = logExcerpt,
)

internal fun PluginEntity.toRecord(): PluginRecord = PluginRecord(
    packageName = packageName,
    displayName = displayName,
    versionCode = versionCode,
    versionName = versionName,
    apiVersion = apiVersion,
    signingCertificateSha256 = signingCertificateSha256,
    state = PluginState.valueOf(state),
    approvedAtEpochMillis = approvedAt,
    updatedAtEpochMillis = updatedAt,
)

internal fun PluginRecord.toEntity(): PluginEntity = PluginEntity(
    packageName = packageName,
    displayName = displayName,
    versionCode = versionCode,
    versionName = versionName,
    apiVersion = apiVersion,
    signingCertificateSha256 = signingCertificateSha256,
    state = state.name,
    approvedAt = approvedAtEpochMillis,
    updatedAt = updatedAtEpochMillis,
)

internal fun CapabilityGrantEntity.toRecord(): CapabilityGrantRecord = CapabilityGrantRecord(
    pluginPackageName = pluginPackageName,
    capability = capability,
    grantedAtEpochMillis = grantedAt,
)

internal fun AuditEventEntity.toRecord(): AuditEventRecord = AuditEventRecord(
    id = id,
    timestampEpochMillis = timestamp,
    category = AuditCategory.valueOf(category),
    action = action,
    subject = subject,
    outcome = AuditOutcome.valueOf(outcome),
    details = details,
)
