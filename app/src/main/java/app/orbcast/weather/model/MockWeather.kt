package app.orbcast.weather.model

import app.orbcast.weather.domain.CurrentConditions
import app.orbcast.weather.domain.DailyPoint
import app.orbcast.weather.domain.Forecast
import app.orbcast.weather.domain.HourlyPoint
import app.orbcast.weather.domain.RoTexts
import java.time.LocalDate
import java.time.ZoneId

/**
 * Sample forecast with the values from image "02-Zi-ora-12" (Wednesday
 * 25 November 2026, 12:00, Popești-Leordeni, partly cloudy). Used
 * for previews and tests; the app uses the data from Open-Meteo.
 */
object MockWeather {

    const val LOCATION = "Popești-Leordeni"
    const val LAT = 44.38
    const val LON = 26.17
    val zone: ZoneId = ZoneId.of("Europe/Bucharest")
    val date: LocalDate = LocalDate.of(2026, 11, 25)

    val forecast: Forecast by lazy {
        val noon = date.atTime(12, 0)
        // 13:00–12:00 next day (24 hours): (WMO code, temperature, % precipitation, wind km/h).
        // The first 8 are the ones in the image; the rest cover the "More" expansion.
        val hours = listOf(
            arrayOf(2, 7, 0, 12), arrayOf(2, 7, 5, 14), arrayOf(3, 6, 15, 15), arrayOf(3, 5, 35, 16),
            arrayOf(61, 4, 60, 18), arrayOf(61, 4, 70, 17), arrayOf(3, 3, 30, 13), arrayOf(2, 2, 10, 10),
            arrayOf(2, 1, 5, 9), arrayOf(1, 1, 5, 8), arrayOf(1, 0, 0, 8), arrayOf(0, 0, 0, 7),
            arrayOf(0, 0, 0, 7), arrayOf(0, -1, 0, 6), arrayOf(1, -1, 5, 6), arrayOf(2, -1, 10, 7),
            arrayOf(3, 0, 20, 9), arrayOf(3, 0, 30, 11), arrayOf(80, 1, 45, 13), arrayOf(80, 2, 55, 15),
            arrayOf(80, 2, 55, 16), arrayOf(3, 3, 40, 16), arrayOf(3, 3, 35, 15), arrayOf(3, 4, 30, 14),
        )
        // Some texts in the image („Nori trecători”, „Mai mult înnorat”) don't exist in the WMO table.
        data class D(val code: Int, val max: Int, val min: Int, val precip: Int, val label: String? = null)
        val days = listOf(
            D(2, 6, -1, 10), D(80, 4, 2, 55), D(80, 8, 3, 61), D(63, 4, -4, 91),
            D(3, -1, -5, 15, "Mai mult înnorat"), D(0, -1, -6, 0), D(1, 2, -5, 0),
            D(2, 3, -4, 10, "Nori trecători"), D(71, 1, -3, 65), D(3, 2, -4, 25, "Mai mult înnorat"),
            D(2, 4, -3, 10, "Nori trecători"), D(0, 5, -4, 0), D(61, 6, 0, 60), D(3, 5, -1, 30),
        )
        Forecast(
            latitude = LAT,
            longitude = LON,
            zone = zone,
            current = CurrentConditions(
                time = noon,
                temperature = 6.0,
                apparentTemperature = 4.0,
                humidity = 78,
                weatherCode = 2,
                windSpeedKmh = 12.0,
                windDirection = 315.0,
            ),
            hourly = hours.mapIndexed { i, (code, temp, precip, wind) ->
                HourlyPoint(noon.plusHours(i + 1L), temp.toDouble(), precip, code, wind.toDouble())
            },
            daily = days.mapIndexed { i, d ->
                // No sunrise/sunset: computed (07:23 / 16:41 on 25 November).
                DailyPoint(
                    date.plusDays(i.toLong()), d.code, d.max.toDouble(), d.min.toDouble(), d.precip, null, null, d.label,
                    // Made-up amounts and wind that follow the chance of precipitation.
                    precipitationSum = if (d.precip >= 30) d.precip / 12.0 else 0.0,
                    windSpeedMax = 12.0 + (i * 7) % 18,
                    windDirection = (i * 45 + 270) % 360.0,
                )
            },
        )
    }

    /** The screen from image "02-Zi-ora-12", for previews and tests. */
    val reference: MainUiState by lazy {
        UiStateBuilder.build(forecast, LOCATION, RoTexts, dataNow = date.atTime(12, 0))
    }
}
