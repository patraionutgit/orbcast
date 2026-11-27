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
 * Mărimile sferei mini din widget (secțiunea 21.4): suprafața totală S (cu raze),
 * diametrul sferei D, razele (lungime × lățime), glow-ul și mărimea temperaturii.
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
 * Desenul widget-ului pe Bitmap (Glance nu poate desena gradiente radiale, glow sau
 * raze rotite). Aceleași valori ca în aplicație: OrbStyle (culorile pe vreme și
 * moment), RayState (câte raze, cât e aprinsă fiecare), Stars (poziții deterministe).
 */
object OrbBitmap {

    /** Densitatea maximă la care se desenează (bitmap-urile widget-ului trebuie să rămână mici). */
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

        // Glow: inel în culoarea de glow a cheii, de la marginea sferei spre exterior.
        val outer = (r + spec.glowDp * d).coerceAtMost(c)
        val edge = r / outer
        paint.shader = RadialGradient(
            c, c, outer,
            intArrayOf(0, 0, style.glow.withAlpha(0.55f), style.glow.withAlpha(0.18f), 0),
            floatArrayOf(0f, edge - 0.001f, edge, edge + (1 - edge) * 0.45f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(c, c, outer, paint)

        // Umplerea radială, centrată la (50%, 30%) din sferă, „farthest-corner”.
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

        // Umbra interioară jos (proporțională cu cea din sfera de 316 a aplicației).
        val scale = diameter / 316f
        val insetTop = top + diameter - (style.insetOffset.value + style.insetBlur.value * 1.5f) * scale
        paint.shader = LinearGradient(0f, insetTop, 0f, top + diameter, 0, style.inset.toArgb(), Shader.TileMode.CLAMP)
        canvas.drawCircle(c, c, r, paint)
        paint.shader = null

        // Arcul de reflexie sus (aceeași formă ca în aplicație, scalată la D).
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

        // Chenar 1 rgba(255,255,255,0.45).
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = d.coerceAtLeast(1f)
        paint.color = Color.White.withAlpha(0.45f)
        canvas.drawCircle(c, c, r - paint.strokeWidth / 2, paint)
        paint.style = Paint.Style.FILL

        // Razele: doar ziua, aceeași regulă ca în aplicație.
        if (rays != null) drawRays(canvas, rays, spec, c, d)
        return bitmap
    }

    private fun drawRays(canvas: Canvas, rays: RayState, spec: OrbSpec, c: Float, d: Float) {
        val lit = (if (rays.warm) OrbcastColors.RayLitWarm else OrbcastColors.RayLitDay).toArgb()
        val dim = Color(255, 214, 140).copy(alpha = 0.30f).toArgb()
        val width = spec.rayWidthDp * d
        val length = spec.rayLengthDp * d
        val outer = c - d // 1 dp de margine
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
                // Se umple de la capătul dinspre sferă spre exterior.
                paint.color = lit
                canvas.drawRoundRect(left, top + length * (1 - fill), left + width, top + length, corner, corner, paint)
            }
            canvas.restore()
        }
    }

    /**
     * Stelele de noapte (~40, poziții deterministe din [Stars]), ca mască ALPHA_8 (1 octet
     * pe pixel), colorată alb în widget și decupată la mărimea lui, ca să arate la fel
     * la orice mărime fără să se deformeze.
     */
    fun stars(widthPx: Int = 720, heightPx: Int = 480): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ALPHA_8)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val pxPerDp = widthPx / 360f
        Stars.generate(count = 40, seed = 11).forEach { s ->
            // 1,3–2 dp, opacitate 0,3–0,9.
            val sizeDp = if (s.sizeDp > 2f) 2f else 1.3f
            paint.alpha = ((0.3f + (s.alpha - 0.35f) / 0.6f * 0.6f) * 255).toInt().coerceIn(0, 255)
            canvas.drawCircle(s.x * widthPx, s.y * heightPx, sizeDp / 2 * pxPerDp, paint)
        }
        return bitmap
    }

    private fun Color.withAlpha(factor: Float): Int = copy(alpha = alpha * factor).toArgb()
}
