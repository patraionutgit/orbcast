package app.orbcast.weather.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.orbcast.weather.model.DayForecast
import app.orbcast.weather.model.HourForecast
import app.orbcast.weather.domain.WeatherCodes
import app.orbcast.weather.domain.WeatherIcon
import app.orbcast.weather.ui.icons.OrbcastIcons
import app.orbcast.weather.ui.theme.LocalTexts
import app.orbcast.weather.ui.theme.OrbcastColors

/** Lățimea unei coloane de oră din design; crește cu fontul mărit din sistem. */
private val HourColumnWidth = 58.dp

/** Lățimea minimă a coloanei cu data și ziua din lista pe 14 zile. */
private val DateColumnMinWidth = 56.dp

/** Lățimea maximă a coloanei cu data, la font normal (se înmulțește cu scara fontului). */
private val DateColumnMaxWidth = 64.dp

/** Orele afișate implicit; „Mai mult” le arată pe toate (24). */
const val HOURS_COLLAPSED = 8

/** Zilele afișate implicit; „Mai mult” le arată pe toate (14). */
const val DAYS_COLLAPSED = 7

/**
 * Cardul „Următoarele 8 ore” (secțiunea 12): coloane de 58, scroll orizontal.
 * „Mai mult” extinde la 24 de ore („Următoarele 24 de ore”, buton „Mai puțin”).
 */
@Composable
fun HourlyCard(
    hours: List<HourForecast>,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val texts = LocalTexts.current
    val isExpanded = expanded && hours.size > HOURS_COLLAPSED
    val shown = if (isExpanded) hours else hours.take(HOURS_COLLAPSED)
    GlassCard(modifier) {
        CardHeader(
            icon = OrbcastIcons.Clock,
            title = if (isExpanded) texts.next24Hours else texts.next8Hours,
            onMore = { if (hours.size > HOURS_COLLAPSED) expanded = !expanded },
            expanded = isExpanded,
        )
        LazyRow(
            contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 14.dp, bottom = 16.dp),
        ) {
            items(shown) { HourColumn(it) }
        }
    }
}

@Composable
private fun HourColumn(h: HourForecast) {
    val texts = LocalTexts.current
    Column(
        modifier = Modifier
            .width(HourColumnWidth * LocalDensity.current.fontScale.coerceAtLeast(1f))
            .clearAndSetSemantics {
                contentDescription = texts.describeHour(
                    time = h.time,
                    condition = texts.condition(WeatherCodes.kindOf(h.icon)),
                    temperature = h.temperature.removeSuffix("°"),
                    precipitation = h.precipitation,
                    wind = h.wind,
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(h.time, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Box(Modifier.height(30.dp), contentAlignment = Alignment.Center) {
            Icon(smallIcon(h.icon), null, Modifier.size(30.dp), tint = Color.Unspecified)
        }
        Text(h.temperature, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(OrbcastIcons.DropFilled, null, Modifier.size(10.dp), tint = Color.Unspecified)
            Spacer(Modifier.width(2.dp))
            Text(
                h.precipitation,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = OrbcastColors.RainText,
            )
        }
        Text(
            h.wind,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.alpha(0.9f),
        )
    }
}

/**
 * Cardul „Următoarele 7 zile” (secțiunea 13): rezumat + 7 rânduri; „Mai mult” extinde
 * animat (animateContentSize) la 14 („Următoarele 14 zile”, buton „Mai puțin”).
 */
@Composable
fun DailyCard(
    summary: String,
    days: List<DayForecast>,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
) {
    var expanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val isExpanded = expanded && days.size > DAYS_COLLAPSED
    val shown = if (isExpanded) days else days.take(DAYS_COLLAPSED)
    // Coloana cu data și ziua: minim 56 (design), cât e nevoie pentru cel mai lung nume
    // („Tomorrow”, font mărit), dar cel mult 64 × scara fontului, ca starea vremii să
    // aibă loc; ce nu încape se micșorează (vezi DayRow).
    val measurer = rememberTextMeasurer()
    val baseStyle = LocalTextStyle.current
    val density = LocalDensity.current
    val dateColumnWidth = remember(days, density, baseStyle) {
        val widest = days.maxOfOrNull { d ->
            maxOf(
                measurer.measure(d.name, baseStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold)).size.width,
                measurer.measure(d.date, baseStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold)).size.width,
            )
        } ?: 0
        val needed = with(density) { widest.toDp() + 2.dp }
        val cap = DateColumnMaxWidth * density.fontScale.coerceAtLeast(1f)
        needed.coerceIn(DateColumnMinWidth, maxOf(DateColumnMinWidth, cap))
    }
    GlassCard(modifier) {
        CardHeader(
            icon = OrbcastIcons.Calendar,
            title = if (isExpanded) LocalTexts.current.next14Days else LocalTexts.current.next7Days,
            onMore = { if (days.size > DAYS_COLLAPSED) expanded = !expanded },
            expanded = isExpanded,
        )
        Text(
            text = summary,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 1.35.em,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        )
        Divider(OrbcastColors.DividerStrong)
        Column(
            Modifier
                .animateContentSize()
                .padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
        ) {
            shown.forEachIndexed { i, day ->
                DayRow(day, dateColumnWidth)
                if (i != shown.lastIndex) Divider(OrbcastColors.DividerSoft)
            }
        }
    }
}

@Composable
private fun DayRow(d: DayForecast, dateColumnWidth: Dp) {
    val showRain = d.precipitationPercent >= 30
    val texts = LocalTexts.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 66.dp)
            .clearAndSetSemantics {
                contentDescription = texts.describeDay(
                    name = d.name,
                    date = d.date,
                    condition = d.label,
                    max = d.max.removeSuffix("°"),
                    min = d.min.removeSuffix("°"),
                    precipitation = d.precipitationPercent.takeIf { showRain },
                )
            },
        verticalAlignment = Alignment.CenterVertically,
        // La font mare, spațiile dintre coloane se strâng ca să rămână loc pentru text.
        horizontalArrangement = Arrangement.spacedBy(if (LocalDensity.current.fontScale > 1.15f) 8.dp else 12.dp),
    ) {
        val style = LocalTextStyle.current
        Column(Modifier.width(dateColumnWidth)) {
            Text(
                d.date,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 1.25.em,
                maxLines = 1,
                modifier = Modifier.alpha(0.9f),
            )
            BasicText(
                text = d.name,
                style = style.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold, lineHeight = 1.25.em),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 16.sp, stepSize = 0.5.sp),
            )
        }
        Column(
            modifier = Modifier.width(44.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(smallIcon(d.icon), null, Modifier.size(28.dp), tint = Color.Unspecified)
            if (showRain) {
                Text(
                    "${d.precipitationPercent}%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = OrbcastColors.RainText,
                )
            }
        }
        // Starea se micșorează (17 → 11 sp) înainte să fie tăiată cu „…”.
        BasicText(
            text = d.label,
            style = style.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 17.sp, stepSize = 0.5.sp),
            modifier = Modifier.weight(1f),
        )
        Text(
            text = buildAnnotatedString {
                append(d.max)
                withStyle(SpanStyle(color = Color.White.copy(alpha = 0.75f), fontWeight = FontWeight.SemiBold)) {
                    append("/${d.min}")
                }
            },
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

fun smallIcon(icon: WeatherIcon): ImageVector = when (icon) {
    WeatherIcon.Sun -> OrbcastIcons.Sun
    WeatherIcon.Moon -> OrbcastIcons.Moon
    WeatherIcon.PartlyDay -> OrbcastIcons.PartlyDay
    WeatherIcon.PartlyNight -> OrbcastIcons.PartlyNight
    WeatherIcon.Cloud -> OrbcastIcons.Cloud
    WeatherIcon.Rain -> OrbcastIcons.Rain
    WeatherIcon.Snow -> OrbcastIcons.Snow
}
