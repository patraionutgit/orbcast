package app.orbcast.weather.domain

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.MonthDay
import java.time.ZoneId

/** Momentul forțat din modul demo. */
enum class DemoMoment { Auto, Dawn, Day, Dusk, Night }

/**
 * Setările ascunse ale modului demo (secțiunea 2): ora, momentul, data și
 * vremea forțate. Valorile implicite înseamnă „ca în realitate”.
 */
data class DemoSettings(
    /** Oră fixă; are prioritate față de [moment]. */
    val fixedTime: LocalTime? = null,
    val moment: DemoMoment = DemoMoment.Auto,
    /** null = azi. */
    val date: MonthDay? = null,
    /** Codul WMO al vremii curente; null = din date (în Etapa 1–5, mock-ul: parțial înnorat). */
    val weatherCode: Int? = null,
) {
    val isActive: Boolean get() = this != DemoSettings()
}

object DemoTime {

    /**
     * Ora „de afișat”, după regulile din mock-up:
     * - oră fixă → acea oră, în data aleasă;
     * - auto → ora reală, în data aleasă;
     * - răsărit → 10 min după răsărit; apus → 10 min înainte de apus;
     * - zi → 12:00; noapte → 22:00.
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
