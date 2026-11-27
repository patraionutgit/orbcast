package app.orbcast.weather.domain

import java.time.Duration
import java.time.Instant
import kotlin.math.roundToInt

/** Razele soarelui: câte sunt și cât e umplută fiecare (0..1), de sus în sensul acelor de ceas. */
data class RayState(
    val fills: List<Float>,
    /** Nuanța caldă (#FFC48A) la răsărit/apus, altfel #FFE08A. */
    val warm: Boolean,
) {
    val count: Int get() = fills.size
    val litCount: Int get() = fills.count { it >= 1f }
}

/** Razele (secțiunea 8): una pentru fiecare oră de lumină, aprinse pe măsură ce trec orele. */
object Rays {
    const val MIN_COUNT = 4
    const val MAX_COUNT = 24

    /** round(ore de lumină), minim 4 (și maxim 24, pentru zile polare). */
    fun count(daylight: Duration): Int =
        (daylight.toMillis() / 3_600_000.0).roundToInt().coerceIn(MIN_COUNT, MAX_COUNT)

    /** Starea razelor la [now]; null noaptea, când razele dispar și sfera devine lună. */
    fun state(now: Instant, sun: SunTimes, phase: DayPhase): RayState? {
        if (phase.isNight) return null
        val count = count(sun.daylight)
        val total = sun.daylight.toMillis().toDouble()
        val elapsed = Duration.between(sun.sunrise, now).toMillis()
        val progress = if (total <= 0) 0.0 else (elapsed / total).coerceIn(0.0, 1.0) * count
        return RayState(
            fills = List(count) { i -> (progress - i).coerceIn(0.0, 1.0).toFloat() },
            warm = phase.isWarm,
        )
    }
}
