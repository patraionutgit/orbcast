package app.orbcast.weather.domain

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlin.math.floor
import kotlin.math.roundToInt

/** Language-independent formatting. All text comes from [Texts]. */
object Format {

    /** "6°"; rounded, no "-0°". */
    fun temperature(celsius: Double): String = "${celsius.roundToInt()}°"

    /** "07:23" in the location's time zone. */
    fun clock(instant: Instant, zone: ZoneId): String {
        val t = instant.atZone(zone)
        return "%02d:%02d".format(t.hour, t.minute)
    }

    /** Day length: "9 h 18 min" (same in Romanian and English). */
    fun daylight(duration: Duration): String {
        val totalMinutes = (duration.seconds / 60.0).roundToInt()
        return "${totalMinutes / 60} h %02d min".format(totalMinutes % 60)
    }

    /** Wind sector over 8 directions of 45° (0 = north, 1 = north-east, …, 7 = north-west). */
    fun windSector(degrees: Double): Int {
        val normalized = ((degrees % 360) + 360) % 360
        return floor((normalized + 22.5) / 45).toInt() % 8
    }

    /** Correct Romanian diacritics: ș, ț with a comma below, not a cedilla. */
    fun fixRomanianDiacritics(text: String): String = text
        .replace('ş', 'ș').replace('ţ', 'ț').replace('Ş', 'Ș').replace('Ţ', 'Ț')
}
