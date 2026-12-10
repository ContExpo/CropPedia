package contexpo.croppedia.app.feature.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class WeatherTest {

    private val d1 = LocalDate.of(2026, 12, 10)

    private fun day(offset: Long, min: Double? = 5.0, max: Double? = 15.0, rain: Double? = 0.0, gust: Double? = 20.0) =
        DayForecast(d1.plusDays(offset), min, max, rain, gust)

    // --- alerts ---

    @Test
    fun calmWeather_noAlerts() {
        assertTrue(computeAlerts(listOf(day(0), day(1))).isEmpty())
    }

    @Test
    fun thresholdsAreInclusive() {
        val alerts = computeAlerts(listOf(day(0, min = 0.0, max = 35.0, rain = 20.0, gust = 60.0)))
        assertEquals(
            listOf(AlertType.FROST, AlertType.HEAT, AlertType.HEAVY_RAIN, AlertType.STRONG_WIND),
            alerts.map { it.type },
        )
    }

    @Test
    fun justBelowTheThresholds_noAlerts() {
        assertTrue(computeAlerts(listOf(day(0, min = 0.1, max = 34.9, rain = 19.9, gust = 59.9))).isEmpty())
    }

    @Test
    fun alertsAreOrderedByDate_andCarryTheValue() {
        val alerts = computeAlerts(listOf(day(3, min = -4.0), day(1, rain = 25.0)))
        assertEquals(listOf(d1.plusDays(1), d1.plusDays(3)), alerts.map { it.date })
        assertEquals(-4.0, alerts[1].value, 0.0)
    }

    @Test
    fun missingValuesAreIgnored() {
        assertTrue(computeAlerts(listOf(day(0, min = null, max = null, rain = null, gust = null))).isEmpty())
    }

    @Test
    fun customThresholds() {
        val alerts = computeAlerts(listOf(day(0, min = 2.0)), AlertThresholds(frostAtOrBelowC = 3.0))
        assertEquals(listOf(AlertType.FROST), alerts.map { it.type })
    }

    @Test
    fun notYetNotified_filtersByTypeAndDay() {
        val frost = WeatherAlert(AlertType.FROST, d1, -1.0)
        val rain = WeatherAlert(AlertType.HEAVY_RAIN, d1, 30.0)
        assertEquals("FROST|2026-12-10", frost.key)
        assertEquals(listOf(rain), listOf(frost, rain).notYetNotified(setOf(frost.key)))
        // A new frost on another day is a new alert.
        val laterFrost = frost.copy(date = d1.plusDays(1))
        assertEquals(listOf(laterFrost), listOf(laterFrost).notYetNotified(setOf(frost.key)))
    }

    // --- Open-Meteo parsing ---

    @Test
    fun parseForecast_readsTheParallelArrays() {
        val body = """
            {"latitude":45.4,"daily_units":{"time":"iso8601"},
             "daily":{"time":["2026-12-10","2026-12-11"],
                      "temperature_2m_min":[-1.5,3.0],
                      "temperature_2m_max":[8.0,null],
                      "precipitation_sum":[0.0,22.4],
                      "wind_gusts_10m_max":[35.0,64.8]}}
        """.trimIndent()
        val days = parseForecast(body)
        assertEquals(2, days.size)
        assertEquals(DayForecast(d1, -1.5, 8.0, 0.0, 35.0), days[0])
        assertNull(days[1].tempMaxC)
        assertEquals(22.4, days[1].precipitationMm!!, 0.0)
    }

    @Test
    fun parseForecast_shortArraysBecomeNulls() {
        val days = parseForecast("""{"daily":{"time":["2026-12-10"],"temperature_2m_min":[]}}""")
        assertNull(days.single().tempMinC)
    }

    @Test
    fun parseForecast_badInputThrowsWeatherException() {
        assertThrows(WeatherException::class.java) { parseForecast("not json") }
        assertThrows(WeatherException::class.java) { parseForecast("""{"error":true}""") }
        assertThrows(WeatherException::class.java) { parseForecast("""{"daily":{"time":["10/12/2026"]}}""") }
    }

    @Test
    fun parseGeocoding_buildsTheDetailFromRegionAndCountry() {
        val body = """
            {"results":[
              {"id":1,"name":"Verona","latitude":45.4386,"longitude":10.9928,"admin1":"Veneto","country":"Italia","timezone":"Europe/Rome"},
              {"id":2,"name":"Verona","latitude":40.8,"longitude":-74.2,"country":"Stati Uniti"},
              {"id":3,"name":"Nowhere","latitude":1.0,"longitude":2.0}
            ],"generationtime_ms":0.5}
        """.trimIndent()
        val places = parseGeocoding(body)
        assertEquals(GeoPlace("Verona", 45.4386, 10.9928, "Veneto, Italia"), places[0])
        assertEquals("Stati Uniti", places[1].detail)
        assertNull(places[2].detail)
    }

    @Test
    fun parseGeocoding_noResultsKeyMeansEmpty() {
        assertTrue(parseGeocoding("""{"generationtime_ms":0.3}""").isEmpty())
    }

    // --- schedule ---

    @Test
    fun nextRun_isTheNextSevenAm() {
        assertEquals(LocalDateTime.of(2026, 12, 10, 7, 0), WeatherScheduler.nextRun(LocalDateTime.of(2026, 12, 10, 6, 59)))
        assertEquals(LocalDateTime.of(2026, 12, 11, 7, 0), WeatherScheduler.nextRun(LocalDateTime.of(2026, 12, 10, 7, 0)))
        assertEquals(LocalDateTime.of(2027, 1, 1, 7, 0), WeatherScheduler.nextRun(LocalDateTime.of(2026, 12, 31, 23, 0)))
    }
}
