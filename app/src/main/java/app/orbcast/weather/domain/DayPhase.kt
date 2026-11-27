package app.orbcast.weather.domain

import java.time.Duration
import java.time.Instant

/** The time of day, which decides the background sky (section 6). */
enum class DayPhase {
    Night, Dawn, Day, Dusk;

    val isNight: Boolean get() = this == Night

    /** Sunrise or sunset: rays and orb in warm tones. */
    val isWarm: Boolean get() = this == Dawn || this == Dusk

    companion object {
        private val Before = Duration.ofMinutes(40)
        private val After = Duration.ofMinutes(60)

        /**
         * - night: now < sunrise − 40 min or now > sunset + 40 min
         * - dawn: sunrise − 40 min ≤ now ≤ sunrise + 60 min
         * - dusk: sunset − 60 min ≤ now ≤ sunset + 40 min
         * - day: the rest
         */
        fun at(now: Instant, sunrise: Instant, sunset: Instant): DayPhase = when {
            now < sunrise - Before || now > sunset + Before -> Night
            now <= sunrise + After -> Dawn
            now >= sunset - After -> Dusk
            else -> Day
        }
    }
}

/** Rule for hourly icons: before sunrise or after sunset it's "night". */
fun isNightAt(time: Instant, sun: SunTimes): Boolean = time < sun.sunrise || time > sun.sunset
