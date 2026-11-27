package app.orbcast.weather.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.tan

/** Sunrise and sunset of a day. */
data class SunTimes(val sunrise: Instant, val sunset: Instant) {
    val daylight: Duration get() = Duration.between(sunrise, sunset)
}

/**
 * Sunrise/sunset using the NOAA formula (section 15). Used only as an offline
 * fallback; the API values take priority.
 */
object SunCalc {

    fun sunTimes(date: LocalDate, latitude: Double, longitude: Double): SunTimes {
        val r = PI / 180
        val g = 2 * PI / 365 * (date.dayOfYear - 1)
        // Equation of time, in minutes.
        val eq = 229.18 * (
            0.000075 + 0.001868 * cos(g) - 0.032077 * sin(g) -
                0.014615 * cos(2 * g) - 0.040849 * sin(2 * g)
            )
        // Solar declination, in radians.
        val decl = 0.006918 - 0.399912 * cos(g) + 0.070257 * sin(g) -
            0.006758 * cos(2 * g) + 0.000907 * sin(2 * g) -
            0.002697 * cos(3 * g) + 0.00148 * sin(3 * g)
        // At polar latitudes the argument leaves [-1, 1]: clamp → 24 h of daylight
        // (polar day, -1) or 0 h (polar night, 1).
        val cosHa = (cos(90.833 * r) / (cos(latitude * r) * cos(decl)) - tan(latitude * r) * tan(decl))
            .coerceIn(-1.0, 1.0)
        val ha = acos(cosHa) / r // degrees

        val midnightUtc = date.atStartOfDay(ZoneOffset.UTC).toInstant()
        fun at(minutes: Double): Instant = midnightUtc.plusMillis((minutes * 60_000).roundToLong())
        return SunTimes(
            sunrise = at(720 - 4 * (longitude + ha) - eq),
            sunset = at(720 - 4 * (longitude - ha) - eq),
        )
    }
}
