package app.orbcast.weather.domain

/** O stea: poziție relativă (0..1) pe ecran, mărime în dp și opacitate. */
data class Star(val x: Float, val y: Float, val sizeDp: Float, val alpha: Float)

/**
 * Stelele de noapte (secțiunea 6): poziții pseudo-aleatoare dar deterministe,
 * cu același generator ca mock-up-ul (seed 7), ca să nu „sară” la recompunere.
 */
object Stars {

    fun generate(count: Int = 90, seed: Int = 7): List<Star> {
        var s = seed.toLong() // Long: 233279 × 9301 depășește Int.
        fun rnd(): Float {
            s = (s * 9301 + 49297) % 233280
            return s / 233280f
        }
        return List(count) {
            val size = if (rnd() < 0.15f) 2.5f else 1.5f
            val x = rnd()
            val y = rnd()
            Star(x = x, y = y, sizeDp = size, alpha = 0.35f + rnd() * 0.6f)
        }
    }
}
