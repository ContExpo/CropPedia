package contexpo.croppedia.app.core.settings

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import contexpo.croppedia.app.feature.weather.GeoPlace
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/** App settings stored in DataStore: theme, location (typed in by the user), weather alerts. */
@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val preferences: Flow<Preferences> = context.settingsDataStore.data
        .catch { error ->
            // A corrupted/unreadable file must not crash the app: log it and use defaults.
            if (error is IOException) {
                Log.e(TAG, "Cannot read settings, using defaults", error)
                emit(emptyPreferences())
            } else {
                throw error
            }
        }

    val themeMode: Flow<ThemeMode> = preferences.map { ThemeMode.fromStorage(it[THEME_MODE_KEY]) }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[THEME_MODE_KEY] = mode.name }
    }

    /** The place used for the weather forecast; `null` until the user picks one. */
    val location: Flow<GeoPlace?> = preferences.map { prefs ->
        val name = prefs[LOCATION_NAME_KEY]
        val latitude = prefs[LOCATION_LAT_KEY]
        val longitude = prefs[LOCATION_LON_KEY]
        if (name != null && latitude != null && longitude != null) GeoPlace(name, latitude, longitude) else null
    }

    suspend fun setLocation(place: GeoPlace?) {
        context.settingsDataStore.edit { prefs ->
            if (place == null) {
                prefs.remove(LOCATION_NAME_KEY)
                prefs.remove(LOCATION_LAT_KEY)
                prefs.remove(LOCATION_LON_KEY)
            } else {
                prefs[LOCATION_NAME_KEY] = place.name
                prefs[LOCATION_LAT_KEY] = place.latitude
                prefs[LOCATION_LON_KEY] = place.longitude
            }
        }
    }

    /** Daily weather check with notifications. On by default; it does nothing without a location. */
    val weatherAlertsEnabled: Flow<Boolean> = preferences.map { it[ALERTS_ENABLED_KEY] ?: true }

    suspend fun setWeatherAlertsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[ALERTS_ENABLED_KEY] = enabled }
    }

    private companion object {
        const val TAG = "SettingsRepository"
        val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
        val LOCATION_NAME_KEY = stringPreferencesKey("location_name")
        val LOCATION_LAT_KEY = doublePreferencesKey("location_latitude")
        val LOCATION_LON_KEY = doublePreferencesKey("location_longitude")
        val ALERTS_ENABLED_KEY = booleanPreferencesKey("weather_alerts_enabled")
    }
}
