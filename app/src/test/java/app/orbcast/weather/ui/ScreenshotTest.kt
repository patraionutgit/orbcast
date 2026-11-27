package app.orbcast.weather.ui

import android.provider.Settings
import androidx.compose.runtime.CompositionLocalProvider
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
 * Screenshot tests pentru cele 13 variante din folderul „Imagini” (secțiunea 17),
 * pe ecranul din design (390 × 844 dp), plus pagina întreagă, engleza, un ecran
 * mic cu font mărit și o tabletă.
 *
 * Regenerare referințe: `.\gradlew.bat recordRoborazziDebug`
 * Verificare:           `.\gradlew.bat verifyRoborazziDebug`
 *
 * Datele sunt cele mock (25 noiembrie 2026, Popești-Leordeni); ca în mock-up,
 * se schimbă doar ora și vremea. Efectele sunt oprite („Elimină animațiile”),
 * deci fiecare imagine e un cadru fix, reproductibil.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Application simplă: OrbcastApp ar programa WorkManager, care nu are rost (și nu e inițializat) aici.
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

    // Rândul 1: momentele zilei (parțial înnorat)
    @Test fun v01_acumOraReala() = capture("01-Acum-ora-reala", LocalTime.of(20, 10), PARTLY)
    @Test fun v02_ziOra12() = capture("02-Zi-ora-12", LocalTime.NOON, PARTLY)
    @Test fun v03_noapteOra22() = capture("03-Noapte-ora-22", LocalTime.of(22, 0), PARTLY)
    @Test fun v04_apus() = capture("04-Apus", LocalTime.of(16, 31), PARTLY)
    @Test fun v05_rasarit() = capture("05-Rasarit", LocalTime.of(7, 33), PARTLY)

    // Rândurile 2–3: vremea, ziua (12:00) și noaptea (22:00)
    @Test fun v06_seninZi() = capture("06-Vreme-Senin-Zi", LocalTime.NOON, CLEAR)
    @Test fun v07_seninNoapte() = capture("07-Vreme-Senin-Noapte", LocalTime.of(22, 0), CLEAR)
    @Test fun v08_innoratZi() = capture("08-Vreme-Innorat-Zi", LocalTime.NOON, CLOUDY)
    @Test fun v09_innoratNoapte() = capture("09-Vreme-Innorat-Noapte", LocalTime.of(22, 0), CLOUDY)
    @Test fun v10_ploaieZi() = capture("10-Vreme-Ploaie-Zi", LocalTime.NOON, RAIN)
    @Test fun v11_ploaieNoapte() = capture("11-Vreme-Ploaie-Noapte", LocalTime.of(22, 0), RAIN)
    @Test fun v12_ninsoareZi() = capture("12-Vreme-Ninsoare-Zi", LocalTime.NOON, SNOW)
    @Test fun v13_ninsoareNoapte() = capture("13-Vreme-Ninsoare-Noapte", LocalTime.of(22, 0), SNOW)

    // Pagina întreagă (390 × 1860, ca imaginile „NN-Nume.png”)
    @Config(qualifiers = "w390dp-h1860dp-xhdpi")
    @Test fun v02_paginaIntreaga() = capture("02-Zi-ora-12-pagina", LocalTime.NOON, PARTLY)

    // Engleza (orice telefon care nu e în română)
    @Test fun v02_engleza() = capture("02-Zi-ora-12-en", LocalTime.NOON, PARTLY, EnTexts)

    // Accesibilitate: ecran mic (360 dp) cu fontul mărit la 130%
    @Config(qualifiers = "w360dp-h800dp-xhdpi")
    @Test fun v02_ecranMicFont130() {
        RuntimeEnvironment.setFontScale(1.3f)
        capture("02-Zi-ora-12-360dp-font130", LocalTime.NOON, PARTLY, EnTexts)
    }

    // Locațiile salvate (secțiunea 20): sertarul deschis, cu „Locația mea” și două locații.
    @Test fun v20_sertarLocatii() = captureSaved("20-Sertar-locatii", drawerOpen = true)

    // Pagina unei locații salvate: punctulețe sub numele orașului (a doua din trei).
    @Test fun v20_paginaSalvata() = captureSaved("20-Pagina-salvata", drawerOpen = false)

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

    // Tabletă: conținutul rămâne centrat, la cel mult 560 dp
    @Config(qualifiers = "w800dp-h1280dp-xhdpi")
    @Test fun v02_tableta() = capture("02-Zi-ora-12-tableta", LocalTime.NOON, PARTLY)

    private companion object {
        const val PARTLY = 2
        const val CLEAR = 0
        const val CLOUDY = 3
        const val RAIN = 61
        const val SNOW = 73
    }
}

/** Ecranul din design: 390 × 844 dp, la 2× (780 px lățime), ca imaginile din „Imagini”. */
private const val DESIGN = "w390dp-h844dp-xhdpi"
