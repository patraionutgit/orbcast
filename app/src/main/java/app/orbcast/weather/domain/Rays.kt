package app.orbcast.weather.domain

import java.time.Duration
import java.time.Instant
import kotlin.math.roundToInt

/** The sun rays: how many and how full each one is (0..1), clockwise from the top. */
data class RayState(
    val fills: List<Float>,
    /** Warm tint (#FFC48A) at sunrise/sunset, otherwise #FFE08A. */
    val warm: Boolean,
) {
    val count: Int get() = fills.size
    val litCount: Int get() = fills.count { it >= 1f }
}

/** The rays (section 8): one for each hour of daylight, lit as the hours pass. */
object Rays {
    const val MIN_COUNT = 4
    const val MAX_COUNT = 24

    /** round(daylight hours), minimum 4 (and maximum 24, for polar days). */
    fun count(daylight: Duration): Int =
        (daylight.toMillis() / 3_600_000.0).roundToInt().coerceIn(MIN_COUNT, MAX_COUNT)

    /** Ray state at [now]; null at night, when the rays disappear and the orb becomes the moon. */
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
