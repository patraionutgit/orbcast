package app.orbcast.weather.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class SummariesTest {

    private val noon: LocalDateTime = NOV_25.atTime(12, 0)

    private fun hours(start: LocalDateTime, vararg pairs: Pair<Int, Int>) =
        pairs.mapIndexed { i, (code, prob) -> HourPoint(start.plusHours(i.toLong()), code, prob) }

    /** The hours from the image, 13:00–20:00. */
    private val mockHours = hours(
        NOV_25.atTime(13, 0),
        2 to 0, 2 to 5, 3 to 15, 3 to 35, 61 to 60, 61 to 70, 3 to 30, 2 to 10,
    )

    @Test fun nextHoursStartAtNextFullHour() {
        val all = hours(NOV_25.atTime(10, 0), *Array(14) { 3 to 0 })
        assertEquals(NOV_25.atTime(13, 0), Summaries.nextHours(noon, all).first().time)
        assertEquals(8, Summaries.nextHours(noon, all).size)
        assertEquals(NOV_25.atTime(14, 0), Summaries.nextHours(NOV_25.atTime(13, 40), all).first().time)
    }

    @Test fun rainFromFivePm() {
        assertEquals("Ploaie ușoară de la ora 17:00", Summaries.nowcast(noon, mockHours, RoTexts))
        assertEquals("Light rain from 17:00", Summaries.nowcast(noon, mockHours, EnTexts))
    }

    /** The widgets (section 21.5): the same text as the summary line, plus the short form for 2×2. */
    @Test fun widgetNextEvent() {
        val e = Summaries.nextEvent(noon, mockHours, RoTexts)
        assertEquals(Summaries.nowcast(noon, mockHours, RoTexts), e.text)
        assertEquals("Ploaie de la 17:00", e.short)
        assertEquals(WeatherCategory.Rain, e.category)
        assertEquals("Rain from 17:00", Summaries.nextEvent(noon, mockHours, EnTexts).short)

        val snow = Summaries.nextEvent(noon, hours(NOV_25.atTime(13, 0), 3 to 10, 71 to 55), RoTexts)
        assertEquals("Ninsoare de la 14:00", snow.short)
        assertEquals(WeatherCategory.Snow, snow.category)

        val dry = Summaries.nextEvent(noon, hours(NOV_25.atTime(13, 0), 3 to 10, 3 to 20), RoTexts)
        assertEquals("Fără precipitații azi", dry.text)
        assertEquals("Fără precipitații azi", dry.short)
        assertEquals(null, dry.category)
    }

    @Test fun snowUsesSnowLabel() {
        val h = hours(NOV_25.atTime(13, 0), 3 to 10, 71 to 55, 73 to 80)
        assertEquals("Ninsoare slabă de la ora 14:00", Summaries.nowcast(noon, h, RoTexts))
        assertEquals("Light snow from 14:00", Summaries.nowcast(noon, h, EnTexts))
    }

    @Test fun highProbabilityWithoutPrecipitationCode() {
        val h = hours(NOV_25.atTime(13, 0), 3 to 10, 3 to 60)
        assertEquals("Precipitații de la ora 14:00", Summaries.nowcast(noon, h, RoTexts))
    }

    @Test fun dryNextTwelveHours() {
        val h = hours(NOV_25.atTime(13, 0), *Array(24) { 2 to 20 })
        assertEquals("Fără precipitații în următoarele 12 ore", Summaries.nowcast(noon, h, RoTexts))
        assertEquals("No precipitation in the next 12 hours", Summaries.nowcast(noon, h, EnTexts))
    }

    @Test fun rainBeyondTwelveHoursIsIgnored() {
        val h = hours(NOV_25.atTime(13, 0), *Array(12) { 2 to 20 }, 61 to 90)
        assertEquals("Fără precipitații în următoarele 12 ore", Summaries.nowcast(noon, h, RoTexts))
    }

    /** Image 01: in the evening, rain after midnight shows up in the summary. */
    @Test fun lateEveningLooksPastMidnight() {
        val h = hours(NOV_25.atTime(21, 0), 2 to 0, 2 to 5, 3 to 15, 3 to 35, 61 to 60)
        assertEquals("Ploaie ușoară de la ora 01:00", Summaries.nowcast(NOV_25.atTime(20, 10), h, RoTexts))
    }

    @Test fun singleHourLeftUsesSingular() {
        val h = hours(NOV_25.atTime(13, 0), 2 to 0)
        assertEquals("Fără precipitații în următoarea oră", Summaries.nowcast(noon, h, RoTexts))
        assertEquals("No precipitation in the next hour", Summaries.nowcast(noon, h, EnTexts))
    }

    @Test fun noHoursAtAll() = assertEquals("Fără date pentru orele următoare", Summaries.nowcast(noon, emptyList(), RoTexts))

    /** The days from the image, 25/11–08/12. */
    private val mockDays = listOf(
        2 to 10, 80 to 55, 80 to 61, 63 to 91, 3 to 15, 0 to 0, 1 to 0,
        2 to 10, 71 to 65, 3 to 25, 2 to 10, 0 to 0, 61 to 60, 3 to 30,
    ).mapIndexed { i, (code, prob) -> DayPoint(NOV_25.plusDays(i.toLong()), code, prob) }

    @Test fun fortnightGroupsRainAndMentionsSnow() {
        assertEquals(
            "Ploaie de mâine până sâmbătă. Ninsoare slabă joi, 3 decembrie.",
            Summaries.fortnight(NOV_25, mockDays, RoTexts),
        )
        assertEquals(
            "Rain from tomorrow to Saturday. Light snow on Thursday, December 3.",
            Summaries.fortnight(NOV_25, mockDays, EnTexts),
        )
    }

    @Test fun singleRainDay() {
        val days = listOf(0 to 0, 0 to 0, 63 to 80, 0 to 0)
            .mapIndexed { i, (c, p) -> DayPoint(NOV_25.plusDays(i.toLong()), c, p) }
        assertEquals("Ploaie vineri.", Summaries.fortnight(NOV_25, days, RoTexts))
        assertEquals("Rain on Friday.", Summaries.fortnight(NOV_25, days, EnTexts))
    }

    /** Today's snow comes before tomorrow's rain (chronological order). */
    @Test fun sentencesInDateOrder() {
        val days = listOf(73 to 99, 63 to 80, 0 to 0)
            .mapIndexed { i, (c, p) -> DayPoint(NOV_25.plusDays(i.toLong()), c, p) }
        assertEquals("Ninsoare azi. Ploaie mâine.", Summaries.fortnight(NOV_25, days, RoTexts))
        assertEquals("Snow today. Rain tomorrow.", Summaries.fortnight(NOV_25, days, EnTexts))
    }

    @Test fun dryFortnight() {
        val days = List(14) { DayPoint(NOV_25.plusDays(it.toLong()), 1, 10) }
        assertEquals("Fără precipitații în următoarele 14 zile.", Summaries.fortnight(NOV_25, days, RoTexts))
        assertEquals("No precipitation in the next 14 days.", Summaries.fortnight(NOV_25, days, EnTexts))
    }
}
