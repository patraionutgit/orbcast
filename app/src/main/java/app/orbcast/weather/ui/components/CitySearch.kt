package app.orbcast.weather.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.orbcast.weather.data.Place
import app.orbcast.weather.ui.SearchState
import app.orbcast.weather.ui.icons.OrbcastIcons
import app.orbcast.weather.ui.theme.LocalTexts
import app.orbcast.weather.ui.theme.OrbcastColors

/**
 * Căutarea de oraș: un câmp de text și sugestii care apar pe măsură ce scrii
 * („Bu” → Buenos Aires, București, Budapesta). Primul rând readuce locația
 * telefonului.
 */
@Composable
fun CitySearchDialog(
    state: SearchState,
    onQueryChange: (String) -> Unit,
    onSelect: (Place) -> Unit,
    onMyLocation: () -> Unit,
    onDismiss: () -> Unit,
) {
    val texts = LocalTexts.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF20B1236))
                .windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets.ime))
                .padding(horizontal = 12.dp),
        ) {
            // Bara de căutare: înapoi | câmp | șterge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundIconButton(OrbcastIcons.Back, texts.back, onDismiss)
                Spacer(Modifier.width(4.dp))
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.dp, OrbcastColors.GlassBorder, RoundedCornerShape(24.dp))
                        .padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(OrbcastIcons.Search, null, Modifier.size(20.dp), tint = Color.Unspecified)
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (state.query.isEmpty()) {
                            Text(texts.searchHint, fontSize = 17.sp, modifier = Modifier.alpha(0.6f))
                        }
                        BasicTextField(
                            value = state.query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = LocalTextStyle.current.copy(fontSize = 17.sp, fontWeight = FontWeight.Medium),
                            cursorBrush = SolidColor(OrbcastColors.SunGold),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Search,
                            ),
                            keyboardActions = KeyboardActions(onSearch = { state.results.firstOrNull()?.let(onSelect) }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focus)
                                .semantics { contentDescription = texts.searchHint },
                        )
                    }
                    if (state.query.isNotEmpty()) RoundIconButton(OrbcastIcons.Close, texts.clear) { onQueryChange("") }
                }
            }

            Box(Modifier.height(3.dp).fillMaxWidth().padding(horizontal = 24.dp)) {
                if (state.loading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = OrbcastColors.SunGold,
                        trackColor = Color.Transparent,
                    )
                }
            }

            LazyColumn(Modifier.fillMaxSize()) {
                item {
                    SuggestionRow(icon = OrbcastIcons.Locate, title = texts.myLocation, subtitle = null, onClick = onMyLocation)
                    Divider(OrbcastColors.DividerSoft)
                }
                itemsIndexed(state.results, key = { i, p -> "$i-${p.coordinates}" }) { i, place ->
                    SuggestionRow(icon = OrbcastIcons.Pin, title = place.name, subtitle = place.subtitle) { onSelect(place) }
                    if (i != state.results.lastIndex) Divider(OrbcastColors.DividerSoft)
                }
                item {
                    val message = when {
                        state.failed -> texts.searchFailed
                        state.query.isNotBlank() && !state.loading && state.results.isEmpty() -> texts.noResults
                        else -> null
                    }
                    if (message != null) {
                        Text(
                            text = message,
                            fontSize = 15.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                                .alpha(0.8f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionRow(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = Color.Unspecified)
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrEmpty()) {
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
    }
}

@Composable
private fun RoundIconButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClickLabel = label, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp), tint = Color.Unspecified)
    }
}
