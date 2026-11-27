package app.orbcast.weather.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Prognoza pentru o locație, independentă de sursa datelor. Orele sunt locale locației. */
data class Forecast(
    val latitude: Double,
    val longitude: Double,
    val zone: ZoneId,
    val current: CurrentConditions,
    val hourly: List<HourlyPoint>,
    val daily: List<DailyPoint>,
) {
    /** Răsăritul/apusul pentru [date]: din date dacă există, altfel calculat (secțiunea 15). */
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
    /** Etichetă explicită (doar în datele mock); null = din codul WMO. */
    val label: String? = null,
)
