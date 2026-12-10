package contexpo.croppedia.app.feature.weather

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeParseException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.weatherStateDataStore: DataStore<Preferences> by preferencesDataStore(name = "weather_state")

/** Result of the last weather check, kept so the calendar can show it offline. */
data class WeatherSnapshot(
    val checkedAtMillis: Long,
    val placeName: String,
    val alerts: List<WeatherAlert>,
)

@Serializable
private data class StoredSnapshot(
    val checkedAtMillis: Long,
    val placeName: String,
    val alerts: List<StoredAlert>,
)

@Serializable
private data class StoredAlert(val type: AlertType, val date: String, val value: Double)

/** Last forecast check and the alerts already notified, so a daily check never repeats itself. */
@Singleton
class WeatherStateRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val preferences: Flow<Preferences> = context.weatherStateDataStore.data
        .catch { error ->
            if (error is IOException) {
                Log.e(TAG, "Cannot read weather state, starting empty", error)
                emit(emptyPreferences())
            } else {
                throw error
            }
        }

    val snapshot: Flow<WeatherSnapshot?> = preferences.map { prefs -> prefs[SNAPSHOT_KEY]?.let(::decode) }

    suspend fun notifiedKeys(): Set<String> = preferences.first()[NOTIFIED_KEY].orEmpty()

    /** Stores the snapshot; [notifiedKeys] replaces the notified set when not `null`. */
    suspend fun save(snapshot: WeatherSnapshot, notifiedKeys: Set<String>? = null) {
        val stored = StoredSnapshot(
            snapshot.checkedAtMillis,
            snapshot.placeName,
            snapshot.alerts.map { StoredAlert(it.type, it.date.toString(), it.value) },
        )
        context.weatherStateDataStore.edit { prefs ->
            prefs[SNAPSHOT_KEY] = Json.encodeToString(stored)
            if (notifiedKeys != null) prefs[NOTIFIED_KEY] = notifiedKeys
        }
    }

    private fun decode(raw: String): WeatherSnapshot? =
        try {
            val stored = Json.decodeFromString<StoredSnapshot>(raw)
            WeatherSnapshot(
                stored.checkedAtMillis,
                stored.placeName,
                stored.alerts.map { WeatherAlert(it.type, LocalDate.parse(it.date), it.value) },
            )
        } catch (error: SerializationException) {
            Log.e(TAG, "Stored weather snapshot is unreadable, ignoring it", error)
            null
        } catch (error: DateTimeParseException) {
            Log.e(TAG, "Stored weather snapshot has an invalid date, ignoring it", error)
            null
        }

    private companion object {
        const val TAG = "WeatherStateRepository"
        val SNAPSHOT_KEY = stringPreferencesKey("snapshot")
        val NOTIFIED_KEY = stringSetPreferencesKey("notified_alert_keys")
    }
}
