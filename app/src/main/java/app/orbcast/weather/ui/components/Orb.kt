package app.orbcast.weather.ui.components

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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.requiredSize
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
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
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
import app.orbcast.weather.domain.RayState
import app.orbcast.weather.domain.Texts
import app.orbcast.weather.domain.WeatherCategory
import app.orbcast.weather.domain.WeatherIcon
import app.orbcast.weather.model.CurrentWeather
import app.orbcast.weather.ui.effects.OrbWeatherEffects
import app.orbcast.weather.ui.icons.OrbcastIcons
import app.orbcast.weather.ui.theme.LocalTexts
import kotlin.math.sqrt

private val SectionHeight = 358.dp
private val OrbDiameter = 316.dp

/** The width from which the orb has its design size; below it, it shrinks proportionally. */
private val FullSizeWidth = 374.dp

/** How much the orb's texts can grow with the system's enlarged font (the orb has a fixed size). */
private const val ORB_MAX_FONT_SCALE = 1.2f

/**
 * The top half of the screen: the orb (sun/moon) with the rays around it.
 * The orb's colors transition smoothly (~1 s) when the weather or time of day changes.
 * On screens narrower than [FullSizeWidth] (e.g. 320–360 dp) everything
 * shrinks proportionally, so the rays don't go off screen.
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
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val scale = (maxWidth / FullSizeWidth).coerceIn(0.7f, 1f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(SectionHeight * scale),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .requiredSize(SectionHeight)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
                contentAlignment = Alignment.Center,
            ) {
                OrbGlow(animated, Modifier.size(OrbDiameter))
                OrbRays(rays, Modifier.size(SectionHeight))
                Orb(current, animated, category)
            }
        }
    }
}

/**
 * The outer glow (box-shadow 0 0 blur): a ring with a radial gradient
 * that starts at the orb's edge and fades outwards.
 */
@Composable
private fun OrbGlow(style: OrbStyle, modifier: Modifier) {
    Canvas(modifier) {
        val r = size.minDimension / 2f
        val outer = r + style.glowBlur.toPx()
        val edge = r / outer
        // Approximation of a Gaussian shadow: 50% of the color at the edge, then decreasing.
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

/**
 * The orb itself: fill, inner shadow, reflection and border; on top of them
 * the weather effects (clipped to the circle), then the texts.
 */
@Composable
private fun Orb(current: CurrentWeather, style: OrbStyle, category: WeatherCategory) {
    val texts = LocalTexts.current
    val reflection = remember { reflectionPath() }
    Box(
        modifier = Modifier
            .size(OrbDiameter)
            .clip(CircleShape)
            .clearAndSetSemantics { contentDescription = describe(current, texts) },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(OrbDiameter)) {
            val d = size.width
            // Radial gradient centered at (50%, 30%), "farthest-corner" size.
            val c = Offset(d * 0.5f, d * 0.3f)
            val farthest = sqrt((d * 0.5f) * (d * 0.5f) + (d * 0.7f) * (d * 0.7f))
            drawCircle(
                Brush.radialGradient(
                    0f to style.fill0, style.midStop to style.fillMid, 1f to style.fill100,
                    center = c,
                    radius = farthest,
                ),
            )
            // Inner shadow at the bottom (inset 0 −24 48): light rising from the bottom edge.
            val insetTop = d - style.insetOffset.toPx() - style.insetBlur.toPx() * 1.5f
            drawCircle(Brush.verticalGradient(0f to Color.Transparent, 1f to style.inset, startY = insetTop, endY = d))
            // Glass reflection: a thin crescent at the top.
            scale(density, density, pivot = Offset.Zero) {
                drawPath(reflection, Color.White.copy(alpha = 0.22f))
            }
            // Border 1.5 rgba(255,255,255,0.45).
            val stroke = 1.5.dp.toPx()
            drawCircle(Color.White.copy(alpha = 0.45f), radius = d / 2f - stroke / 2f, style = Stroke(stroke))
        }

        OrbWeatherEffects(category, Modifier.size(OrbDiameter))
        // The system's enlarged font grows the orb's texts by at most 20%.
        val density = LocalDensity.current
        CompositionLocalProvider(
            LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(ORB_MAX_FONT_SCALE)),
        ) {
            OrbContent(current)
        }
    }
}

/**
 * The reflection: the area between the 288 circle (offset 14, 10) and the inner ellipse
 * left by a 26 top border (rx 144, ry 118), only in the top half;
 * the tips taper naturally towards the sides.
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
            text = LocalTexts.current.feelsLike(current.feelsLike),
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
                Icon(OrbcastIcons.ArrowDown, null, Modifier.size(16.dp), tint = Color.Unspecified)
                Spacer(Modifier.width(2.dp))
                Text(current.min, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
            AnimatedContent(
                targetState = current.condition,
                transitionSpec = { fadeIn(tween(ORB_TRANSITION_MS / 2)) togetherWith fadeOut(tween(ORB_TRANSITION_MS / 2)) },
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp),
                label = "orb-condition",
            ) { text ->
                // Long conditions ("Thunderstorm with hail") shrink instead of overflowing the row.
                BasicText(
                    text = text,
                    style = LocalTextStyle.current.copy(
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 13.sp, maxFontSize = 21.sp, stepSize = 0.5.sp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(current.max, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(2.dp))
                Icon(OrbcastIcons.ArrowUp, null, Modifier.size(16.dp), tint = Color.Unspecified)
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
            PillItem(OrbcastIcons.Direction, current.windDirection, iconRotation = current.windDegrees)
            PillItem(OrbcastIcons.Wind, current.wind, iconSize = 17.dp)
            PillItem(OrbcastIcons.Drop, current.humidity)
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

/** The large icon: sun (day, clear/partly), moon (night), cloud, cloud + rain, snowflake. */
private fun orbIcon(icon: WeatherIcon): ImageVector = when (icon) {
    WeatherIcon.Sun, WeatherIcon.PartlyDay -> OrbcastIcons.OrbSun
    WeatherIcon.Moon, WeatherIcon.PartlyNight -> OrbcastIcons.OrbMoon
    WeatherIcon.Cloud -> OrbcastIcons.OrbCloud
    WeatherIcon.Rain -> OrbcastIcons.OrbRain
    WeatherIcon.Snow -> OrbcastIcons.OrbSnow
}

/** The single description for TalkBack (section 16). */
private fun describe(c: CurrentWeather, texts: Texts): String {
    fun n(t: String) = t.removeSuffix("°")
    return texts.describeNow(
        temperature = n(c.temperature),
        feelsLike = n(c.feelsLike),
        condition = c.condition,
        min = n(c.min),
        max = n(c.max),
        windName = c.windDirectionName,
        wind = c.wind,
        humidity = c.humidity,
    )
}
