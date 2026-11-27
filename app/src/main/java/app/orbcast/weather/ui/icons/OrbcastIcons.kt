package app.orbcast.weather.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp
import app.orbcast.weather.ui.theme.OrbcastColors

/**
 * Iconițe liniare desenate ca ImageVector, cu căile copiate din mock-up
 * (viewBox 24×24). Culorile sunt incluse în iconiță; se afișează cu
 * `Icon(..., tint = Color.Unspecified)`.
 */
object OrbcastIcons {

    private val White = Color.White

    // --- Interfață ---
    val Menu = icon("Meniu") { line("M4 6h16M4 12h11M4 18h7", White, 2.2f) }
    val Search = icon("Caută") {
        line(circle(11f, 11f, 7f), White, 2.2f)
        line("M20 20l-3.5-3.5", White, 2.2f)
    }
    val Back = icon("Înapoi") { line("M15 18l-6-6 6-6", White, 2.2f) }
    val Close = icon("Șterge") { line("M6 6l12 12M18 6L6 18", White, 2.2f) }
    /** Țintă de localizare („Locația mea”). */
    val Locate = icon("Locația mea") {
        line(circle(12f, 12f, 7f), White, 2.2f)
        line(circle(12f, 12f, 2.5f), White, 2.2f, fill = White)
        line("M12 2v3M12 19v3M2 12h3M19 12h3", White, 2.2f)
    }
    /** Reclamă pornită: un dreptunghi (banda). */
    val AdOn = icon("Reclamă") {
        line("M5 7h14a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V9a2 2 0 0 1 2-2z", White, 2f)
        line("M7 12h10", White, 2f)
    }
    /** Reclamă oprită: dreptunghiul tăiat. */
    val AdOff = icon("Fără reclamă") {
        line("M5 7h14a2 2 0 0 1 2 2v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V9a2 2 0 0 1 2-2z", White, 2f)
        line("M4 4l16 16", White, 2f)
    }
    /** Ștergere: minus alb într-un cerc roșu (sertarul cu locații). */
    val Remove = icon("Șterge") {
        fill(circle(12f, 12f, 10f), Color(0xFFE5484D))
        line("M7.5 12h9", White, 2.4f)
    }
    /** Mâner pentru schimbarea ordinii (ține apăsat și trage). */
    val DragHandle = icon("Mută") { line("M5 9h14M5 15h14", White, 2f) }
    val Pin = icon("Pin") {
        line("M12 21s-7-6.2-7-11.5A7 7 0 0 1 19 9.5C19 14.8 12 21 12 21z", White, 2.2f)
        line(circle(12f, 9.5f, 2.5f), White, 2.2f)
    }
    val Sunrise = icon("Răsărit") {
        line("M4 18h16M7 18a5 5 0 0 1 10 0M12 6v3M5.6 10.6l1.6 1.2M18.4 10.6l-1.6 1.2", OrbcastColors.SunGold, 2.2f)
    }
    val Clock = icon("Ceas") {
        line(circle(12f, 12f, 9f), White, 2.2f)
        line("M12 7v5l3 2", White, 2.2f)
    }
    val Calendar = icon("Calendar") {
        line("M6 5h12a2.5 2.5 0 0 1 2.5 2.5v10a2.5 2.5 0 0 1-2.5 2.5H6a2.5 2.5 0 0 1-2.5-2.5v-10A2.5 2.5 0 0 1 6 5z", White, 2.2f)
        line("M3.5 10h17M8 3v4M16 3v4", White, 2.2f)
    }
    val ArrowDown = icon("Minim") { line("M12 4v16M6 14l6 6 6-6", OrbcastColors.ArrowMin, 3f) }
    val ArrowUp = icon("Maxim") { line("M12 20V4M6 10l6-6 6 6", OrbcastColors.ArrowMax, 3f) }
    /** Săgeată spre nord; se rotește după direcția vântului. */
    val Direction = icon("Direcție") { line("M12 3l6 18-6-4-6 4z", White, 2.2f) }
    val Wind = icon("Vânt") { line("M3 8h11a3 3 0 1 0-3-3M3 12h16a3 3 0 1 1-3 3M3 16h7", White, 2.2f) }
    val Drop = icon("Umiditate") { line(DROP, White, 2.2f) }
    val DropFilled = icon("Picătură") { fill(DROP, OrbcastColors.RainIcon) }

    // --- Vreme, varianta mare din sferă (44) ---
    val OrbSun = icon("Soare") {
        line(circle(12f, 12f, 4.5f), OrbcastColors.SunGold, 1.8f, fill = OrbcastColors.SunGold.copy(alpha = 0.35f))
        line(SUN_RAYS, OrbcastColors.SunGold, 1.8f)
    }
    val OrbMoon = icon("Lună") {
        line(MOON, OrbcastColors.Moon, 1.8f)
        line("M17 3.5v3M15.5 5h3", OrbcastColors.SunGold, 1.8f)
    }
    val OrbCloud = icon("Înnorat") { line(CLOUD, White, 1.6f) }
    val OrbRain = icon("Ploaie") {
        line(CLOUD_HIGH, White, 1.6f)
        line(RAIN_LINES, OrbcastColors.RainText, 1.6f)
    }
    val OrbSnow = icon("Ninsoare") {
        line("M12 3v18M4.2 7.5l15.6 9M4.2 16.5l15.6-9M9.5 4.5L12 7l2.5-2.5M9.5 19.5L12 17l2.5 2.5", White, 1.6f)
    }

    // --- Vreme, varianta mică (ore / zile) ---
    val Sun = icon("Senin") {
        line(circle(12f, 12f, 4f), OrbcastColors.SunGold, 1.8f)
        line(SUN_RAYS, OrbcastColors.SunGold, 1.8f)
    }
    val Moon = icon("Senin") { line(MOON, OrbcastColors.Moon, 1.8f) }
    val PartlyDay = icon("Parțial înnorat") {
        line(circle(15f, 7.5f, 3f), OrbcastColors.SunGold, 1.8f)
        line("M15 2v1M20.5 7.5h1M19 3.5l-.7.7", OrbcastColors.SunGold, 1.8f)
        line(SMALL_CLOUD, White, 1.8f)
    }
    val PartlyNight = icon("Parțial înnorat") {
        line("M20.5 9A4 4 0 0 1 15 3.5 4 4 0 1 0 20.5 9z", OrbcastColors.Moon, 1.8f)
        line(SMALL_CLOUD, White, 1.8f)
    }
    val Cloud = icon("Înnorat") { line(CLOUD, White, 1.8f) }
    val Rain = icon("Ploaie") {
        line(CLOUD_HIGH, White, 1.8f)
        line(RAIN_LINES, OrbcastColors.RainIcon, 1.8f)
    }
    val Snow = icon("Ninsoare") {
        line(CLOUD_HIGH, White, 1.8f)
        line("M8 18.5h.01M12 20.5h.01M16 18.5h.01M10 22h.01M14 22h.01", OrbcastColors.SnowDot, 2.6f)
    }

    // --- Căi comune ---
    private const val DROP = "M12 3s6 7 6 11a6 6 0 0 1-12 0c0-4 6-11 6-11z"
    private const val SUN_RAYS = "M12 2v2M12 20v2M2 12h2M20 12h2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"
    private const val MOON = "M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z"
    private const val CLOUD = "M7 19h10a4 4 0 0 0 0-8 5.5 5.5 0 0 0-10.6 1.5A3.3 3.3 0 0 0 7 19z"
    private const val CLOUD_HIGH = "M7 15h10a4 4 0 0 0 0-8 5.5 5.5 0 0 0-10.6 1.5A3.3 3.3 0 0 0 7 15z"
    private const val SMALL_CLOUD = "M6 20h9a3.5 3.5 0 0 0 0-7 4.5 4.5 0 0 0-8.6 1A3 3 0 0 0 6 20z"
    private const val RAIN_LINES = "M8 18l-1 3M12 18l-1 3M16 18l-1 3"

    private fun circle(cx: Float, cy: Float, r: Float) =
        "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0z"

    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()

    private fun ImageVector.Builder.line(d: String, color: Color, width: Float, fill: Color? = null) {
        addPath(
            pathData = addPathNodes(d),
            fill = fill?.let { SolidColor(it) },
            stroke = SolidColor(color),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }

    private fun ImageVector.Builder.fill(d: String, color: Color) {
        addPath(pathData = addPathNodes(d), fill = SolidColor(color))
    }
}
