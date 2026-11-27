package app.orbcast.weather.domain

import java.time.LocalDate
import java.time.LocalDateTime

/** One forecast hour (the location's local time). */
data class HourPoint(
    val time: LocalDateTime,
    val weatherCode: Int,
    val precipitationProbability: Int,
)

/** One forecast day. */
data class DayPoint(
    val date: LocalDate,
    val weatherCode: Int,
    val precipitationProbability: Int,
)

/** The summary line (section 11) and the 14-day summary (section 13). */
object Summaries {

    /** Threshold from which an hour/day "has" precipitation. */
    const val PRECIPITATION_THRESHOLD = 50

    /** How many hours ahead the summary line looks (also past midnight, as in the mock-up). */
    const val NOWCAST_HOURS = 12

    /**
     * The first [count] hours strictly after [now], starting with the next full hour
     * (at 12:00 → 13:00…; at 13:40 → 14:00…).
     */
    fun nextHours(now: LocalDateTime, hours: List<HourPoint>, count: Int = 8): List<HourPoint> =
        hours.filter { it.time > now }.sortedBy { it.time }.take(count)

    /**
     * Looks at the next [NOWCAST_HOURS] hours:
     * - first hour with precipitation ≥ 50% → "Light rain from 17:00"
     *   (the condition comes from that hour's WMO code: "Snow…", "Showers…");
     * - otherwise "No precipitation in the next 12 hours".
     */
    fun nowcast(now: LocalDateTime, hours: List<HourPoint>, texts: Texts): String {
        val horizon = hours.filter { it.time > now }.sortedBy { it.time }.take(NOWCAST_HOURS)
        val first = horizon.firstOrNull { it.precipitationProbability >= PRECIPITATION_THRESHOLD }
        if (first != null) return texts.precipitationFrom(precipitationLabel(first.weatherCode, texts), first.time.hour)
        return if (horizon.isEmpty()) texts.noHourlyData else texts.noPrecipitationHours(horizon.size)
    }

    /**
     * The next event in the widgets (section 21.5): same text as the summary line
     * ([nowcast]), plus the short form for 2×2 ("Rain from 17:00"). If no precipitation
     * is coming: "No precipitation today".
     */
    fun nextEvent(now: LocalDateTime, hours: List<HourPoint>, texts: Texts): NextEvent {
        val horizon = hours.filter { it.time > now }.sortedBy { it.time }.take(NOWCAST_HOURS)
        val first = horizon.firstOrNull { it.precipitationProbability >= PRECIPITATION_THRESHOLD }
            ?: return NextEvent(texts.noPrecipitationToday, texts.noPrecipitationToday, null)
        val category = WeatherCodes.condition(first.weatherCode).category
        val shortLabel = when (category) {
            WeatherCategory.Snow -> texts.snowShort
            WeatherCategory.Rain -> texts.rainShort
            else -> texts.precipitationGeneric
        }
        return NextEvent(
            text = texts.precipitationFrom(precipitationLabel(first.weatherCode, texts), first.time.hour),
            short = texts.precipitationFromShort(shortLabel, first.time.hour),
            category = category,
        )
    }

    /**
     * Groups the first consecutive rainy days and mentions the first day with
     * snow, e.g.: "Rain from tomorrow to Saturday. Light snow on Thursday, December 3."
     */
    fun fortnight(today: LocalDate, days: List<DayPoint>, texts: Texts): String {
        val sorted = days.sortedBy { it.date }
        fun category(d: DayPoint) = WeatherCodes.condition(d.weatherCode).category
        fun wet(d: DayPoint) = d.precipitationProbability >= PRECIPITATION_THRESHOLD

        // (date, sentence): at the end, in chronological order ("Snow today. Rain tomorrow.").
        val sentences = mutableListOf<Pair<LocalDate, String>>()

        val rainStart = sorted.indexOfFirst { wet(it) && category(it) == WeatherCategory.Rain }
        if (rainStart >= 0) {
            var rainEnd = rainStart
            while (rainEnd + 1 < sorted.size &&
                sorted[rainEnd + 1].date == sorted[rainEnd].date.plusDays(1) &&
                wet(sorted[rainEnd + 1]) && category(sorted[rainEnd + 1]) == WeatherCategory.Rain
            ) rainEnd++
            val from = DayRef.of(sorted[rainStart].date, today)
            sentences += sorted[rainStart].date to if (rainEnd == rainStart) {
                texts.rainOn(from)
            } else {
                texts.rainFromTo(from, DayRef.of(sorted[rainEnd].date, today))
            }
        }

        val snow = sorted.firstOrNull { wet(it) && category(it) == WeatherCategory.Snow }
        if (snow != null) {
            val label = texts.condition(WeatherCodes.condition(snow.weatherCode).kind)
            sentences += snow.date to texts.snowOn(label, DayRef.of(snow.date, today, alwaysWithDate = true))
        }

        return if (sentences.isEmpty()) {
            texts.noPrecipitationDays(sorted.size)
        } else {
            sentences.sortedBy { it.first }.joinToString(" ") { it.second }
        }
    }

    private fun precipitationLabel(code: Int, texts: Texts): String {
        val condition = WeatherCodes.condition(code)
        return if (condition.category.isPrecipitation) texts.condition(condition.kind) else texts.precipitationGeneric
    }
}

/** The next event: full text, short form and precipitation type (null = none). */
data class NextEvent(val text: String, val short: String, val category: WeatherCategory?)
