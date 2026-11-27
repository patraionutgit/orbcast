package app.orbcast.weather.data

import kotlinx.coroutines.runBlocking
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PlaceSearchTest {

    /** The real list bundled with the app. */
    private val cities = PlaceSearch.parseBundled(File("src/main/assets/cities.json").readText())

    @Test fun bundledListLoads() {
        assertTrue(cities.size > 200)
        assertTrue(cities.none { it.ro.contains('ş') || it.ro.contains('ţ') })
    }

    /** The requested example: "Bu" → București and Budapesta among the suggestions. */
    @Test fun twoLettersSuggestBigCities() {
        val ro = PlaceSearch.matchBundled("Bu", "ro", cities).map { it.name }
        assertTrue(ro.containsAll(listOf("București", "Budapesta")))
        val en = PlaceSearch.matchBundled("Bu", "en", cities).map { it.name }
        assertTrue(en.containsAll(listOf("Bucharest", "Budapest")))
        // Sorted by population: Buenos Aires before Bucharest.
        assertTrue(en.indexOf("Buenos Aires") < en.indexOf("Bucharest"))
    }

    @Test fun matchIgnoresCaseDiacriticsAndLanguage() {
        assertEquals("Timișoara", PlaceSearch.matchBundled("timis", "ro", cities).first().name)
        // The name in another language is found too: "Londra" with the phone in English.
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

    @Test fun bundledCitiesHaveCountryCodes() {
        assertTrue(cities.all { it.cc?.length == 2 })
        assertEquals("RO", cities.first { it.en == "Bucharest" }.cc)
        assertEquals("GB", cities.first { it.en == "London" }.cc)
    }

    /** 1–2 letters (only the bundled list): cities from the current country first. */
    @Test fun bundledHomeCountryFirst() {
        val ro = PlaceSearch.merge(PlaceSearch.matchBundled("B", "ro", cities), emptyList(), "RO")
        assertEquals("RO", ro.first().countryCode)
        assertTrue(ro.first().name == "București")
        // No country: by population only.
        val any = PlaceSearch.merge(PlaceSearch.matchBundled("B", "ro", cities), emptyList(), null)
        assertTrue(any.first().population >= any[1].population)
    }

    /** The example from the spec: "Per" → first Periș (România), then Perth (Australia). */
    @Test fun searchMakesTwoRequestsAndPutsHomeCountryFirst() = runBlocking {
        val perth = """{"id":2063523,"name":"Perth","latitude":-31.95,"longitude":115.86,"feature_code":"PPLA","country_code":"AU","country":"Australia","admin1":"Western Australia","population":1896548}"""
        val peris = """{"id":670609,"name":"Periş","latitude":44.68,"longitude":26.01,"feature_code":"PPL","country_code":"RO","country":"România","admin1":"Ilfov","population":7000}"""
        val calls = mutableListOf<String?>()
        val api = object : GeocodingApi {
            override suspend fun search(name: String, count: Int, language: String, format: String, countryCode: String?): ResponseBody {
                synchronized(calls) { calls += countryCode }
                val body = if (countryCode == "RO") "[$peris]" else "[$perth,$peris]"
                return """{"results":$body}""".toResponseBody()
            }
        }
        val results = PlaceSearch(api) { cities }.search("Per", "ro", "RO")
        assertEquals(setOf("RO", null), calls.toSet())
        assertEquals(listOf("Periș", "Perth"), results.take(2).map { it.name })
        assertEquals(1, results.count { it.name == "Periș" })
        assertEquals("Ilfov, România", results.first().subtitle)
    }
}
