package com.vertex.terminal.data.database.internal.store

import androidx.room.withTransaction
import com.vertex.terminal.core.api.id.ProfileId
import com.vertex.terminal.core.api.result.Outcome
import com.vertex.terminal.core.api.time.Clock
import com.vertex.terminal.data.database.api.model.ProfileDraft
import com.vertex.terminal.data.database.api.model.ProfileRecord
import com.vertex.terminal.data.database.api.store.ProfileError
import com.vertex.terminal.data.database.api.store.ProfileRules
import com.vertex.terminal.data.database.api.store.ProfileStore
import com.vertex.terminal.data.database.internal.VertexDatabase
import com.vertex.terminal.data.database.internal.entity.ProfileEntity
import com.vertex.terminal.data.database.internal.entity.ProfileEnvironmentEntity
import com.vertex.terminal.data.database.internal.toRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class RoomProfileStore(
    private val database: VertexDatabase,
    private val clock: Clock,
) : ProfileStore {

    private val dao = database.profileDao()

    override fun observeProfiles(): Flow<List<ProfileRecord>> =
        dao.observeAll().map { profiles -> profiles.map { it.toRecord() } }

    override suspend fun get(id: ProfileId): ProfileRecord? = dao.getById(id.value)?.toRecord()

    override suspend fun getDefault(): ProfileRecord? = dao.getDefault()?.toRecord()

    override suspend fun create(draft: ProfileDraft): Outcome<ProfileRecord, ProfileError> {
        val normalized = when (val validation = validate(draft)) {
            is Outcome.Failure -> return validation
            is Outcome.Success -> validation.value
        }
        val id = ProfileId.random()
        return database.withTransaction {
            if (dao.findIdByName(normalized.name) != null) {
                return@withTransaction Outcome.Failure(ProfileError.NameInUse(normalized.name))
            }
            val now = clock.nowEpochMillis()
            val isFirst = dao.count() == 0
            dao.insert(normalized.toEntity(id = id, isDefault = isFirst, createdAt = now, updatedAt = now))
            dao.insertEnvironment(normalized.environmentEntities(id))
            Outcome.Success(checkNotNull(dao.getById(id.value)).toRecord())
        }
    }

    override suspend fun update(id: ProfileId, draft: ProfileDraft): Outcome<ProfileRecord, ProfileError> {
        val normalized = when (val validation = validate(draft)) {
            is Outcome.Failure -> return validation
            is Outcome.Success -> validation.value
        }
        return database.withTransaction {
            val existing = dao.getById(id.value)?.profile
                ?: return@withTransaction Outcome.Failure(ProfileError.NotFound)
            val holder = dao.findIdByName(normalized.name)
            if (holder != null && holder != id.value) {
                return@withTransaction Outcome.Failure(ProfileError.NameInUse(normalized.name))
            }
            dao.update(
                normalized.toEntity(
                    id = id,
                    isDefault = existing.isDefault,
                    createdAt = existing.createdAt,
                    updatedAt = clock.nowEpochMillis(),
                ),
            )
            dao.deleteEnvironment(id.value)
            dao.insertEnvironment(normalized.environmentEntities(id))
            Outcome.Success(checkNotNull(dao.getById(id.value)).toRecord())
        }
    }

    override suspend fun setDefault(id: ProfileId): Outcome<Unit, ProfileError> =
        database.withTransaction {
            if (dao.getById(id.value) == null) {
                Outcome.Failure(ProfileError.NotFound)
            } else {
                dao.makeDefault(id.value)
                Outcome.Success(Unit)
            }
        }

    override suspend fun delete(id: ProfileId): Outcome<Unit, ProfileError> =
        database.withTransaction {
            val existing = dao.getById(id.value)?.profile
                ?: return@withTransaction Outcome.Failure(ProfileError.NotFound)
            if (existing.isDefault) {
                dao.findOldestIdExcept(id.value)?.let { successor -> dao.makeDefault(successor) }
            }
            dao.deleteById(id.value)
            Outcome.Success(Unit)
        }

    private fun validate(draft: ProfileDraft): Outcome<ProfileDraft, ProfileError> {
        val name = draft.name.trim()
        if (name.isEmpty()) return Outcome.Failure(ProfileError.NameBlank)
        if (name.length > ProfileRules.MAX_NAME_LENGTH) return Outcome.Failure(ProfileError.NameTooLong)
        listOfNotNull(draft.shellPath, draft.workingDirectory).firstOrNull { !it.startsWith("/") }?.let {
            return Outcome.Failure(ProfileError.PathNotAbsolute(it))
        }
        val seen = HashSet<String>()
        for (variable in draft.environment) {
            if (!POSIX_NAME.matches(variable.name) || !seen.add(variable.name)) {
                return Outcome.Failure(ProfileError.InvalidVariableName(variable.name))
            }
            if (variable.value.contains('\u0000')) {
                return Outcome.Failure(ProfileError.InvalidVariableValue(variable.name))
            }
        }
        return Outcome.Success(draft.copy(name = name))
    }

    private fun ProfileDraft.toEntity(id: ProfileId, isDefault: Boolean, createdAt: Long, updatedAt: Long) =
        ProfileEntity(
            id = id.value,
            name = name,
            shellPath = shellPath,
            workingDirectory = workingDirectory,
            loginShell = loginShell,
            isDefault = isDefault,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )

    private fun ProfileDraft.environmentEntities(id: ProfileId): List<ProfileEnvironmentEntity> =
        environment.mapIndexed { index, variable ->
            ProfileEnvironmentEntity(profileId = id.value, name = variable.name, value = variable.value, position = index)
        }

    private companion object {
        val POSIX_NAME = Regex("[A-Za-z_][A-Za-z0-9_]*")
    }
}
