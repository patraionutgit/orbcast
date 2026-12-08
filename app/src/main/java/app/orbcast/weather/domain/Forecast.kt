package app.orbcast.weather.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** The forecast for a location, independent of the data source. Times are local to the location. */
data class Forecast(
    val latitude: Double,
    val longitude: Double,
    val zone: ZoneId,
    val current: CurrentConditions,
    val hourly: List<HourlyPoint>,
    val daily: List<DailyPoint>,
) {
    /** Sunrise/sunset for [date]: from the data if present, otherwise computed (section 15). */
    fun sunFor(date: LocalDate): SunTimes {
        val day = daily.firstOrNull { it.date == date }
        val rise = day?.sunrise
        val set = day?.sunset
        return if (rise != null && set != null) {
            SunTimes(rise.atZone(zone).toInstant(), set.atZone(zone).toInstant())
        } else {
            SunCalc.sunTimes(date, latitude, longitude)
        }
    }
}

data class CurrentConditions(
    val time: LocalDateTime,
    val temperature: Double,
    val apparentTemperature: Double,
    val humidity: Int,
    val weatherCode: Int,
    val windSpeedKmh: Double,
    val windDirection: Double,
)

data class HourlyPoint(
    val time: LocalDateTime,
    val temperature: Double,
    val precipitationProbability: Int,
    val weatherCode: Int,
    val windSpeedKmh: Double,
)

data class DailyPoint(
    val date: LocalDate,
    val weatherCode: Int,
    val temperatureMax: Double,
    val temperatureMin: Double,
    val precipitationProbabilityMax: Int,
    val sunrise: LocalDateTime?,
    val sunset: LocalDateTime?,
    /** Explicit label (mock data only); null = from the WMO code. */
    val label: String? = null,
    /** Total precipitation in mm; null when the data doesn't have it. */
    val precipitationSum: Double? = null,
    /** Maximum wind speed in km/h. */
    val windSpeedMax: Double? = null,
    /** Dominant wind direction, in degrees (0 = north). */
    val windDirection: Double? = null,
)
