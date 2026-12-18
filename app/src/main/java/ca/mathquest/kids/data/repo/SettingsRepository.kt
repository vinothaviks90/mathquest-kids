package ca.mathquest.kids.data.repo

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mathquest_settings")

/** App settings (DataStore). All audio/accessibility options default to
 *  child-friendly values; nothing here leaves the device. */
data class AppSettings(
    val soundEffects: Boolean = true,
    val music: Boolean = false,
    val narration: Boolean = true,
    val reducedMotion: Boolean = false,
    val relaxedMode: Boolean = false, // no countdown timers anywhere
    val dailyLimitMinutes: Int = 30,
    val enforceDailyLimit: Boolean = false,
    val currentProfileId: Long = -1L
)

class SettingsRepository(
    private val context: Context
) {
    private object Keys {
        val SOUND = booleanPreferencesKey("sound_effects")
        val MUSIC = booleanPreferencesKey("music")
        val NARRATION = booleanPreferencesKey("narration")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val RELAXED = booleanPreferencesKey("relaxed_mode")
        val DAILY_LIMIT = intPreferencesKey("daily_limit_minutes")
        val ENFORCE_LIMIT = booleanPreferencesKey("enforce_daily_limit")
        val CURRENT_PROFILE = longPreferencesKey("current_profile_id")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            soundEffects = prefs[Keys.SOUND] ?: true,
            music = prefs[Keys.MUSIC] ?: false,
            narration = prefs[Keys.NARRATION] ?: true,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            relaxedMode = prefs[Keys.RELAXED] ?: false,
            dailyLimitMinutes = prefs[Keys.DAILY_LIMIT] ?: 30,
            enforceDailyLimit = prefs[Keys.ENFORCE_LIMIT] ?: false,
            currentProfileId = prefs[Keys.CURRENT_PROFILE] ?: -1L
        )
    }

    suspend fun update(transform: (AppSettings) -> AppSettings, current: AppSettings) {
        val next = transform(current)
        context.dataStore.edit { prefs ->
            prefs[Keys.SOUND] = next.soundEffects
            prefs[Keys.MUSIC] = next.music
            prefs[Keys.NARRATION] = next.narration
            prefs[Keys.REDUCED_MOTION] = next.reducedMotion
            prefs[Keys.RELAXED] = next.relaxedMode
            prefs[Keys.DAILY_LIMIT] = next.dailyLimitMinutes
            prefs[Keys.ENFORCE_LIMIT] = next.enforceDailyLimit
            prefs[Keys.CURRENT_PROFILE] = next.currentProfileId
        }
    }

    suspend fun setCurrentProfile(id: Long) {
        context.dataStore.edit { it[Keys.CURRENT_PROFILE] = id }
    }
}
