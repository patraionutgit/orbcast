package app.orbcast.weather.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.orbcast.weather.domain.DayPhase
import app.orbcast.weather.domain.Stars

/** Gradientele verticale ale cerului, sus → jos (secțiunea 6). */
fun skyGradient(phase: DayPhase): Array<Pair<Float, Color>> = when (phase) {
    DayPhase.Night -> arrayOf(0f to Color(0xFF070A24), 0.45f to Color(0xFF15184A), 0.80f to Color(0xFF2E2865), 1f to Color(0xFF3B2F70))
    DayPhase.Dawn -> arrayOf(0f to Color(0xFF1B2A5C), 0.30f to Color(0xFF6A4C93), 0.62f to Color(0xFFE0825A), 1f to Color(0xFFF7C27A))
    DayPhase.Day -> arrayOf(0f to Color(0xFF0D3470), 0.40f to Color(0xFF1F5FAE), 0.75f to Color(0xFF4A8ED0), 1f to Color(0xFF79B0DE))
    DayPhase.Dusk -> arrayOf(0f to Color(0xFF1A1446), 0.32f to Color(0xFF4B2B7A), 0.62f to Color(0xFFB24D8E), 1f to Color(0xFFF08A6C))
}

/** Durata crossfade-ului dintre momentele zilei. */
private const val CROSSFADE_MS = 2_500

/** Culoarea de sub straturi (ca fundalul paginii din mock-up), vizibilă doar în timpul tranziției. */
private val SkyBase = Color(0xFF070A24)

/**
 * Cerul fix din spate: cele 4 ceruri suprapuse, fiecare cu alpha 0 sau 1,
 * animat lin în 2,5 s la schimbarea momentului, plus stelele (doar noaptea).
 * Norii, ploaia și ninsoarea sunt în stratul separat ScreenWeatherEffects.
 */
@Composable
fun SkyBackground(phase: DayPhase, modifier: Modifier = Modifier) {
    val brushes = remember { DayPhase.entries.associateWith { Brush.verticalGradient(colorStops = skyGradient(it)) } }
    val alphas = DayPhase.entries.associateWith { p ->
        animateFloatAsState(
            targetValue = if (p == phase) 1f else 0f,
            animationSpec = tween(CROSSFADE_MS),
            label = "sky-$p",
        )
    }
    val stars = remember { Stars.generate() }

    Canvas(modifier) {
        drawRect(SkyBase)
        DayPhase.entries.forEach { p ->
            val a = alphas.getValue(p).value
            if (a > 0f) drawRect(brushes.getValue(p), alpha = a)
        }

        // Stele: apar și dispar odată cu cerul de noapte.
        val starsAlpha = alphas.getValue(DayPhase.Night).value
        if (starsAlpha > 0f) {
            stars.forEach { s ->
                drawCircle(
                    color = Color.White,
                    radius = s.sizeDp.dp.toPx() / 2f,
                    center = Offset(s.x * size.width, s.y * size.height),
                    alpha = s.alpha * starsAlpha,
                )
            }
        }
    }
}
