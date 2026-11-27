package app.orbcast.weather.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate

/**
 * A cloud drifting across: [top] (design units ≈ dp), scale, duration of one
 * pass, start offset (negative delay) and opacity.
 */
data class CloudSpec(
    val top: Float,
    val scale: Float,
    val durationS: Float,
    val delayS: Float,
    val opacity: Float,
) {
    /** X position (dp) at time [timeS], on the linear path [from] → [to], looping. */
    fun xAt(timeS: Float, from: Float, to: Float): Float {
        val progress = ((timeS + delayS) % durationS) / durationS
        return from + (to - from) * progress
    }
}

private const val CLOUD_HEIGHT = 70f

/**
 * The shared cloud shape, 140×70 (design units): 140×30 pill at the base
 * + circle 50 (left 22, bottom 12) + circle 62 (left 58, bottom 6), merged into a
 * single shape so transparency doesn't double up where they overlap.
 */
fun cloudPath(): Path {
    val base = Path().apply {
        addRoundRect(RoundRect(Rect(0f, 40f, 140f, 70f), CornerRadius(15f)))
    }
    val small = Path().apply { addOval(Rect(center = Offset(47f, 33f), radius = 25f)) }
    val big = Path().apply { addOval(Rect(center = Offset(89f, 33f), radius = 31f)) }
    val partial = Path().apply { op(base, small, PathOperation.Union) }
    return Path().apply { op(partial, big, PathOperation.Union) }
}

/** Draws the cloud with the top-left corner of the 140×70 box at ([left], [top]) px, scaled from the bottom-left. */
fun DrawScope.drawCloud(
    path: Path,
    left: Float,
    top: Float,
    scale: Float,
    color: Color,
    alpha: Float,
) {
    val unit = density * scale
    translate(left, top + CLOUD_HEIGHT * density) {
        scale(unit, unit, pivot = Offset.Zero) {
            translate(0f, -CLOUD_HEIGHT) {
                drawPath(path, color, alpha = alpha)
            }
        }
    }
}
