package contexpo.croppedia.app

import android.app.Application
import contexpo.croppedia.app.core.settings.SettingsRepository
import contexpo.croppedia.app.feature.weather.AlertNotifier
import contexpo.croppedia.app.feature.weather.WeatherScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class CropPediaApp : Application() {

    @Inject lateinit var alertNotifier: AlertNotifier
    @Inject lateinit var weatherScheduler: WeatherScheduler
    @Inject lateinit var settings: SettingsRepository

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        alertNotifier.ensureChannel()
        // Make sure the daily weather check is scheduled (no-op if it already is).
        appScope.launch {
            if (settings.weatherAlertsEnabled.first()) weatherScheduler.schedule()
        }
    }
}
