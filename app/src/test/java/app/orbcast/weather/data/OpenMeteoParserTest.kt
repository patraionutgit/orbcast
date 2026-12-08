package app.orbcast.weather.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class OpenMeteoParserTest {

    private val json = javaClass.classLoader!!.getResource("open-meteo-sample.json")!!.readText()
    private val forecast = OpenMeteoParser.parse(json)

    @Test fun currentConditions() {
        val c = forecast.current
        assertEquals(LocalDateTime.of(2026, 11, 25, 12, 0), c.time)
        assertEquals(6.4, c.temperature, 1e-9)
        assertEquals(3.6, c.apparentTemperature, 1e-9)
        assertEquals(78, c.humidity)
        assertEquals(2, c.weatherCode)
        assertEquals(315.0, c.windDirection, 1e-9)
        assertEquals(ZoneId.of("Europe/Bucharest"), forecast.zone)
    }

    @Test fun hourlySkipsRowsWithoutTemperature() {
        assertEquals(5, forecast.hourly.size)
        assertEquals(60, forecast.hourly[3].precipitationProbability)
        assertEquals(61, forecast.hourly[3].weatherCode)
    }

    @Test fun dailyWithSunTimes() {
        assertEquals(3, forecast.daily.size)
        val today = forecast.daily[0]
        assertEquals(LocalDate.of(2026, 11, 25), today.date)
        assertEquals(9.2, today.temperatureMax, 1e-9)
        assertEquals(LocalDateTime.of(2026, 11, 25, 7, 23), today.sunrise)
        assertNull(forecast.daily[2].sunrise)
    }

    @Test fun dailyPrecipitationAndWind() {
        val today = forecast.daily[0]
        assertEquals(3.2, today.precipitationSum!!, 1e-9)
        assertEquals(18.4, today.windSpeedMax!!, 1e-9)
        assertEquals(315.0, today.windDirection!!, 1e-9)
        assertNull(forecast.daily[2].precipitationSum)
    }

    /** A forecast cached before the app asked for precipitation and wind still loads. */
    @Test fun cachedForecastWithoutTheNewDailyFields() {
        val old = json.lines().filterNot {
            it.contains("precipitation_sum") || it.contains("wind_speed_10m_max") || it.contains("wind_direction_10m_dominant")
        }.joinToString("\n")
        val daily = OpenMeteoParser.parse(old).daily
        assertEquals(3, daily.size)
        assertNull(daily[0].precipitationSum)
        assertNull(daily[0].windSpeedMax)
    }

    @Test fun sunFromApiThenFallback() {
        val zone = forecast.zone
        val sun = forecast.sunFor(LocalDate.of(2026, 11, 25))
        assertEquals(LocalDateTime.of(2026, 11, 25, 16, 41), LocalDateTime.ofInstant(sun.sunset, zone))
        // 27/11 has no sunrise in the data: it is calculated (NOAA formula) instead of missing.
        val fallback = forecast.sunFor(LocalDate.of(2026, 11, 27))
        assertEquals(7, LocalDateTime.ofInstant(fallback.sunrise, zone).hour)
    }

    @Test(expected = Exception::class)
    fun invalidJsonThrows() {
        OpenMeteoParser.parse("{\"error\": true}")
    }
}
