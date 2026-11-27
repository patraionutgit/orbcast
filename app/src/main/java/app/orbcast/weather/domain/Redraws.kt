package app.orbcast.weather.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Când trebuie redesenat widget-ul fără rețea (secțiunea 21.3): razele se schimbă
 * la fiecare oră întreagă, iar cerul la granițele momentelor zilei (aceleași praguri
 * ca în [DayPhase]: răsărit −40/+60 min, apus −60/+40 min).
 */
object Redraws {

    private val Before = Duration.ofMinutes(40)
    private val After = Duration.ofMinutes(60)

    /** Granițele momentelor zilei pentru o zi. */
    fun phaseBoundaries(sun: SunTimes): List<Instant> = listOf(
        sun.sunrise - Before,
        sun.sunrise + After,
        sun.sunset - After,
        sun.sunset + Before,
    )

    /** Următorul moment după [now] la care se schimbă ceva pe widget. */
    fun next(now: Instant, zone: ZoneId, sunFor: (LocalDate) -> SunTimes): Instant {
        val local = now.atZone(zone)
        val nextHour = local.truncatedTo(ChronoUnit.HOURS).plusHours(1).toInstant()
        val today = local.toLocalDate()
        val nextBoundary = listOf(today, today.plusDays(1))
            .flatMap { phaseBoundaries(sunFor(it)) }
            .filter { it > now }
            .minOrNull()
        return if (nextBoundary != null && nextBoundary < nextHour) nextBoundary else nextHour
    }
}
