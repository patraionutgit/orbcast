package app.orbcast.weather.domain

import java.time.Duration
import java.time.Instant

/** Momentul zilei, care decide cerul din fundal (secțiunea 6). */
enum class DayPhase {
    Night, Dawn, Day, Dusk;

    val isNight: Boolean get() = this == Night

    /** Răsărit sau apus: raze și sferă în nuanțe calde. */
    val isWarm: Boolean get() = this == Dawn || this == Dusk

    companion object {
        private val Before = Duration.ofMinutes(40)
        private val After = Duration.ofMinutes(60)

        /**
         * - noapte: now < răsărit − 40 min sau now > apus + 40 min
         * - răsărit: răsărit − 40 min ≤ now ≤ răsărit + 60 min
         * - apus: apus − 60 min ≤ now ≤ apus + 40 min
         * - zi: restul
         */
        fun at(now: Instant, sunrise: Instant, sunset: Instant): DayPhase = when {
            now < sunrise - Before || now > sunset + Before -> Night
            now <= sunrise + After -> Dawn
            now >= sunset - After -> Dusk
            else -> Day
        }
    }
}

/** Regula iconițelor orare: înainte de răsărit sau după apus e „noapte”. */
fun isNightAt(time: Instant, sun: SunTimes): Boolean = time < sun.sunrise || time > sun.sunset
