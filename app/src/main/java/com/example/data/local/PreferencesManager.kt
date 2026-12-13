package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "nanaday_prefs")

data class UserPreferences(
    val userName: String = "Nana",
    val profilePhotoPath: String? = null,
    val selectedThemeId: String = "kawaii_dream",
    val customAccentHex: String? = null,
    val darkModeSetting: String = "THEME_DEFAULT",
    val notificationsEnabled: Boolean = true,
    val reminderSoundEnabled: Boolean = true,
    val defaultReminderSound: String = "CHIME", // CHIME, GENTLE, SILENT
    val languageCode: String = "ID",
    val dailyTargetTasks: Int = 5,
    val showDecorations: Boolean = true,
    val focusedMinutesTotal: Int = 0,
    val focusedMinutesToday: Int = 0,
    val focusedEpochDay: Long = 0L,
    val textScale: String = "NORMAL" // NORMAL, LARGE, XLARGE
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val PROFILE_PHOTO = stringPreferencesKey("profile_photo_path")
        val THEME_ID = stringPreferencesKey("selected_theme_id")
        val CUSTOM_ACCENT = stringPreferencesKey("custom_accent_hex")
        val DARK_MODE = stringPreferencesKey("dark_mode_setting")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val REMINDER_SOUND_ENABLED = booleanPreferencesKey("reminder_sound_enabled")
        val DEFAULT_REMINDER_SOUND = stringPreferencesKey("default_reminder_sound")
        val LANGUAGE = stringPreferencesKey("language_code")
        val DAILY_TARGET = intPreferencesKey("daily_target_tasks")
        val SHOW_DECORATIONS = booleanPreferencesKey("show_decorations")
        val FOCUSED_TOTAL = intPreferencesKey("focused_minutes_total")
        val FOCUSED_TODAY = intPreferencesKey("focused_minutes_today")
        val FOCUSED_DAY = longPreferencesKey("focused_epoch_day")
        val TEXT_SCALE = stringPreferencesKey("text_scale")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val today = DateUtils.todayEpochDay()
        val storedDay = prefs[Keys.FOCUSED_DAY] ?: 0L
        UserPreferences(
            userName = prefs[Keys.USER_NAME] ?: "Nana",
            profilePhotoPath = prefs[Keys.PROFILE_PHOTO]?.takeIf { it.isNotBlank() },
            selectedThemeId = prefs[Keys.THEME_ID] ?: "kawaii_dream",
            customAccentHex = prefs[Keys.CUSTOM_ACCENT]?.takeIf { it.isNotBlank() },
            darkModeSetting = prefs[Keys.DARK_MODE] ?: "THEME_DEFAULT",
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            reminderSoundEnabled = prefs[Keys.REMINDER_SOUND_ENABLED] ?: true,
            defaultReminderSound = prefs[Keys.DEFAULT_REMINDER_SOUND] ?: "CHIME",
            languageCode = prefs[Keys.LANGUAGE] ?: "ID",
            dailyTargetTasks = prefs[Keys.DAILY_TARGET] ?: 5,
            showDecorations = prefs[Keys.SHOW_DECORATIONS] ?: true,
            focusedMinutesTotal = prefs[Keys.FOCUSED_TOTAL] ?: 0,
            focusedMinutesToday = if (storedDay == today) (prefs[Keys.FOCUSED_TODAY] ?: 0) else 0,
            focusedEpochDay = storedDay,
            textScale = prefs[Keys.TEXT_SCALE] ?: "NORMAL"
        )
    }

    suspend fun getOnce(): UserPreferences = preferencesFlow.first()

    suspend fun updateUserName(name: String) {
        context.dataStore.edit { it[Keys.USER_NAME] = name.trim().ifEmpty { "Nana" } }
    }

    suspend fun updateProfilePhotoPath(path: String?) {
        context.dataStore.edit {
            if (path.isNullOrBlank()) it.remove(Keys.PROFILE_PHOTO)
            else it[Keys.PROFILE_PHOTO] = path
        }
    }

    suspend fun updateTheme(themeId: String) {
        context.dataStore.edit { it[Keys.THEME_ID] = themeId }
    }

    suspend fun updateCustomAccent(hex: String?) {
        context.dataStore.edit {
            if (hex.isNullOrBlank()) it.remove(Keys.CUSTOM_ACCENT)
            else it[Keys.CUSTOM_ACCENT] = hex
        }
    }

    suspend fun updateDarkMode(mode: String) {
        context.dataStore.edit { it[Keys.DARK_MODE] = mode }
    }

    suspend fun updateNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun updateReminderSound(enabled: Boolean, soundKey: String? = null) {
        context.dataStore.edit {
            it[Keys.REMINDER_SOUND_ENABLED] = enabled
            if (!soundKey.isNullOrBlank()) it[Keys.DEFAULT_REMINDER_SOUND] = soundKey
        }
    }

    suspend fun updateLanguage(code: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun updateDailyTarget(target: Int) {
        context.dataStore.edit { it[Keys.DAILY_TARGET] = target.coerceIn(1, 20) }
    }

    suspend fun updateTextScale(scale: String) {
        val safe = if (scale == "LARGE" || scale == "XLARGE") scale else "NORMAL"
        context.dataStore.edit { it[Keys.TEXT_SCALE] = safe }
    }

    suspend fun updateShowDecorations(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_DECORATIONS] = show }
    }

    suspend fun addFocusedMinutes(minutes: Int) {
        if (minutes <= 0) return
        val today = DateUtils.todayEpochDay()
        context.dataStore.edit { prefs ->
            val currentTotal = prefs[Keys.FOCUSED_TOTAL] ?: 0
            val storedDay = prefs[Keys.FOCUSED_DAY] ?: 0L
            val currentToday = if (storedDay == today) (prefs[Keys.FOCUSED_TODAY] ?: 0) else 0
            prefs[Keys.FOCUSED_TOTAL] = currentTotal + minutes
            prefs[Keys.FOCUSED_TODAY] = currentToday + minutes
            prefs[Keys.FOCUSED_DAY] = today
        }
    }

    suspend fun resetPreferences() {
        context.dataStore.edit { it.clear() }
    }
}
