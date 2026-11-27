package app.orbcast.weather.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import java.time.DayOfWeek
import java.time.Duration
import java.util.Locale

class TextsTest {

    @Test fun languageFromLocale() {
        assertSame(RoTexts, Texts.forLocale(Locale.forLanguageTag("ro-RO")))
        assertSame(RoTexts, Texts.forLocale(Locale.forLanguageTag("ro-MD")))
        assertSame(EnTexts, Texts.forLocale(Locale.forLanguageTag("en-GB")))
        // Any other language: English.
        assertSame(EnTexts, Texts.forLocale(Locale.forLanguageTag("de-DE")))
    }

    @Test fun neutralFormats() {
        assertEquals("9 h 18 min", Format.daylight(SUN_NOV_25.daylight))
        assertEquals("12 h 05 min", Format.daylight(Duration.ofMinutes(12 * 60 + 5)))
        assertEquals("10 h 00 min", Format.daylight(Duration.ofSeconds(9 * 3600 + 59 * 60 + 50)))
        assertEquals("6°", Format.temperature(6.4))
        assertEquals("7°", Format.temperature(6.5))
        assertEquals("0°", Format.temperature(-0.3))
        assertEquals("-1°", Format.temperature(-1.2))
        assertEquals("07:23", Format.clock(SUN_NOV_25.sunrise, BUCHAREST))
    }

    @Test fun windSectors() {
        assertEquals(0, Format.windSector(0.0))
        assertEquals(0, Format.windSector(359.0))
        assertEquals(1, Format.windSector(45.0))
        assertEquals(2, Format.windSector(100.0))
        assertEquals(7, Format.windSector(315.0))
        assertEquals(7, Format.windSector(-45.0))
        assertEquals("NV", RoTexts.windShort(7))
        assertEquals("SV", RoTexts.windShort(5))
        assertEquals("V", RoTexts.windShort(6))
        assertEquals("nord-vest", RoTexts.windName(7))
        assertEquals("NW", EnTexts.windShort(7))
        assertEquals("W", EnTexts.windShort(6))
        assertEquals("north-west", EnTexts.windName(7))
    }

    @Test fun romanianDiacriticsUseCommaBelow() {
        assertEquals("Popești-Leordeni", Format.fixRomanianDiacritics("Popeşti-Leordeni"))
        assertEquals("Timișoara, Țăndărei", Format.fixRomanianDiacritics("Timişoara, Ţăndărei"))
    }

    @Test fun agoRomanian() {
        assertEquals("acum câteva secunde", RoTexts.ago(Duration.ofSeconds(20)))
        assertEquals("acum 5 min", RoTexts.ago(Duration.ofMinutes(5)))
        assertEquals("acum 1 oră", RoTexts.ago(Duration.ofMinutes(75)))
        assertEquals("acum 3 ore", RoTexts.ago(Duration.ofHours(3)))
        assertEquals("acum 21 de ore", RoTexts.ago(Duration.ofHours(21)))
        assertEquals("acum 1 zi", RoTexts.ago(Duration.ofHours(30)))
        assertEquals("acum 4 zile", RoTexts.ago(Duration.ofDays(4)))
        assertEquals("acum câteva secunde", RoTexts.ago(Duration.ofMinutes(-3)))
        assertEquals("Fără conexiune · actualizat acum 5 min", RoTexts.offlineUpdated(RoTexts.ago(Duration.ofMinutes(5))))
    }

    @Test fun agoEnglish() {
        assertEquals("a few seconds ago", EnTexts.ago(Duration.ofSeconds(20)))
        assertEquals("5 min ago", EnTexts.ago(Duration.ofMinutes(5)))
        assertEquals("1 hour ago", EnTexts.ago(Duration.ofMinutes(75)))
        assertEquals("21 hours ago", EnTexts.ago(Duration.ofHours(21)))
        assertEquals("4 days ago", EnTexts.ago(Duration.ofDays(4)))
        assertEquals("Updated 2 hours ago", EnTexts.updated(EnTexts.ago(Duration.ofHours(2))))
    }

    @Test fun calendar() {
        assertEquals("25/11", RoTexts.shortDate(NOV_25))
        assertEquals("3 decembrie", RoTexts.longDate(NOV_25.plusDays(8)))
        assertEquals("December 3", EnTexts.longDate(NOV_25.plusDays(8)))
        assertEquals("Vin", RoTexts.weekdayShort(DayOfWeek.FRIDAY))
        assertEquals("Sâm", RoTexts.weekdayShort(DayOfWeek.SATURDAY))
        assertEquals("Fri", EnTexts.weekdayShort(DayOfWeek.FRIDAY))
    }

    @Test fun dayReferences() {
        assertEquals(DayRef.Today, DayRef.of(NOV_25, NOV_25))
        assertEquals(DayRef.Tomorrow, DayRef.of(NOV_25.plusDays(1), NOV_25))
        assertEquals(DayRef.Weekday(NOV_25.plusDays(2)), DayRef.of(NOV_25.plusDays(2), NOV_25))
        assertEquals(DayRef.Dated(NOV_25.plusDays(8)), DayRef.of(NOV_25.plusDays(8), NOV_25))
        assertEquals(DayRef.Dated(NOV_25.plusDays(3)), DayRef.of(NOV_25.plusDays(3), NOV_25, alwaysWithDate = true))
    }

    @Test fun headerAndOrb() {
        assertEquals("Răsărit 07:23 · Apus 16:41 · 9 h 18 min de soare", RoTexts.sunLine("07:23", "16:41", "9 h 18 min"))
        assertEquals("Sunrise 07:23 · Sunset 16:41 · 9 h 18 min of daylight", EnTexts.sunLine("07:23", "16:41", "9 h 18 min"))
        assertEquals("Se simte ca 4°", RoTexts.feelsLike("4°"))
        assertEquals("Feels like 4°", EnTexts.feelsLike("4°"))
    }

    @Test fun everyConditionHasBothLanguages() {
        ConditionKind.entries.forEach {
            assert(RoTexts.condition(it).isNotBlank())
            assert(EnTexts.condition(it).isNotBlank())
        }
        assertEquals("Sunny", EnTexts.dailyCondition(ConditionKind.Clear))
        assertEquals("Însorit", RoTexts.dailyCondition(ConditionKind.Clear))
    }
}
