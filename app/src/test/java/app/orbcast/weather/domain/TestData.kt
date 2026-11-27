package app.orbcast.weather.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** Popești-Leordeni, the test location from the mock-up. */
const val LAT = 44.38
const val LON = 26.17
val BUCHAREST: ZoneId = ZoneId.of("Europe/Bucharest")

val NOV_25: LocalDate = LocalDate.of(2026, 11, 25)

fun at(date: LocalDate, hhmm: String): Instant =
    date.atTime(LocalTime.parse(hhmm)).atZone(BUCHAREST).toInstant()

/** Sunrise 07:23, sunset 16:41: the values in all the images. */
val SUN_NOV_25 = SunTimes(at(NOV_25, "07:23"), at(NOV_25, "16:41"))
