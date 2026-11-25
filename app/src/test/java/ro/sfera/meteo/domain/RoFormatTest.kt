package ro.sfera.meteo.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration

class RoFormatTest {

    @Test fun daylight() {
        assertEquals("9 h 18 min", RoFormat.daylight(SUN_NOV_25.daylight))
        assertEquals("12 h 05 min", RoFormat.daylight(Duration.ofMinutes(12 * 60 + 5)))
        assertEquals("10 h 00 min", RoFormat.daylight(Duration.ofSeconds(9 * 3600 + 59 * 60 + 50)))
    }

    @Test fun ago() {
        assertEquals("acum câteva secunde", RoFormat.ago(Duration.ofSeconds(20)))
        assertEquals("acum 5 min", RoFormat.ago(Duration.ofMinutes(5)))
        assertEquals("acum 1 oră", RoFormat.ago(Duration.ofMinutes(75)))
        assertEquals("acum 3 ore", RoFormat.ago(Duration.ofHours(3)))
        assertEquals("acum 21 de ore", RoFormat.ago(Duration.ofHours(21)))
        assertEquals("acum 1 zi", RoFormat.ago(Duration.ofHours(30)))
        assertEquals("acum 4 zile", RoFormat.ago(Duration.ofDays(4)))
        assertEquals("acum câteva secunde", RoFormat.ago(Duration.ofMinutes(-3)))
    }

    @Test fun windDirections() {
        assertEquals("N", RoFormat.windDirection(0.0))
        assertEquals("N", RoFormat.windDirection(359.0))
        assertEquals("NE", RoFormat.windDirection(45.0))
        assertEquals("E", RoFormat.windDirection(100.0))
        assertEquals("SV", RoFormat.windDirection(225.0))
        assertEquals("V", RoFormat.windDirection(270.0))
        assertEquals("NV", RoFormat.windDirection(315.0))
        assertEquals("NV", RoFormat.windDirection(-45.0))
        assertEquals("nord-vest", RoFormat.windDirectionName(315.0))
    }

    @Test fun temperatures() {
        assertEquals("6°", RoFormat.temperature(6.4))
        assertEquals("7°", RoFormat.temperature(6.5))
        assertEquals("0°", RoFormat.temperature(-0.3))
        assertEquals("-1°", RoFormat.temperature(-1.2))
    }

    @Test fun dates() {
        assertEquals("25/11", RoFormat.shortDate(NOV_25))
        assertEquals("3 decembrie", RoFormat.longDate(NOV_25.plusDays(8)))
        assertEquals("07:23", RoFormat.clock(SUN_NOV_25.sunrise, BUCHAREST))
    }

    @Test fun dayNames() {
        assertEquals("Azi", RoFormat.dayShortName(NOV_25, NOV_25))
        assertEquals("Mâine", RoFormat.dayShortName(NOV_25.plusDays(1), NOV_25))
        assertEquals("Vin", RoFormat.dayShortName(NOV_25.plusDays(2), NOV_25))
        assertEquals("Sâm", RoFormat.dayShortName(NOV_25.plusDays(3), NOV_25))
        assertEquals("vineri", RoFormat.dayReference(NOV_25.plusDays(2), NOV_25))
        assertEquals("joi, 3 decembrie", RoFormat.dayReference(NOV_25.plusDays(8), NOV_25))
    }
}
