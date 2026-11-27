package app.orbcast.weather.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScenesTest {

    private fun key(category: WeatherCategory, phase: DayPhase) = Scenes.orbStyleKey(category, phase)

    @Test fun orbStyleTable() {
        assertEquals(OrbStyleKey.SunClear, key(WeatherCategory.Clear, DayPhase.Day))
        assertEquals(OrbStyleKey.Sun, key(WeatherCategory.PartlyCloudy, DayPhase.Day))
        assertEquals(OrbStyleKey.Warm, key(WeatherCategory.Clear, DayPhase.Dawn))
        assertEquals(OrbStyleKey.Warm, key(WeatherCategory.PartlyCloudy, DayPhase.Dusk))
        assertEquals(OrbStyleKey.Moon, key(WeatherCategory.Clear, DayPhase.Night))
        assertEquals(OrbStyleKey.Moon, key(WeatherCategory.PartlyCloudy, DayPhase.Night))
        assertEquals(OrbStyleKey.Pearl, key(WeatherCategory.Cloudy, DayPhase.Dusk))
        assertEquals(OrbStyleKey.PearlNight, key(WeatherCategory.Cloudy, DayPhase.Night))
        assertEquals(OrbStyleKey.Rain, key(WeatherCategory.Rain, DayPhase.Day))
        assertEquals(OrbStyleKey.RainNight, key(WeatherCategory.Rain, DayPhase.Night))
        assertEquals(OrbStyleKey.Snow, key(WeatherCategory.Snow, DayPhase.Dawn))
        assertEquals(OrbStyleKey.SnowNight, key(WeatherCategory.Snow, DayPhase.Night))
    }

    /** Imaginea 02-Zi-ora-12: soare auriu, 4 raze aprinse + a 5-a pe jumătate. */
    @Test fun noonPartlyCloudyScene() {
        val scene = Scenes.at(at(NOV_25, "12:00"), SUN_NOV_25, WeatherCategory.PartlyCloudy)
        assertEquals(DayPhase.Day, scene.phase)
        assertEquals(OrbStyleKey.Sun, scene.orbStyle)
        assertEquals(WeatherIcon.Sun, scene.orbIcon)
        assertEquals(4, scene.rays!!.litCount)
    }

    /** Imaginea 03-Noapte-ora-22: lună, fără raze. */
    @Test fun nightScene() {
        val scene = Scenes.at(at(NOV_25, "22:00"), SUN_NOV_25, WeatherCategory.PartlyCloudy)
        assertEquals(DayPhase.Night, scene.phase)
        assertEquals(OrbStyleKey.Moon, scene.orbStyle)
        assertEquals(WeatherIcon.Moon, scene.orbIcon)
        assertNull(scene.rays)
    }

    /** Imaginea 04-Apus: 16:31, nuanțe calde. */
    @Test fun duskScene() {
        val scene = Scenes.at(at(NOV_25, "16:31"), SUN_NOV_25, WeatherCategory.PartlyCloudy)
        assertEquals(DayPhase.Dusk, scene.phase)
        assertEquals(OrbStyleKey.Warm, scene.orbStyle)
        assertEquals(8, scene.rays!!.litCount)
    }
}
