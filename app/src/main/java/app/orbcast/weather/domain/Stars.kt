package app.orbcast.weather.domain

/** A star: relative position (0..1) on screen, size in dp and opacity. */
data class Star(val x: Float, val y: Float, val sizeDp: Float, val alpha: Float)

/**
 * Night stars (section 6): pseudo-random but deterministic positions,
 * with the same generator as the mock-up (seed 7), so they don't "jump" on recomposition.
 */
object Stars {

    fun generate(count: Int = 90, seed: Int = 7): List<Star> {
        var s = seed.toLong() // Long: 233279 × 9301 overflows Int.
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
