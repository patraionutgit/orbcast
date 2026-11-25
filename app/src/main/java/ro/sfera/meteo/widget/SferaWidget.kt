package ro.sfera.meteo.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.flow.first
import ro.sfera.meteo.MainActivity
import ro.sfera.meteo.R
import ro.sfera.meteo.SferaApp
import ro.sfera.meteo.domain.DayPhase
import ro.sfera.meteo.domain.Texts
import ro.sfera.meteo.domain.WeatherIcon
import ro.sfera.meteo.model.MainUiState
import ro.sfera.meteo.model.UiStateBuilder
import java.time.LocalDateTime

/**
 * Widget-ul mediu (4×2): sfera în miniatură cu temperatura, apoi localitatea,
 * starea, rândul-rezumat și următoarele 5 ore, pe cerul momentului zilei.
 * Folosește ultimele date din cache (fără request propriu); la atingere
 * deschide aplicația.
 */
class SferaWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val texts = Texts.forLocale(context.resources.configuration.locales[0])
        val state = loadState(context, texts)
        val orb = state?.let {
            OrbBitmap.render(it.orbStyle, it.rays, (ORB_SIZE_DP * context.resources.displayMetrics.density).toInt())
        }
        provideContent {
            if (state == null || orb == null) Empty(texts) else Content(state, orb, texts)
        }
    }

    private suspend fun loadState(context: Context, texts: Texts): MainUiState? {
        val cached = (context.applicationContext as SferaApp).container.repository.cached.first() ?: return null
        val now = LocalDateTime.now(cached.forecast.zone)
        return UiStateBuilder.build(
            forecast = cached.forecast,
            placeName = cached.location.name.ifEmpty { texts.currentLocation },
            texts = texts,
            dataNow = now,
        )
    }

    companion object {
        const val ORB_SIZE_DP = 92
    }
}

class SferaWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SferaWidget()
}

private val White = ColorProvider(Color.White)
private val Soft = ColorProvider(Color.White.copy(alpha = 0.8f))

private fun sky(phase: DayPhase) = when (phase) {
    DayPhase.Night -> R.drawable.widget_sky_night
    DayPhase.Dawn -> R.drawable.widget_sky_dawn
    DayPhase.Day -> R.drawable.widget_sky_day
    DayPhase.Dusk -> R.drawable.widget_sky_dusk
}

private fun icon(icon: WeatherIcon) = when (icon) {
    WeatherIcon.Sun -> R.drawable.ic_w_sun
    WeatherIcon.Moon -> R.drawable.ic_w_moon
    WeatherIcon.PartlyDay -> R.drawable.ic_w_partly_day
    WeatherIcon.PartlyNight -> R.drawable.ic_w_partly_night
    WeatherIcon.Cloud -> R.drawable.ic_w_cloud
    WeatherIcon.Rain -> R.drawable.ic_w_rain
    WeatherIcon.Snow -> R.drawable.ic_w_snow
}

@Composable
private fun Content(state: MainUiState, orb: Bitmap, texts: Texts) {
    val c = state.current
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(sky(state.phase)))
            .clickable(actionStartActivity<MainActivity>())
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .semantics {
                contentDescription = "${state.location}. ${c.temperature} ${c.condition}. ${state.summary}"
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Sfera cu temperatura în mijloc.
        Box(GlanceModifier.size(SferaWidget.ORB_SIZE_DP.dp), contentAlignment = Alignment.Center) {
            Image(ImageProvider(orb), contentDescription = null, modifier = GlanceModifier.fillMaxSize())
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(c.temperature, style = TextStyle(color = White, fontSize = 26.sp, fontWeight = FontWeight.Medium))
                Image(ImageProvider(icon(c.icon)), contentDescription = null, modifier = GlanceModifier.size(18.dp))
            }
        }
        Spacer(GlanceModifier.width(10.dp))
        Column(GlanceModifier.defaultWeight().fillMaxHeight()) {
            Text(
                state.location,
                maxLines = 1,
                style = TextStyle(color = White, fontSize = 15.sp, fontWeight = FontWeight.Bold),
            )
            Text(
                "${c.condition} · ↓${c.min} ↑${c.max}",
                maxLines = 1,
                style = TextStyle(color = White, fontSize = 12.sp, fontWeight = FontWeight.Medium),
            )
            Text(state.summary, maxLines = 1, style = TextStyle(color = Soft, fontSize = 11.sp))
            Spacer(GlanceModifier.defaultWeight())
            Row(GlanceModifier.fillMaxWidth()) {
                state.hours.take(5).forEach { h ->
                    Column(GlanceModifier.defaultWeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(h.time, maxLines = 1, style = TextStyle(color = Soft, fontSize = 10.sp, textAlign = TextAlign.Center))
                        Spacer(GlanceModifier.height(2.dp))
                        Image(ImageProvider(icon(h.icon)), contentDescription = null, modifier = GlanceModifier.size(20.dp))
                        Spacer(GlanceModifier.height(2.dp))
                        Text(
                            h.temperature,
                            maxLines = 1,
                            style = TextStyle(color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Empty(texts: Texts) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_sky_day))
            .clickable(actionStartActivity<MainActivity>())
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(texts.widgetEmpty, style = TextStyle(color = White, fontSize = 14.sp, textAlign = TextAlign.Center))
    }
}
