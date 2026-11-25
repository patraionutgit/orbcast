package ro.sfera.meteo.ui.components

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
import ro.sfera.meteo.domain.DemoMoment
import ro.sfera.meteo.domain.DemoSettings
import ro.sfera.meteo.ui.theme.SferaColors
import java.time.LocalTime
import java.time.MonthDay

private val Moments = listOf(
    DemoMoment.Auto to "auto", DemoMoment.Dawn to "răsărit", DemoMoment.Day to "zi",
    DemoMoment.Dusk to "apus", DemoMoment.Night to "noapte",
)
private val Dates = listOf(
    null to "azi", MonthDay.of(3, 21) to "21 martie", MonthDay.of(6, 21) to "21 iunie",
    MonthDay.of(9, 15) to "15 septembrie", MonthDay.of(12, 21) to "21 decembrie",
)
/** Vremea forțată, ca cod WMO; null = din date (mock: parțial înnorat). */
private val Weathers = listOf(
    null to "parțial înnorat", 0 to "senin", 3 to "înnorat", 61 to "ploaie", 73 to "ninsoare",
)

private const val TIME_STEP_MIN = 5

/**
 * Setările ascunse ale modului demo (secțiunea 2): forțează ora, momentul,
 * data și vremea, ca la compararea variantelor din mock-up. Se deschide cu
 * apăsare lungă pe numele localității.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DemoSheet(
    settings: DemoSettings,
    onChange: (DemoSettings) -> Unit,
    onDismiss: () -> Unit,
) {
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
                Text("Mod demo", fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Pill("Resetează", selected = false, enabled = settings.isActive) { onChange(DemoSettings()) }
            }

            Section("Oră") {
                val fixed = settings.fixedTime
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("reală", selected = fixed == null) { onChange(settings.copy(fixedTime = null)) }
                    Pill(
                        text = fixed?.let { "fixă · %02d:%02d".format(it.hour, it.minute) } ?: "fixă",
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
                            thumbColor = SferaColors.SunGold,
                            activeTrackColor = SferaColors.SunGold,
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                            activeTickColor = Color.Transparent,
                            inactiveTickColor = Color.Transparent,
                        ),
                    )
                }
            }

            Section("Moment", enabled = settings.fixedTime == null) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Moments.forEach { (moment, label) ->
                        Pill(label, selected = settings.moment == moment, enabled = settings.fixedTime == null) {
                            onChange(settings.copy(moment = moment))
                        }
                    }
                }
            }

            Section("Dată") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Dates.forEach { (date, label) ->
                        Pill(label, selected = settings.date == date) { onChange(settings.copy(date = date)) }
                    }
                }
            }

            Section("Vreme") {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Weathers.forEach { (code, label) ->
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
            .background(if (selected) Color.White.copy(alpha = 0.28f) else SferaColors.PillFill.copy(alpha = 0.08f))
            .border(1.dp, if (selected) Color.White.copy(alpha = 0.6f) else SferaColors.GlassBorder, shape)
            .clickable(enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 14.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
    }
}
