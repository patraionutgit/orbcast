package app.orbcast.weather.ui

import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.orbcast.weather.domain.DayPhase
import app.orbcast.weather.ui.components.DailyCard
import app.orbcast.weather.ui.components.SkyBackground
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import app.orbcast.weather.data.SavedPlace
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import app.orbcast.weather.domain.EnTexts
import app.orbcast.weather.domain.RoTexts
import app.orbcast.weather.domain.Texts
import app.orbcast.weather.model.MockWeather
import app.orbcast.weather.model.UiStateBuilder
import app.orbcast.weather.ui.theme.LocalTexts
import app.orbcast.weather.ui.theme.OrbcastTheme
import java.time.LocalTime

/**
 * Screenshot tests for the 13 variants in the "Imagini" folder (section 17),
 * on the design screen (390 × 844 dp), plus the full page, English, a small
 * screen with enlarged font, and a tablet.
 *
 * Regenerate references: `.\gradlew.bat recordRoborazziDebug`
 * Verify:                `.\gradlew.bat verifyRoborazziDebug`
 *
 * The data is the mock data (25 November 2026, Popești-Leordeni); as in the mock-up,
 * only the time and the weather change. Effects are off ("Remove animations"),
 * so each image is a fixed, reproducible frame.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Plain Application: OrbcastApp would schedule WorkManager, which is pointless (and not initialized) here.
@Config(sdk = [36], qualifiers = DESIGN, application = android.app.Application::class)
class ScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun staticFrame() {
        val resolver = ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private fun capture(name: String, time: LocalTime, weatherCode: Int, texts: Texts = RoTexts) {
        val state = UiStateBuilder.build(
            forecast = MockWeather.forecast,
            placeName = MockWeather.LOCATION,
            texts = texts,
            dataNow = MockWeather.date.atTime(12, 0),
            sceneNow = MockWeather.date.atTime(time),
            weatherCodeOverride = weatherCode,
        )
        compose.setContent {
            OrbcastTheme {
                CompositionLocalProvider(LocalTexts provides texts) { MainScreen(state) }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    // Row 1: moments of the day (partly cloudy)
    @Test fun v01_nowRealTime() = capture("01-Now-real-time", LocalTime.of(20, 10), PARTLY)
    @Test fun v02_dayNoon() = capture("02-Day-noon", LocalTime.NOON, PARTLY)
    @Test fun v03_night10pm() = capture("03-Night-10pm", LocalTime.of(22, 0), PARTLY)
    @Test fun v04_sunset() = capture("04-Sunset", LocalTime.of(16, 31), PARTLY)
    @Test fun v05_sunrise() = capture("05-Sunrise", LocalTime.of(7, 33), PARTLY)

    // Rows 2–3: the weather, by day (12:00) and by night (22:00)
    @Test fun v06_clearDay() = capture("06-Weather-Clear-Day", LocalTime.NOON, CLEAR)
    @Test fun v07_clearNight() = capture("07-Weather-Clear-Night", LocalTime.of(22, 0), CLEAR)
    @Test fun v08_cloudyDay() = capture("08-Weather-Cloudy-Day", LocalTime.NOON, CLOUDY)
    @Test fun v09_cloudyNight() = capture("09-Weather-Cloudy-Night", LocalTime.of(22, 0), CLOUDY)
    @Test fun v10_rainDay() = capture("10-Weather-Rain-Day", LocalTime.NOON, RAIN)
    @Test fun v11_rainNight() = capture("11-Weather-Rain-Night", LocalTime.of(22, 0), RAIN)
    @Test fun v12_snowDay() = capture("12-Weather-Snow-Day", LocalTime.NOON, SNOW)
    @Test fun v13_snowNight() = capture("13-Weather-Snow-Night", LocalTime.of(22, 0), SNOW)

    // Full page (390 × 1860, like the "NN-Nume.png" images)
    @Config(qualifiers = "w390dp-h1860dp-xhdpi")
    @Test fun v02_fullPage() = capture("02-Day-noon-full-page", LocalTime.NOON, PARTLY)

    // English (any phone that is not in Romanian)
    @Test fun v02_english() = capture("02-Day-noon-en", LocalTime.NOON, PARTLY, EnTexts)

    // Accessibility: small screen (360 dp) with the font enlarged to 130%
    @Config(qualifiers = "w360dp-h800dp-xhdpi")
    @Test fun v02_smallScreenFont130() {
        RuntimeEnvironment.setFontScale(1.3f)
        capture("02-Day-noon-360dp-font130", LocalTime.NOON, PARTLY, EnTexts)
    }

    // Saved locations (section 20): the drawer open, with "Locația mea" and two locations.
    @Test fun v20_locationsDrawer() = captureSaved("20-Locations-drawer", drawerOpen = true)

    // A saved location's page: dots under the city name (the second of three).
    @Test fun v20_savedPage() = captureSaved("20-Saved-page", drawerOpen = false)

    private fun captureSaved(name: String, drawerOpen: Boolean) {
        val me = UiStateBuilder.build(MockWeather.forecast, MockWeather.LOCATION, RoTexts, dataNow = MockWeather.date.atTime(12, 0))
        val places = listOf(
            SavedPlace("București", 44.4323, 26.1063, "București, România"),
            SavedPlace("Budapesta", 47.4980, 19.0399, "Ungaria"),
        )
        val pages = listOf(LocationPage(LocationPage.MY_LOCATION, PageKind.MyLocation, me)) +
            places.map { LocationPage(it.id, PageKind.Saved, me.copy(location = it.name)) }
        compose.setContent {
            OrbcastTheme {
                CompositionLocalProvider(LocalTexts provides RoTexts) {
                    MainScreen(me, pages = pages, savedPlaces = places, initialDrawerOpen = drawerOpen)
                }
            }
        }
        if (!drawerOpen) {
            compose.onRoot().performTouchInput { swipeLeft() }
            compose.waitForIdle()
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    // The 7-day card with tomorrow's details open (precipitation amount, maximum wind).
    @Config(qualifiers = "w390dp-h900dp-xhdpi")
    @Test fun v21_dayDetails() = captureDays("21-Day-details", RoTexts)

    @Config(qualifiers = "w390dp-h900dp-xhdpi")
    @Test fun v21_dayDetailsEnglish() = captureDays("21-Day-details-en", EnTexts)

    private fun captureDays(name: String, texts: Texts) {
        val state = UiStateBuilder.build(MockWeather.forecast, MockWeather.LOCATION, texts, dataNow = MockWeather.date.atTime(12, 0))
        compose.setContent {
            OrbcastTheme {
                CompositionLocalProvider(LocalTexts provides texts) {
                    Box(Modifier.fillMaxSize()) {
                        SkyBackground(DayPhase.Day, Modifier.fillMaxSize())
                        DailyCard(state.daysSummary, state.days, Modifier.padding(16.dp), initiallyOpenDay = 1)
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    // Tablet: the content stays centered, at most 560 dp wide
    @Config(qualifiers = "w800dp-h1280dp-xhdpi")
    @Test fun v02_tablet() = capture("02-Day-noon-tablet", LocalTime.NOON, PARTLY)

    private companion object {
        const val PARTLY = 2
        const val CLEAR = 0
        const val CLOUDY = 3
        const val RAIN = 61
        const val SNOW = 73
    }
}

/** The design screen: 390 × 844 dp, at 2× (780 px wide), like the images in "Imagini". */
private const val DESIGN = "w390dp-h844dp-xhdpi"
