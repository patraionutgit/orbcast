package app.orbcast.weather.ui

import android.provider.Settings
import androidx.compose.runtime.CompositionLocalProvider
import androidx.test.core.app.ApplicationProvider
import org.junit.Before
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.orbcast.weather.data.SavedPlace
import app.orbcast.weather.domain.RoTexts
import app.orbcast.weather.model.MockWeather
import app.orbcast.weather.ui.theme.LocalTexts
import app.orbcast.weather.ui.theme.OrbcastTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** "Adaugă locație" (Add location) in the locations drawer opens the city search. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class AddLocationTest {

    @get:Rule
    val compose = createComposeRule()

    /** The sky's endless animations would keep Compose busy; "Remove animations" stops them. */
    @Before
    fun noAnimations() {
        val resolver = ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    @Test fun addLocationOpensTheSearch() {
        val me = MockWeather.reference
        val places = listOf(SavedPlace("București", 44.4323, 26.1063, "România"))
        val pages = listOf(LocationPage(LocationPage.MY_LOCATION, PageKind.MyLocation, me)) +
            places.map { LocationPage(it.id, PageKind.Saved, me.copy(location = it.name)) }
        compose.setContent {
            OrbcastTheme {
                CompositionLocalProvider(LocalTexts provides RoTexts) {
                    MainScreen(me, pages = pages, savedPlaces = places, initialDrawerOpen = true)
                }
            }
        }
        compose.onNodeWithText(RoTexts.searchHint).assertDoesNotExist()
        compose.onNodeWithText("Adaugă locație").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText(RoTexts.searchHint).assertExists()
    }
}
