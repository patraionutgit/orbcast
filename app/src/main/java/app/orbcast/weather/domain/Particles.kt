package app.orbcast.weather.domain

/**
 * A raindrop: horizontal position, length, duration of one fall and start
 * offset (negative delay, so they don't all start at once).
 */
data class Drop(val x: Float, val length: Float, val durationS: Float, val delayS: Float)

/** A snowflake: horizontal position, diameter, duration of one fall, offset and opacity. */
data class Flake(val x: Float, val size: Float, val durationS: Float, val delayS: Float, val alpha: Float)

/**
 * Rain and snow particles (section 9), with the mock-up values.
 * Positions are pseudo-random but deterministic (fixed seed), so they don't
 * "jump" on recomposition. In the orb the units are dp (the orb is 316);
 * on screen, x is a fraction of the width (0..1).
 */
object Particles {

    private class Rng(seed: Int) {
        private var s = seed.toLong()
        fun next(): Float {
            s = (s * 9301 + 49297) % 233280
            return s / 233280f
        }
    }

    /** 24 drops "on the glass": x 26–290, length 10–20, 1.6–3.2 s. */
    fun orbDrops(count: Int = 24, seed: Int = 3): List<Drop> = Rng(seed).let { r ->
        List(count) {
            Drop(x = 26 + r.next() * 264, durationS = 1.6f + r.next() * 1.6f, length = 10 + r.next() * 10, delayS = r.next() * 3)
        }
    }

    /** 32 flakes in the orb: x 20–296, Ø 3–7, 5–10 s, opacity 0.6–1. */
    fun orbFlakes(count: Int = 32, seed: Int = 13): List<Flake> = Rng(seed).let { r ->
        List(count) {
            Flake(x = 20 + r.next() * 276, size = 3 + r.next() * 4, durationS = 5 + r.next() * 5, alpha = 0.6f + r.next() * 0.4f, delayS = r.next() * 10)
        }
    }

    /** ~90 drops on screen: length 14–28, 2.2–3.6 s. */
    fun screenDrops(count: Int = 90, seed: Int = 5): List<Drop> = Rng(seed).let { r ->
        List(count) {
            Drop(x = r.next(), durationS = 2.2f + r.next() * 1.4f, length = 14 + r.next() * 14, delayS = r.next() * 4)
        }
    }

    /** ~110 flakes on screen: Ø 2–6, 14–26 s, opacity 0.45–0.95. */
    fun screenFlakes(count: Int = 110, seed: Int = 11): List<Flake> = Rng(seed).let { r ->
        List(count) {
            Flake(x = r.next(), size = 2 + r.next() * 4, durationS = 14 + r.next() * 12, alpha = 0.45f + r.next() * 0.5f, delayS = r.next() * 26)
        }
    }

    /** Progress (0..1) of a repeating particle at time [timeS]. */
    fun progress(timeS: Float, durationS: Float, delayS: Float): Float = ((timeS + delayS) % durationS) / durationS
}
