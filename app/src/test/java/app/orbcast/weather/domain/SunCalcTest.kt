package app.orbcast.weather.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate

class SunCalcTest {

    private fun assertSun(date: LocalDate, rise: String, set: String) {
        val sun = SunCalc.sunTimes(date, LAT, LON)
        assertEquals("sunrise $date", rise, Format.clock(sun.sunrise, BUCHAREST))
        assertEquals("sunset $date", set, Format.clock(sun.sunset, BUCHAREST))
    }

    // The verified examples from section 8 (Popești-Leordeni).
    @Test fun dec21() = assertSun(LocalDate.of(2026, 12, 21), "07:47", "16:38")
    @Test fun nov25() = assertSun(NOV_25, "07:23", "16:41")
    @Test fun mar21() = assertSun(LocalDate.of(2026, 3, 21), "06:18", "18:27")
    @Test fun sep15() = assertSun(LocalDate.of(2026, 9, 15), "06:52", "19:28")
    @Test fun jun21() = assertSun(LocalDate.of(2026, 6, 21), "05:30", "21:02")

    @Test
    fun polarDayHas24HoursOfLight() {
        val sun = SunCalc.sunTimes(LocalDate.of(2026, 6, 21), 78.2, 15.6) // Svalbard
        assertEquals(Duration.ofHours(24).toMinutes(), sun.daylight.toMinutes())
    }

    @Test
    fun polarNightHasNoLight() {
        val sun = SunCalc.sunTimes(LocalDate.of(2026, 12, 21), 78.2, 15.6)
        assertTrue(sun.daylight.toMinutes() == 0L)
    }
}
