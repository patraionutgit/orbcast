package ro.sfera.meteo.domain

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.floor
import kotlin.math.roundToInt

/** Formatări în română pentru UI (fără dependențe Android). */
object RoFormat {

    private val WeekdayShort = mapOf(
        DayOfWeek.MONDAY to "Lun", DayOfWeek.TUESDAY to "Mar", DayOfWeek.WEDNESDAY to "Mie",
        DayOfWeek.THURSDAY to "Joi", DayOfWeek.FRIDAY to "Vin", DayOfWeek.SATURDAY to "Sâm",
        DayOfWeek.SUNDAY to "Dum",
    )
    private val WeekdayLong = mapOf(
        DayOfWeek.MONDAY to "luni", DayOfWeek.TUESDAY to "marți", DayOfWeek.WEDNESDAY to "miercuri",
        DayOfWeek.THURSDAY to "joi", DayOfWeek.FRIDAY to "vineri", DayOfWeek.SATURDAY to "sâmbătă",
        DayOfWeek.SUNDAY to "duminică",
    )
    private val Months = listOf(
        "ianuarie", "februarie", "martie", "aprilie", "mai", "iunie",
        "iulie", "august", "septembrie", "octombrie", "noiembrie", "decembrie",
    )
    private val WindSectors = listOf("N", "NE", "E", "SE", "S", "SV", "V", "NV")
    private val WindNames = listOf("nord", "nord-est", "est", "sud-est", "sud", "sud-vest", "vest", "nord-vest")

    /** „6°”; rotunjit, fără „-0°”. */
    fun temperature(celsius: Double): String = "${celsius.roundToInt()}°"

    /** „07:23” în fusul orar al locației. */
    fun clock(instant: Instant, zone: ZoneId): String {
        val t = instant.atZone(zone)
        return "%02d:%02d".format(t.hour, t.minute)
    }

    /** Durata zilei: „9 h 18 min”. */
    fun daylight(duration: Duration): String {
        val totalMinutes = (duration.seconds / 60.0).roundToInt()
        return "${totalMinutes / 60} h %02d min".format(totalMinutes % 60)
    }

    private fun windSector(degrees: Double): Int {
        val normalized = ((degrees % 360) + 360) % 360
        return floor((normalized + 22.5) / 45).toInt() % 8
    }

    /** Direcția vântului pe 8 sectoare de 45°: N, NE, E, SE, S, SV, V, NV. */
    fun windDirection(degrees: Double): String = WindSectors[windSector(degrees)]

    /** „nord-vest”, pentru TalkBack. */
    fun windDirectionName(degrees: Double): String = WindNames[windSector(degrees)]

    /** „acum 5 min”, „acum 2 ore”, „acum 1 zi”: cât de vechi sunt datele. */
    fun ago(duration: Duration): String {
        val minutes = duration.toMinutes().coerceAtLeast(0)
        return when {
            minutes < 1 -> "acum câteva secunde"
            minutes < 60 -> "acum $minutes min"
            minutes < 24 * 60 -> plural(minutes / 60, "oră", "ore")
            else -> plural(minutes / (24 * 60), "zi", "zile")
        }
    }

    /** „acum 1 oră”, „acum 3 ore”, „acum 21 de ore” (în română, de la 20 se pune „de”). */
    private fun plural(n: Long, one: String, many: String): String = when {
        n == 1L -> "acum 1 $one"
        n % 100 in 1..19 -> "acum $n $many"
        else -> "acum $n de $many"
    }

    /** „25/11”. */
    fun shortDate(date: LocalDate): String = "%02d/%02d".format(date.dayOfMonth, date.monthValue)

    /** „3 decembrie”. */
    fun longDate(date: LocalDate): String = "${date.dayOfMonth} ${Months[date.monthValue - 1]}"

    /** Numele scurt din lista pe 14 zile: „Azi”, „Mâine”, apoi „Vin”, „Sâm”… */
    fun dayShortName(date: LocalDate, today: LocalDate): String = when (ChronoUnit.DAYS.between(today, date)) {
        0L -> "Azi"
        1L -> "Mâine"
        else -> WeekdayShort.getValue(date.dayOfWeek)
    }

    /** „vineri”. */
    fun weekday(date: LocalDate): String = WeekdayLong.getValue(date.dayOfWeek)

    /**
     * Referința la o zi într-o propoziție: „azi”, „mâine”, „vineri” (în
     * următoarele 6 zile), apoi „joi, 3 decembrie”.
     */
    fun dayReference(date: LocalDate, today: LocalDate, alwaysWithDate: Boolean = false): String {
        val days = ChronoUnit.DAYS.between(today, date)
        return when {
            days == 0L -> "azi"
            days == 1L -> "mâine"
            days in 2..6 && !alwaysWithDate -> weekday(date)
            else -> "${weekday(date)}, ${longDate(date)}"
        }
    }
}
