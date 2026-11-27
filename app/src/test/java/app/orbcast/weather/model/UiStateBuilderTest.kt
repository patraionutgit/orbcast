package app.orbcast.weather.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import app.orbcast.weather.domain.DayPhase
import app.orbcast.weather.domain.EnTexts
import app.orbcast.weather.domain.OrbStyleKey
import app.orbcast.weather.domain.RoTexts
import app.orbcast.weather.domain.SunCalc
import app.orbcast.weather.domain.WeatherCategory
import app.orbcast.weather.domain.WeatherIcon

class UiStateBuilderTest {

    private val forecast = MockWeather.forecast
    private val noon = MockWeather.date.atTime(12, 0)

    /** The mock data passed through the builder gives exactly the screen from "02-Zi-ora-12". */
    @Test fun referenceScreen() {
        val s = MockWeather.reference
        assertEquals("Popești-Leordeni", s.location)
        assertEquals("07:23", s.sun.sunrise)
        assertEquals("16:41", s.sun.sunset)
        assertEquals("9 h 18 min", s.sun.daylight)
        assertEquals(DayPhase.Day, s.phase)
        assertEquals(OrbStyleKey.Sun, s.orbStyle)
        assertEquals(4, s.rays!!.litCount)
        assertEquals("6°", s.current.temperature)
        assertEquals("4°", s.current.feelsLike)
        assertEquals("Parțial înnorat", s.current.condition)
        assertEquals("NV", s.current.windDirection)
        assertEquals("12 km/h", s.current.wind)
        assertEquals("78%", s.current.humidity)
        assertEquals("15%", s.hours[2].precipitation)
        assertEquals("Ploaie ușoară de la ora 17:00", s.summary)
        assertEquals(listOf("13:00", "14:00", "15:00", "16:00", "17:00", "18:00", "19:00", "20:00"), s.hours.take(8).map { it.time })
        assertEquals(24, s.hours.size)
        assertEquals("12:00", s.hours.last().time)
        assertEquals(14, s.days.size)
        assertEquals("Azi", s.days[0].name)
        assertEquals("Mai mult înnorat", s.days[4].label)
        assertNull(s.status)
        assertFalse(s.isPlaceholder)
    }

    @Test fun hourlyIconsSwitchToNightAfterSunset() {
        val s = MockWeather.reference
        assertEquals(WeatherIcon.PartlyDay, s.hours[0].icon) // 13:00
        assertEquals(WeatherIcon.PartlyNight, s.hours[7].icon) // 20:00, after sunset
    }

    @Test fun demoWeatherOverridesCurrentOnly() {
        val s = UiStateBuilder.build(forecast, "X", RoTexts, dataNow = noon, weatherCodeOverride = 73)
        assertEquals(WeatherCategory.Snow, s.category)
        assertEquals("Ninsoare", s.current.condition)
        assertEquals(OrbStyleKey.Snow, s.orbStyle)
        assertEquals("Parțial înnorat", s.days[0].label) // the forecast stays the real one
    }

    @Test fun nightSceneFromSceneTime() {
        val s = UiStateBuilder.build(forecast, "X", RoTexts, dataNow = noon, sceneNow = MockWeather.date.atTime(22, 0))
        assertEquals(DayPhase.Night, s.phase)
        assertNull(s.rays)
        assertEquals("Mai mult senin", s.current.condition)
    }

    /** The same screen, in English. */
    @Test fun englishScreen() {
        val s = UiStateBuilder.build(forecast, "Bucharest", EnTexts, dataNow = noon)
        assertEquals("Partly cloudy", s.current.condition)
        assertEquals("NW", s.current.windDirection)
        assertEquals("north-west", s.current.windDirectionName)
        assertEquals("Light rain from 17:00", s.summary)
        assertEquals("Today", s.days[0].name)
        assertEquals("Tomorrow", s.days[1].name)
        assertEquals("Fri", s.days[2].name)
        assertEquals("Showers", s.days[1].label)
        assertEquals("Rain from tomorrow to Saturday. Light snow on Thursday, December 3.", s.daysSummary)
    }

    @Test fun statusIsPassedThrough() {
        val s = UiStateBuilder.build(forecast, "X", RoTexts, dataNow = noon, status = "Actualizat acum 2 ore")
        assertEquals("Actualizat acum 2 ore", s.status)
    }

    @Test fun placeholderKeepsRealSkyButSkeletonNumbers() {
        val sun = SunCalc.sunTimes(MockWeather.date, MockWeather.LAT, MockWeather.LON)
        val s = UiStateBuilder.placeholder("Popești-Leordeni", sun, MockWeather.zone, noon, "Se încarcă vremea…", RoTexts)
        assertTrue(s.isPlaceholder)
        assertEquals(DayPhase.Day, s.phase)
        assertEquals(9, s.rays!!.count)
        assertEquals("–°", s.current.temperature)
        assertEquals("Se încarcă vremea…", s.summary)
        assertEquals(24, s.hours.size)
        assertEquals(14, s.days.size)
    }
}
