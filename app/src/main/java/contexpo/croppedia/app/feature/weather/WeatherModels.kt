package contexpo.croppedia.app.feature.weather

import java.time.LocalDate

/** One day of the forecast, in the units Open-Meteo returns by default (°C, mm, km/h). */
data class DayForecast(
    val date: LocalDate,
    val tempMinC: Double?,
    val tempMaxC: Double?,
    val precipitationMm: Double?,
    val windGustKmh: Double?,
)

/** A place found by the geocoding search; also what is stored as the user's location. */
data class GeoPlace(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    /** Region and country, to tell apart places with the same name. */
    val detail: String? = null,
)

enum class AlertType { FROST, HEAT, HEAVY_RAIN, STRONG_WIND }

data class WeatherAlert(val type: AlertType, val date: LocalDate, val value: Double) {
    /** Identifies the alert across daily checks, so the same alert is notified only once. */
    val key: String get() = "${type.name}|$date"
}

/** When the forecast becomes an alert. Fixed defaults for now; not user-editable yet. */
data class AlertThresholds(
    val frostAtOrBelowC: Double = 0.0,
    val heatAtOrAboveC: Double = 35.0,
    val heavyRainAtOrAboveMm: Double = 20.0,
    val windGustAtOrAboveKmh: Double = 60.0,
)

/** Deterministic: the same forecast always gives the same alerts, ordered by date. */
fun computeAlerts(days: List<DayForecast>, thresholds: AlertThresholds = AlertThresholds()): List<WeatherAlert> =
    days.sortedBy { it.date }.flatMap { day ->
        listOfNotNull(
            day.tempMinC?.takeIf { it <= thresholds.frostAtOrBelowC }
                ?.let { WeatherAlert(AlertType.FROST, day.date, it) },
            day.tempMaxC?.takeIf { it >= thresholds.heatAtOrAboveC }
                ?.let { WeatherAlert(AlertType.HEAT, day.date, it) },
            day.precipitationMm?.takeIf { it >= thresholds.heavyRainAtOrAboveMm }
                ?.let { WeatherAlert(AlertType.HEAVY_RAIN, day.date, it) },
            day.windGustKmh?.takeIf { it >= thresholds.windGustAtOrAboveKmh }
                ?.let { WeatherAlert(AlertType.STRONG_WIND, day.date, it) },
        )
    }

/** Alerts the user has not been notified about yet. */
fun List<WeatherAlert>.notYetNotified(notifiedKeys: Set<String>): List<WeatherAlert> =
    filter { it.key !in notifiedKeys }
