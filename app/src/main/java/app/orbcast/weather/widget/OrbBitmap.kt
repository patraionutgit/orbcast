package app.orbcast.weather.widget

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import app.orbcast.weather.domain.OrbStyleKey
import app.orbcast.weather.domain.RayState
import app.orbcast.weather.domain.Stars
import app.orbcast.weather.ui.components.orbStyle
import app.orbcast.weather.ui.theme.OrbcastColors
import kotlin.math.sqrt

/**
 * The sizes of the widget's mini orb (section 21.4): total area S (with rays),
 * orb diameter D, the rays (length × width), the glow and the temperature size.
 */
enum class OrbSpec(
    val sizeDp: Int,
    val diameterDp: Int,
    val rayLengthDp: Float,
    val rayWidthDp: Float,
    val glowDp: Float,
    val temperatureSp: Int,
) {
    S64(64, 44, 7f, 3f, 14f, 17),
    S88(88, 66, 8f, 3f, 20f, 24),
    S100(100, 74, 9f, 4f, 24f, 26),
    S110(110, 82, 10f, 4f, 26f, 28),
}

/**
 * The widget's drawing on a Bitmap (Glance can't draw radial gradients, glow or
 * rotated rays). Same values as in the app: OrbStyle (colors per weather and
 * day phase), RayState (how many rays, how lit each one is), Stars (deterministic positions).
 */
object OrbBitmap {

    /** The maximum density to draw at (the widget's bitmaps must stay small). */
    private const val MAX_DENSITY = 2.5f

    fun render(key: OrbStyleKey, rays: RayState?, spec: OrbSpec, density: Float): Bitmap {
        val d = density.coerceAtMost(MAX_DENSITY)
        val sizePx = (spec.sizeDp * d).toInt()
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val style = orbStyle(key)
        val c = sizePx / 2f
        val r = spec.diameterDp / 2f * d
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Glow: a ring in the key's glow color, from the orb's edge outwards.
        val outer = (r + spec.glowDp * d).coerceAtMost(c)
        val edge = r / outer
        paint.shader = RadialGradient(
            c, c, outer,
            intArrayOf(0, 0, style.glow.withAlpha(0.55f), style.glow.withAlpha(0.18f), 0),
            floatArrayOf(0f, edge - 0.001f, edge, edge + (1 - edge) * 0.45f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(c, c, outer, paint)

        // The radial fill, centered at (50%, 30%) of the orb, "farthest-corner".
        val top = c - r
        val diameter = 2 * r
        val farthest = sqrt((diameter * 0.5f) * (diameter * 0.5f) + (diameter * 0.7f) * (diameter * 0.7f))
        paint.shader = RadialGradient(
            c, top + diameter * 0.3f, farthest,
            intArrayOf(style.fill0.toArgb(), style.fillMid.toArgb(), style.fill100.toArgb()),
            floatArrayOf(0f, style.midStop, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(c, c, r, paint)

        // The inner shadow at the bottom (proportional to the one on the app's 316 orb).
        val scale = diameter / 316f
        val insetTop = top + diameter - (style.insetOffset.value + style.insetBlur.value * 1.5f) * scale
        paint.shader = LinearGradient(0f, insetTop, 0f, top + diameter, 0, style.inset.toArgb(), Shader.TileMode.CLAMP)
        canvas.drawCircle(c, c, r, paint)
        paint.shader = null

        // The reflection arc at the top (same shape as in the app, scaled to D).
        canvas.save()
        canvas.translate(c - r, top)
        canvas.scale(scale, scale)
        val reflection = Path().apply {
            moveTo(14f, 154f)
            arcTo(RectF(14f, 10f, 302f, 298f), 180f, 180f, false)
            arcTo(RectF(14f, 36f, 302f, 272f), 0f, -180f, false)
            close()
        }
        paint.color = Color.White.withAlpha(0.22f)
        canvas.drawPath(reflection, paint)
        canvas.restore()

        // Border 1 rgba(255,255,255,0.45).
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = d.coerceAtLeast(1f)
        paint.color = Color.White.withAlpha(0.45f)
        canvas.drawCircle(c, c, r - paint.strokeWidth / 2, paint)
        paint.style = Paint.Style.FILL

        // The rays: daytime only, same rule as in the app.
        if (rays != null) drawRays(canvas, rays, spec, c, d)
        return bitmap
    }

    private fun drawRays(canvas: Canvas, rays: RayState, spec: OrbSpec, c: Float, d: Float) {
        val lit = (if (rays.warm) OrbcastColors.RayLitWarm else OrbcastColors.RayLitDay).toArgb()
        val dim = Color(255, 214, 140).copy(alpha = 0.30f).toArgb()
        val width = spec.rayWidthDp * d
        val length = spec.rayLengthDp * d
        val outer = c - d // 1 dp margin
        val left = c - width / 2
        val top = c - outer
        val corner = width / 2
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            maskFilter = BlurMaskFilter((2.5f * d).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        rays.fills.forEachIndexed { i, fill ->
            canvas.save()
            canvas.rotate(i * 360f / rays.count, c, c)
            if (fill > 0f) {
                glow.color = OrbcastColors.RayGlow.withAlpha(0.8f * fill)
                canvas.drawRoundRect(left - d, top - d, left + width + d, top + length + d, corner + d, corner + d, glow)
            }
            paint.color = dim
            canvas.drawRoundRect(left, top, left + width, top + length, corner, corner, paint)
            if (fill > 0f) {
                // Fills from the end nearest the orb outwards.
                paint.color = lit
                canvas.drawRoundRect(left, top + length * (1 - fill), left + width, top + length, corner, corner, paint)
            }
            canvas.restore()
        }
    }

    /**
     * The night stars (~40, deterministic positions from [Stars]), as an ALPHA_8 mask (1 byte
     * per pixel), tinted white in the widget and cropped to its size, so they look the same
     * at any size without stretching.
     */
    fun stars(widthPx: Int = 720, heightPx: Int = 480): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ALPHA_8)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val pxPerDp = widthPx / 360f
        Stars.generate(count = 40, seed = 11).forEach { s ->
            // 1.3–2 dp, opacity 0.3–0.9.
            val sizeDp = if (s.sizeDp > 2f) 2f else 1.3f
            paint.alpha = ((0.3f + (s.alpha - 0.35f) / 0.6f * 0.6f) * 255).toInt().coerceIn(0, 255)
            canvas.drawCircle(s.x * widthPx, s.y * heightPx, sizeDp / 2 * pxPerDp, paint)
        }
        return bitmap
    }

    private fun Color.withAlpha(factor: Float): Int = copy(alpha = alpha * factor).toArgb()
}
