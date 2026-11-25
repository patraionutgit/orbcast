package ro.sfera.meteo.ui.components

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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import ro.sfera.meteo.model.DayForecast
import ro.sfera.meteo.model.HourForecast
import ro.sfera.meteo.domain.WeatherCodes
import ro.sfera.meteo.domain.WeatherIcon
import ro.sfera.meteo.ui.icons.SferaIcons
import ro.sfera.meteo.ui.theme.LocalTexts
import ro.sfera.meteo.ui.theme.SferaColors

/** Cardul „Următoarele 8 ore”: coloane de 58, scroll orizontal (secțiunea 12). */
@Composable
fun HourlyCard(hours: List<HourForecast>, onMore: () -> Unit, modifier: Modifier = Modifier) {
    GlassCard(modifier) {
        CardHeader(SferaIcons.Clock, LocalTexts.current.next8Hours, onMore)
        LazyRow(
            contentPadding = PaddingValues(start = 6.dp, end = 6.dp, top = 14.dp, bottom = 16.dp),
        ) {
            items(hours) { HourColumn(it) }
        }
    }
}

@Composable
private fun HourColumn(h: HourForecast) {
    val texts = LocalTexts.current
    Column(
        modifier = Modifier
            .width(58.dp)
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
            Icon(SferaIcons.DropFilled, null, Modifier.size(10.dp), tint = Color.Unspecified)
            Spacer(Modifier.width(2.dp))
            Text(
                h.precipitation,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = SferaColors.RainText,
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

/** Cardul „Următoarele 14 zile”: rezumat + 14 rânduri (secțiunea 13). */
@Composable
fun DailyCard(
    summary: String,
    days: List<DayForecast>,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier) {
        CardHeader(SferaIcons.Calendar, LocalTexts.current.next14Days, onMore)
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
        Divider(SferaColors.DividerStrong)
        Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp)) {
            days.forEachIndexed { i, day ->
                DayRow(day)
                if (i != days.lastIndex) Divider(SferaColors.DividerSoft)
            }
        }
    }
}

@Composable
private fun DayRow(d: DayForecast) {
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
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.width(56.dp)) {
            Text(
                d.date,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 1.25.em,
                modifier = Modifier.alpha(0.9f),
            )
            Text(d.name, fontSize = 16.sp, fontWeight = FontWeight.Bold, lineHeight = 1.25.em, maxLines = 1)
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
                    color = SferaColors.RainText,
                )
            }
        }
        Text(
            text = d.label,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
    WeatherIcon.Sun -> SferaIcons.Sun
    WeatherIcon.Moon -> SferaIcons.Moon
    WeatherIcon.PartlyDay -> SferaIcons.PartlyDay
    WeatherIcon.PartlyNight -> SferaIcons.PartlyNight
    WeatherIcon.Cloud -> SferaIcons.Cloud
    WeatherIcon.Rain -> SferaIcons.Rain
    WeatherIcon.Snow -> SferaIcons.Snow
}
