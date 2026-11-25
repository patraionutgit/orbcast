package ro.sfera.meteo.widget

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
import ro.sfera.meteo.domain.OrbStyleKey
import ro.sfera.meteo.domain.RayState
import ro.sfera.meteo.ui.components.orbStyle
import ro.sfera.meteo.ui.theme.SferaColors
import kotlin.math.sqrt

/**
 * Sfera în miniatură pentru widget, desenată într-un Bitmap (Glance nu poate desena
 * liber). Aceleași proporții și culori ca în aplicație: totul e în „unități de
 * design” pe un pătrat de 358 (sfera are 316, razele 162–177 de la centru).
 */
object OrbBitmap {

    private const val BOX = 358f
    private const val ORB = 316f
    private const val RAY_INNER = 162f
    private const val RAY_LENGTH = 15f
    private const val RAY_WIDTH = 4f

    fun render(key: OrbStyleKey, rays: RayState?, sizePx: Int): Bitmap {
        val style = orbStyle(key)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val u = sizePx / BOX // pixeli pe unitate de design
        val c = sizePx / 2f
        val r = ORB / 2f * u
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Strălucirea exterioară: inel care se stinge în afara sferei (mai scurt decât în
        // aplicație, ca să încapă în pătrat).
        val outer = (r + style.glowBlur.value * u * 0.5f).coerceAtMost(c)
        val edge = r / outer
        paint.shader = RadialGradient(
            c, c, outer,
            intArrayOf(0, 0, style.glow.withAlpha(0.5f), style.glow.withAlpha(0.16f), 0),
            floatArrayOf(0f, edge - 0.001f, edge, edge + (1 - edge) * 0.45f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(c, c, outer, paint)

        // Umplerea: gradient radial centrat la (50%, 30%) din sferă, „farthest-corner”.
        val top = c - r
        val d = 2 * r
        val farthest = sqrt((d * 0.5f) * (d * 0.5f) + (d * 0.7f) * (d * 0.7f))
        paint.shader = RadialGradient(
            c, top + d * 0.3f, farthest,
            intArrayOf(style.fill0.toArgb(), style.fillMid.toArgb(), style.fill100.toArgb()),
            floatArrayOf(0f, style.midStop, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(c, c, r, paint)

        // Umbra interioară jos.
        val insetTop = top + d - (style.insetOffset.value + style.insetBlur.value * 1.5f) * u
        paint.shader = LinearGradient(0f, insetTop, 0f, top + d, 0, style.inset.toArgb(), Shader.TileMode.CLAMP)
        canvas.drawCircle(c, c, r, paint)
        paint.shader = null

        // Reflexia de sticlă (semiluna de sus), în coordonatele sferei de 316.
        canvas.save()
        canvas.translate(c - r, top)
        canvas.scale(u, u)
        val reflection = Path().apply {
            moveTo(14f, 154f)
            arcTo(RectF(14f, 10f, 302f, 298f), 180f, 180f, false)
            arcTo(RectF(14f, 36f, 302f, 272f), 0f, -180f, false)
            close()
        }
        paint.color = Color.White.withAlpha(0.22f)
        canvas.drawPath(reflection, paint)
        canvas.restore()

        // Chenarul.
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = (1.5f * u).coerceAtLeast(1f)
        paint.color = Color.White.withAlpha(0.45f)
        canvas.drawCircle(c, c, r - paint.strokeWidth / 2, paint)
        paint.style = Paint.Style.FILL

        // Razele (doar ziua): aprinse, în curs (umplute dinspre sferă) sau stinse.
        if (rays != null) drawRays(canvas, rays, c, u)
        return bitmap
    }

    private fun drawRays(canvas: Canvas, rays: RayState, c: Float, u: Float) {
        val lit = (if (rays.warm) SferaColors.RayLitWarm else SferaColors.RayLitDay).toArgb()
        val dim = SferaColors.RayDim.toArgb()
        val width = RAY_WIDTH * u
        val length = RAY_LENGTH * u
        val left = c - width / 2
        val top = c - RAY_INNER * u - length
        val corner = width / 2
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            maskFilter = BlurMaskFilter((6f * u).coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        }
        rays.fills.forEachIndexed { i, fill ->
            canvas.save()
            canvas.rotate(i * 360f / rays.count, c, c)
            if (fill > 0f) {
                glow.color = SferaColors.RayGlow.withAlpha(0.85f * fill)
                val s = 2f * u
                canvas.drawRoundRect(left - s, top - s, left + width + s, top + length + s, corner + s, corner + s, glow)
            }
            paint.color = dim
            canvas.drawRoundRect(left, top, left + width, top + length, corner, corner, paint)
            if (fill > 0f) {
                paint.color = lit
                canvas.drawRoundRect(left, top + length * (1 - fill), left + width, top + length, corner, corner, paint)
            }
            canvas.restore()
        }
    }

    private fun Color.withAlpha(factor: Float): Int = copy(alpha = alpha * factor).toArgb()
}
