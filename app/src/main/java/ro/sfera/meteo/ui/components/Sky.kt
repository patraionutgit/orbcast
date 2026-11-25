package ro.sfera.meteo.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import ro.sfera.meteo.domain.DayPhase

/** Gradientele verticale ale cerului, sus → jos (secțiunea 6). */
fun skyGradient(phase: DayPhase): Array<Pair<Float, Color>> = when (phase) {
    DayPhase.Night -> arrayOf(0f to Color(0xFF070A24), 0.45f to Color(0xFF15184A), 0.80f to Color(0xFF2E2865), 1f to Color(0xFF3B2F70))
    DayPhase.Dawn -> arrayOf(0f to Color(0xFF1B2A5C), 0.30f to Color(0xFF6A4C93), 0.62f to Color(0xFFE0825A), 1f to Color(0xFFF7C27A))
    DayPhase.Day -> arrayOf(0f to Color(0xFF0D3470), 0.40f to Color(0xFF1F5FAE), 0.75f to Color(0xFF4A8ED0), 1f to Color(0xFF79B0DE))
    DayPhase.Dusk -> arrayOf(0f to Color(0xFF1A1446), 0.32f to Color(0xFF4B2B7A), 0.62f to Color(0xFFB24D8E), 1f to Color(0xFFF08A6C))
}

/** Norii de pe tot ecranul pentru „parțial înnorat” (secțiunea 9B). */
private val PartlyCloudyScreenClouds = listOf(
    CloudSpec(top = 90f, scale = 1.3f, durationS = 70f, delayS = 10f, opacity = 0.22f),
    CloudSpec(top = 700f, scale = 1.0f, durationS = 85f, delayS = 50f, opacity = 0.16f),
)

/** Înălțimea paginii lungi din mock-up, pe care sunt date pozițiile norilor. */
private const val MOCK_PAGE_HEIGHT = 1860f

/**
 * Fundalul fix: cerul + norii de pe tot ecranul. În Etapa 1 e un singur cadru
 * static (zi, parțial înnorat); crossfade-ul vine în Etapa 3, animația în Etapa 5.
 */
@Composable
fun SkyBackground(phase: DayPhase, modifier: Modifier = Modifier) {
    val stops = remember(phase) { skyGradient(phase) }
    val path = remember { cloudPath() }
    Canvas(modifier) {
        drawRect(Brush.verticalGradient(colorStops = stops))
        val nightDim = if (phase == DayPhase.Night) 0.6f else 1f
        PartlyCloudyScreenClouds.forEach { spec ->
            // Pe ecran fix, pozițiile se distribuie proporțional pe înălțimea vizibilă.
            val top = spec.top / MOCK_PAGE_HEIGHT * size.height
            drawCloud(
                path = path,
                left = spec.xAt(timeS = 0f, from = -260f, to = 420f).dp.toPx(),
                top = top,
                scale = spec.scale,
                color = Color.White,
                alpha = spec.opacity * nightDim,
            )
        }
    }
}
