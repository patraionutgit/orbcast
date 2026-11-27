package app.orbcast.weather.ui.components

import android.graphics.BlurMaskFilter
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import app.orbcast.weather.domain.RayState
import app.orbcast.weather.ui.theme.OrbcastColors

private val RayInner = 162.dp
private val RayLength = 15.dp
private val RayWidth = 4.dp

/** Cât durează umplerea unei raze între două valori (ticker, schimbare de dată). */
private const val FILL_MS = 900

/** Cât durează aprinderea/stingerea tuturor razelor (zi ↔ noapte). */
private const val FADE_MS = ORB_TRANSITION_MS

/**
 * Razele (secțiunea 8): câte una pentru fiecare oră de lumină, de sus în
 * sensul acelor de ceasornic. Aprinse (cu halou), în curs (umplute dinspre
 * sferă) sau stinse. Progresul, nuanța și apariția sunt animate, fără salturi;
 * noaptea ([rays] null) razele se sting treptat.
 */
@Composable
fun OrbRays(rays: RayState?, modifier: Modifier = Modifier) {
    // Ultimele raze cunoscute, ca să se poată stinge lin când vine noaptea.
    val last = remember { arrayOfNulls<RayState>(1) }
    if (rays != null) last[0] = rays
    val shown = last[0] ?: return

    val visibility by animateFloatAsState(if (rays != null) 1f else 0f, tween(FADE_MS), label = "rays-visible")
    // „progres” = suma umplerilor: animând un singur număr, fiecare rază se umple pe rând.
    val progress by animateFloatAsState(shown.fills.sum(), tween(FILL_MS), label = "rays-progress")
    val litColor by animateColorAsState(
        targetValue = if (shown.warm) OrbcastColors.RayLitWarm else OrbcastColors.RayLitDay,
        animationSpec = tween(ORB_TRANSITION_MS),
        label = "rays-color",
    )

    val density = LocalDensity.current
    val glow = remember(density) {
        RayGlow(
            paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG),
            litFilter = BlurMaskFilter(with(density) { 8.dp.toPx() }, BlurMaskFilter.Blur.NORMAL),
            partialFilter = BlurMaskFilter(with(density) { 5.dp.toPx() }, BlurMaskFilter.Blur.NORMAL),
        )
    }

    if (visibility <= 0f) return
    Canvas(modifier) {
        val inner = RayInner.toPx()
        val length = RayLength.toPx()
        val width = RayWidth.toPx()
        val corner = CornerRadius(width / 2f)
        val left = center.x - width / 2f
        val top = center.y - inner - length
        val dim = OrbcastColors.RayDim.copy(alpha = OrbcastColors.RayDim.alpha * visibility)
        val lit = litColor.copy(alpha = litColor.alpha * visibility)

        for (i in 0 until shown.count) {
            val fill = (progress - i).coerceIn(0f, 1f)
            rotate(degrees = i * 360f / shown.count, pivot = center) {
                when {
                    fill >= 1f -> {
                        drawRayGlow(glow, glow.litFilter, left, top, width, length, 2.dp.toPx(), 0.85f * visibility)
                        drawRoundRect(lit, Offset(left, top), Size(width, length), corner)
                    }
                    fill > 0f -> {
                        drawRayGlow(glow, glow.partialFilter, left, top, width, length, 1.dp.toPx(), 0.5f * fill * visibility)
                        drawRoundRect(dim, Offset(left, top), Size(width, length), corner)
                        // Se umple de la capătul dinspre sferă spre exterior.
                        val litLength = length * fill
                        drawRoundRect(lit, Offset(left, top + length - litLength), Size(width, litLength), corner)
                    }
                    else -> drawRoundRect(dim, Offset(left, top), Size(width, length), corner)
                }
            }
        }
    }
}

/** Obiectele haloului, create o singură dată (fără alocări la fiecare cadru). */
private class RayGlow(
    val paint: android.graphics.Paint,
    val litFilter: BlurMaskFilter,
    val partialFilter: BlurMaskFilter,
)

/** Haloul unei raze (box-shadow 0 0 blur spread), cu BlurMaskFilter. */
private fun DrawScope.drawRayGlow(
    glow: RayGlow,
    filter: BlurMaskFilter,
    left: Float,
    top: Float,
    width: Float,
    length: Float,
    spread: Float,
    alpha: Float,
) {
    if (alpha <= 0f) return
    drawIntoCanvas { canvas ->
        glow.paint.color = OrbcastColors.RayGlow.copy(alpha = alpha.coerceAtMost(1f)).toArgb()
        glow.paint.maskFilter = filter
        val r = width / 2f + spread
        canvas.nativeCanvas.drawRoundRect(
            left - spread, top - spread, left + width + spread, top + length + spread, r, r, glow.paint,
        )
    }
}
