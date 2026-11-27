package app.orbcast.weather.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.orbcast.weather.model.SunInfo
import app.orbcast.weather.ui.icons.OrbcastIcons
import app.orbcast.weather.ui.theme.LocalTexts

/** The header: menu | place + sunrise/sunset | search (section 10). */
@Composable
fun Header(
    location: String,
    sun: SunInfo,
    onMenu: () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    /** Long press on the place name: opens demo mode (hidden settings). */
    onLongPressTitle: () -> Unit = {},
    /** How many pages the swipe has (my location + saved) and which one is current. */
    pageCount: Int = 1,
    pageIndex: Int = 0,
) {
    val texts = LocalTexts.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(76.dp)
            .padding(start = 12.dp, end = 12.dp, top = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HeaderButton(OrbcastIcons.Menu, texts.menu, 26.dp, onMenu)
        Column(
            modifier = Modifier
                .weight(1f)
                .pointerInput(onLongPressTitle) { detectTapGestures(onLongPress = { onLongPressTitle() }) },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = location,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(6.dp))
                Icon(OrbcastIcons.Pin, null, Modifier.size(18.dp), tint = Color.Unspecified)
            }
            // On a single line: the text shrinks (12 → 9 sp); if it still doesn't fit
            // (narrow screen, enlarged font), it switches to the short form "07:23 – 16:41 · 9 h 18 min".
            val full = texts.sunLine(sun.sunrise, sun.sunset, sun.daylight)
            var compact by remember(full) { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .alpha(0.95f)
                    .semantics(mergeDescendants = true) { contentDescription = full },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(OrbcastIcons.Sunrise, null, Modifier.size(14.dp), tint = Color.Unspecified)
                Spacer(Modifier.width(6.dp))
                BasicText(
                    text = if (compact) "${sun.sunrise} – ${sun.sunset} · ${sun.daylight}" else full,
                    style = LocalTextStyle.current.copy(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 12.sp, stepSize = 0.25.sp),
                    onTextLayout = { if (!compact && it.hasVisualOverflow) compact = true },
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clearAndSetSemantics { },
                )
            }
            if (pageCount > 1) PageDots(pageCount, pageIndex)
        }
        HeaderButton(OrbcastIcons.Search, texts.searchCity, 24.dp, onSearch)
    }
}

/** The page indicator: small dots under the city name (section 20). */
@Composable
private fun PageDots(count: Int, index: Int) {
    val description = LocalTexts.current.pageOf(index + 1, count)
    Row(
        modifier = Modifier
            .padding(top = 1.dp)
            .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { i ->
            Box(
                Modifier
                    .size(if (i == index) 6.dp else 5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (i == index) 0.95f else 0.4f)),
            )
        }
    }
}

@Composable
private fun HeaderButton(icon: ImageVector, label: String, iconSize: Dp, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClickLabel = label, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(iconSize), tint = Color.Unspecified)
    }
}
