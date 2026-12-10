package contexpo.croppedia.app.feature.weather

import contexpo.croppedia.app.core.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

sealed interface WeatherCheckResult {
    /** The user has not chosen a place yet. */
    data object NoLocation : WeatherCheckResult

    data class Done(val snapshot: WeatherSnapshot) : WeatherCheckResult
}

/**
 * One weather check: forecast for the next 7 days at the saved place, turned into alerts
 * (frost, heat, heavy rain, strong wind), stored for the calendar and, for the daily
 * background check, notified when there is something new.
 */
@Singleton
class WeatherCheck @Inject constructor(
    private val settings: SettingsRepository,
    private val api: OpenMeteoApi,
    private val state: WeatherStateRepository,
    private val notifier: AlertNotifier,
) {
    /**
     * @param notify true for the daily background check: new alerts are notified and remembered,
     * so tomorrow's check does not repeat them. A manual check passes false and only refreshes the stored result.
     * @throws java.io.IOException on network problems, [WeatherException] on bad answers.
     */
    suspend fun run(notify: Boolean): WeatherCheckResult {
        val place = settings.location.first() ?: return WeatherCheckResult.NoLocation

        val alerts = computeAlerts(api.forecast(place.latitude, place.longitude))
        val snapshot = WeatherSnapshot(System.currentTimeMillis(), place.name, alerts)

        if (!notify) {
            state.save(snapshot)
            return WeatherCheckResult.Done(snapshot)
        }

        val alreadyNotified = state.notifiedKeys()
        val fresh = alerts.notYetNotified(alreadyNotified)
        val delivered = fresh.isEmpty() || notifier.notify(fresh, place.name)
        // Only alerts still in the forecast are remembered; if notifications are blocked nothing is
        // marked as notified, so the user still gets them once the permission is granted.
        val notified = if (delivered) alerts.map { it.key }.toSet() else alreadyNotified
        state.save(snapshot, notified)
        return WeatherCheckResult.Done(snapshot)
    }
}
