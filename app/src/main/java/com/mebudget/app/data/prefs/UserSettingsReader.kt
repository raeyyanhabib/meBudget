package com.mebudget.app.data.prefs

interface UserSettingsReader {
    suspend fun readSettings(): UserSettings
}
