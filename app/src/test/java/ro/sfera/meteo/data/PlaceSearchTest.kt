package ro.sfera.meteo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PlaceSearchTest {

    /** Lista reală inclusă în aplicație. */
    private val cities = PlaceSearch.parseBundled(File("src/main/assets/cities.json").readText())

    @Test fun bundledListLoads() {
        assertTrue(cities.size > 200)
        assertTrue(cities.none { it.ro.contains('ş') || it.ro.contains('ţ') })
    }

    /** Exemplul cerut: „Bu” → București și Budapesta printre sugestii. */
    @Test fun twoLettersSuggestBigCities() {
        val ro = PlaceSearch.matchBundled("Bu", "ro", cities).map { it.name }
        assertTrue(ro.containsAll(listOf("București", "Budapesta")))
        val en = PlaceSearch.matchBundled("Bu", "en", cities).map { it.name }
        assertTrue(en.containsAll(listOf("Bucharest", "Budapest")))
        // Ordonate după populație: Buenos Aires înaintea Bucureștiului.
        assertTrue(en.indexOf("Buenos Aires") < en.indexOf("Bucharest"))
    }

    @Test fun matchIgnoresCaseDiacriticsAndLanguage() {
        assertEquals("Timișoara", PlaceSearch.matchBundled("timis", "ro", cities).first().name)
        // Numele în altă limbă se găsește și el: „Londra” cu telefonul în engleză.
        assertEquals("London", PlaceSearch.matchBundled("Londr", "en", cities).first().name)
        assertEquals("România", PlaceSearch.matchBundled("Popești", "ro", cities).first().country)
    }

    @Test fun parsesGeocodingAndKeepsOnlyPlaces() {
        val body = """
            {"results":[
              {"name":"Paraguay","latitude":-23.0,"longitude":-58.0,"feature_code":"PCLI","country_code":"PY","country":"Paraguay","population":7013078},
              {"name":"Paris","latitude":48.85,"longitude":2.35,"feature_code":"PPLC","country_code":"FR","country":"France","admin1":"Île-de-France","population":2138551},
              {"name":"Popeşti-Leordeni","latitude":44.38,"longitude":26.17,"feature_code":"PPL","country_code":"RO","country":"România","admin1":"Ilfov","population":15279}
            ]}
        """.trimIndent()
        val places = PlaceSearch.parseGeocoding(body)
        assertEquals(listOf("Paris", "Popești-Leordeni"), places.map { it.name })
        assertEquals("Île-de-France, France", places[0].subtitle)
        assertEquals("Ilfov, România", places[1].subtitle)
    }

    @Test fun emptyGeocodingResponse() = assertTrue(PlaceSearch.parseGeocoding("""{"generationtime_ms":0.1}""").isEmpty())

    @Test fun mergeRemovesDuplicatesAndSortsByPopulation() {
        val local = PlaceSearch.matchBundled("Buc", "ro", cities)
        val remote = listOf(
            Place("București", "București", "România", Coordinates(44.43, 26.10), 1_877_155),
            Place("Bucha", "Kyiv", "Ucraina", Coordinates(50.54, 30.22), 42_279),
        )
        val merged = PlaceSearch.merge(local, remote)
        assertEquals(1, merged.count { it.name == "București" })
        assertEquals("București", merged.first().name)
        assertTrue(merged.any { it.name == "Bucha" })
    }
}
