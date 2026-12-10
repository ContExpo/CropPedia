package contexpo.croppedia.app.feature.weather

import android.content.Context
import contexpo.croppedia.app.R
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/** "mer 12 dic": short weekday, day and month in the device language. */
fun formatAlertDay(alert: WeatherAlert, locale: Locale = Locale.getDefault()): String =
    alert.date.format(DateTimeFormatter.ofPattern("EEE d MMM", locale))

/** One readable line per alert, e.g. "Gelo mer 12 dic: minima -2 °C". Shared by notification and UI. */
fun alertDescription(context: Context, alert: WeatherAlert): String {
    val day = formatAlertDay(alert)
    val value = alert.value.roundToInt()
    return when (alert.type) {
        AlertType.FROST -> context.getString(R.string.alert_frost, day, value)
        AlertType.HEAT -> context.getString(R.string.alert_heat, day, value)
        AlertType.HEAVY_RAIN -> context.getString(R.string.alert_rain, day, value)
        AlertType.STRONG_WIND -> context.getString(R.string.alert_wind, day, value)
    }
}
