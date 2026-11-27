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

/** Răsăritul și apusul unei zile. */
data class SunTimes(val sunrise: Instant, val sunset: Instant) {
    val daylight: Duration get() = Duration.between(sunrise, sunset)
}

/**
 * Răsărit/apus după formula NOAA (secțiunea 15). Folosit doar ca fallback
 * offline; valorile din API au prioritate.
 */
object SunCalc {

    fun sunTimes(date: LocalDate, latitude: Double, longitude: Double): SunTimes {
        val r = PI / 180
        val g = 2 * PI / 365 * (date.dayOfYear - 1)
        // Ecuația timpului, în minute.
        val eq = 229.18 * (
            0.000075 + 0.001868 * cos(g) - 0.032077 * sin(g) -
                0.014615 * cos(2 * g) - 0.040849 * sin(2 * g)
            )
        // Declinația soarelui, în radiani.
        val decl = 0.006918 - 0.399912 * cos(g) + 0.070257 * sin(g) -
            0.006758 * cos(2 * g) + 0.000907 * sin(2 * g) -
            0.002697 * cos(3 * g) + 0.00148 * sin(3 * g)
        // La latitudini polare argumentul iese din [-1, 1]: clamp → 24 h de lumină
        // (zi polară, -1) sau 0 h (noapte polară, 1).
        val cosHa = (cos(90.833 * r) / (cos(latitude * r) * cos(decl)) - tan(latitude * r) * tan(decl))
            .coerceIn(-1.0, 1.0)
        val ha = acos(cosHa) / r // grade

        val midnightUtc = date.atStartOfDay(ZoneOffset.UTC).toInstant()
        fun at(minutes: Double): Instant = midnightUtc.plusMillis((minutes * 60_000).roundToLong())
        return SunTimes(
            sunrise = at(720 - 4 * (longitude + ha) - eq),
            sunset = at(720 - 4 * (longitude - ha) - eq),
        )
    }
}
