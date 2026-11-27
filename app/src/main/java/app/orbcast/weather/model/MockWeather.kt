package app.orbcast.weather.model

import app.orbcast.weather.domain.CurrentConditions
import app.orbcast.weather.domain.DailyPoint
import app.orbcast.weather.domain.Forecast
import app.orbcast.weather.domain.HourlyPoint
import app.orbcast.weather.domain.RoTexts
import java.time.LocalDate
import java.time.ZoneId

/**
 * Prognoza de exemplu cu valorile din imaginea „02-Zi-ora-12” (miercuri
 * 25 noiembrie 2026, 12:00, Popești-Leordeni, parțial înnorat). Folosită
 * pentru preview-uri și teste; aplicația folosește datele din Open-Meteo.
 */
object MockWeather {

    const val LOCATION = "Popești-Leordeni"
    const val LAT = 44.38
    const val LON = 26.17
    val zone: ZoneId = ZoneId.of("Europe/Bucharest")
    val date: LocalDate = LocalDate.of(2026, 11, 25)

    val forecast: Forecast by lazy {
        val noon = date.atTime(12, 0)
        // 13:00–12:00 a doua zi (24 de ore): (cod WMO, temperatură, % precipitații, vânt km/h).
        // Primele 8 sunt cele din imagine; restul acoperă extinderea „Mai mult”.
        val hours = listOf(
            arrayOf(2, 7, 0, 12), arrayOf(2, 7, 5, 14), arrayOf(3, 6, 15, 15), arrayOf(3, 5, 35, 16),
            arrayOf(61, 4, 60, 18), arrayOf(61, 4, 70, 17), arrayOf(3, 3, 30, 13), arrayOf(2, 2, 10, 10),
            arrayOf(2, 1, 5, 9), arrayOf(1, 1, 5, 8), arrayOf(1, 0, 0, 8), arrayOf(0, 0, 0, 7),
            arrayOf(0, 0, 0, 7), arrayOf(0, -1, 0, 6), arrayOf(1, -1, 5, 6), arrayOf(2, -1, 10, 7),
            arrayOf(3, 0, 20, 9), arrayOf(3, 0, 30, 11), arrayOf(80, 1, 45, 13), arrayOf(80, 2, 55, 15),
            arrayOf(80, 2, 55, 16), arrayOf(3, 3, 40, 16), arrayOf(3, 3, 35, 15), arrayOf(3, 4, 30, 14),
        )
        // Unele texte din imagine („Nori trecători”, „Mai mult înnorat”) nu există în tabelul WMO.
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
                // Fără răsărit/apus: se calculează (07:23 / 16:41 pe 25 noiembrie).
                DailyPoint(date.plusDays(i.toLong()), d.code, d.max.toDouble(), d.min.toDouble(), d.precip, null, null, d.label)
            },
        )
    }

    /** Ecranul din imaginea „02-Zi-ora-12”, pentru preview-uri și teste. */
    val reference: MainUiState by lazy {
        UiStateBuilder.build(forecast, LOCATION, RoTexts, dataNow = date.atTime(12, 0))
    }
}
