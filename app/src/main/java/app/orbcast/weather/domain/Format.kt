package app.orbcast.weather.domain

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlin.math.floor
import kotlin.math.roundToInt

/** Formatări care nu depind de limbă. Tot ce e text vine din [Texts]. */
object Format {

    /** „6°”; rotunjit, fără „-0°”. */
    fun temperature(celsius: Double): String = "${celsius.roundToInt()}°"

    /** „07:23” în fusul orar al locației. */
    fun clock(instant: Instant, zone: ZoneId): String {
        val t = instant.atZone(zone)
        return "%02d:%02d".format(t.hour, t.minute)
    }

    /** Durata zilei: „9 h 18 min” (la fel în română și engleză). */
    fun daylight(duration: Duration): String {
        val totalMinutes = (duration.seconds / 60.0).roundToInt()
        return "${totalMinutes / 60} h %02d min".format(totalMinutes % 60)
    }

    /** Sectorul vântului pe 8 direcții de 45° (0 = nord, 1 = nord-est, …, 7 = nord-vest). */
    fun windSector(degrees: Double): Int {
        val normalized = ((degrees % 360) + 360) % 360
        return floor((normalized + 22.5) / 45).toInt() % 8
    }

    /** Diacriticele românești corecte: ș, ț cu virgulă dedesubt, nu cu sedilă. */
    fun fixRomanianDiacritics(text: String): String = text
        .replace('ş', 'ș').replace('ţ', 'ț').replace('Ş', 'Ș').replace('Ţ', 'Ț')
}
