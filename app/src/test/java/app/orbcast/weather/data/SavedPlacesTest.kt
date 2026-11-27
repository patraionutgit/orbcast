package app.orbcast.weather.data

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant

/** Locațiile salvate (secțiunea 20): adăugare, ordine, ștergere și cache-ul fiecăreia. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = android.app.Application::class)
class SavedPlacesTest {

    private val bucharest = SavedPlace("București", 44.4323, 26.1063, "România")
    private val budapest = SavedPlace("Budapesta", 47.4980, 19.0399, "Ungaria")
    private val vienna = SavedPlace("Viena", 48.2085, 16.3721, "Austria")
    private val json = File("src/test/resources/open-meteo-sample.json").readText()

    @Test fun addReorderRemoveAndCache() = runBlocking {
        val store = SavedPlaces(ApplicationProvider.getApplicationContext())
        store.add(bucharest)
        store.add(budapest)
        store.add(vienna)
        store.add(bucharest) // fără dubluri
        assertEquals(listOf("București", "Budapesta", "Viena"), store.list().map { it.name })

        store.reorder(listOf(vienna.id, bucharest.id, budapest.id))
        assertEquals(listOf("Viena", "București", "Budapesta"), store.list().map { it.name })

        store.saveForecast(budapest.id, json, Instant.ofEpochSecond(1_000))
        val cached = store.places.first().first { it.place.id == budapest.id }.cached
        assertNotNull(cached)
        assertEquals("Budapesta", cached!!.location.name)
        assertNull(store.places.first().first { it.place.id == vienna.id }.cached)

        store.remove(budapest.id)
        assertEquals(listOf("Viena", "București"), store.list().map { it.name })
        // Cache-ul unei locații șterse nu mai e păstrat.
        store.saveForecast(budapest.id, json, Instant.now())
        store.add(budapest)
        assertNull(store.places.first().first { it.place.id == budapest.id }.cached)
    }

    @Test fun idFromCoordinates() {
        assertEquals("44.4323,26.1063", bucharest.id)
        val fromSearch = SavedPlace.from(Place("București", "București", "România", Coordinates(44.4323, 26.1063), 1))
        assertEquals(bucharest.id, fromSearch.id)
        assertEquals("România", fromSearch.subtitle) // regiunea identică cu numele nu se repetă
    }
}
