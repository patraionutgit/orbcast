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

/** Duration of the transition between effect sets when the weather changes. */
private const val SWAP_MS = ORB_TRANSITION_MS

/** Duration of the night dimming (same as the sky crossfade). */
private const val NIGHT_DIM_MS = 2_500

/** Sway of the on-screen flakes (±14), at 0%, 25%, 50%, 75%, 100% of the fall. */
private val ScreenFlakeSway = floatArrayOf(0f, 14f, -8f, 12f, -4f)

/**
 * (A) The effects inside the orb (section 9A): clouds, drops "on glass", flakes.
 * Placed in a container clipped to a circle, under the text.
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
        // Drop gradients, created only once (no allocations on every frame).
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
            // Clouds: left → right, linear, looping (translateX −170 → +330).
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
            // Drops sliding down the glass: −40 → +330, ease-in;
            // opacity 0 → 0.9 (at 12%) → 0.5 at the end.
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
            // Swaying flakes: (0,−20) → (9,150) → (−6,330), linear.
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
 * (B) The full-screen effects (section 9B): large clouds, rain, snow,
 * over the sky and stars, under the content. At night, clouds × 0.6 and dimmer rain.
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
            // Clouds: path −260 → +420; "top" from the long page, spread across the screen.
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
            // Rain: falls vertically over the full height, linear;
            // transparent → rgba(200,225,255, 0.70 day / 0.48 night).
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
            // Snow: slow fall with left-right sway (±14).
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
