package app.orbcast.weather.ui.effects

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.EaseIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.orbcast.weather.domain.Particles
import app.orbcast.weather.domain.WeatherCategory
import app.orbcast.weather.ui.components.ORB_TRANSITION_MS
import app.orbcast.weather.ui.components.WeatherClouds
import app.orbcast.weather.ui.components.cloudPath
import app.orbcast.weather.ui.components.drawCloud

private val OrbDropColor = Color(220, 238, 255)
private val ScreenDropColor = Color(200, 225, 255)

/** Durata trecerii între seturile de efecte când se schimbă vremea. */
private const val SWAP_MS = ORB_TRANSITION_MS

/** Durata atenuării de noapte (aceeași cu crossfade-ul cerului). */
private const val NIGHT_DIM_MS = 2_500

/** Legănarea fulgilor pe ecran (±14), la 0%, 25%, 50%, 75%, 100% din cădere. */
private val ScreenFlakeSway = floatArrayOf(0f, 14f, -8f, 12f, -4f)

/**
 * (A) Efectele din sferă (secțiunea 9A): nori, picături „pe sticlă”, fulgi.
 * Se pune într-un container decupat la cerc, sub texte.
 */
@Composable
fun OrbWeatherEffects(category: WeatherCategory, modifier: Modifier = Modifier) {
    val time = LocalEffectTime.current
    val density = LocalDensity.current
    val cloud = remember { cloudPath() }
    Crossfade(category, animationSpec = tween(SWAP_MS), modifier = modifier, label = "orb-effects") { cat ->
        val clouds = remember(cat) { WeatherClouds.inOrb(cat) }
        val cloudColor = WeatherClouds.color(cat)
        val drops = remember(cat) { if (cat == WeatherCategory.Rain) Particles.orbDrops() else emptyList() }
        val flakes = remember(cat) { if (cat == WeatherCategory.Snow) Particles.orbFlakes() else emptyList() }
        // Gradientele picăturilor, create o singură dată (fără alocări la fiecare cadru).
        val dropBrushes = remember(drops, density) {
            drops.map { d ->
                Brush.verticalGradient(
                    0f to OrbDropColor.copy(alpha = 0.15f),
                    1f to OrbDropColor.copy(alpha = 0.9f),
                    startY = 0f,
                    endY = with(density) { d.length.dp.toPx() },
                )
            }
        }

        Canvas(Modifier.fillMaxSize()) {
            val t = time.floatValue
            // Norii: stânga → dreapta, liniar, în buclă (translateX −170 → +330).
            clouds.forEach { spec ->
                drawCloud(
                    path = cloud,
                    left = spec.xAt(t, from = -170f, to = 330f).dp.toPx(),
                    top = spec.top.dp.toPx(),
                    scale = spec.scale,
                    color = cloudColor,
                    alpha = spec.opacity,
                )
            }
            // Picături care alunecă pe sticlă: −40 → +330, ease-in;
            // opacitate 0 → 0,9 (la 12%) → 0,5 la final.
            val dropWidth = 3.dp.toPx()
            val corner = CornerRadius(2.dp.toPx())
            drops.forEachIndexed { i, d ->
                val p = Particles.progress(t, d.durationS, d.delayS)
                val y = (-40f + 370f * EaseIn.transform(p)).dp.toPx()
                val alpha = if (p < 0.12f) {
                    0.9f * EaseIn.transform(p / 0.12f)
                } else {
                    0.9f - 0.4f * EaseIn.transform((p - 0.12f) / 0.88f)
                }
                translate(d.x.dp.toPx(), y) {
                    drawRoundRect(dropBrushes[i], size = Size(dropWidth, d.length.dp.toPx()), cornerRadius = corner, alpha = alpha)
                }
            }
            // Fulgi cu legănare: (0,−20) → (9,150) → (−6,330), liniar.
            flakes.forEach { f ->
                val p = Particles.progress(t, f.durationS, f.delayS)
                val dx: Float
                val dy: Float
                if (p < 0.5f) {
                    val q = p / 0.5f
                    dx = 9f * q
                    dy = -20f + 170f * q
                } else {
                    val q = (p - 0.5f) / 0.5f
                    dx = 9f - 15f * q
                    dy = 150f + 180f * q
                }
                val r = f.size / 2f
                drawCircle(
                    color = Color.White,
                    radius = r.dp.toPx(),
                    center = Offset((f.x + dx + r).dp.toPx(), (dy + r).dp.toPx()),
                    alpha = f.alpha,
                )
            }
        }
    }
}

/**
 * (B) Efectele de pe tot ecranul (secțiunea 9B): nori mari, ploaie, ninsoare,
 * peste cer și stele, sub conținut. Noaptea, norii × 0,6 și ploaia mai stinsă.
 */
@Composable
fun ScreenWeatherEffects(category: WeatherCategory, isNight: Boolean, modifier: Modifier = Modifier) {
    val time = LocalEffectTime.current
    val density = LocalDensity.current
    val cloud = remember { cloudPath() }
    val nightDim by animateFloatAsState(
        targetValue = if (isNight) WeatherClouds.NIGHT_DIM else 1f,
        animationSpec = tween(NIGHT_DIM_MS),
        label = "effects-night-dim",
    )
    Crossfade(category, animationSpec = tween(SWAP_MS), modifier = modifier, label = "screen-effects") { cat ->
        val clouds = remember(cat) { WeatherClouds.onScreen(cat) }
        val cloudColor = WeatherClouds.color(cat)
        val drops = remember(cat) { if (cat == WeatherCategory.Rain) Particles.screenDrops() else emptyList() }
        val flakes = remember(cat) { if (cat == WeatherCategory.Snow) Particles.screenFlakes() else emptyList() }
        val dropBrushes = remember(drops, density) {
            drops.map { d ->
                Brush.verticalGradient(
                    0f to ScreenDropColor.copy(alpha = 0f),
                    1f to ScreenDropColor,
                    startY = 0f,
                    endY = with(density) { d.length.dp.toPx() },
                )
            }
        }

        Canvas(Modifier.fillMaxSize()) {
            val t = time.floatValue
            val h = size.height
            // Nori: traseu −260 → +420; „top” de pe pagina lungă, distribuit pe ecran.
            clouds.forEach { spec ->
                drawCloud(
                    path = cloud,
                    left = spec.xAt(t, from = -260f, to = 420f).dp.toPx(),
                    top = spec.top / WeatherClouds.PAGE_HEIGHT * h,
                    scale = spec.scale,
                    color = cloudColor,
                    alpha = spec.opacity * nightDim,
                )
            }
            // Ploaie: cade vertical pe toată înălțimea, liniar;
            // transparent → rgba(200,225,255, 0,70 zi / 0,48 noapte).
            val dropAlpha = 0.55f * nightDim + 0.15f
            val dropWidth = 2.dp.toPx()
            val corner = CornerRadius(1.dp.toPx())
            val dropTravel = h + 100.dp.toPx()
            drops.forEachIndexed { i, d ->
                val p = Particles.progress(t, d.durationS, d.delayS)
                translate(d.x * size.width, -60.dp.toPx() + dropTravel * p) {
                    drawRoundRect(dropBrushes[i], size = Size(dropWidth, d.length.dp.toPx()), cornerRadius = corner, alpha = dropAlpha)
                }
            }
            // Ninsoare: cădere lentă cu legănare stânga-dreapta (±14).
            val flakeTravel = h + 60.dp.toPx()
            flakes.forEach { f ->
                val p = Particles.progress(t, f.durationS, f.delayS)
                val seg = (p * 4f).toInt().coerceAtMost(3)
                val q = p * 4f - seg
                val dx = ScreenFlakeSway[seg] + (ScreenFlakeSway[seg + 1] - ScreenFlakeSway[seg]) * q
                val r = (f.size / 2f).dp.toPx()
                drawCircle(
                    color = Color.White,
                    radius = r,
                    center = Offset(f.x * size.width + dx.dp.toPx() + r, -30.dp.toPx() + flakeTravel * p + r),
                    alpha = f.alpha,
                )
            }
        }
    }
}
