package com.vertex.terminal.data.settings.api

import kotlinx.coroutines.flow.Flow

public interface SettingsRepository {
    public fun settings(): Flow<TerminalSettings>
    public suspend fun update(transform: (TerminalSettings) -> TerminalSettings)
}
