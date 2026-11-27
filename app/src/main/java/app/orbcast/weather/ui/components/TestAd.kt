package app.orbcast.weather.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.orbcast.weather.ui.icons.OrbcastIcons
import app.orbcast.weather.ui.theme.LocalTexts

/** Înălțimea benzii de reclamă (fără bara de navigare a sistemului). */
val TestAdBannerHeight = 60.dp

/**
 * Banda de reclamă (secțiunea 20): fixă la baza ecranului, nu se mișcă la scroll.
 * Fără cont de reclame, arată doar spațiul rezervat: o casetă 320×50 „Spațiu publicitar”.
 */
@Composable
fun TestAdBanner(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(8, 12, 30).copy(alpha = 0.78f)),
    ) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.12f)))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(TestAdBannerHeight - 1.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(320.dp, 50.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(LocalTexts.current.adPlaceholder, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.alpha(0.6f))
            }
        }
        Box(Modifier.windowInsetsPadding(WindowInsets.navigationBars))
    }
}

/**
 * Butonul de test „Pornește reclama (test)” / „Oprește reclama (test)”: pastilă de 28 dp
 * (țintă de atingere 48 dp), chenar alb 30%, fundal alb 10%, text 11 sp / 600.
 */
@Composable
fun TestAdToggle(enabled: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val texts = LocalTexts.current
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(role = Role.Switch, onClick = onToggle)
            .semantics { stateDescription = if (enabled) texts.adOnState else texts.adOffState },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .height(28.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.10f))
                .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(if (enabled) OrbcastIcons.AdOn else OrbcastIcons.AdOff, null, Modifier.size(14.dp), tint = Color.Unspecified)
            Text(if (enabled) texts.testAdTurnOff else texts.testAdTurnOn, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}
