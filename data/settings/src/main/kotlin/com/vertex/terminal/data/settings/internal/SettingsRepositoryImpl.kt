package com.vertex.terminal.data.settings.internal

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vertex.terminal.data.settings.api.SettingsRepository
import com.vertex.terminal.data.settings.api.TerminalSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "terminal_settings")

@Singleton
internal class SettingsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : SettingsRepository {

    private val dataStore: DataStore<Preferences> get() = context.dataStore

    override fun settings(): Flow<TerminalSettings> =
        dataStore.data.map { prefs ->
            TerminalSettings(
                fontSize = prefs[Keys.FONT_SIZE] ?: 14f,
                scrollbackLines = prefs[Keys.SCROLLBACK_LINES] ?: 10_000,
                bellEnabled = prefs[Keys.BELL_ENABLED] ?: true,
                cursorBlink = prefs[Keys.CURSOR_BLINK] ?: true,
            )
        }

    override suspend fun update(transform: (TerminalSettings) -> TerminalSettings) {
        dataStore.edit { prefs ->
            val current = TerminalSettings(
                fontSize = prefs[Keys.FONT_SIZE] ?: 14f,
                scrollbackLines = prefs[Keys.SCROLLBACK_LINES] ?: 10_000,
                bellEnabled = prefs[Keys.BELL_ENABLED] ?: true,
                cursorBlink = prefs[Keys.CURSOR_BLINK] ?: true,
            )
            val updated = transform(current)
            prefs[Keys.FONT_SIZE] = updated.fontSize
            prefs[Keys.SCROLLBACK_LINES] = updated.scrollbackLines
            prefs[Keys.BELL_ENABLED] = updated.bellEnabled
            prefs[Keys.CURSOR_BLINK] = updated.cursorBlink
        }
    }

    private object Keys {
        val FONT_SIZE = floatPreferencesKey("font_size")
        val SCROLLBACK_LINES = intPreferencesKey("scrollback_lines")
        val BELL_ENABLED = booleanPreferencesKey("bell_enabled")
        val CURSOR_BLINK = booleanPreferencesKey("cursor_blink")
    }
}
