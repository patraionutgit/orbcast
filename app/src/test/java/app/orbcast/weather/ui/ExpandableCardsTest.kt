package app.orbcast.weather.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import app.orbcast.weather.domain.RoTexts
import app.orbcast.weather.model.MockWeather
import app.orbcast.weather.ui.components.DailyCard
import app.orbcast.weather.ui.components.HourlyCard
import app.orbcast.weather.ui.theme.LocalTexts
import app.orbcast.weather.ui.theme.OrbcastTheme

/** "Mai mult" / "Mai puțin" (More / Less) on the forecast cards (sections 12 and 13). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class ExpandableCardsTest {

    @get:Rule
    val compose = createComposeRule()

    private fun state(value: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, value)

    @Test fun hourlyExpandsTo24AndBack() {
        compose.setContent {
            OrbcastTheme {
                CompositionLocalProvider(LocalTexts provides RoTexts) { HourlyCard(MockWeather.reference.hours) }
            }
        }
        compose.onNodeWithText("Următoarele 8 ore").assertExists()
        compose.onNodeWithText("Mai mult", useUnmergedTree = true).assertExists()

        compose.onNodeWithText("Mai mult").assert(state("Restrâns")).performClick()
        compose.onNodeWithText("Următoarele 24 de ore").assertExists()
        compose.onNodeWithText("Mai puțin").assert(state("Extins")).performClick()
        compose.onNodeWithText("Următoarele 8 ore").assertExists()
    }

    @Test fun dailyShows7ThenExpandsTo14() {
        val s = MockWeather.reference
        compose.setContent {
            OrbcastTheme {
                CompositionLocalProvider(LocalTexts provides RoTexts) { DailyCard(s.daysSummary, s.days) }
            }
        }
        compose.onNodeWithText("Următoarele 7 zile").assertExists()
        compose.onNodeWithContentDescription(s.days[6].date, substring = true).assertExists()
        compose.onNodeWithContentDescription(s.days[7].date, substring = true).assertDoesNotExist()

        compose.onNodeWithText("Mai mult").performClick()
        compose.onNodeWithText("Următoarele 14 zile").assertExists()
        compose.onNodeWithContentDescription(s.days[13].date, substring = true).assertExists()
        compose.onNodeWithText("Mai puțin").performClick()
        compose.onNodeWithContentDescription(s.days[7].date, substring = true).assertDoesNotExist()
    }

    @Test fun tappingADayShowsPrecipitationAndWind() {
        val s = MockWeather.reference
        val day = s.days[1]
        compose.setContent {
            OrbcastTheme {
                CompositionLocalProvider(LocalTexts provides RoTexts) { DailyCard(s.daysSummary, s.days) }
            }
        }
        val row = compose.onNodeWithContentDescription(day.date, substring = true)
        row.assert(state("Restrâns"))
        compose.onNodeWithContentDescription("Vânt de până la", substring = true).assertDoesNotExist()

        row.performClick()
        row.assert(state("Extins"))
        compose.onNodeWithContentDescription("vânt de până la ${day.wind}", substring = true).assertExists()
        compose.onNodeWithContentDescription(day.precipitationAmount!!, substring = true).assertExists()

        // Another day opens instead (one at a time); tapping it again closes it.
        val other = compose.onNodeWithContentDescription(s.days[3].date, substring = true)
        other.performClick()
        row.assert(state("Restrâns"))
        other.assert(state("Extins")).performClick()
        other.assert(state("Restrâns"))
    }
}
