package app.orbcast.weather.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.orbcast.weather.domain.OrbStyleKey

/**
 * Aspectul sferei: umplere radială (0% → [midStop] → 100%), strălucire
 * exterioară (box-shadow 0 0 [glowBlur]) și umbră interioară jos
 * (inset 0 −[insetOffset] [insetBlur]). Valorile sunt copiate din secțiunea 7.
 */
data class OrbStyle(
    val fill0: Color,
    val fillMid: Color,
    val fill100: Color,
    val midStop: Float,
    val glow: Color,
    val glowBlur: Dp,
    val inset: Color,
    val insetOffset: Dp,
    val insetBlur: Dp,
)

/** Durata tranziției de culoare a sferei când se schimbă vremea sau momentul. */
const val ORB_TRANSITION_MS = 1_000

/**
 * Stilul sferei animat lin (~1 s) spre [target]: fiecare culoare și
 * dimensiune trece treptat, nu în salt.
 */
@Composable
fun animateOrbStyle(target: OrbStyle): OrbStyle {
    val colorSpec = tween<Color>(ORB_TRANSITION_MS)
    val dpSpec = tween<Dp>(ORB_TRANSITION_MS)
    val fill0 by animateColorAsState(target.fill0, colorSpec, label = "orb-fill0")
    val fillMid by animateColorAsState(target.fillMid, colorSpec, label = "orb-fillMid")
    val fill100 by animateColorAsState(target.fill100, colorSpec, label = "orb-fill100")
    val glow by animateColorAsState(target.glow, colorSpec, label = "orb-glow")
    val inset by animateColorAsState(target.inset, colorSpec, label = "orb-inset")
    val midStop by animateFloatAsState(target.midStop, tween(ORB_TRANSITION_MS), label = "orb-mid")
    val glowBlur by animateDpAsState(target.glowBlur, dpSpec, label = "orb-glowBlur")
    val insetOffset by animateDpAsState(target.insetOffset, dpSpec, label = "orb-insetOffset")
    val insetBlur by animateDpAsState(target.insetBlur, dpSpec, label = "orb-insetBlur")
    return OrbStyle(fill0, fillMid, fill100, midStop, glow, glowBlur, inset, insetOffset, insetBlur)
}

private fun rgba(r: Int, g: Int, b: Int, a: Float) = Color(r, g, b).copy(alpha = a)

private fun style(
    f0: Color, f1: Color, f2: Color, glow: Color, blur: Int, inset: Color,
    mid: Float = 0.55f, insetOffset: Int = 24, insetBlur: Int = 48,
) = OrbStyle(f0, f1, f2, mid, glow, blur.dp, inset, insetOffset.dp, insetBlur.dp)

fun orbStyle(key: OrbStyleKey): OrbStyle = when (key) {
    OrbStyleKey.SunClear -> style(rgba(255, 226, 130, .62f), rgba(255, 184, 60, .38f), rgba(255, 140, 40, .22f), rgba(255, 200, 80, .75f), 120, rgba(255, 210, 120, .30f))
    OrbStyleKey.Sun -> style(rgba(255, 214, 120, .45f), rgba(255, 176, 64, .28f), rgba(255, 140, 40, .16f), rgba(255, 190, 80, .55f), 90, rgba(255, 200, 120, .25f))
    OrbStyleKey.Warm -> style(rgba(255, 196, 130, .48f), rgba(255, 130, 90, .28f), rgba(210, 80, 120, .16f), rgba(255, 140, 90, .55f), 90, rgba(255, 170, 120, .25f))
    OrbStyleKey.Moon -> style(rgba(255, 255, 255, .16f), rgba(160, 170, 255, .08f), rgba(255, 255, 255, .04f), rgba(150, 160, 255, .25f), 60, rgba(255, 255, 255, .06f), mid = 0.60f, insetOffset = 20, insetBlur = 40)
    OrbStyleKey.Pearl -> style(rgba(240, 244, 250, .42f), rgba(195, 204, 218, .30f), rgba(150, 160, 180, .22f), rgba(220, 230, 245, .35f), 60, rgba(255, 255, 255, .12f))
    OrbStyleKey.PearlNight -> style(rgba(200, 208, 225, .24f), rgba(150, 160, 185, .16f), rgba(110, 120, 150, .12f), rgba(180, 190, 220, .22f), 50, rgba(255, 255, 255, .06f), insetOffset = 20, insetBlur = 40)
    OrbStyleKey.Rain -> style(rgba(170, 205, 255, .38f), rgba(90, 140, 210, .32f), rgba(50, 90, 160, .28f), rgba(120, 170, 255, .45f), 70, rgba(140, 190, 255, .18f))
    OrbStyleKey.RainNight -> style(rgba(130, 165, 230, .26f), rgba(70, 110, 180, .22f), rgba(40, 70, 130, .20f), rgba(100, 150, 240, .30f), 55, rgba(140, 190, 255, .10f), insetOffset = 20, insetBlur = 40)
    OrbStyleKey.Snow -> style(rgba(248, 251, 255, .52f), rgba(205, 222, 245, .32f), rgba(170, 195, 230, .22f), rgba(230, 240, 255, .55f), 85, rgba(255, 255, 255, .20f))
    OrbStyleKey.SnowNight -> style(rgba(225, 235, 255, .28f), rgba(180, 200, 235, .18f), rgba(140, 165, 210, .14f), rgba(210, 225, 255, .30f), 60, rgba(255, 255, 255, .08f), insetOffset = 20, insetBlur = 40)
}
