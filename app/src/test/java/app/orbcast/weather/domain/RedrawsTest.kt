package app.orbcast.weather.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class RedrawsTest {

    // 25 November: sunrise 07:23, sunset 16:41 → boundaries 06:43, 08:23, 15:41, 17:21.
    private fun next(hhmm: String) = Format.clock(Redraws.next(at(NOV_25, hhmm), BUCHAREST) { SUN_NOV_25 }, BUCHAREST)

    @Test fun noonGoesToNextFullHour() = assertEquals("13:00", next("12:00"))
    @Test fun midHourGoesToNextFullHour() = assertEquals("14:00", next("13:25"))
    @Test fun duskBoundaryBeforeNextHour() = assertEquals("15:41", next("15:30"))
    @Test fun nightBoundaryBeforeNextHour() = assertEquals("17:21", next("17:10"))
    @Test fun dawnStartBeforeNextHour() = assertEquals("06:43", next("06:20"))
    @Test fun dawnEndBeforeNextHour() = assertEquals("08:23", next("08:05"))
    @Test fun lateEveningGoesToNextHour() = assertEquals("23:00", next("22:00"))

    @Test fun boundariesMatchDayPhase() {
        val b = Redraws.phaseBoundaries(SUN_NOV_25).map { Format.clock(it, BUCHAREST) }
        assertEquals(listOf("06:43", "08:23", "15:41", "17:21"), b)
    }
}
