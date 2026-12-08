package app.orbcast.weather.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import app.orbcast.weather.data.SavedPlace
import app.orbcast.weather.ui.icons.OrbcastIcons
import app.orbcast.weather.ui.theme.LocalTexts
import app.orbcast.weather.ui.theme.OrbcastColors

/** Height of a drawer row (and the move step for drag & drop). */
private val RowHeight = 64.dp

/** The drawer background: the same night blue as the search screen. */
val DrawerBackground = Color(0xF20B1236)

/**
 * The "My locations" drawer (section 20): "My location" always first, then the saved
 * locations. Next to each saved location: delete (white minus in a red circle, with
 * confirmation); press, hold and drag to reorder. "Add location" opens the city search.
 */
@Composable
fun LocationsDrawer(
    myLocationName: String,
    places: List<SavedPlace>,
    currentKey: String,
    myLocationKey: String,
    onSelect: (String) -> Unit,
    onRemove: (String) -> Unit,
    onReorder: (List<String>) -> Unit,
    onAddLocation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val texts = LocalTexts.current
    var toRemove by remember { mutableStateOf<SavedPlace?>(null) }

    toRemove?.let { place ->
        ConfirmDialog(
            question = texts.removeLocationQuestion,
            confirmLabel = texts.yes,
            dismissLabel = texts.no,
            onConfirm = {
                onRemove(place.id)
                toRemove = null
            },
            onDismissButton = { toRemove = null },
        )
    }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(DrawerBackground)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp),
    ) {
        Text(
            text = texts.myLocations,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .padding(start = 8.dp, top = 20.dp, bottom = 12.dp)
                .semantics { heading() },
        )
        DrawerRow(
            icon = OrbcastIcons.Locate,
            title = texts.myLocation,
            subtitle = myLocationName,
            selected = currentKey == myLocationKey,
            onClick = { onSelect(myLocationKey) },
        )
        Box(Modifier.padding(vertical = 6.dp)) { Divider(OrbcastColors.DividerStrong) }

        ReorderableList(
            places = places,
            currentKey = currentKey,
            onSelect = onSelect,
            onAskRemove = { toRemove = it },
            onReorder = onReorder,
        )

        AddLocationButton(onAddLocation, Modifier.padding(top = 10.dp))

        Text(
            text = if (places.isEmpty()) texts.noSavedLocations else texts.reorderHint,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .padding(start = 8.dp, end = 8.dp, top = 14.dp, bottom = 16.dp)
                .alpha(0.7f),
        )
    }
}

/** "+ Add location": a light outlined pill under the list. */
@Composable
private fun AddLocationButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(OrbcastIcons.Add, null, Modifier.size(20.dp), tint = Color.Unspecified)
        Spacer(Modifier.width(8.dp))
        Text(LocalTexts.current.addLocation, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The saved locations, with drag & drop after a long press (and "Move" actions for TalkBack). */
@Composable
private fun ReorderableList(
    places: List<SavedPlace>,
    currentKey: String,
    onSelect: (String) -> Unit,
    onAskRemove: (SavedPlace) -> Unit,
    onReorder: (List<String>) -> Unit,
) {
    val texts = LocalTexts.current
    val haptic = LocalHapticFeedback.current
    val rowPx = with(LocalDensity.current) { RowHeight.toPx() }
    // The local order, changed while dragging; sent to the ViewModel at the end.
    var items by remember(places) { mutableStateOf(places) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    fun move(from: Int, to: Int) {
        if (to !in items.indices) return
        items = items.toMutableList().apply { add(to, removeAt(from)) }
    }

    Column {
        items.forEachIndexed { index, place ->
            key(place.id) {
                val dragging = draggingId == place.id
                DrawerRow(
                    icon = OrbcastIcons.Pin,
                    title = place.name,
                    subtitle = place.subtitle,
                    selected = currentKey == place.id,
                    onClick = { onSelect(place.id) },
                    trailing = {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.Button, onClickLabel = texts.removeLocation(place.name)) { onAskRemove(place) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(OrbcastIcons.Remove, texts.removeLocation(place.name), Modifier.size(24.dp), tint = Color.Unspecified)
                        }
                        Icon(OrbcastIcons.DragHandle, null, Modifier.size(20.dp).alpha(0.6f), tint = Color.Unspecified)
                    },
                    modifier = Modifier
                        .zIndex(if (dragging) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (dragging) dragOffset else 0f
                            val scale = if (dragging) 1.03f else 1f
                            scaleX = scale
                            scaleY = scale
                        }
                        .then(
                            if (dragging) {
                                Modifier
                                    .shadow(12.dp, RoundedCornerShape(16.dp))
                                    .background(Color(0xFF26306A), RoundedCornerShape(16.dp))
                            } else {
                                Modifier
                            },
                        )
                        .pointerInput(place.id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    draggingId = place.id
                                    dragOffset = 0f
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragOffset += amount.y
                                    val i = items.indexOfFirst { it.id == place.id }
                                    if (dragOffset > rowPx / 2 && i < items.lastIndex) {
                                        move(i, i + 1)
                                        dragOffset -= rowPx
                                    } else if (dragOffset < -rowPx / 2 && i > 0) {
                                        move(i, i - 1)
                                        dragOffset += rowPx
                                    }
                                },
                                onDragEnd = {
                                    draggingId = null
                                    dragOffset = 0f
                                    onReorder(items.map { it.id })
                                },
                                onDragCancel = {
                                    draggingId = null
                                    dragOffset = 0f
                                    onReorder(items.map { it.id })
                                },
                            )
                        }
                        .semantics {
                            customActions = listOfNotNull(
                                CustomAccessibilityAction(texts.moveUp) {
                                    move(index, index - 1)
                                    onReorder(items.map { it.id })
                                    true
                                }.takeIf { index > 0 },
                                CustomAccessibilityAction(texts.moveDown) {
                                    move(index, index + 1)
                                    onReorder(items.map { it.id })
                                    true
                                }.takeIf { index < items.lastIndex },
                            )
                        },
                )
            }
        }
    }
}

@Composable
private fun DrawerRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = RowHeight)
            .clip(shape)
            .background(if (selected) Color.White.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(onClick = onClick)
            .semantics { this.selected = selected }
            .padding(start = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(22.dp), tint = Color.Unspecified)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.alpha(0.75f),
                )
            }
        }
        trailing()
        Spacer(Modifier.width(6.dp))
    }
}
