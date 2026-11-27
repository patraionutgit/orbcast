package app.orbcast.weather.ui.components

import android.os.Build
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.orbcast.weather.ui.theme.LocalTexts
import app.orbcast.weather.ui.theme.OrbcastColors

private val CardShape = RoundedCornerShape(22.dp)

/**
 * What shows behind the cards (the sky + weather effects), drawn at the size of
 * the whole screen. null = nothing to blur (clear sky), the card stays plain.
 */
val LocalBackdrop = staticCompositionLocalOf<(@Composable () -> Unit)?> { null }

/** The "glass" blur behind the cards (section 5). */
private val BackdropBlur = 12.dp

/**
 * "Glass" card: corners 22, 1 border white 28%, background rgba(10,20,50,0.32).
 * On Android 12+ the card redraws the background ([LocalBackdrop]) behind itself
 * with blur 12, aligned with the screen, so clouds and rain show blurred through
 * it. On older versions only the semi-transparent background remains.
 */
@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val backdrop = LocalBackdrop.current.takeIf { Build.VERSION.SDK_INT >= Build.VERSION_CODES.S }
    var origin by remember { mutableStateOf(Offset.Zero) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShape)
            .onGloballyPositioned {
                origin = it.positionInRoot()
                rootSize = it.findRootCoordinates().size
            },
    ) {
        if (backdrop != null && rootSize != IntSize.Zero) {
            // The blurred layer is the size of the card (cheap blur); its content is
            // the whole-screen background, shifted by the card's position (read at layout,
            // so scrolling doesn't recompose anything).
            Box(
                Modifier
                    .matchParentSize()
                    .blur(BackdropBlur, BlurredEdgeTreatment(CardShape)),
            ) {
                Box(
                    Modifier
                        .wrapContentSize(Alignment.TopStart, unbounded = true)
                        .offset { IntOffset(-origin.x.roundToInt(), -origin.y.roundToInt()) }
                        .requiredSize(with(density) { DpSize(rootSize.width.toDp(), rootSize.height.toDp()) }),
                ) { backdrop() }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(OrbcastColors.GlassFill)
                .border(1.dp, OrbcastColors.GlassBorder, CardShape),
            content = content,
        )
    }
}

/** Card header: [icon] title … "More", with a divider below. */
@Composable
fun CardHeader(icon: ImageVector, title: String, onMore: () -> Unit, expanded: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // 6 + (48 − 36) / 2 = 12: the pill sits 12 from the edges, as in the design.
            .padding(start = 16.dp, top = 6.dp, end = 12.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = Color.Unspecified)
        Spacer(Modifier.width(10.dp))
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        MoreButton(onMore, expanded)
    }
    Divider(OrbcastColors.DividerStrong)
}

/** The "More" pill: 36 tall visually, but the touch target is at least 48 (section 5). */
@Composable
private fun MoreButton(onClick: () -> Unit, expanded: Boolean) {
    val texts = LocalTexts.current
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(role = Role.Button, onClick = onClick)
            // The aria-expanded equivalent: TalkBack announces "Expanded" / "Collapsed".
            .semantics { stateDescription = if (expanded) texts.expandedState else texts.collapsedState },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 36.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(OrbcastColors.PillFill)
                .padding(horizontal = 18.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(if (expanded) texts.less else texts.more, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
fun Divider(color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(color),
    )
}
