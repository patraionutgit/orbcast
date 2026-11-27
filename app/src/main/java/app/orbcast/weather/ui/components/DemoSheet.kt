package app.orbcast.weather.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.orbcast.weather.domain.DemoMoment
import app.orbcast.weather.domain.DemoSettings
import app.orbcast.weather.domain.WeatherCodes
import app.orbcast.weather.ui.theme.LocalTexts
import app.orbcast.weather.ui.theme.OrbcastColors
import java.time.LocalTime
import java.time.MonthDay

/** The dates from the mock-up: today (null), equinoxes and solstices. */
private val Dates = listOf(null, MonthDay.of(3, 21), MonthDay.of(6, 21), MonthDay.of(9, 15), MonthDay.of(12, 21))

/** Forced weather, as a WMO code; null = the real one. */
private val Weathers = listOf(null, 0, 2, 3, 61, 73)

private const val TIME_STEP_MIN = 5

/**
 * The hidden demo mode settings (section 2): force the time, time of day,
 * date and weather, for comparing the mock-up variants. Opened with a
 * long press on the place name.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DemoSheet(
    settings: DemoSettings,
    onChange: (DemoSettings) -> Unit,
    onDismiss: () -> Unit,
) {
    val texts = LocalTexts.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xF0141A3C),
        scrimColor = Color.Black.copy(alpha = 0.3f),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(texts.demoTitle, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Pill(texts.demoReset, selected = false, enabled = settings.isActive) { onChange(DemoSettings()) }
            }

            Section(texts.demoTime) {
                val fixed = settings.fixedTime
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(texts.demoTimeReal, selected = fixed == null) { onChange(settings.copy(fixedTime = null)) }
                    Pill(
                        text = fixed?.let { "${texts.demoTimeFixed} · %02d:%02d".format(it.hour, it.minute) } ?: texts.demoTimeFixed,
                        selected = fixed != null,
                    ) { onChange(settings.copy(fixedTime = fixed ?: LocalTime.NOON)) }
                }
                if (fixed != null) {
                    val minutes = fixed.hour * 60 + fixed.minute
                    Slider(
                        value = minutes.toFloat(),
                        onValueChange = { v ->
                            val m = (v / TIME_STEP_MIN).toInt() * TIME_STEP_MIN
                            onChange(settings.copy(fixedTime = LocalTime.of(m / 60, m % 60)))
                        },
                        valueRange = 0f..(24 * 60 - TIME_STEP_MIN).toFloat(),
                        steps = 24 * 60 / TIME_STEP_MIN - 2,
                        colors = SliderDefaults.colors(
                            thumbColor = OrbcastColors.SunGold,
                            activeTrackColor = OrbcastColors.SunGold,
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                            activeTickColor = Color.Transparent,
                            inactiveTickColor = Color.Transparent,
                        ),
                    )
                }
            }

            Section(texts.demoMoment, enabled = settings.fixedTime == null) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DemoMoment.entries.forEach { moment ->
                        Pill(
                            texts.demoMomentName(moment),
                            selected = settings.moment == moment,
                            enabled = settings.fixedTime == null,
                        ) { onChange(settings.copy(moment = moment)) }
                    }
                }
            }

            Section(texts.demoDate) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Dates.forEach { date ->
                        val label = date?.let { texts.longDate(it.atYear(2026)) } ?: texts.today.lowercase()
                        Pill(label, selected = settings.date == date) { onChange(settings.copy(date = date)) }
                    }
                }
            }

            Section(texts.demoWeather) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Weathers.forEach { code ->
                        val label = code?.let { texts.condition(WeatherCodes.condition(it).kind).lowercase() } ?: "auto"
                        Pill(label, selected = settings.weatherCode == code) { onChange(settings.copy(weatherCode = code)) }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun Section(title: String, enabled: Boolean = true, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.alpha(if (enabled) 1f else 0.5f),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.alpha(0.8f))
        content()
    }
}

@Composable
private fun Pill(text: String, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(shape)
            .background(if (selected) Color.White.copy(alpha = 0.28f) else OrbcastColors.PillFill.copy(alpha = 0.08f))
            .border(1.dp, if (selected) Color.White.copy(alpha = 0.6f) else OrbcastColors.GlassBorder, shape)
            .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 14.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
    }
}
