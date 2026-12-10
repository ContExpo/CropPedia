package contexpo.croppedia.app.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import contexpo.croppedia.app.core.settings.SettingsRepository
import contexpo.croppedia.app.data.repository.SowingBatchRepository
import contexpo.croppedia.app.data.repository.VarietyRepository
import contexpo.croppedia.app.feature.weather.WeatherSnapshot
import contexpo.croppedia.app.feature.weather.WeatherStateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

data class CalendarUiState(
    val isLoading: Boolean = true,
    val report: CalendarReport? = null,
    /** Result of the last weather check, `null` if none was ever done. */
    val weather: WeatherSnapshot? = null,
    val hasLocation: Boolean = false,
)

@HiltViewModel
class CalendarViewModel @Inject constructor(
    varieties: VarietyRepository,
    batches: SowingBatchRepository,
    weatherState: WeatherStateRepository,
    settings: SettingsRepository,
) : ViewModel() {

    private val weather = combine(weatherState.snapshot, settings.location.map { it != null }) { snapshot, hasLocation ->
        snapshot to hasLocation
    }

    val uiState: StateFlow<CalendarUiState> =
        combine(varieties.observeAll(), batches.observeAll(), weather) { allVarieties, allBatches, (snapshot, hasLocation) ->
            CalendarUiState(
                isLoading = false,
                report = buildCalendarReport(LocalDate.now(), allVarieties, allBatches),
                weather = snapshot,
                hasLocation = hasLocation,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CalendarUiState())

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
