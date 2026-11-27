package app.orbcast.weather.ui.theme

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.orbcast.weather.R

/** Inter, greutățile 300–800 (secțiunea 5). */
val Inter = FontFamily(
    Font(R.font.inter_light, FontWeight.Light),
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
)

/** Culorile de accent din secțiunea 5. */
object OrbcastColors {
    val Text = Color.White
    val SunGold = Color(0xFFFFD27A)
    val RayLitDay = Color(0xFFFFE08A)
    val RayLitWarm = Color(0xFFFFC48A)
    val RayDim = Color(255, 214, 140).copy(alpha = 0.28f)
    val RayGlow = Color(255, 205, 110)
    val RainIcon = Color(0xFF8EC5FF)
    val RainText = Color(0xFFBFE0FF)
    val SnowDot = Color(0xFFE6F2FF)
    val Moon = Color(0xFFAFC0FF)
    val ArrowMin = Color(0xFF8EC5FF)
    val ArrowMax = Color(0xFFFF9A7A)

    val GlassFill = Color(10, 20, 50).copy(alpha = 0.32f)
    val GlassBorder = Color.White.copy(alpha = 0.28f)
    val DividerStrong = Color.White.copy(alpha = 0.18f)
    val DividerSoft = Color.White.copy(alpha = 0.12f)
    val PillFill = Color.White.copy(alpha = 0.16f)
}

/**
 * Tema aplicației: design custom peste Material 3. Textul implicit e alb, Inter,
 * cu umbra discretă 0 1 6 rgba(0,0,0,0.25) ca să se citească pe orice cer.
 */
@Composable
fun OrbcastTheme(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val baseStyle = remember(density) {
        TextStyle(
            color = OrbcastColors.Text,
            fontFamily = Inter,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            letterSpacing = 0.sp,
            shadow = with(density) {
                Shadow(
                    color = Color.Black.copy(alpha = 0.25f),
                    offset = Offset(0f, 1.dp.toPx()),
                    blurRadius = 6.dp.toPx(),
                )
            },
        )
    }
    MaterialTheme(colorScheme = darkColorScheme()) {
        CompositionLocalProvider(LocalTextStyle provides baseStyle, content = content)
    }
}
