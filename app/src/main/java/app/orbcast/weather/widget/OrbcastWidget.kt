package app.orbcast.weather.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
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
import androidx.glance.text.TextDecoration
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.flow.first
import app.orbcast.weather.MainActivity
import app.orbcast.weather.R
import app.orbcast.weather.OrbcastApp
import app.orbcast.weather.domain.DayPhase
import app.orbcast.weather.domain.OrbStyleKey
import app.orbcast.weather.domain.Texts
import app.orbcast.weather.domain.WeatherCategory
import app.orbcast.weather.domain.WeatherIcon
import app.orbcast.weather.model.MainUiState
import app.orbcast.weather.model.UiStateBuilder
import java.time.LocalDateTime

/**
 * The "Orbcast" widget (section 21): a single one, resizable between 1×2 and 4×4
 * (R rows × C columns), with one layout for each threshold. Data comes from the
 * same cache as the app and goes through the same logic (UiStateBuilder, Scenes,
 * Rays, Texts); the widget makes no requests of its own.
 */
class OrbcastWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(WidgetSize.entries.map { it.minSize }.toSet())

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val texts = Texts.forLocale(context.resources.configuration.locales[0])
        val state = loadState(context, texts)
        val art = WidgetArt.create(state, context.resources.displayMetrics.density)
        // Schedules the next local redraw (full hour / day-phase boundary).
        WidgetUpdates.scheduleNext(context)
        provideContent { WidgetContent(state, art, texts) }
    }

    private suspend fun loadState(context: Context, texts: Texts): MainUiState? {
        val cached = (context.applicationContext as OrbcastApp).container.repository.cached.first() ?: return null
        return UiStateBuilder.build(
            forecast = cached.forecast,
            placeName = cached.location.name.ifEmpty { texts.currentLocation },
            texts = texts,
            dataNow = LocalDateTime.now(cached.forecast.zone),
        )
    }
}

/**
 * The entries in the widget list, one per size (some launchers, e.g. Xiaomi, show
 * a single size per entry). All of them display the same responsive [OrbcastWidget].
 * [OrbcastWidgetReceiver] is the 2×4 entry (the old name, so already placed widgets keep working).
 */
class OrbcastWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OrbcastWidget()
}
class OrbcastWidget1x2Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OrbcastWidget()
}
class OrbcastWidget2x2Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OrbcastWidget()
}
class OrbcastWidget1x4Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OrbcastWidget()
}
class OrbcastWidget3x4Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OrbcastWidget()
}
class OrbcastWidget4x4Receiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = OrbcastWidget()
}

/**
 * The size thresholds. [minSize] is the size from which the layout is used
 * (smaller than the mock-up size, so phones with small cells don't fall back
 * to a poorer layout); [design] is the mock-up size (dp).
 */
enum class WidgetSize(val label: String, val minSize: DpSize, val design: DpSize) {
    R1C2("1×2", DpSize(110.dp, 50.dp), DpSize(168.dp, 84.dp)),
    R2C2("2×2", DpSize(110.dp, 150.dp), DpSize(168.dp, 180.dp)),
    R1C4("1×4", DpSize(250.dp, 50.dp), DpSize(348.dp, 84.dp)),
    R2C4("2×4", DpSize(250.dp, 150.dp), DpSize(348.dp, 180.dp)),
    R3C4("3×4", DpSize(250.dp, 240.dp), DpSize(348.dp, 276.dp)),
    R4C4("4×4", DpSize(250.dp, 330.dp), DpSize(348.dp, 372.dp));

    companion object {
        /** The largest layout that fits in [size]. */
        fun forSize(size: DpSize): WidgetSize =
            entries.filter { size.width >= it.minSize.width && size.height >= it.minSize.height }
                .maxByOrNull { it.minSize.width.value * 1000 + it.minSize.height.value } ?: R1C2
    }
}

/**
 * The widget's images, drawn once per update and reused by all layouts
 * (same instance = a single bitmap sent to the launcher).
 */
class WidgetArt(val orbs: Map<OrbSpec, Bitmap>, val stars: Bitmap?) {
    companion object {
        fun create(state: MainUiState?, density: Float): WidgetArt {
            // No data: the "empty" orb (pearl, no rays).
            val key = state?.orbStyle ?: OrbStyleKey.Pearl
            val rays = state?.rays
            return WidgetArt(
                orbs = OrbSpec.entries.associateWith { OrbBitmap.render(key, rays, it, density) },
                stars = if (state?.phase == DayPhase.Night) OrbBitmap.stars() else null,
            )
        }
    }
}

// ---------------------------------------------------------------- Content

private val White = ColorProvider(Color.White)
private val Soft = ColorProvider(Color.White.copy(alpha = 0.75f))
private val MinArrow = ColorProvider(Color(0xFFBFE0FF))
private val MaxArrow = ColorProvider(Color(0xFFFFB49A))
private val DividerColor = ColorProvider(Color.White.copy(alpha = 0.18f))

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

private fun style(size: TextUnit, weight: FontWeight = FontWeight.Normal, color: ColorProvider = White, align: TextAlign? = null) =
    TextStyle(color = color, fontSize = size, fontWeight = weight, textAlign = align)

/** The widget for [state] (null = no data yet), at the current size (LocalSize). */
@Composable
fun WidgetContent(state: MainUiState?, art: WidgetArt, texts: Texts) {
    val size = WidgetSize.forSize(LocalSize.current)
    val phase = state?.phase ?: DayPhase.Day
    val description = state?.let {
        val c = it.current
        texts.describeWidget(it.location, c.temperature.removeSuffix("°"), c.condition, c.min.removeSuffix("°"), c.max.removeSuffix("°"))
    } ?: texts.widgetEmpty

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(24.dp)
            .background(ImageProvider(sky(phase)))
            .clickable(actionStartActivity<MainActivity>())
            .semantics { contentDescription = description },
    ) {
        art.stars?.let {
            Image(
                provider = ImageProvider(it),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = ColorFilter.tint(White),
                modifier = GlanceModifier.fillMaxSize(),
            )
        }
        Image(ImageProvider(R.drawable.widget_border), null, GlanceModifier.fillMaxSize(), ContentScale.FillBounds)
        if (state == null) Empty(size, art, texts) else when (size) {
            WidgetSize.R1C2 -> Small(state, art)
            WidgetSize.R2C2 -> Square(state, art)
            WidgetSize.R1C4 -> Band(state, art, texts)
            WidgetSize.R2C4 -> BandWithHours(state, art, texts)
            WidgetSize.R3C4 -> Large(state, art, texts, showDays = false)
            WidgetSize.R4C4 -> Large(state, art, texts, showDays = true)
        }
    }
}

@Composable
private fun Orb(spec: OrbSpec, art: WidgetArt, temperature: String) {
    Box(GlanceModifier.size(spec.sizeDp.dp), contentAlignment = Alignment.Center) {
        Image(ImageProvider(art.orbs.getValue(spec)), null, GlanceModifier.fillMaxSize())
        if (temperature.isNotEmpty()) Text(temperature, style = style(spec.temperatureSp.sp, FontWeight.Bold))
    }
}

/** "↓2°  9°↑", with colored arrows. */
@Composable
private fun MinMax(state: MainUiState, size: TextUnit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("↓", style = style(size, FontWeight.Bold, MinArrow))
        Text(state.current.min, style = style(size, FontWeight.Medium))
        Spacer(GlanceModifier.width(8.dp))
        Text(state.current.max, style = style(size, FontWeight.Medium))
        Text("↑", style = style(size, FontWeight.Bold, MaxArrow))
    }
}

@Composable
private fun Divider() {
    Box(GlanceModifier.fillMaxWidth().height(1.dp).background(DividerColor)) {}
}

/** The next [count] hours, in equal columns. */
@Composable
private fun Hours(state: MainUiState, count: Int = 6) {
    Row(GlanceModifier.fillMaxWidth()) {
        state.hours.take(count).forEach { h ->
            Column(GlanceModifier.defaultWeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(h.time, maxLines = 1, style = style(11.sp, FontWeight.Medium, align = TextAlign.Center))
                Spacer(GlanceModifier.height(3.dp))
                Image(ImageProvider(icon(h.icon)), null, GlanceModifier.size(22.dp))
                Spacer(GlanceModifier.height(3.dp))
                Text(h.temperature, maxLines = 1, style = style(14.sp, FontWeight.Bold, align = TextAlign.Center))
            }
        }
    }
}

/** 1×2: the small orb and the condition with min/max. */
@Composable
private fun Small(state: MainUiState, art: WidgetArt) {
    Row(
        GlanceModifier.fillMaxSize().padding(start = 8.dp, top = 10.dp, end = 12.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Orb(OrbSpec.S64, art, state.current.temperature)
        Spacer(GlanceModifier.width(6.dp))
        Column(GlanceModifier.defaultWeight()) {
            Text(state.current.condition, maxLines = 2, style = style(13.sp, FontWeight.Bold))
            Spacer(GlanceModifier.height(2.dp))
            MinMax(state, 12.sp)
        }
    }
}

/** The next event, underlined and centered (2×4, 3×4, 4×4): "Light rain from 17:00". */
@Composable
private fun NextEventLine(state: MainUiState) {
    Text(
        state.nextEvent.text,
        maxLines = 1,
        style = TextStyle(
            color = White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            textDecoration = TextDecoration.Underline,
        ),
        modifier = GlanceModifier.fillMaxWidth(),
    )
}

/** 2×2: the city, the S88 orb, the condition, min/max and the next event (short form), centered. */
@Composable
private fun Square(state: MainUiState, art: WidgetArt) {
    val event = state.nextEvent
    Column(
        GlanceModifier.fillMaxSize().padding(start = 8.dp, top = 10.dp, end = 8.dp, bottom = 11.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(state.location, maxLines = 1, style = style(12.sp, FontWeight.Bold, align = TextAlign.Center))
        Spacer(GlanceModifier.defaultWeight())
        Orb(OrbSpec.S88, art, state.current.temperature)
        Spacer(GlanceModifier.defaultWeight())
        Text(state.current.condition, maxLines = 1, style = style(13.sp, FontWeight.Bold, align = TextAlign.Center))
        MinMax(state, 12.sp)
        Spacer(GlanceModifier.defaultWeight())
        Row(verticalAlignment = Alignment.CenterVertically) {
            event.category?.let { category ->
                val res = if (category == WeatherCategory.Snow) R.drawable.ic_w_snow else R.drawable.ic_w_rain
                Image(ImageProvider(res), null, GlanceModifier.size(13.dp))
                Spacer(GlanceModifier.width(4.dp))
            }
            Text(event.short, maxLines = 1, style = style(11.sp, FontWeight.Medium))
        }
    }
}

/** The top row of 1×4: the orb, then [BandInfo]. */
@Composable
private fun BandTop(state: MainUiState, art: WidgetArt, texts: Texts, stackedMinMax: Boolean) {
    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Orb(OrbSpec.S64, art, state.current.temperature)
        Spacer(GlanceModifier.width(8.dp))
        BandInfo(state, texts, stackedMinMax)
    }
}

/** The city, the condition, wind + humidity, and min/max. */
@Composable
private fun BandInfo(state: MainUiState, texts: Texts, stackedMinMax: Boolean) {
    val c = state.current
    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(GlanceModifier.defaultWeight()) {
            Text(state.location, maxLines = 1, style = style(14.sp, FontWeight.Bold))
            Text(c.condition, maxLines = 1, style = style(13.sp, FontWeight.Medium))
            Text(texts.windHumidity(c.windDirection, c.wind, c.humidity), maxLines = 1, style = style(11.sp, FontWeight.Medium))
        }
        if (stackedMinMax) {
            Column(horizontalAlignment = Alignment.End) {
                Row {
                    Text(c.max, style = style(13.sp, FontWeight.Bold))
                    Text("↑", style = style(13.sp, FontWeight.Bold, MaxArrow))
                }
                Row {
                    Text(c.min, style = style(13.sp, FontWeight.Bold))
                    Text("↓", style = style(13.sp, FontWeight.Bold, MinArrow))
                }
            }
        } else {
            MinMax(state, 13.sp)
        }
    }
}

/** 1×4: the band with the orb, details and min/max on two lines. */
@Composable
private fun Band(state: MainUiState, art: WidgetArt, texts: Texts) {
    Box(
        GlanceModifier.fillMaxSize().padding(start = 8.dp, top = 10.dp, end = 16.dp, bottom = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) { BandTop(state, art, texts, stackedMinMax = true) }
}

/**
 * 2×4: the big S100 orb on the left; on the right the details and the next 4 hours;
 * the next event underneath.
 */
@Composable
private fun BandWithHours(state: MainUiState, art: WidgetArt, texts: Texts) {
    Column(GlanceModifier.fillMaxSize().padding(start = 6.dp, top = 6.dp, end = 14.dp, bottom = 9.dp)) {
        Spacer(GlanceModifier.defaultWeight())
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Orb(OrbSpec.S100, art, state.current.temperature)
            Spacer(GlanceModifier.width(8.dp))
            Column(GlanceModifier.defaultWeight()) {
                BandInfo(state, texts, stackedMinMax = true)
                Spacer(GlanceModifier.height(6.dp))
                Divider()
                Spacer(GlanceModifier.height(6.dp))
                Hours(state, count = 4)
            }
        }
        Spacer(GlanceModifier.defaultWeight())
        NextEventLine(state)
    }
}

/** 3×4 (with the summary row) and 4×4 (with the next 4 days). */
@Composable
private fun Large(state: MainUiState, art: WidgetArt, texts: Texts, showDays: Boolean) {
    val c = state.current
    Column(GlanceModifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Orb(OrbSpec.S110, art, c.temperature)
            Spacer(GlanceModifier.width(12.dp))
            Column(GlanceModifier.defaultWeight()) {
                Text(state.location, maxLines = 1, style = style(15.sp, FontWeight.Bold))
                Text(c.condition, maxLines = 1, style = style(17.sp, FontWeight.Bold))
                MinMax(state, 13.sp)
                Text(texts.windHumidity(c.windDirection, c.wind, c.humidity), maxLines = 1, style = style(11.sp, FontWeight.Medium))
                Text(
                    texts.sunLineShort(state.sun.sunrise, state.sun.sunset, state.sun.daylight),
                    maxLines = 1,
                    style = style(11.sp, FontWeight.Medium),
                )
            }
        }
        // 4×4 has a lot of content: fixed spacing, so all 4 days fit;
        // 3×4 splits the remaining space evenly.
        if (showDays) Spacer(GlanceModifier.height(8.dp)) else Spacer(GlanceModifier.defaultWeight())
        Divider()
        if (showDays) Spacer(GlanceModifier.height(6.dp)) else Spacer(GlanceModifier.defaultWeight())
        // Separate column: Glance accepts at most 10 children in a Row/Column.
        Column(GlanceModifier.fillMaxWidth()) {
            Hours(state)
            Spacer(GlanceModifier.height(if (showDays) 6.dp else 14.dp))
            NextEventLine(state)
        }
        if (showDays) {
            Spacer(GlanceModifier.height(6.dp))
            Divider()
            Spacer(GlanceModifier.height(3.dp))
            // 52 dp fits the Romanian names („Mâine”); longer ones („Tomorrow”) get a wider column.
            val dayWidth = if (state.days.take(4).any { it.name.length > 6 }) 72.dp else 52.dp
            // Separate column: Glance accepts at most 10 children in a Row/Column.
            Column(GlanceModifier.fillMaxWidth()) { state.days.take(4).forEach { d ->
                Row(GlanceModifier.fillMaxWidth().height(27.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(d.name, maxLines = 1, style = style(13.sp, FontWeight.Bold), modifier = GlanceModifier.width(dayWidth))
                    Box(GlanceModifier.width(26.dp), contentAlignment = Alignment.CenterStart) {
                        Image(ImageProvider(icon(d.icon)), null, GlanceModifier.size(20.dp))
                    }
                    Spacer(GlanceModifier.width(6.dp))
                    Text(d.label, maxLines = 1, style = style(13.sp, FontWeight.Medium), modifier = GlanceModifier.defaultWeight())
                    Text(d.max, style = style(13.sp, FontWeight.Bold))
                    Text("/${d.min}", style = style(13.sp, FontWeight.Bold, Soft))
                }
            } }
        } else {
            Spacer(GlanceModifier.height(2.dp))
        }
    }
}

/** No data: the "empty" orb and "Tap to load the weather". */
@Composable
private fun Empty(size: WidgetSize, art: WidgetArt, texts: Texts) {
    val small = size == WidgetSize.R1C2 || size == WidgetSize.R1C4
    Row(
        GlanceModifier.fillMaxSize().padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Orb(if (small) OrbSpec.S64 else OrbSpec.S100, art, "")
        Spacer(GlanceModifier.width(10.dp))
        Text(texts.widgetEmpty, maxLines = 3, style = style(13.sp, FontWeight.Medium))
    }
}
