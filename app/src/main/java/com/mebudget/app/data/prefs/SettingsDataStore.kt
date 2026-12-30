package com.mebudget.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mebudget_settings"
)

enum class AppThemeMode { SYSTEM, LIGHT, DARK }

data class UserSettings(
    val defaultCurrency: String = "PKR",
    val cycleResetDay: Int = 1,
    val uiLanguageTag: String = "en-US",
    val voiceLanguageTag: String = "en-US",
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val autocorrectEnabled: Boolean = true,
    val appLockEnabled: Boolean = false,
    val onboardingComplete: Boolean = false,
    val firstLaunchDayOfMonth: Int? = null,
    val midMonthPromptHandled: Boolean = false,
    val lastLoanReminderDismissedCycleKey: String? = null
)

class SettingsDataStore(private val context: Context) : UserSettingsReader {

    override suspend fun readSettings(): UserSettings = settingsFlow.first()

    private object Keys {
        val DEFAULT_CURRENCY = stringPreferencesKey("default_currency")
        val CYCLE_RESET_DAY = intPreferencesKey("cycle_reset_day")
        val UI_LANGUAGE_TAG = stringPreferencesKey("ui_language_tag")
        val VOICE_LANGUAGE_TAG = stringPreferencesKey("voice_language_tag")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTOCORRECT_ENABLED = booleanPreferencesKey("autocorrect_enabled")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val FIRST_LAUNCH_DAY = intPreferencesKey("first_launch_day_of_month")
        val MID_MONTH_PROMPT_HANDLED = booleanPreferencesKey("mid_month_prompt_handled")
        val LOAN_REMINDER_DISMISSED_CYCLE = stringPreferencesKey("loan_reminder_dismissed_cycle_key")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            defaultCurrency = prefs[Keys.DEFAULT_CURRENCY] ?: "PKR",
            cycleResetDay = (prefs[Keys.CYCLE_RESET_DAY] ?: 1).coerceIn(1, 28),
            uiLanguageTag = prefs[Keys.UI_LANGUAGE_TAG] ?: "en-US",
            voiceLanguageTag = prefs[Keys.VOICE_LANGUAGE_TAG] ?: "en-US",
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { raw -> AppThemeMode.entries.firstOrNull { it.name == raw } }
                ?: AppThemeMode.SYSTEM,
            autocorrectEnabled = prefs[Keys.AUTOCORRECT_ENABLED] ?: true,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            onboardingComplete = prefs[Keys.ONBOARDING_COMPLETE] ?: false,
            firstLaunchDayOfMonth = prefs[Keys.FIRST_LAUNCH_DAY],
            midMonthPromptHandled = prefs[Keys.MID_MONTH_PROMPT_HANDLED] ?: false,
            lastLoanReminderDismissedCycleKey = prefs[Keys.LOAN_REMINDER_DISMISSED_CYCLE]
        )
    }

    suspend fun setDefaultCurrency(currencyCode: String) {
        context.dataStore.edit { it[Keys.DEFAULT_CURRENCY] = currencyCode.uppercase() }
    }

    suspend fun setCycleResetDay(day: Int) {
        context.dataStore.edit { it[Keys.CYCLE_RESET_DAY] = day.coerceIn(1, 28) }
    }

    suspend fun setUiLanguageTag(tag: String) {
        context.dataStore.edit { it[Keys.UI_LANGUAGE_TAG] = tag }
    }

    suspend fun setVoiceLanguageTag(tag: String) {
        context.dataStore.edit { it[Keys.VOICE_LANGUAGE_TAG] = tag }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAutocorrectEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTOCORRECT_ENABLED] = enabled }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }

    suspend fun setOnboardingComplete(complete: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETE] = complete }
    }

    suspend fun recordFirstLaunchDayIfUnset(dayOfMonth: Int) {
        context.dataStore.edit { prefs ->
            if (prefs[Keys.FIRST_LAUNCH_DAY] == null) {
                prefs[Keys.FIRST_LAUNCH_DAY] = dayOfMonth.coerceIn(1, 31)
            }
        }
    }

    suspend fun setMidMonthPromptHandled(handled: Boolean) {
        context.dataStore.edit { it[Keys.MID_MONTH_PROMPT_HANDLED] = handled }
    }

    suspend fun setLoanReminderDismissedCycleKey(cycleKey: String) {
        context.dataStore.edit { it[Keys.LOAN_REMINDER_DISMISSED_CYCLE] = cycleKey }
    }
}
