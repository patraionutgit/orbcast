package ro.sfera.meteo.ui.components

import android.graphics.BlurMaskFilter
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import ro.sfera.meteo.model.CurrentWeather
import ro.sfera.meteo.model.RayState
import ro.sfera.meteo.model.WeatherIcon
import ro.sfera.meteo.ui.icons.SferaIcons
import ro.sfera.meteo.ui.theme.SferaColors
import kotlin.math.sqrt

private val SectionHeight = 358.dp
private val OrbDiameter = 316.dp
private val RayInner = 162.dp
private val RayLength = 15.dp
private val RayWidth = 4.dp

/** Norul care trece prin sferă la „parțial înnorat” (secțiunea 9A). */
private val PartlyCloudyOrbCloud = CloudSpec(top = 30f, scale = 0.55f, durationS = 26f, delayS = 4f, opacity = 0.32f)

/** Prima jumătate a ecranului: sfera (soare/lună) cu razele în jur. */
@Composable
fun OrbSection(
    current: CurrentWeather,
    rays: RayState?,
    style: OrbStyle,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(SectionHeight),
        contentAlignment = Alignment.Center,
    ) {
        OrbGlow(style, Modifier.size(OrbDiameter))
        if (rays != null) Rays(rays, Modifier.size(SectionHeight))
        Orb(current, style)
    }
}

/** Strălucirea exterioară: un inel cu gradient radial care se stinge în afara sferei. */
@Composable
private fun OrbGlow(style: OrbStyle, modifier: Modifier) {
    Canvas(modifier) {
        val r = size.minDimension / 2f
        val blur = style.glowBlur.toPx()
        val outer = r + blur
        val edge = r / outer
        // Aproximarea unei umbre gaussiene (box-shadow 0 0 blur): 50% la margine.
        val falloff = floatArrayOf(0.5f, 0.31f, 0.16f, 0.067f, 0.023f, 0f)
        val stops = buildList {
            add(0f to Color.Transparent)
            add(edge - 0.001f to Color.Transparent)
            falloff.forEachIndexed { i, k ->
                val t = edge + (1f - edge) * i / (falloff.size - 1)
                add(t to style.glow.copy(alpha = style.glow.alpha * k))
            }
        }.toTypedArray()
        drawCircle(Brush.radialGradient(colorStops = stops, center = center, radius = outer), radius = outer)
    }
}

/**
 * Razele: câte una pentru fiecare oră de lumină, de sus în sensul acelor de
 * ceasornic. Aprinse (cu halou), în curs (umplute dinspre sferă) sau stinse.
 */
@Composable
private fun Rays(rays: RayState, modifier: Modifier) {
    val glowPaint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }
    Canvas(modifier) {
        val litColor = if (rays.warm) SferaColors.RayLitWarm else SferaColors.RayLitDay
        val inner = RayInner.toPx()
        val length = RayLength.toPx()
        val width = RayWidth.toPx()
        val radius = width / 2f
        rays.fills.forEachIndexed { i, fill ->
            rotate(degrees = i * 360f / rays.count, pivot = center) {
                val left = center.x - width / 2f
                val top = center.y - inner - length
                when {
                    fill >= 1f -> {
                        drawRayGlow(glowPaint, left, top, width, length, spread = 2.dp.toPx(), blur = 8.dp.toPx(), alpha = 0.85f)
                        drawRoundRect(litColor, Offset(left, top), Size(width, length), androidx.compose.ui.geometry.CornerRadius(radius))
                    }
                    fill > 0f -> {
                        drawRayGlow(glowPaint, left, top, width, length, spread = 1.dp.toPx(), blur = 5.dp.toPx(), alpha = 0.5f * fill)
                        drawRoundRect(SferaColors.RayDim, Offset(left, top), Size(width, length), androidx.compose.ui.geometry.CornerRadius(radius))
                        val litLength = length * fill
                        drawRoundRect(
                            litColor,
                            Offset(left, top + length - litLength),
                            Size(width, litLength),
                            androidx.compose.ui.geometry.CornerRadius(radius),
                        )
                    }
                    else -> drawRoundRect(SferaColors.RayDim, Offset(left, top), Size(width, length), androidx.compose.ui.geometry.CornerRadius(radius))
                }
            }
        }
    }
}

/** Haloul unei raze (box-shadow 0 0 blur spread), cu BlurMaskFilter. */
private fun DrawScope.drawRayGlow(
    paint: android.graphics.Paint,
    left: Float,
    top: Float,
    width: Float,
    length: Float,
    spread: Float,
    blur: Float,
    alpha: Float,
) {
    drawIntoCanvas { canvas ->
        val native = paint.apply {
            color = SferaColors.RayGlow.copy(alpha = alpha).toArgb()
            maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL)
        }
        val r = width / 2f + spread
        canvas.nativeCanvas.drawRoundRect(
            left - spread, top - spread, left + width + spread, top + length + spread, r, r, native,
        )
    }
}

/** Sfera propriu-zisă: umplere, umbră interioară, nor, reflexie, chenar și textele. */
@Composable
private fun Orb(current: CurrentWeather, style: OrbStyle) {
    val cloud = remember { cloudPath() }
    val reflection = remember { reflectionPath() }
    Box(
        modifier = Modifier
            .size(OrbDiameter)
            .clip(CircleShape)
            .clearAndSetSemantics { contentDescription = describe(current) },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(OrbDiameter)) {
            val d = size.width
            // Gradient radial centrat la (50%, 30%), mărime „farthest-corner”.
            val c = Offset(d * 0.5f, d * 0.3f)
            val farthest = sqrt((d * 0.5f) * (d * 0.5f) + (d * 0.7f) * (d * 0.7f))
            drawCircle(
                Brush.radialGradient(
                    0f to style.fill0, style.midStop to style.fillMid, 1f to style.fill100,
                    center = c,
                    radius = farthest,
                ),
            )
            // Umbră interioară jos (inset 0 −24 48): lumină care urcă de la marginea de jos.
            val insetTop = d - style.insetOffset.toPx() - style.insetBlur.toPx() * 1.5f
            drawCircle(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    1f to style.inset,
                    startY = insetTop,
                    endY = d,
                ),
            )
            // Norul care trece prin sferă (cadru static în Etapa 1).
            val spec = PartlyCloudyOrbCloud
            drawCloud(
                path = cloud,
                left = spec.xAt(timeS = 0f, from = -170f, to = 330f).dp.toPx(),
                top = spec.top.dp.toPx(),
                scale = spec.scale,
                color = Color.White,
                alpha = spec.opacity,
            )
            // Reflexia de sticlă: semilună subțire în partea de sus.
            scale(density, density, pivot = Offset.Zero) {
                drawPath(reflection, Color.White.copy(alpha = 0.22f))
            }
            // Chenar 1.5 rgba(255,255,255,0.45).
            val stroke = 1.5.dp.toPx()
            drawCircle(Color.White.copy(alpha = 0.45f), radius = d / 2f - stroke / 2f, style = Stroke(stroke))
        }

        OrbContent(current)
    }
}

/**
 * Reflexia: zona dintre cercul de 288 (decalat 14, 10) și elipsa interioară
 * lăsată de un chenar de sus de 26 (rx 144, ry 118), doar în jumătatea de sus.
 */
private fun reflectionPath() = Path().apply {
    moveTo(14f, 154f)
    arcTo(Rect(14f, 10f, 302f, 298f), 180f, 180f, false)
    arcTo(Rect(14f, 36f, 302f, 272f), 0f, -180f, false)
    close()
}

@Composable
private fun OrbContent(current: CurrentWeather) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = "Se simte ca ${current.feelsLike}°",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.alpha(0.95f),
        )
        Text(
            text = "${current.temperature}°",
            fontSize = 92.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = (-4).sp,
            lineHeight = 0.95.em,
            style = androidx.compose.material3.LocalTextStyle.current.copy(
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
            ),
        )
        Row(
            modifier = Modifier.width(268.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(SferaIcons.ArrowDown, null, Modifier.size(16.dp), tint = Color.Unspecified)
                Spacer(Modifier.width(2.dp))
                Text("${current.min}°", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
            Text(current.condition, fontSize = 21.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${current.max}°", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(2.dp))
                Icon(SferaIcons.ArrowUp, null, Modifier.size(16.dp), tint = Color.Unspecified)
            }
        }
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black.copy(alpha = 0.18f))
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            PillItem(SferaIcons.Direction, current.windDirection, iconRotation = current.windDegrees)
            PillItem(SferaIcons.Wind, "${current.windKmh} km/h", iconSize = 17.dp)
            PillItem(SferaIcons.Drop, "${current.humidity}%")
        }
        Icon(
            imageVector = orbIcon(current.icon),
            contentDescription = null,
            modifier = Modifier
                .padding(top = 4.dp)
                .size(44.dp),
            tint = Color.Unspecified,
        )
    }
}

@Composable
private fun PillItem(icon: ImageVector, text: String, iconSize: Dp = 16.dp, iconRotation: Float = 0f) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier
                .size(iconSize)
                .rotate(iconRotation),
            tint = Color.Unspecified,
        )
        Spacer(Modifier.width(5.dp))
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

private fun orbIcon(icon: WeatherIcon): ImageVector = when (icon) {
    WeatherIcon.Sun, WeatherIcon.PartlyDay -> SferaIcons.OrbSun
    WeatherIcon.Moon, WeatherIcon.PartlyNight -> SferaIcons.OrbMoon
    WeatherIcon.Cloud -> SferaIcons.OrbCloud
    WeatherIcon.Rain -> SferaIcons.OrbRain
    WeatherIcon.Snow -> SferaIcons.OrbSnow
}

private val WindNames = mapOf(
    "N" to "nord", "NE" to "nord-est", "E" to "est", "SE" to "sud-est",
    "S" to "sud", "SV" to "sud-vest", "V" to "vest", "NV" to "nord-vest",
)

/** Descrierea unică pentru TalkBack (secțiunea 16). */
private fun describe(c: CurrentWeather): String =
    "Acum ${c.temperature} grade, se simte ca ${c.feelsLike}, ${c.condition.lowercase()}, " +
        "minim ${c.min}, maxim ${c.max}, vânt din ${WindNames[c.windDirection] ?: c.windDirection} " +
        "${c.windKmh} km/h, umiditate ${c.humidity}%"
