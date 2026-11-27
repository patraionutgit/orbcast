package app.orbcast.weather.domain

import java.time.Instant

/** Cheia de aspect a sferei (umplere + glow), secțiunea 7. */
enum class OrbStyleKey { SunClear, Sun, Warm, Moon, Pearl, PearlNight, Rain, RainNight, Snow, SnowNight }

/** Tot ce trebuie desenat în partea „vie” a ecranului, pentru un moment dat. */
data class Scene(
    val phase: DayPhase,
    /** null noaptea. */
    val rays: RayState?,
    val orbStyle: OrbStyleKey,
    val orbIcon: WeatherIcon,
    val category: WeatherCategory,
) {
    val isNight: Boolean get() = phase.isNight
}

object Scenes {

    /** Dându-i ora, răsăritul/apusul și vremea, întoarce scena completă. */
    fun at(now: Instant, sun: SunTimes, category: WeatherCategory): Scene {
        val phase = DayPhase.at(now, sun.sunrise, sun.sunset)
        return Scene(
            phase = phase,
            rays = Rays.state(now, sun, phase),
            orbStyle = orbStyleKey(category, phase),
            orbIcon = WeatherCodes.orbIcon(category, phase.isNight),
            category = category,
        )
    }

    /**
     * - înnorat → pearl (noapte: pearlNight); ploaie → rain/rainNight; ninsoare → snow/snowNight
     * - senin / parțial: noapte → moon; răsărit sau apus → warm;
     *   zi → sunClear dacă e senin, sun dacă e parțial înnorat.
     */
    fun orbStyleKey(category: WeatherCategory, phase: DayPhase): OrbStyleKey {
        val night = phase.isNight
        return when (category) {
            WeatherCategory.Cloudy -> if (night) OrbStyleKey.PearlNight else OrbStyleKey.Pearl
            WeatherCategory.Rain -> if (night) OrbStyleKey.RainNight else OrbStyleKey.Rain
            WeatherCategory.Snow -> if (night) OrbStyleKey.SnowNight else OrbStyleKey.Snow
            WeatherCategory.Clear, WeatherCategory.PartlyCloudy -> when {
                night -> OrbStyleKey.Moon
                phase.isWarm -> OrbStyleKey.Warm
                category == WeatherCategory.Clear -> OrbStyleKey.SunClear
                else -> OrbStyleKey.Sun
            }
        }
    }
}
