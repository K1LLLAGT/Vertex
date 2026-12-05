package com.vertex.terminal.data.database.internal.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.vertex.terminal.data.database.internal.entity.ProfileEntity
import com.vertex.terminal.data.database.internal.entity.ProfileEnvironmentEntity
import com.vertex.terminal.data.database.internal.entity.ProfileWithEnvironment
import kotlinx.coroutines.flow.Flow

@Dao
internal interface ProfileDao {

    @Transaction
    @Query("SELECT * FROM profiles ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<ProfileWithEnvironment>>

    @Transaction
    @Query("SELECT * FROM profiles WHERE id = :id")
    suspend fun getById(id: String): ProfileWithEnvironment?

    @Transaction
    @Query("SELECT * FROM profiles WHERE is_default = 1 LIMIT 1")
    suspend fun getDefault(): ProfileWithEnvironment?

    @Query("SELECT id FROM profiles WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findIdByName(name: String): String?

    @Query("SELECT id FROM profiles WHERE id != :excludedId ORDER BY created_at, id LIMIT 1")
    suspend fun findOldestIdExcept(excludedId: String): String?

    @Query("SELECT COUNT(*) FROM profiles")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(profile: ProfileEntity)

    @Update
    suspend fun update(profile: ProfileEntity)

    @Query("DELETE FROM profiles WHERE id = :id")
    suspend fun deleteById(id: String): Int

    @Query("UPDATE profiles SET is_default = (id = :id)")
    suspend fun makeDefault(id: String)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEnvironment(variables: List<ProfileEnvironmentEntity>)

    @Query("DELETE FROM profile_environment WHERE profile_id = :profileId")
    suspend fun deleteEnvironment(profileId: String)
}
