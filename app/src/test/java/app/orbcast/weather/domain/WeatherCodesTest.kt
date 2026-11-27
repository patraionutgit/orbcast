package app.orbcast.weather.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherCodesTest {

    private fun category(code: Int) = WeatherCodes.condition(code).category

    @Test fun categoriesFromTable() {
        listOf(0, 1).forEach { assertEquals(WeatherCategory.Clear, category(it)) }
        assertEquals(WeatherCategory.PartlyCloudy, category(2))
        listOf(3, 45, 48).forEach { assertEquals(WeatherCategory.Cloudy, category(it)) }
        listOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99)
            .forEach { assertEquals("code $it", WeatherCategory.Rain, category(it)) }
        listOf(71, 73, 75, 77, 85, 86)
            .forEach { assertEquals("code $it", WeatherCategory.Snow, category(it)) }
    }

    @Test fun labels() {
        assertEquals("Parțial înnorat", RoTexts.condition(WeatherCodes.condition(2).kind))
        assertEquals("Ceață", RoTexts.condition(WeatherCodes.condition(45).kind))
        assertEquals("Ploaie ușoară", RoTexts.condition(WeatherCodes.condition(61).kind))
        assertEquals("Averse", RoTexts.condition(WeatherCodes.condition(80).kind))
        assertEquals("Ninsoare slabă", RoTexts.condition(WeatherCodes.condition(71).kind))
        assertEquals("Furtună cu grindină", RoTexts.condition(WeatherCodes.condition(99).kind))
    }

    @Test fun specials() {
        assertEquals(WeatherSpecial.Fog, WeatherCodes.condition(48).special)
        assertEquals(WeatherSpecial.Storm, WeatherCodes.condition(95).special)
        assertEquals(WeatherSpecial.None, WeatherCodes.condition(63).special)
    }

    @Test fun unknownCodeFallsBackToCloudy() = assertEquals(WeatherCategory.Cloudy, category(42))

    @Test fun currentLabelAtNight() {
        assertEquals("Parțial înnorat", WeatherCodes.currentLabel(2, isNight = false, RoTexts))
        assertEquals("Mai mult senin", WeatherCodes.currentLabel(2, isNight = true, RoTexts))
        assertEquals("Mai mult senin", WeatherCodes.currentLabel(1, isNight = true, RoTexts))
        assertEquals("Senin", WeatherCodes.currentLabel(0, isNight = true, RoTexts))
        assertEquals("Ploaie", WeatherCodes.currentLabel(63, isNight = true, RoTexts))
    }

    @Test fun dailyLabels() {
        assertEquals("Însorit", WeatherCodes.dailyLabel(0, RoTexts))
        assertEquals("Mai mult însorit", WeatherCodes.dailyLabel(1, RoTexts))
        assertEquals("Înnorat", WeatherCodes.dailyLabel(3, RoTexts))
    }

    @Test fun iconsSwitchAtNight() {
        assertEquals(WeatherIcon.Sun, WeatherCodes.icon(WeatherCategory.Clear, false))
        assertEquals(WeatherIcon.Moon, WeatherCodes.icon(WeatherCategory.Clear, true))
        assertEquals(WeatherIcon.PartlyDay, WeatherCodes.icon(WeatherCategory.PartlyCloudy, false))
        assertEquals(WeatherIcon.PartlyNight, WeatherCodes.icon(WeatherCategory.PartlyCloudy, true))
        assertEquals(WeatherIcon.Rain, WeatherCodes.icon(WeatherCategory.Rain, true))
    }

    @Test fun orbIconIsSunOrMoonForClearAndPartly() {
        assertEquals(WeatherIcon.Sun, WeatherCodes.orbIcon(WeatherCategory.PartlyCloudy, false))
        assertEquals(WeatherIcon.Moon, WeatherCodes.orbIcon(WeatherCategory.PartlyCloudy, true))
        assertEquals(WeatherIcon.Cloud, WeatherCodes.orbIcon(WeatherCategory.Cloudy, false))
        assertEquals(WeatherIcon.Snow, WeatherCodes.orbIcon(WeatherCategory.Snow, true))
    }
}
