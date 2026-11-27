package app.orbcast.weather.ui.components

import androidx.compose.ui.graphics.Color
import app.orbcast.weather.domain.WeatherCategory

/**
 * Norii pentru fiecare categorie de vreme (secțiunea 9), ca
 * [top, scară, durată s, decalaj s, opacitate]. Senin: niciun nor.
 */
object WeatherClouds {

    private fun c(top: Float, scale: Float, duration: Float, delay: Float, opacity: Float) =
        CloudSpec(top, scale, duration, delay, opacity)

    /** (A) În sferă; traseu translateX −170 → +330. */
    fun inOrb(category: WeatherCategory): List<CloudSpec> = when (category) {
        WeatherCategory.Clear -> emptyList()
        WeatherCategory.PartlyCloudy -> listOf(c(30f, 0.55f, 26f, 4f, 0.32f))
        WeatherCategory.Cloudy -> listOf(c(20f, 0.8f, 22f, 3f, 0.45f), c(120f, 0.65f, 30f, 15f, 0.38f), c(205f, 0.9f, 26f, 9f, 0.42f))
        WeatherCategory.Rain -> listOf(c(16f, 0.85f, 24f, 6f, 0.50f), c(70f, 0.7f, 32f, 18f, 0.42f))
        WeatherCategory.Snow -> listOf(c(18f, 0.75f, 34f, 10f, 0.40f))
    }

    /**
     * (B) Pe tot ecranul; traseu translateX −260 → +420. „top” e pe pagina
     * lungă de [PAGE_HEIGHT] și se distribuie proporțional pe ecran.
     * Noaptea, opacitatea × 0.6.
     */
    fun onScreen(category: WeatherCategory): List<CloudSpec> = when (category) {
        WeatherCategory.Clear -> emptyList()
        WeatherCategory.PartlyCloudy -> listOf(c(90f, 1.3f, 70f, 10f, 0.22f), c(700f, 1.0f, 85f, 50f, 0.16f))
        WeatherCategory.Cloudy -> listOf(
            c(40f, 1.6f, 60f, 5f, 0.30f), c(260f, 1.2f, 75f, 40f, 0.24f), c(560f, 1.5f, 65f, 22f, 0.26f),
            c(980f, 1.3f, 80f, 60f, 0.20f), c(1400f, 1.6f, 70f, 30f, 0.22f),
        )
        WeatherCategory.Rain -> listOf(
            c(20f, 1.8f, 55f, 8f, 0.34f), c(180f, 1.4f, 65f, 35f, 0.28f),
            c(520f, 1.6f, 60f, 20f, 0.24f), c(1100f, 1.4f, 70f, 45f, 0.20f),
        )
        WeatherCategory.Snow -> listOf(c(40f, 1.5f, 70f, 12f, 0.26f), c(620f, 1.3f, 85f, 50f, 0.20f), c(1250f, 1.5f, 75f, 30f, 0.18f))
    }

    const val PAGE_HEIGHT = 1860f
    const val NIGHT_DIM = 0.6f

    /** Alb; la ploaie gri-albăstrui. */
    fun color(category: WeatherCategory): Color =
        if (category == WeatherCategory.Rain) Color(0xFFC9D6E8) else Color.White
}
