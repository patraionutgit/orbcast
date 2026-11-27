package app.orbcast.weather.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DayPhaseTest {

    private fun phase(hhmm: String) = DayPhase.at(at(NOV_25, hhmm), SUN_NOV_25.sunrise, SUN_NOV_25.sunset)

    // Răsărit 07:23 → fereastra 06:43–08:23; apus 16:41 → fereastra 15:41–17:21.
    @Test fun earlyMorningIsNight() = assertEquals(DayPhase.Night, phase("06:42"))
    @Test fun fortyMinutesBeforeSunriseIsDawn() = assertEquals(DayPhase.Dawn, phase("06:43"))
    @Test fun tenMinutesAfterSunriseIsDawn() = assertEquals(DayPhase.Dawn, phase("07:33"))
    @Test fun hourAfterSunriseIsDawn() = assertEquals(DayPhase.Dawn, phase("08:23"))
    @Test fun afterDawnIsDay() = assertEquals(DayPhase.Day, phase("08:24"))
    @Test fun noonIsDay() = assertEquals(DayPhase.Day, phase("12:00"))
    @Test fun beforeDuskIsDay() = assertEquals(DayPhase.Day, phase("15:40"))
    @Test fun hourBeforeSunsetIsDusk() = assertEquals(DayPhase.Dusk, phase("15:41"))
    @Test fun tenMinutesBeforeSunsetIsDusk() = assertEquals(DayPhase.Dusk, phase("16:31"))
    @Test fun fortyMinutesAfterSunsetIsDusk() = assertEquals(DayPhase.Dusk, phase("17:21"))
    @Test fun eveningIsNight() = assertEquals(DayPhase.Night, phase("17:22"))
    @Test fun tenPmIsNight() = assertEquals(DayPhase.Night, phase("22:00"))

    @Test fun warmOnlyAtDawnAndDusk() {
        assertTrue(DayPhase.Dawn.isWarm)
        assertTrue(DayPhase.Dusk.isWarm)
        assertFalse(DayPhase.Day.isWarm)
        assertFalse(DayPhase.Night.isWarm)
    }

    @Test fun hourlyIconsSwitchToNightAfterSunset() {
        assertFalse(isNightAt(at(NOV_25, "16:00"), SUN_NOV_25))
        assertTrue(isNightAt(at(NOV_25, "17:00"), SUN_NOV_25))
        assertTrue(isNightAt(at(NOV_25, "07:00"), SUN_NOV_25))
    }
}
