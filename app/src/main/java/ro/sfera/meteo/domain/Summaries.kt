package ro.sfera.meteo.domain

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

    /**
     * Primele [count] ore strict după [now], începând cu ora următoare întreagă
     * (la 12:00 → 13:00…; la 13:40 → 14:00…).
     */
    fun nextHours(now: LocalDateTime, hours: List<HourPoint>, count: Int = 8): List<HourPoint> =
        hours.filter { it.time > now }.sortedBy { it.time }.take(count)

    /** Câte ore înainte se uită rândul-rezumat (trece și peste miezul nopții, ca în mock-up). */
    const val NOWCAST_HOURS = 12

    /**
     * Se uită la următoarele [NOWCAST_HOURS] ore:
     * - prima oră cu precipitații ≥ 50% → „Ploaie ușoară de la ora 17:00”
     *   (textul vine din codul WMO al acelei ore: „Ninsoare…”, „Averse…”);
     * - altfel „Fără precipitații în următoarele 12 ore”.
     */
    fun nowcast(now: LocalDateTime, hours: List<HourPoint>): String {
        val horizon = hours.filter { it.time > now }.sortedBy { it.time }.take(NOWCAST_HOURS)

        val first = horizon.firstOrNull { it.precipitationProbability >= PRECIPITATION_THRESHOLD }
        if (first != null) {
            return "${precipitationLabel(first.weatherCode)} de la ora %02d:00".format(first.time.hour)
        }
        return when (val n = horizon.size) {
            0 -> "Fără date pentru orele următoare"
            1 -> "Fără precipitații în următoarea oră"
            in 2..19 -> "Fără precipitații în următoarele $n ore"
            else -> "Fără precipitații în următoarele $n de ore"
        }
    }

    /**
     * Grupează primele zile consecutive cu ploaie și menționează prima zi cu
     * ninsoare, ex.: „Ploaie de mâine până sâmbătă. Ninsoare slabă joi, 3 decembrie.”
     */
    fun fortnight(today: LocalDate, days: List<DayPoint>): String {
        val sorted = days.sortedBy { it.date }
        fun category(d: DayPoint) = WeatherCodes.condition(d.weatherCode).category
        fun wet(d: DayPoint) = d.precipitationProbability >= PRECIPITATION_THRESHOLD

        val sentences = mutableListOf<String>()

        val rainStart = sorted.indexOfFirst { wet(it) && category(it) == WeatherCategory.Rain }
        if (rainStart >= 0) {
            var rainEnd = rainStart
            while (rainEnd + 1 < sorted.size &&
                sorted[rainEnd + 1].date == sorted[rainEnd].date.plusDays(1) &&
                wet(sorted[rainEnd + 1]) && category(sorted[rainEnd + 1]) == WeatherCategory.Rain
            ) rainEnd++
            val from = RoFormat.dayReference(sorted[rainStart].date, today)
            sentences += if (rainEnd == rainStart) {
                "Ploaie $from."
            } else {
                "Ploaie de $from până ${RoFormat.dayReference(sorted[rainEnd].date, today)}."
            }
        }

        val snow = sorted.firstOrNull { wet(it) && category(it) == WeatherCategory.Snow }
        if (snow != null) {
            val label = WeatherCodes.condition(snow.weatherCode).label
            sentences += "$label ${RoFormat.dayReference(snow.date, today, alwaysWithDate = true)}."
        }

        return if (sentences.isEmpty()) {
            "Fără precipitații în următoarele ${sorted.size} zile."
        } else {
            sentences.joinToString(" ")
        }
    }

    private fun precipitationLabel(code: Int): String {
        val condition = WeatherCodes.condition(code)
        return if (condition.category.isPrecipitation) condition.label else "Precipitații"
    }
}
