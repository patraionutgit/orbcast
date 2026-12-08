package app.orbcast.weather.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Query
import app.orbcast.weather.domain.CurrentConditions
import app.orbcast.weather.domain.DailyPoint
import app.orbcast.weather.domain.Forecast
import app.orbcast.weather.domain.HourlyPoint
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * Open-Meteo (section 3): free for personal use, no API key.
 * The response is returned as text so it can be cached exactly as it came.
 */
interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun forecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = CURRENT,
        @Query("hourly") hourly: String = HOURLY,
        @Query("daily") daily: String = DAILY,
        @Query("forecast_days") days: Int = 14,
        @Query("timezone") timezone: String = "auto",
    ): ResponseBody

    companion object {
        const val CURRENT = "temperature_2m,apparent_temperature,relative_humidity_2m,is_day,weather_code,wind_speed_10m,wind_direction_10m"
        const val HOURLY = "temperature_2m,precipitation_probability,weather_code,wind_speed_10m,is_day"
        const val DAILY = "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,precipitation_sum," +
            "wind_speed_10m_max,wind_direction_10m_dominant,sunrise,sunset,daylight_duration"
    }
}

@Serializable
internal data class OpenMeteoResponse(
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val current: CurrentDto,
    val hourly: HourlyDto,
    val daily: DailyDto,
)

@Serializable
internal data class CurrentDto(
    val time: String,
    @SerialName("temperature_2m") val temperature: Double,
    @SerialName("apparent_temperature") val apparentTemperature: Double,
    @SerialName("relative_humidity_2m") val humidity: Double,
    @SerialName("weather_code") val weatherCode: Int,
    @SerialName("wind_speed_10m") val windSpeed: Double,
    @SerialName("wind_direction_10m") val windDirection: Double,
)

/** Hourly values come as parallel lists; some may be null (e.g. the probability for the last days). */
@Serializable
internal data class HourlyDto(
    val time: List<String>,
    @SerialName("temperature_2m") val temperature: List<Double?>,
    @SerialName("precipitation_probability") val precipitationProbability: List<Int?>,
    @SerialName("weather_code") val weatherCode: List<Int?>,
    @SerialName("wind_speed_10m") val windSpeed: List<Double?>,
)

@Serializable
internal data class DailyDto(
    val time: List<String>,
    @SerialName("weather_code") val weatherCode: List<Int?>,
    @SerialName("temperature_2m_max") val temperatureMax: List<Double?>,
    @SerialName("temperature_2m_min") val temperatureMin: List<Double?>,
    @SerialName("precipitation_probability_max") val precipitationProbabilityMax: List<Int?>,
    val sunrise: List<String?>,
    val sunset: List<String?>,
    // Missing from forecasts cached before these fields were requested.
    @SerialName("precipitation_sum") val precipitationSum: List<Double?> = emptyList(),
    @SerialName("wind_speed_10m_max") val windSpeedMax: List<Double?> = emptyList(),
    @SerialName("wind_direction_10m_dominant") val windDirection: List<Double?> = emptyList(),
)

/** Turns the Open-Meteo JSON into the domain model. Pure, testable function. */
object OpenMeteoParser {

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(body: String): Forecast {
        val r = json.decodeFromString<OpenMeteoResponse>(body)
        val c = r.current
        val hourly = r.hourly.time.indices.mapNotNull { i ->
            val temp = r.hourly.temperature.getOrNull(i) ?: return@mapNotNull null
            HourlyPoint(
                time = LocalDateTime.parse(r.hourly.time[i]),
                temperature = temp,
                precipitationProbability = r.hourly.precipitationProbability.getOrNull(i) ?: 0,
                weatherCode = r.hourly.weatherCode.getOrNull(i) ?: 3,
                windSpeedKmh = r.hourly.windSpeed.getOrNull(i) ?: 0.0,
            )
        }
        val daily = r.daily.time.indices.mapNotNull { i ->
            val max = r.daily.temperatureMax.getOrNull(i) ?: return@mapNotNull null
            val min = r.daily.temperatureMin.getOrNull(i) ?: return@mapNotNull null
            DailyPoint(
                date = LocalDate.parse(r.daily.time[i]),
                weatherCode = r.daily.weatherCode.getOrNull(i) ?: 3,
                temperatureMax = max,
                temperatureMin = min,
                precipitationProbabilityMax = r.daily.precipitationProbabilityMax.getOrNull(i) ?: 0,
                sunrise = r.daily.sunrise.getOrNull(i)?.let(LocalDateTime::parse),
                sunset = r.daily.sunset.getOrNull(i)?.let(LocalDateTime::parse),
                precipitationSum = r.daily.precipitationSum.getOrNull(i),
                windSpeedMax = r.daily.windSpeedMax.getOrNull(i),
                windDirection = r.daily.windDirection.getOrNull(i),
            )
        }
        return Forecast(
            latitude = r.latitude,
            longitude = r.longitude,
            zone = runCatching { ZoneId.of(r.timezone) }.getOrDefault(ZoneId.systemDefault()),
            current = CurrentConditions(
                time = LocalDateTime.parse(c.time),
                temperature = c.temperature,
                apparentTemperature = c.apparentTemperature,
                humidity = c.humidity.roundToInt(),
                weatherCode = c.weatherCode,
                windSpeedKmh = c.windSpeed,
                windDirection = c.windDirection,
            ),
            hourly = hourly,
            daily = daily,
        )
    }
}
