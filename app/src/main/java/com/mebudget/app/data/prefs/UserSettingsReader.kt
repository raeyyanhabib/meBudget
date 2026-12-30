package com.mebudget.app.data.prefs

/**
 * Minimal read-only abstraction over [SettingsDataStore] so [SaveEntryUseCase]
 * can await persisted settings in unit tests without Android DataStore setup.
 */
interface UserSettingsReader {
    suspend fun readSettings(): UserSettings
}
