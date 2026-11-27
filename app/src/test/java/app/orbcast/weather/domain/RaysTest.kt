package app.orbcast.weather.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate

class RaysTest {

    private fun count(date: LocalDate) = Rays.count(SunCalc.sunTimes(date, LAT, LON).daylight)

    @Test fun nineRaysOnDec21() = assertEquals(9, count(LocalDate.of(2026, 12, 21)))
    @Test fun nineRaysOnNov25() = assertEquals(9, count(NOV_25))
    @Test fun twelveRaysOnMar21() = assertEquals(12, count(LocalDate.of(2026, 3, 21)))
    @Test fun thirteenRaysOnSep15() = assertEquals(13, count(LocalDate.of(2026, 9, 15)))
    @Test fun sixteenRaysOnJun21() = assertEquals(16, count(LocalDate.of(2026, 6, 21)))

    @Test fun atLeastFourRays() = assertEquals(4, Rays.count(Duration.ofHours(1)))
    @Test fun atMost24Rays() = assertEquals(24, Rays.count(Duration.ofHours(24)))

    private fun stateAt(hhmm: String): RayState {
        val now = at(NOV_25, hhmm)
        val phase = DayPhase.at(now, SUN_NOV_25.sunrise, SUN_NOV_25.sunset)
        val state = Rays.state(now, SUN_NOV_25, phase)
        assertNotNull("la $hhmm trebuie să existe raze", state)
        return state!!
    }

    @Test
    fun tenAmHasTwoLitAndThirdPartial() {
        val s = stateAt("10:00")
        assertEquals(9, s.count)
        assertEquals(2, s.litCount)
        assertTrue(s.fills[2] > 0f && s.fills[2] < 1f)
        assertEquals(0f, s.fills[3])
    }

    @Test
    fun noonHasFourLitAndFifthAboutHalf() {
        val s = stateAt("12:00")
        assertEquals(4, s.litCount)
        assertEquals(0.47f, s.fills[4], 0.05f)
        assertEquals(0f, s.fills[5])
        assertFalse(s.warm)
    }

    @Test
    fun at1630EightLitAndNinthAlmostFull() {
        val s = stateAt("16:30")
        assertEquals(8, s.litCount)
        assertTrue(s.fills[8] > 0.75f && s.fills[8] < 1f)
        assertTrue("16:30 e în fereastra de apus: nuanță caldă", s.warm)
    }

    @Test
    fun atSunsetAllLit() = assertEquals(9, stateAt("16:41").litCount)

    @Test
    fun justAfterSunriseAllDimFirstStarting() {
        val s = stateAt("07:33")
        assertEquals(0, s.litCount)
        assertTrue(s.fills[0] > 0f && s.fills[0] < 0.25f)
        assertTrue(s.fills.drop(1).all { it == 0f })
        assertTrue(s.warm)
    }

    @Test
    fun noRaysAtNight() {
        val now = at(NOV_25, "22:00")
        val phase = DayPhase.at(now, SUN_NOV_25.sunrise, SUN_NOV_25.sunset)
        assertNull(Rays.state(now, SUN_NOV_25, phase))
    }
}
