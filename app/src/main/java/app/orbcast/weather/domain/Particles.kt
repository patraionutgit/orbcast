package app.orbcast.weather.domain

/**
 * O picătură: poziție orizontală, lungime, durata unei căderi și decalajul de
 * pornire (întârziere negativă, ca să nu pornească toate odată).
 */
data class Drop(val x: Float, val length: Float, val durationS: Float, val delayS: Float)

/** Un fulg: poziție orizontală, diametru, durata unei căderi, decalaj și opacitate. */
data class Flake(val x: Float, val size: Float, val durationS: Float, val delayS: Float, val alpha: Float)

/**
 * Particulele de ploaie și ninsoare (secțiunea 9), cu valorile din mock-up.
 * Pozițiile sunt pseudo-aleatoare dar deterministe (seed fix), ca să nu
 * „sară” la recompunere. În sferă unitățile sunt dp (sfera are 316);
 * pe ecran, x e o fracțiune din lățime (0..1).
 */
object Particles {

    private class Rng(seed: Int) {
        private var s = seed.toLong()
        fun next(): Float {
            s = (s * 9301 + 49297) % 233280
            return s / 233280f
        }
    }

    /** 24 de picături „pe sticlă”: x 26–290, lungime 10–20, 1,6–3,2 s. */
    fun orbDrops(count: Int = 24, seed: Int = 3): List<Drop> = Rng(seed).let { r ->
        List(count) {
            Drop(x = 26 + r.next() * 264, durationS = 1.6f + r.next() * 1.6f, length = 10 + r.next() * 10, delayS = r.next() * 3)
        }
    }

    /** 32 de fulgi în sferă: x 20–296, Ø 3–7, 5–10 s, opacitate 0,6–1. */
    fun orbFlakes(count: Int = 32, seed: Int = 13): List<Flake> = Rng(seed).let { r ->
        List(count) {
            Flake(x = 20 + r.next() * 276, size = 3 + r.next() * 4, durationS = 5 + r.next() * 5, alpha = 0.6f + r.next() * 0.4f, delayS = r.next() * 10)
        }
    }

    /** ~90 de picături pe ecran: lungime 14–28, 2,2–3,6 s. */
    fun screenDrops(count: Int = 90, seed: Int = 5): List<Drop> = Rng(seed).let { r ->
        List(count) {
            Drop(x = r.next(), durationS = 2.2f + r.next() * 1.4f, length = 14 + r.next() * 14, delayS = r.next() * 4)
        }
    }

    /** ~110 fulgi pe ecran: Ø 2–6, 14–26 s, opacitate 0,45–0,95. */
    fun screenFlakes(count: Int = 110, seed: Int = 11): List<Flake> = Rng(seed).let { r ->
        List(count) {
            Flake(x = r.next(), size = 2 + r.next() * 4, durationS = 14 + r.next() * 12, alpha = 0.45f + r.next() * 0.5f, delayS = r.next() * 26)
        }
    }

    /** Progresul (0..1) al unei particule care se repetă, la momentul [timeS]. */
    fun progress(timeS: Float, durationS: Float, delayS: Float): Float = ((timeS + delayS) % durationS) / durationS
}
