package ro.sfera.meteo.model

import ro.sfera.meteo.domain.DayPoint
import ro.sfera.meteo.domain.Forecast
import ro.sfera.meteo.domain.HourPoint
import ro.sfera.meteo.domain.RoFormat
import ro.sfera.meteo.domain.Scenes
import ro.sfera.meteo.domain.Summaries
import ro.sfera.meteo.domain.SunTimes
import ro.sfera.meteo.domain.WeatherCategory
import ro.sfera.meteo.domain.WeatherCodes
import ro.sfera.meteo.domain.WeatherIcon
import ro.sfera.meteo.domain.isNightAt
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Transformă o prognoză în starea ecranului. Funcție pură: aceleași date de
 * intrare dau mereu același ecran (testabilă fără Android).
 */
object UiStateBuilder {

    /**
     * @param dataNow ora după care se aleg datele (orele următoare, zilele de la azi).
     * @param sceneNow ora după care se desenează cerul, sfera și razele; diferă de
     *   [dataNow] doar în modul demo, când e forțată o altă dată.
     * @param weatherCodeOverride vremea curentă forțată din modul demo.
     * @param status textul mic „Actualizat acum X min”, când datele sunt vechi.
     */
    fun build(
        forecast: Forecast,
        placeName: String,
        dataNow: LocalDateTime,
        sceneNow: LocalDateTime = dataNow,
        weatherCodeOverride: Int? = null,
        status: String? = null,
    ): MainUiState {
        val zone = forecast.zone
        val sun = forecast.sunFor(sceneNow.toLocalDate())
        val code = weatherCodeOverride ?: forecast.current.weatherCode
        val category = WeatherCodes.condition(code).category
        val scene = Scenes.at(sceneNow.atZone(zone).toInstant(), sun, category)
        val today = dataNow.toLocalDate()
        val days = forecast.daily.filter { it.date >= today }.take(14)
        val todayPoint = days.firstOrNull()
        val c = forecast.current

        val hourPoints = forecast.hourly.map { HourPoint(it.time, it.weatherCode, it.precipitationProbability) }
        val next = forecast.hourly.filter { it.time > dataNow }.sortedBy { it.time }.take(8)

        return MainUiState(
            location = placeName,
            sun = sunInfo(sun, zone),
            phase = scene.phase,
            category = category,
            orbStyle = scene.orbStyle,
            rays = scene.rays,
            current = CurrentWeather(
                temperature = RoFormat.temperature(c.temperature),
                feelsLike = RoFormat.temperature(c.apparentTemperature),
                min = todayPoint?.let { RoFormat.temperature(it.temperatureMin) } ?: "–",
                max = todayPoint?.let { RoFormat.temperature(it.temperatureMax) } ?: "–",
                condition = WeatherCodes.currentLabel(code, scene.isNight),
                windDirection = RoFormat.windDirection(c.windDirection),
                windDirectionName = RoFormat.windDirectionName(c.windDirection),
                windDegrees = c.windDirection.toFloat(),
                wind = "${kotlin.math.round(c.windSpeedKmh).toInt()} km/h",
                humidity = "${c.humidity}%",
                icon = scene.orbIcon,
            ),
            summary = Summaries.nowcast(dataNow, hourPoints),
            hours = next.map { h ->
                // Zi/noapte după răsăritul și apusul din ziua orei respective.
                val night = isNightAt(h.time.atZone(zone).toInstant(), forecast.sunFor(h.time.toLocalDate()))
                HourForecast(
                    time = "%02d:00".format(h.time.hour),
                    icon = WeatherCodes.icon(WeatherCodes.condition(h.weatherCode).category, night),
                    temperature = RoFormat.temperature(h.temperature),
                    precipitation = "${h.precipitationProbability}%",
                    wind = "${kotlin.math.round(h.windSpeedKmh).toInt()} km/h",
                )
            },
            daysSummary = Summaries.fortnight(today, days.map { DayPoint(it.date, it.weatherCode, it.precipitationProbabilityMax) }),
            days = days.map { d ->
                DayForecast(
                    date = RoFormat.shortDate(d.date),
                    name = RoFormat.dayShortName(d.date, today),
                    icon = WeatherCodes.icon(WeatherCodes.condition(d.weatherCode).category, isNight = false),
                    precipitationPercent = d.precipitationProbabilityMax,
                    label = d.label ?: WeatherCodes.dailyLabel(d.weatherCode),
                    max = RoFormat.temperature(d.temperatureMax),
                    min = RoFormat.temperature(d.temperatureMin),
                )
            },
            status = status,
        )
    }

    /**
     * Ecranul de dinainte de primele date: cerul, sfera și razele sunt reale
     * (calculate din oră și locație), cifrele sunt un schelet discret.
     */
    fun placeholder(
        placeName: String,
        sun: SunTimes,
        zone: ZoneId,
        now: LocalDateTime,
        message: String,
    ): MainUiState {
        val scene = Scenes.at(now.atZone(zone).toInstant(), sun, WeatherCategory.Clear)
        return MainUiState(
            location = placeName,
            sun = sunInfo(sun, zone),
            phase = scene.phase,
            category = WeatherCategory.Clear,
            orbStyle = scene.orbStyle,
            rays = scene.rays,
            current = CurrentWeather(
                temperature = "–°",
                feelsLike = "–°",
                min = "–",
                max = "–",
                condition = "Se încarcă…",
                windDirection = "–",
                windDirectionName = "necunoscută",
                windDegrees = 0f,
                wind = "– km/h",
                humidity = "–%",
                icon = scene.orbIcon,
            ),
            summary = message,
            hours = List(8) { HourForecast("--:--", WeatherIcon.Cloud, "–", "–%", "–") },
            daysSummary = "",
            days = List(14) { DayForecast("--/--", "–", WeatherIcon.Cloud, 0, "–", "–", "–") },
            status = null,
            isPlaceholder = true,
        )
    }

    private fun sunInfo(sun: SunTimes, zone: ZoneId) = SunInfo(
        sunrise = RoFormat.clock(sun.sunrise, zone),
        sunset = RoFormat.clock(sun.sunset, zone),
        daylight = RoFormat.daylight(sun.daylight),
    )
}
