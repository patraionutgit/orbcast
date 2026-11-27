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
 * Screenshot tests for the widget (section 21.7): the 6 sizes × 4 moments, with the mock
 * data from images 14–18 (25 November 2026, partly cloudy). The Glance widget is
 * turned into RemoteViews (exactly what the launcher receives) and rendered on the JVM.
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
            // On a neutral home-screen background, as in the images (the rounded corners show).
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            Canvas(bitmap).apply {
                drawColor(0xFF22253A.toInt())
                host.draw(this)
            }
            bitmap.captureRoboImage(
                "src/test/screenshots/widget/$moment-${size.label.replace('×', 'x')}.png",
                // The vector icons have small antialiasing differences from one run to another.
                roborazziOptions = RoborazziOptions(compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.005f)),
            )
        }
    }

    // Images 14/16 (night), 15 (day, 12:00), 17 (sunset), 18 (sunrise).
    @Test fun night() = capture("16-Night-10pm", LocalTime.of(22, 0))
    @Test fun day() = capture("15-Day-noon", LocalTime.NOON)
    @Test fun sunset() = capture("17-Sunset", LocalTime.of(16, 31))
    @Test fun sunrise() = capture("18-Sunrise", LocalTime.of(7, 33))
}
