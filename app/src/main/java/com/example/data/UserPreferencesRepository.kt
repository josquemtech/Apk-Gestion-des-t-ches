package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "task_manager_prefs")

enum class AppThemeMode(val labelFr: String) {
    SYSTEM("Système"),
    LIGHT("Clair"),
    DARK("Sombre");

    companion object {
        fun fromRaw(raw: String?): AppThemeMode =
            entries.firstOrNull { it.name == raw } ?: DARK
    }
}

data class UserSettings(
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val webhookUrl: String = "",
    val webhookEnabled: Boolean = false,
    val alarmModeEnabled: Boolean = true,
    val alarmSoundEnabled: Boolean = true,
    val alarmVibrateEnabled: Boolean = true,
    val language: AppLanguage = AppLanguage.FRENCH,
    val hasChosenLanguage: Boolean = false,
    val hasCompletedOnboarding: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val WEBHOOK_URL = stringPreferencesKey("webhook_url")
        val WEBHOOK_ENABLED = booleanPreferencesKey("webhook_enabled")
        val ALARM_MODE_ENABLED = booleanPreferencesKey("alarm_mode_enabled")
        val ALARM_SOUND_ENABLED = booleanPreferencesKey("alarm_sound_enabled")
        val ALARM_VIBRATE_ENABLED = booleanPreferencesKey("alarm_vibrate_enabled")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val alarmMode = prefs[Keys.ALARM_MODE_ENABLED] ?: true
        val alarmSound = prefs[Keys.ALARM_SOUND_ENABLED] ?: true
        val alarmVibrate = prefs[Keys.ALARM_VIBRATE_ENABLED] ?: true
        val rawLang = prefs[Keys.LANGUAGE_CODE]
        syncAlarmPrefsCache(context, alarmMode, alarmSound, alarmVibrate)
        UserSettings(
            themeMode = AppThemeMode.fromRaw(prefs[Keys.THEME_MODE]),
            webhookUrl = prefs[Keys.WEBHOOK_URL] ?: "",
            webhookEnabled = prefs[Keys.WEBHOOK_ENABLED] ?: false,
            alarmModeEnabled = alarmMode,
            alarmSoundEnabled = alarmSound,
            alarmVibrateEnabled = alarmVibrate,
            language = AppLanguage.fromCode(rawLang),
            hasChosenLanguage = rawLang != null,
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun saveWebhookConfig(url: String, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WEBHOOK_URL] = url.trim()
            prefs[Keys.WEBHOOK_ENABLED] = enabled
        }
    }

    suspend fun saveNotificationSettings(alarmMode: Boolean, sound: Boolean, vibrate: Boolean) {
        syncAlarmPrefsCache(context, alarmMode, sound, vibrate)
        context.dataStore.edit { prefs ->
            prefs[Keys.ALARM_MODE_ENABLED] = alarmMode
            prefs[Keys.ALARM_SOUND_ENABLED] = sound
            prefs[Keys.ALARM_VIBRATE_ENABLED] = vibrate
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = language.code
        }
    }

    suspend fun setCompletedOnboarding(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_ONBOARDING] = completed
        }
    }

    companion object {
        private const val ALARM_CACHE_NAME = "alarm_sync_prefs"
        private const val KEY_ALARM_MODE = "alarm_mode"
        private const val KEY_ALARM_SOUND = "alarm_sound"
        private const val KEY_ALARM_VIBRATE = "alarm_vibrate"

        fun syncAlarmPrefsCache(context: Context, alarmMode: Boolean, sound: Boolean, vibrate: Boolean) {
            context.getSharedPreferences(ALARM_CACHE_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_ALARM_MODE, alarmMode)
                .putBoolean(KEY_ALARM_SOUND, sound)
                .putBoolean(KEY_ALARM_VIBRATE, vibrate)
                .apply()
        }

        fun readAlarmPrefsSync(context: Context): Triple<Boolean, Boolean, Boolean> {
            val sp = context.getSharedPreferences(ALARM_CACHE_NAME, Context.MODE_PRIVATE)
            return Triple(
                sp.getBoolean(KEY_ALARM_MODE, true),
                sp.getBoolean(KEY_ALARM_SOUND, true),
                sp.getBoolean(KEY_ALARM_VIBRATE, true)
            )
        }
    }
}
