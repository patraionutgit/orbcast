package app.orbcast.weather.model

import app.orbcast.weather.domain.DayPoint
import app.orbcast.weather.domain.Forecast
import app.orbcast.weather.domain.Format
import app.orbcast.weather.domain.HourPoint
import app.orbcast.weather.domain.Scenes
import app.orbcast.weather.domain.Summaries
import app.orbcast.weather.domain.SunTimes
import app.orbcast.weather.domain.Texts
import app.orbcast.weather.domain.WeatherCategory
import app.orbcast.weather.domain.WeatherCodes
import app.orbcast.weather.domain.WeatherIcon
import app.orbcast.weather.domain.isNightAt
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/**
 * Turns a forecast into the screen state, in the given [Texts] language. Pure
 * function: the same input always gives the same screen (testable without Android).
 */
object UiStateBuilder {

    /**
     * @param dataNow the time used to pick the data (upcoming hours, days from today).
     * @param sceneNow the time used to draw the sky, orb and rays; differs from
     *   [dataNow] only in demo mode, when another date is forced.
     * @param weatherCodeOverride the current weather forced from demo mode.
     * @param status the small "Updated X min ago" text, when the data is old.
     */
    fun build(
        forecast: Forecast,
        placeName: String,
        texts: Texts,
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
        val windSector = Format.windSector(c.windDirection)

        val hourPoints = forecast.hourly.map { HourPoint(it.time, it.weatherCode, it.precipitationProbability) }
        val next = forecast.hourly.filter { it.time > dataNow }.sortedBy { it.time }.take(24)

        return MainUiState(
            location = placeName,
            sun = sunInfo(sun, zone),
            phase = scene.phase,
            category = category,
            orbStyle = scene.orbStyle,
            rays = scene.rays,
            current = CurrentWeather(
                temperature = Format.temperature(c.temperature),
                feelsLike = Format.temperature(c.apparentTemperature),
                min = todayPoint?.let { Format.temperature(it.temperatureMin) } ?: "–",
                max = todayPoint?.let { Format.temperature(it.temperatureMax) } ?: "–",
                condition = WeatherCodes.currentLabel(code, scene.isNight, texts),
                windDirection = texts.windShort(windSector),
                windDirectionName = texts.windName(windSector),
                windDegrees = c.windDirection.toFloat(),
                wind = "${c.windSpeedKmh.roundToInt()} km/h",
                humidity = "${c.humidity}%",
                icon = scene.orbIcon,
            ),
            summary = Summaries.nowcast(dataNow, hourPoints, texts),
            nextEvent = Summaries.nextEvent(dataNow, hourPoints, texts),
            hours = next.map { h ->
                // Day/night based on the sunrise and sunset of that hour's day.
                val night = isNightAt(h.time.atZone(zone).toInstant(), forecast.sunFor(h.time.toLocalDate()))
                HourForecast(
                    time = "%02d:00".format(h.time.hour),
                    icon = WeatherCodes.icon(WeatherCodes.condition(h.weatherCode).category, night),
                    temperature = Format.temperature(h.temperature),
                    precipitation = "${h.precipitationProbability}%",
                    wind = "${h.windSpeedKmh.roundToInt()} km/h",
                )
            },
            daysSummary = Summaries.fortnight(
                today,
                days.map { DayPoint(it.date, it.weatherCode, it.precipitationProbabilityMax) },
                texts,
            ),
            days = days.map { d ->
                DayForecast(
                    date = texts.shortDate(d.date),
                    name = when (ChronoUnit.DAYS.between(today, d.date)) {
                        0L -> texts.today
                        1L -> texts.tomorrow
                        else -> texts.weekdayShort(d.date.dayOfWeek)
                    },
                    icon = WeatherCodes.icon(WeatherCodes.condition(d.weatherCode).category, isNight = false),
                    precipitationPercent = d.precipitationProbabilityMax,
                    label = d.label ?: WeatherCodes.dailyLabel(d.weatherCode, texts),
                    max = Format.temperature(d.temperatureMax),
                    min = Format.temperature(d.temperatureMin),
                    precipitationAmount = d.precipitationSum?.let(texts::millimeters),
                    wind = d.windSpeedMax?.let { "${it.roundToInt()} km/h" },
                    windDirection = d.windDirection?.let { texts.windShort(Format.windSector(it)) } ?: "",
                    windDirectionName = d.windDirection?.let { texts.windName(Format.windSector(it)) } ?: "",
                )
            },
            status = status,
        )
    }

    /**
     * The screen before the first data: the sky, orb and rays are real
     * (computed from time and location), the numbers are a subtle skeleton.
     */
    fun placeholder(
        placeName: String,
        sun: SunTimes,
        zone: ZoneId,
        now: LocalDateTime,
        message: String,
        texts: Texts,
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
                condition = texts.loadingCondition,
                windDirection = "–",
                windDirectionName = "–",
                windDegrees = 0f,
                wind = "– km/h",
                humidity = "–%",
                icon = scene.orbIcon,
            ),
            summary = message,
            hours = List(24) { HourForecast("--:--", WeatherIcon.Cloud, "–", "–%", "–") },
            daysSummary = "",
            days = List(14) { DayForecast("--/--", "–", WeatherIcon.Cloud, 0, "–", "–", "–") },
            status = null,
            isPlaceholder = true,
        )
    }

    private fun sunInfo(sun: SunTimes, zone: ZoneId) = SunInfo(
        sunrise = Format.clock(sun.sunrise, zone),
        sunset = Format.clock(sun.sunset, zone),
        daylight = Format.daylight(sun.daylight),
    )
}
