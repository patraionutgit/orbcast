package app.orbcast.weather.domain

import java.time.Instant

/** The orb's look key (fill + glow), section 7. */
enum class OrbStyleKey { SunClear, Sun, Warm, Moon, Pearl, PearlNight, Rain, RainNight, Snow, SnowNight }

/** Everything to draw in the "live" part of the screen, for a given moment. */
data class Scene(
    val phase: DayPhase,
    /** null at night. */
    val rays: RayState?,
    val orbStyle: OrbStyleKey,
    val orbIcon: WeatherIcon,
    val category: WeatherCategory,
) {
    val isNight: Boolean get() = phase.isNight
}

object Scenes {

    /** Given the time, sunrise/sunset and the weather, returns the full scene. */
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
     * - cloudy → pearl (night: pearlNight); rain → rain/rainNight; snow → snow/snowNight
     * - clear / partly: night → moon; sunrise or sunset → warm;
     *   day → sunClear if clear, sun if partly cloudy.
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
