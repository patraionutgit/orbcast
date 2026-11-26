package ro.sfera.meteo.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import ro.sfera.meteo.domain.RoTexts
import ro.sfera.meteo.model.MockWeather
import ro.sfera.meteo.ui.components.HourlyCard
import ro.sfera.meteo.ui.theme.LocalTexts
import ro.sfera.meteo.ui.theme.SferaTheme

/** „Mai mult” / „Mai puțin” pe cardurile de prognoză (secțiunile 12 și 13). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class ExpandableCardsTest {

    @get:Rule
    val compose = createComposeRule()

    private fun state(value: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, value)

    @Test fun hourlyExpandsTo24AndBack() {
        compose.setContent {
            SferaTheme {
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
}
