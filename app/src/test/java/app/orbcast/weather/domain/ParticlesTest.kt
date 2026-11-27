package app.orbcast.weather.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParticlesTest {

    @Test fun countsFromSpec() {
        assertEquals(24, Particles.orbDrops().size)
        assertEquals(32, Particles.orbFlakes().size)
        assertEquals(90, Particles.screenDrops().size)
        assertEquals(110, Particles.screenFlakes().size)
    }

    @Test fun deterministic() {
        assertEquals(Particles.screenFlakes(), Particles.screenFlakes())
        assertEquals(Particles.orbDrops(), Particles.orbDrops())
    }

    @Test fun orbDropsInRange() = assertTrue(
        Particles.orbDrops().all { it.x in 26f..290f && it.length in 10f..20f && it.durationS in 1.6f..3.2f },
    )

    @Test fun orbFlakesInRange() = assertTrue(
        Particles.orbFlakes().all { it.x in 20f..296f && it.size in 3f..7f && it.durationS in 5f..10f && it.alpha in 0.6f..1f },
    )

    @Test fun screenParticlesInRange() {
        assertTrue(Particles.screenDrops().all { it.x in 0f..1f && it.length in 14f..28f && it.durationS in 2.2f..3.6f })
        assertTrue(Particles.screenFlakes().all { it.x in 0f..1f && it.size in 2f..6f && it.durationS in 14f..26f && it.alpha in 0.45f..0.95f })
    }

    @Test fun progressLoops() {
        assertEquals(0.5f, Particles.progress(timeS = 1f, durationS = 4f, delayS = 1f), 1e-6f)
        assertEquals(0.25f, Particles.progress(timeS = 9f, durationS = 4f, delayS = 0f), 1e-6f)
    }
}
