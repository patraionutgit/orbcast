package app.orbcast.weather.store

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.provider.Settings
import android.view.View
import android.widget.FrameLayout
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.test.core.app.ApplicationProvider
import app.orbcast.weather.R
import app.orbcast.weather.data.SavedPlace
import app.orbcast.weather.domain.DayPhase
import app.orbcast.weather.domain.EnTexts
import app.orbcast.weather.domain.Forecast
import app.orbcast.weather.domain.RoTexts
import app.orbcast.weather.domain.Texts
import app.orbcast.weather.model.MockWeather
import app.orbcast.weather.model.UiStateBuilder
import app.orbcast.weather.ui.LocationPage
import app.orbcast.weather.ui.MainScreen
import app.orbcast.weather.ui.PageKind
import app.orbcast.weather.ui.components.SkyBackground
import app.orbcast.weather.ui.theme.LocalTexts
import app.orbcast.weather.ui.theme.OrbcastTheme
import app.orbcast.weather.widget.WidgetArt
import app.orbcast.weather.widget.WidgetContent
import app.orbcast.weather.widget.WidgetSize
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalTime

/**
 * Generates the Google Play store graphics into `store/` at the project root:
 * the 512×512 icon, the 1024×500 feature graphic and 1080×1920 phone screenshots
 * (EN and RO), from the same mock data as the screenshot tests.
 *
 * Skipped in normal test runs. Regenerate with (PowerShell):
 * `$env:ORBCAST_STORE_ASSETS = "1"; .\gradlew.bat testDebugUnitTest --tests "*StoreAssetsTest*"`
 */
@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = PHONE, application = android.app.Application::class)
class StoreAssetsTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val out = File("../store")

    @Before
    fun setUp() {
        assumeTrue("Set ORBCAST_STORE_ASSETS=1 to generate the store graphics", System.getenv("ORBCAST_STORE_ASSETS") == "1")
        Settings.Global.putFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        out.mkdirs()
    }

    private fun save(bitmap: Bitmap, name: String) {
        File(out, name).also { it.parentFile?.mkdirs() }.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** The mock forecast; for English, without the Romanian-only labels from the reference image. */
    private fun forecast(texts: Texts): Forecast =
        if (texts === RoTexts) MockWeather.forecast
        else MockWeather.forecast.copy(daily = MockWeather.forecast.daily.map { it.copy(label = null) })

    private fun state(texts: Texts, time: LocalTime, code: Int) = UiStateBuilder.build(
        forecast = forecast(texts),
        placeName = MockWeather.LOCATION,
        texts = texts,
        dataNow = MockWeather.date.atTime(12, 0),
        sceneNow = MockWeather.date.atTime(time),
        weatherCodeOverride = code,
    )

    private fun phone(name: String, texts: Texts, time: LocalTime, code: Int, drawer: Boolean = false) {
        val me = state(texts, time, code)
        val places = if (texts === RoTexts) {
            listOf(SavedPlace("București", 44.4323, 26.1063, "România"), SavedPlace("Budapesta", 47.4980, 19.0399, "Ungaria"), SavedPlace("Viena", 48.2085, 16.3721, "Austria"))
        } else {
            listOf(SavedPlace("Bucharest", 44.4323, 26.1063, "Romania"), SavedPlace("Budapest", 47.4980, 19.0399, "Hungary"), SavedPlace("Vienna", 48.2085, 16.3721, "Austria"))
        }
        val pages = listOf(LocationPage(LocationPage.MY_LOCATION, PageKind.MyLocation, me)) +
            places.map { LocationPage(it.id, PageKind.Saved, me.copy(location = it.name)) }
        compose.setContent {
            OrbcastTheme {
                CompositionLocalProvider(LocalTexts provides texts) {
                    MainScreen(me, pages = pages, savedPlaces = places, initialDrawerOpen = drawer)
                }
            }
        }
        compose.waitForIdle()
        save(compose.onRoot().captureToImage().asAndroidBitmap(), name)
    }

    // One screen per test (a compose rule can only set its content once).
    @Test fun en1Day() = phone("screenshots/en/1-day.png", EnTexts, LocalTime.NOON, PARTLY)
    @Test fun en2SunsetRain() = phone("screenshots/en/2-sunset-rain.png", EnTexts, LocalTime.of(16, 31), RAIN)
    @Test fun en3NightSnow() = phone("screenshots/en/3-night-snow.png", EnTexts, LocalTime.of(22, 0), SNOW)
    @Test fun en4Locations() = phone("screenshots/en/4-locations.png", EnTexts, LocalTime.NOON, CLEAR, drawer = true)
    @Test fun en5Widgets() = widgets("screenshots/en/5-widgets.png", EnTexts)

    @Test fun ro1Day() = phone("screenshots/ro/1-day.png", RoTexts, LocalTime.NOON, PARTLY)
    @Test fun ro2SunsetRain() = phone("screenshots/ro/2-sunset-rain.png", RoTexts, LocalTime.of(16, 31), RAIN)
    @Test fun ro3NightSnow() = phone("screenshots/ro/3-night-snow.png", RoTexts, LocalTime.of(22, 0), SNOW)
    @Test fun ro4Locations() = phone("screenshots/ro/4-locations.png", RoTexts, LocalTime.NOON, CLEAR, drawer = true)
    @Test fun ro5Widgets() = widgets("screenshots/ro/5-widgets.png", RoTexts)

    /** Home-screen widgets (4×4, 2×4, 2×2 + 1×2) on a dark background, 1080×1920. */
    private fun widgets(name: String, texts: Texts) {
        val density = context.resources.displayMetrics.density
        val state = state(texts, LocalTime.NOON, PARTLY)
        val art = WidgetArt.create(state, density)
        fun render(size: WidgetSize): Bitmap {
            val remote = runBlocking { GlanceRemoteViews().compose(context, size.design) { WidgetContent(state, art, texts) } }.remoteViews
            val w = (size.design.width.value * density).toInt()
            val h = (size.design.height.value * density).toInt()
            val host = FrameLayout(context)
            host.addView(remote.apply(context, host), FrameLayout.LayoutParams(w, h))
            host.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
            host.layout(0, 0, w, h)
            return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { host.draw(Canvas(it)) }
        }
        val result = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(0xFF1B1E33.toInt())
        val big = render(WidgetSize.R4C4)
        val band = render(WidgetSize.R2C4)
        val square = render(WidgetSize.R2C2)
        val small = render(WidgetSize.R1C2)
        val gap = 12 * density
        // Everything scaled to fit the screen height, with 60 px margins.
        val scale = (1920 - 120f) / (big.height + band.height + square.height + 2 * gap)
        val radius = 24 * density
        /** A widget with the launcher's rounded corners (Robolectric doesn't clip them). */
        fun place(bitmap: Bitmap, x: Float, y: Float) {
            canvas.save()
            canvas.translate(x, y)
            canvas.scale(scale, scale)
            canvas.clipPath(android.graphics.Path().apply {
                addRoundRect(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat(), radius, radius, android.graphics.Path.Direction.CW)
            })
            canvas.drawBitmap(bitmap, 0f, 0f, null)
            canvas.restore()
        }
        val left = (1080 - big.width * scale) / 2f
        var y = 60f
        place(big, left, y)
        y += (big.height + gap) * scale
        place(band, left, y)
        y += (band.height + gap) * scale
        place(square, left, y)
        place(small, left + (big.width - small.width) * scale, y)
        save(result, name)
    }

    /** 512×512 Play Store icon: the adaptive icon's visible area, full-bleed (Play rounds the corners). */
    @Config(qualifiers = "w512dp-h512dp-mdpi")
    @Test fun icon() {
        val size = 512
        // The adaptive icon canvas is 108 dp, of which the launcher shows the middle 72 dp.
        val full = (size * 108f / 72f).toInt()
        val offset = (full - size) / 2
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        listOf(R.drawable.ic_launcher_background, R.drawable.ic_launcher_foreground).forEach { id ->
            ContextCompat.getDrawable(context, id)!!.apply {
                setBounds(-offset, -offset, full - offset, full - offset)
                draw(canvas)
            }
        }
        save(bitmap, "icon-512.png")
    }

    /** 1024×500 feature graphic: the day sky, the orb icon and the name. */
    @Config(qualifiers = "w1024dp-h500dp-mdpi")
    @Test fun featureGraphic() {
        compose.setContent {
            OrbcastTheme {
                Box(Modifier.fillMaxSize()) {
                    SkyBackground(DayPhase.Dawn, Modifier.fillMaxSize())
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 56.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(32.dp),
                    ) {
                        Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(400.dp))
                        Column {
                            Text("Orbcast", fontSize = 104.sp, fontWeight = FontWeight.Bold)
                            Text("Weather & Forecast", fontSize = 40.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.alpha(0.9f))
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        save(compose.onRoot().captureToImage().asAndroidBitmap(), "feature-graphic-1024x500.png")
    }

    private companion object {
        const val PARTLY = 2
        const val CLEAR = 0
        const val RAIN = 61
        const val SNOW = 73
    }
}

/** 1080×1920 px (9:16), within Google Play's limits for phone screenshots. */
private const val PHONE = "w360dp-h640dp-xxhdpi"

