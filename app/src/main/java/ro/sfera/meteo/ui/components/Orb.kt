package ro.sfera.meteo.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material3.LocalTextStyle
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import ro.sfera.meteo.domain.RayState
import ro.sfera.meteo.domain.WeatherCategory
import ro.sfera.meteo.domain.WeatherIcon
import ro.sfera.meteo.model.CurrentWeather
import ro.sfera.meteo.ui.icons.SferaIcons
import kotlin.math.sqrt

private val SectionHeight = 358.dp
private val OrbDiameter = 316.dp

/**
 * Prima jumătate a ecranului: sfera (soare/lună) cu razele în jur.
 * Culorile sferei trec lin (~1 s) la schimbarea vremii sau a momentului.
 */
@Composable
fun OrbSection(
    current: CurrentWeather,
    rays: RayState?,
    style: OrbStyle,
    category: WeatherCategory,
    modifier: Modifier = Modifier,
) {
    val animated = animateOrbStyle(style)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(SectionHeight),
        contentAlignment = Alignment.Center,
    ) {
        OrbGlow(animated, Modifier.size(OrbDiameter))
        OrbRays(rays, Modifier.size(SectionHeight))
        Orb(current, animated, category)
    }
}

/**
 * Strălucirea exterioară (box-shadow 0 0 blur): un inel cu gradient radial
 * care pornește de la marginea sferei și se stinge în afară.
 */
@Composable
private fun OrbGlow(style: OrbStyle, modifier: Modifier) {
    Canvas(modifier) {
        val r = size.minDimension / 2f
        val outer = r + style.glowBlur.toPx()
        val edge = r / outer
        // Aproximarea unei umbre gaussiene: 50% din culoare la margine, apoi descrește.
        val falloff = floatArrayOf(0.5f, 0.31f, 0.16f, 0.067f, 0.023f, 0f)
        val stops = Array(falloff.size + 2) { i ->
            when (i) {
                0 -> 0f to Color.Transparent
                1 -> edge - 0.001f to Color.Transparent
                else -> {
                    val k = i - 2
                    val t = edge + (1f - edge) * k / (falloff.size - 1)
                    t to style.glow.copy(alpha = style.glow.alpha * falloff[k])
                }
            }
        }
        drawCircle(Brush.radialGradient(colorStops = stops, center = center, radius = outer), radius = outer)
    }
}

/** Sfera propriu-zisă: umplere, umbră interioară, nori, reflexie, chenar și textele. */
@Composable
private fun Orb(current: CurrentWeather, style: OrbStyle, category: WeatherCategory) {
    val cloud = remember { cloudPath() }
    val clouds = WeatherClouds.inOrb(category)
    val cloudColor = WeatherClouds.color(category)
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
            drawCircle(Brush.verticalGradient(0f to Color.Transparent, 1f to style.inset, startY = insetTop, endY = d))
            // Norii care trec prin sferă (cadru static; animația vine în Etapa 5).
            clouds.forEach { spec ->
                drawCloud(
                    path = cloud,
                    left = spec.xAt(timeS = 0f, from = -170f, to = 330f).dp.toPx(),
                    top = spec.top.dp.toPx(),
                    scale = spec.scale,
                    color = cloudColor,
                    alpha = spec.opacity,
                )
            }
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
 * lăsată de un chenar de sus de 26 (rx 144, ry 118), doar în jumătatea de sus;
 * vârfurile se subțiază natural spre lateral.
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
            text = "Se simte ca ${current.feelsLike}",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.alpha(0.95f),
        )
        Text(
            text = current.temperature,
            fontSize = 92.sp,
            fontWeight = FontWeight.Light,
            letterSpacing = (-4).sp,
            lineHeight = 0.95.em,
            style = LocalTextStyle.current.copy(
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
                Text(current.min, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
            AnimatedContent(
                targetState = current.condition,
                transitionSpec = { fadeIn(tween(ORB_TRANSITION_MS / 2)) togetherWith fadeOut(tween(ORB_TRANSITION_MS / 2)) },
                label = "orb-condition",
            ) { text ->
                Text(text, fontSize = 21.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(current.max, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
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
        Crossfade(
            targetState = orbIcon(current.icon),
            animationSpec = tween(ORB_TRANSITION_MS),
            modifier = Modifier.padding(top = 4.dp),
            label = "orb-icon",
        ) { icon ->
            Icon(icon, contentDescription = null, modifier = Modifier.size(44.dp), tint = Color.Unspecified)
        }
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

/** Iconița mare: soare (zi, senin/parțial), lună (noapte), nor, nor + ploaie, fulg. */
private fun orbIcon(icon: WeatherIcon): ImageVector = when (icon) {
    WeatherIcon.Sun, WeatherIcon.PartlyDay -> SferaIcons.OrbSun
    WeatherIcon.Moon, WeatherIcon.PartlyNight -> SferaIcons.OrbMoon
    WeatherIcon.Cloud -> SferaIcons.OrbCloud
    WeatherIcon.Rain -> SferaIcons.OrbRain
    WeatherIcon.Snow -> SferaIcons.OrbSnow
}

/** Descrierea unică pentru TalkBack (secțiunea 16). */
private fun describe(c: CurrentWeather): String {
    fun n(t: String) = t.removeSuffix("°")
    return "Acum ${n(c.temperature)} grade, se simte ca ${n(c.feelsLike)}, ${c.condition.lowercase()}, " +
        "minim ${n(c.min)}, maxim ${n(c.max)}, vânt din ${c.windDirectionName} " +
        "${c.windKmh} km/h, umiditate ${c.humidity}%"
}
