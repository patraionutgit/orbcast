package app.orbcast.weather.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.MonthDay
import java.time.ZoneId

/** The forced moment in demo mode. */
enum class DemoMoment { Auto, Dawn, Day, Dusk, Night }

/**
 * Hidden demo mode settings (section 2): forced time, moment, date and
 * weather. The defaults mean "as in reality".
 */
data class DemoSettings(
    /** Fixed time; takes priority over [moment]. */
    val fixedTime: LocalTime? = null,
    val moment: DemoMoment = DemoMoment.Auto,
    /** null = today. */
    val date: MonthDay? = null,
    /** WMO code of the current weather; null = from data (in Stages 1–5, the mock: partly cloudy). */
    val weatherCode: Int? = null,
) {
    val isActive: Boolean get() = this != DemoSettings()
}

object DemoTime {

    /**
     * The time "to display", per the mock-up rules:
     * - fixed time → that time, on the chosen date;
     * - auto → the real time, on the chosen date;
     * - dawn → 10 min after sunrise; dusk → 10 min before sunset;
     * - day → 12:00; night → 22:00.
     */
    fun resolve(
        settings: DemoSettings,
        realNow: LocalDateTime,
        zone: ZoneId,
        sunFor: (LocalDate) -> SunTimes,
    ): LocalDateTime {
        val date = settings.date?.atYear(realNow.year) ?: realNow.toLocalDate()
        settings.fixedTime?.let { return date.atTime(it) }
        fun local(instant: java.time.Instant) =
            LocalDateTime.ofInstant(instant, zone).withSecond(0).withNano(0)
        return when (settings.moment) {
            DemoMoment.Auto -> date.atTime(realNow.toLocalTime().withSecond(0).withNano(0))
            DemoMoment.Dawn -> local(sunFor(date).sunrise).plusMinutes(10)
            DemoMoment.Dusk -> local(sunFor(date).sunset).minusMinutes(10)
            DemoMoment.Day -> date.atTime(12, 0)
            DemoMoment.Night -> date.atTime(22, 0)
        }
    }
}
