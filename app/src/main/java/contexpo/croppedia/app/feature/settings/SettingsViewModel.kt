package contexpo.croppedia.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import contexpo.croppedia.app.core.settings.SettingsRepository
import contexpo.croppedia.app.feature.weather.AlertNotifier
import contexpo.croppedia.app.feature.weather.GeoPlace
import contexpo.croppedia.app.feature.weather.OpenMeteoApi
import contexpo.croppedia.app.feature.weather.WeatherCheck
import contexpo.croppedia.app.feature.weather.WeatherCheckResult
import contexpo.croppedia.app.feature.weather.WeatherException
import contexpo.croppedia.app.feature.weather.WeatherScheduler
import contexpo.croppedia.app.feature.weather.WeatherStateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException
import javax.inject.Inject

/** Why a call to the weather service failed, in terms the user can act on. */
enum class WeatherErrorKind {
    /** No connection or timeout. */
    OFFLINE,

    /** The service answered with an error or something unreadable. */
    SERVICE,
}

sealed interface PlaceSearchState {
    data object Idle : PlaceSearchState

    data object Searching : PlaceSearchState

    data class Results(val places: List<GeoPlace>) : PlaceSearchState

    data object NoResults : PlaceSearchState

    data class Failed(val kind: WeatherErrorKind) : PlaceSearchState
}

sealed interface CheckState {
    data object Idle : CheckState

    data object Checking : CheckState

    data class Done(val alertCount: Int) : CheckState

    data object NoLocation : CheckState

    data class Failed(val kind: WeatherErrorKind) : CheckState
}

data class SettingsUiState(
    val location: GeoPlace? = null,
    val alertsEnabled: Boolean = true,
    val lastCheckMillis: Long? = null,
    val placeSearch: PlaceSearchState = PlaceSearchState.Idle,
    val check: CheckState = CheckState.Idle,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val api: OpenMeteoApi,
    private val weatherCheck: WeatherCheck,
    weatherState: WeatherStateRepository,
    private val scheduler: WeatherScheduler,
    private val notifier: AlertNotifier,
) : ViewModel() {

    private val placeSearch = MutableStateFlow<PlaceSearchState>(PlaceSearchState.Idle)
    private val check = MutableStateFlow<CheckState>(CheckState.Idle)

    val uiState: StateFlow<SettingsUiState> =
        combine(
            settings.location,
            settings.weatherAlertsEnabled,
            weatherState.snapshot,
            placeSearch,
            check,
        ) { location, enabled, snapshot, search, checkState ->
            SettingsUiState(location, enabled, snapshot?.checkedAtMillis, search, checkState)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SettingsUiState())

    /** True when the app is allowed to post notifications right now (permission + system switch). */
    fun notificationsAllowed(): Boolean = notifier.canNotify()

    fun onSearchPlaces(query: String) {
        val text = query.trim()
        if (text.isEmpty()) return
        viewModelScope.launch {
            placeSearch.value = PlaceSearchState.Searching
            placeSearch.value = try {
                val places = api.searchPlaces(text)
                if (places.isEmpty()) PlaceSearchState.NoResults else PlaceSearchState.Results(places)
            } catch (error: IOException) {
                PlaceSearchState.Failed(WeatherErrorKind.OFFLINE)
            } catch (error: WeatherException) {
                PlaceSearchState.Failed(WeatherErrorKind.SERVICE)
            }
        }
    }

    fun onPickPlace(place: GeoPlace) {
        viewModelScope.launch {
            settings.setLocation(place)
            placeSearch.value = PlaceSearchState.Idle
            check.value = CheckState.Idle
            if (settings.weatherAlertsEnabled.first()) {
                scheduler.schedule()
                scheduler.checkSoon()
            }
        }
    }

    fun onClearLocation() {
        viewModelScope.launch {
            settings.setLocation(null)
            check.value = CheckState.Idle
        }
    }

    fun onAlertsEnabledChange(enabled: Boolean) {
        viewModelScope.launch {
            settings.setWeatherAlertsEnabled(enabled)
            if (!enabled) {
                scheduler.cancel()
                return@launch
            }
            scheduler.schedule()
            if (settings.location.first() != null) scheduler.checkSoon()
        }
    }

    /** Manual check: refreshes the stored result shown in the calendar, without notifying. */
    fun onCheckNow() {
        viewModelScope.launch {
            check.value = CheckState.Checking
            check.value = try {
                when (val result = weatherCheck.run(notify = false)) {
                    WeatherCheckResult.NoLocation -> CheckState.NoLocation
                    is WeatherCheckResult.Done -> CheckState.Done(result.snapshot.alerts.size)
                }
            } catch (error: IOException) {
                CheckState.Failed(WeatherErrorKind.OFFLINE)
            } catch (error: WeatherException) {
                CheckState.Failed(WeatherErrorKind.SERVICE)
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
