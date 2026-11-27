package app.orbcast.weather.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.GlanceRemoteViews
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import app.orbcast.weather.domain.RoTexts
import app.orbcast.weather.model.MockWeather
import app.orbcast.weather.model.UiStateBuilder
import java.time.LocalTime

/**
 * Screenshot tests pentru widget (secțiunea 21.7): cele 6 mărimi × 4 momente, cu datele
 * mock din imaginile 14–18 (25 noiembrie 2026, parțial înnorat). Widget-ul Glance e
 * transformat în RemoteViews (exact ce primește launcher-ul) și randat pe JVM.
 */
@OptIn(ExperimentalGlanceRemoteViewsApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w420dp-h900dp-xhdpi", application = android.app.Application::class)
class WidgetScreenshotTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun capture(moment: String, time: LocalTime) {
        val state = UiStateBuilder.build(
            forecast = MockWeather.forecast,
            placeName = MockWeather.LOCATION,
            texts = RoTexts,
            dataNow = MockWeather.date.atTime(12, 0),
            sceneNow = MockWeather.date.atTime(time),
        )
        val density = context.resources.displayMetrics.density
        val art = WidgetArt.create(state, density)
        WidgetSize.entries.forEach { size ->
            val remote = runBlocking {
                GlanceRemoteViews().compose(context, size.design) { WidgetContent(state, art, RoTexts) }
            }.remoteViews
            val w = (size.design.width.value * density).toInt()
            val h = (size.design.height.value * density).toInt()
            val host = FrameLayout(context)
            host.addView(remote.apply(context, host), FrameLayout.LayoutParams(w, h))
            host.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
            host.layout(0, 0, w, h)
            // Pe un fundal neutru de ecran de start, ca în imagini (colțurile rotunjite se văd).
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            Canvas(bitmap).apply {
                drawColor(0xFF22253A.toInt())
                host.draw(this)
            }
            bitmap.captureRoboImage(
                "src/test/screenshots/widget/$moment-${size.label.replace('×', 'x')}.png",
                // Iconițele vectoriale au mici diferențe de antialiasing de la o rulare la alta.
                roborazziOptions = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.005f)),
            )
        }
    }

    // Imaginile 14/16 (noapte), 15 (zi, 12:00), 17 (apus), 18 (răsărit).
    @Test fun noapte() = capture("16-Noapte-ora-22", LocalTime.of(22, 0))
    @Test fun zi() = capture("15-Zi-ora-12", LocalTime.NOON)
    @Test fun apus() = capture("17-Apus", LocalTime.of(16, 31))
    @Test fun rasarit() = capture("18-Rasarit", LocalTime.of(7, 33))
}
