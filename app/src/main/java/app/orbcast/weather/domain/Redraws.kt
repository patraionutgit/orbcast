package app.orbcast.weather.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * When the widget must be redrawn without network (section 21.3): the rays change
 * every full hour, and the sky at the day-phase boundaries (same thresholds
 * as in [DayPhase]: sunrise −40/+60 min, sunset −60/+40 min).
 */
object Redraws {

    private val Before = Duration.ofMinutes(40)
    private val After = Duration.ofMinutes(60)

    /** Day-phase boundaries for one day. */
    fun phaseBoundaries(sun: SunTimes): List<Instant> = listOf(
        sun.sunrise - Before,
        sun.sunrise + After,
        sun.sunset - After,
        sun.sunset + Before,
    )

    /** The next moment after [now] at which something changes on the widget. */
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
