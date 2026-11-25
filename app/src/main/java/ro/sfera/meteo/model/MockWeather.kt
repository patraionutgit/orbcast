package ro.sfera.meteo.model

import ro.sfera.meteo.domain.DayPoint
import ro.sfera.meteo.domain.HourPoint
import ro.sfera.meteo.domain.RoFormat
import ro.sfera.meteo.domain.Scenes
import ro.sfera.meteo.domain.Summaries
import ro.sfera.meteo.domain.SunCalc
import ro.sfera.meteo.domain.SunTimes
import ro.sfera.meteo.domain.WeatherCodes
import ro.sfera.meteo.domain.isNightAt
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Date de exemplu cu valorile din imagini (Popești-Leordeni, parțial
 * înnorat), date ca „răspuns brut” și trecute prin logica din `domain`,
 * exact cum vor trece datele reale din Open-Meteo în Etapa 6.
 *
 * Ca în mock-up, cifrele nu depind de oră (temperaturile sunt aceleași ziua
 * și noaptea); se schimbă doar ce e calculat: cerul, sfera, razele, orele
 * afișate, iconițele de zi/noapte și rezumatele.
 */
object MockWeather {

    const val LOCATION = "Popești-Leordeni"
    const val LAT = 44.38
    const val LON = 26.17
    val zone: ZoneId = ZoneId.of("Europe/Bucharest")

    /** current.weather_code din mock: 2 = parțial înnorat. */
    const val DEFAULT_CODE = 2

    /** Următoarele 8 ore: (cod WMO, temperatură, % precipitații, vânt km/h). */
    private val hourly = listOf(
        Hour(2, 7.0, 0, 12), Hour(2, 7.0, 5, 14), Hour(3, 6.0, 15, 15), Hour(3, 5.0, 35, 16),
        Hour(61, 4.0, 60, 18), Hour(61, 4.0, 70, 17), Hour(3, 3.0, 30, 13), Hour(2, 2.0, 10, 10),
    )

    /**
     * Următoarele 14 zile. Unele texte din imagine („Nori trecători”, „Mai mult
     * înnorat”) nu există în tabelul WMO, așa că mock-ul le dă explicit.
     */
    private val daily = listOf(
        Day(2, 6.0, -1.0, 10), Day(80, 4.0, 2.0, 55), Day(80, 8.0, 3.0, 61),
        Day(63, 4.0, -4.0, 91), Day(3, -1.0, -5.0, 15, "Mai mult înnorat"), Day(0, -1.0, -6.0, 0),
        Day(1, 2.0, -5.0, 0), Day(2, 3.0, -4.0, 10, "Nori trecători"), Day(71, 1.0, -3.0, 65),
        Day(3, 2.0, -4.0, 25, "Mai mult înnorat"), Day(2, 4.0, -3.0, 10, "Nori trecători"),
        Day(0, 5.0, -4.0, 0), Day(61, 6.0, 0.0, 60), Day(3, 5.0, -1.0, 30),
    )

    private data class Hour(val code: Int, val temp: Double, val precip: Int, val wind: Int)
    private data class Day(val code: Int, val max: Double, val min: Double, val precip: Int, val label: String? = null)

    fun sunFor(date: LocalDate): SunTimes = SunCalc.sunTimes(date, LAT, LON)

    /** Starea ecranului la ora locală [now], cu vremea curentă [currentCode]. */
    fun build(now: LocalDateTime, currentCode: Int = DEFAULT_CODE): MainUiState {
        val today = now.toLocalDate()
        val sun = sunFor(today)
        val category = WeatherCodes.condition(currentCode).category
        val scene = Scenes.at(now.atZone(zone).toInstant(), sun, category)

        // Orele încep cu ora următoare întreagă.
        val firstHour = now.withMinute(0).withSecond(0).withNano(0).plusHours(1)
        val hourPoints = hourly.mapIndexed { i, h -> HourPoint(firstHour.plusHours(i.toLong()), h.code, h.precip) }
        val dayPoints = daily.mapIndexed { i, d -> DayPoint(today.plusDays(i.toLong()), d.code, d.precip) }
        val windDegrees = 315.0

        return MainUiState(
            location = LOCATION,
            sun = SunInfo(
                sunrise = RoFormat.clock(sun.sunrise, zone),
                sunset = RoFormat.clock(sun.sunset, zone),
                daylight = RoFormat.daylight(sun.daylight),
            ),
            phase = scene.phase,
            category = category,
            orbStyle = scene.orbStyle,
            rays = scene.rays,
            current = CurrentWeather(
                temperature = RoFormat.temperature(6.0),
                feelsLike = RoFormat.temperature(4.0),
                // În imagine sfera arată 2°/9°, deși lista pe zile zice 6°/-1° (mock incoerent).
                min = RoFormat.temperature(2.0),
                max = RoFormat.temperature(9.0),
                condition = WeatherCodes.currentLabel(currentCode, scene.isNight),
                windDirection = RoFormat.windDirection(windDegrees),
                windDirectionName = RoFormat.windDirectionName(windDegrees),
                windDegrees = windDegrees.toFloat(),
                windKmh = 12,
                humidity = 78,
                icon = scene.orbIcon,
            ),
            summary = Summaries.nowcast(now, hourPoints),
            hours = hourPoints.mapIndexed { i, p ->
                val h = hourly[i]
                // Zi/noapte după răsăritul și apusul din ziua orei respective.
                val night = isNightAt(p.time.atZone(zone).toInstant(), sunFor(p.time.toLocalDate()))
                HourForecast(
                    time = "%02d:00".format(p.time.hour),
                    icon = WeatherCodes.icon(WeatherCodes.condition(p.weatherCode).category, night),
                    temperature = RoFormat.temperature(h.temp),
                    precipitationPercent = h.precip,
                    windKmh = h.wind,
                )
            },
            daysSummary = Summaries.fortnight(today, dayPoints),
            days = daily.mapIndexed { i, d ->
                val date = today.plusDays(i.toLong())
                DayForecast(
                    date = RoFormat.shortDate(date),
                    name = RoFormat.dayShortName(date, today),
                    icon = WeatherCodes.icon(WeatherCodes.condition(d.code).category, isNight = false),
                    precipitationPercent = d.precip,
                    label = d.label ?: WeatherCodes.dailyLabel(d.code),
                    max = RoFormat.temperature(d.max),
                    min = RoFormat.temperature(d.min),
                )
            },
        )
    }

    /** Exact imaginea „02-Zi-ora-12”: 25 noiembrie 2026, 12:00 (pentru preview-uri). */
    val reference: MainUiState by lazy { build(LocalDate.of(2026, 11, 25).atTime(12, 0)) }
}
