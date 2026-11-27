package app.orbcast.weather.domain

import java.time.LocalDate
import java.time.LocalDateTime

/** O oră din prognoză (ora locală a locației). */
data class HourPoint(
    val time: LocalDateTime,
    val weatherCode: Int,
    val precipitationProbability: Int,
)

/** O zi din prognoză. */
data class DayPoint(
    val date: LocalDate,
    val weatherCode: Int,
    val precipitationProbability: Int,
)

/** Rândul-rezumat (secțiunea 11) și rezumatul pe 14 zile (secțiunea 13). */
object Summaries {

    /** Pragul de la care o oră/zi „are” precipitații. */
    const val PRECIPITATION_THRESHOLD = 50

    /** Câte ore înainte se uită rândul-rezumat (trece și peste miezul nopții, ca în mock-up). */
    const val NOWCAST_HOURS = 12

    /**
     * Primele [count] ore strict după [now], începând cu ora următoare întreagă
     * (la 12:00 → 13:00…; la 13:40 → 14:00…).
     */
    fun nextHours(now: LocalDateTime, hours: List<HourPoint>, count: Int = 8): List<HourPoint> =
        hours.filter { it.time > now }.sortedBy { it.time }.take(count)

    /**
     * Se uită la următoarele [NOWCAST_HOURS] ore:
     * - prima oră cu precipitații ≥ 50% → „Ploaie ușoară de la ora 17:00”
     *   (starea vine din codul WMO al acelei ore: „Ninsoare…”, „Averse…”);
     * - altfel „Fără precipitații în următoarele 12 ore”.
     */
    fun nowcast(now: LocalDateTime, hours: List<HourPoint>, texts: Texts): String {
        val horizon = hours.filter { it.time > now }.sortedBy { it.time }.take(NOWCAST_HOURS)
        val first = horizon.firstOrNull { it.precipitationProbability >= PRECIPITATION_THRESHOLD }
        if (first != null) return texts.precipitationFrom(precipitationLabel(first.weatherCode, texts), first.time.hour)
        return if (horizon.isEmpty()) texts.noHourlyData else texts.noPrecipitationHours(horizon.size)
    }

    /**
     * Evenimentul următor din widget-uri (secțiunea 21.5): același text ca rândul-rezumat
     * ([nowcast]), plus forma scurtă pentru 2×2 („Ploaie de la 17:00”). Dacă nu urmează
     * precipitații: „Fără precipitații azi”.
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
     * Grupează primele zile consecutive cu ploaie și menționează prima zi cu
     * ninsoare, ex.: „Ploaie de mâine până sâmbătă. Ninsoare slabă joi, 3 decembrie.”
     */
    fun fortnight(today: LocalDate, days: List<DayPoint>, texts: Texts): String {
        val sorted = days.sortedBy { it.date }
        fun category(d: DayPoint) = WeatherCodes.condition(d.weatherCode).category
        fun wet(d: DayPoint) = d.precipitationProbability >= PRECIPITATION_THRESHOLD

        // (data, propoziție): la final, în ordine cronologică („Ninsoare azi. Ploaie mâine.”).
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

/** Evenimentul următor: textul complet, forma scurtă și tipul precipitației (null = nimic). */
data class NextEvent(val text: String, val short: String, val category: WeatherCategory?)
