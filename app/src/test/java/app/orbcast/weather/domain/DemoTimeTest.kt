package app.orbcast.weather.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime
import java.time.MonthDay

class DemoTimeTest {

    private val realNow = NOV_25.atTime(20, 10, 37)

    private fun resolve(s: DemoSettings) =
        DemoTime.resolve(s, realNow, BUCHAREST) { SunCalc.sunTimes(it, LAT, LON) }

    @Test fun autoUsesRealTimeTruncatedToMinute() =
        assertEquals(NOV_25.atTime(20, 10), resolve(DemoSettings()))

    @Test fun fixedTimeWins() = assertEquals(
        NOV_25.atTime(12, 0),
        resolve(DemoSettings(fixedTime = LocalTime.NOON, moment = DemoMoment.Night)),
    )

    /** Imaginea 05-Rasarit: 10 min după răsărit (07:23 → 07:33). */
    @Test fun dawnIsTenMinutesAfterSunrise() =
        assertEquals(NOV_25.atTime(7, 33), resolve(DemoSettings(moment = DemoMoment.Dawn)))

    /** Imaginea 04-Apus: 10 min înainte de apus (16:41 → 16:31). */
    @Test fun duskIsTenMinutesBeforeSunset() =
        assertEquals(NOV_25.atTime(16, 31), resolve(DemoSettings(moment = DemoMoment.Dusk)))

    @Test fun dayAndNightPresets() {
        assertEquals(NOV_25.atTime(12, 0), resolve(DemoSettings(moment = DemoMoment.Day)))
        assertEquals(NOV_25.atTime(22, 0), resolve(DemoSettings(moment = DemoMoment.Night)))
    }

    @Test fun forcedDateKeepsRealTime() = assertEquals(
        NOV_25.withMonth(6).withDayOfMonth(21).atTime(20, 10),
        resolve(DemoSettings(date = MonthDay.of(6, 21))),
    )

    @Test fun activeOnlyWhenSomethingIsForced() {
        assertFalse(DemoSettings().isActive)
        assertTrue(DemoSettings(weatherCode = 61).isActive)
    }

    @Test fun starsAreDeterministic() {
        val a = Stars.generate()
        assertEquals(90, a.size)
        assertEquals(a, Stars.generate())
        assertTrue(a.all { it.x in 0f..1f && it.y in 0f..1f && it.alpha in 0.35f..0.95f })
        assertTrue(a.count { it.sizeDp == 2.5f } in 5..25)
    }
}
