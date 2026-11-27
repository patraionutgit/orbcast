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
 * Un nor care traversează: [top] (unități de design ≈ dp), scară, durata unei
 * treceri, decalajul de pornire (întârziere negativă) și opacitatea.
 */
data class CloudSpec(
    val top: Float,
    val scale: Float,
    val durationS: Float,
    val delayS: Float,
    val opacity: Float,
) {
    /** Poziția X (dp) la momentul [timeS], pe traseul liniar [from] → [to], în buclă. */
    fun xAt(timeS: Float, from: Float, to: Float): Float {
        val progress = ((timeS + delayS) % durationS) / durationS
        return from + (to - from) * progress
    }
}

private const val CLOUD_HEIGHT = 70f

/**
 * Forma comună a norului, 140×70 (unități de design): pastilă 140×30 la bază
 * + cerc 50 (stânga 22, jos 12) + cerc 62 (stânga 58, jos 6), unite într-o
 * singură formă, ca transparența să nu se dubleze la suprapuneri.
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

/** Desenează norul cu colțul stânga-sus al cutiei 140×70 la ([left], [top]) px, scalat din stânga-jos. */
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
