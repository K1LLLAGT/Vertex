package com.vertex.terminal.data.database.internal.entity

import androidx.room.Embedded
import androidx.room.Relation

internal data class ProfileWithEnvironment(
    @Embedded
    val profile: ProfileEntity,
    @Relation(parentColumn = "id", entityColumn = "profile_id")
    val environment: List<ProfileEnvironmentEntity>,
)
