package contexpo.croppedia.app.feature.weather

import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.format.DateTimeParseException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The weather service answered, but not with something usable.
 * [retryable] is true for server-side problems (5xx, 429): trying again later may work.
 */
class WeatherException(message: String, val retryable: Boolean = false, cause: Throwable? = null) :
    Exception(message, cause)

private val json = Json { ignoreUnknownKeys = true }

@Serializable
private data class ForecastResponse(val daily: DailyBlock? = null)

/** Open-Meteo returns one parallel array per variable, indexed like [time]. */
@Serializable
private data class DailyBlock(
    val time: List<String> = emptyList(),
    @SerialName("temperature_2m_min") val tempMin: List<Double?> = emptyList(),
    @SerialName("temperature_2m_max") val tempMax: List<Double?> = emptyList(),
    @SerialName("precipitation_sum") val precipitation: List<Double?> = emptyList(),
    @SerialName("wind_gusts_10m_max") val windGusts: List<Double?> = emptyList(),
)

@Serializable
private data class GeocodingResponse(val results: List<GeocodingResult> = emptyList())

@Serializable
private data class GeocodingResult(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String? = null,
    val admin1: String? = null,
)

/** @throws WeatherException if the text is not a valid Open-Meteo forecast. */
fun parseForecast(body: String): List<DayForecast> {
    val daily = try {
        json.decodeFromString<ForecastResponse>(body).daily
    } catch (error: SerializationException) {
        throw WeatherException("Malformed forecast response", cause = error)
    } ?: throw WeatherException("Forecast response without daily data")

    return try {
        daily.time.mapIndexed { index, day ->
            DayForecast(
                date = LocalDate.parse(day),
                tempMinC = daily.tempMin.getOrNull(index),
                tempMaxC = daily.tempMax.getOrNull(index),
                precipitationMm = daily.precipitation.getOrNull(index),
                windGustKmh = daily.windGusts.getOrNull(index),
            )
        }
    } catch (error: DateTimeParseException) {
        throw WeatherException("Invalid date in forecast response", cause = error)
    }
}

/** @throws WeatherException if the text is not a valid Open-Meteo geocoding response. */
fun parseGeocoding(body: String): List<GeoPlace> =
    try {
        json.decodeFromString<GeocodingResponse>(body).results.map { result ->
            GeoPlace(
                name = result.name,
                latitude = result.latitude,
                longitude = result.longitude,
                detail = listOfNotNull(result.admin1, result.country).joinToString(", ").ifEmpty { null },
            )
        }
    } catch (error: SerializationException) {
        throw WeatherException("Malformed geocoding response", cause = error)
    }

/**
 * Open-Meteo: free, no API key. Network problems surface as [java.io.IOException]
 * (callers decide whether to retry); bad answers as [WeatherException].
 */
@Singleton
class OpenMeteoApi @Inject constructor(
    private val client: HttpClient,
) {
    /** Daily forecast for today and the next six days at the given coordinates. */
    suspend fun forecast(latitude: Double, longitude: Double): List<DayForecast> =
        parseForecast(
            get(FORECAST_URL) {
                parameter("latitude", latitude)
                parameter("longitude", longitude)
                parameter("daily", "temperature_2m_min,temperature_2m_max,precipitation_sum,wind_gusts_10m_max")
                parameter("forecast_days", FORECAST_DAYS)
                parameter("timezone", "auto")
            },
        )

    /** Places matching [query] (a town name), best matches first. */
    suspend fun searchPlaces(query: String): List<GeoPlace> =
        parseGeocoding(
            get(GEOCODING_URL) {
                parameter("name", query)
                parameter("count", MAX_PLACES)
                parameter("language", "it")
                parameter("format", "json")
            },
        )

    private suspend fun get(url: String, configure: HttpRequestBuilder.() -> Unit): String =
        try {
            client.get(url, configure).bodyAsText()
        } catch (error: ResponseException) {
            val status = error.response.status.value
            throw WeatherException("HTTP $status from $url", retryable = status >= 500 || status == 429, cause = error)
        }

    private companion object {
        const val FORECAST_URL = "https://api.open-meteo.com/v1/forecast"
        const val GEOCODING_URL = "https://geocoding-api.open-meteo.com/v1/search"
        const val FORECAST_DAYS = 7
        const val MAX_PLACES = 8
    }
}
