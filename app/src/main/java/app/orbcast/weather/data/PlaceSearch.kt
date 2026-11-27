package app.orbcast.weather.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Query
import app.orbcast.weather.domain.Format
import java.text.Normalizer

/** A city suggested in search. */
data class Place(
    val name: String,
    /** The region (county, state); null if missing or identical to the name. */
    val region: String?,
    val country: String?,
    val coordinates: Coordinates,
    val population: Long,
    /** ISO country code ("RO"); null if unknown. */
    val countryCode: String? = null,
    /** GeoNames id from geocoding (for duplicates); null for the bundled list. */
    val id: Long? = null,
) {
    /** "Ilfov, România" — region and country, shown next to the name ("Periș · Ilfov, România"). */
    val subtitle: String get() = listOfNotNull(region?.takeIf { it != name }, country).joinToString(", ")
}

/** Open-Meteo geocoding: city name → coordinates, in the requested language (base URL comes from BuildConfig). */
interface GeocodingApi {
    @GET("v1/search")
    suspend fun search(
        @Query("name") name: String,
        @Query("count") count: Int = 20,
        @Query("language") language: String,
        @Query("format") format: String = "json",
        /** Country filter (ISO, e.g. "RO"); null = whole world. */
        @Query("countryCode") countryCode: String? = null,
    ): ResponseBody
}

@Serializable
internal data class GeocodingResponse(val results: List<GeocodingResult> = emptyList())

@Serializable
internal data class GeocodingResult(
    val id: Long? = null,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    @SerialName("feature_code") val featureCode: String? = null,
    @SerialName("country_code") val countryCode: String? = null,
    val country: String? = null,
    val admin1: String? = null,
    val population: Long? = null,
)

/** A city from the list bundled with the app (assets/cities.json), with English and Romanian names. */
@Serializable
data class BundledCity(
    val en: String,
    val ro: String,
    /** Missing for some territories (e.g. Hong Kong). */
    val countryEn: String? = null,
    val countryRo: String? = null,
    /** ISO country code. */
    val cc: String? = null,
    val lat: Double,
    val lon: Double,
    val population: Long,
)

/**
 * City suggestions for the typed text. Open-Meteo only matches prefixes from 3
 * letters on (for "Bu" it returns only places named exactly "Bu"), so the
 * app also has its own list of ~200 large cities, searched by prefix
 * from the first letter: "Bu" → Buenos Aires, București, Budapesta.
 *
 * Results from the user's current country come first (section 3):
 * for the same text two requests run in parallel, one with `countryCode`, one
 * without; first the cities in the country, then the rest, without duplicates. Within each group,
 * the order is by population.
 */
class PlaceSearch(
    private val api: GeocodingApi,
    private val bundled: () -> List<BundledCity>,
) {

    suspend fun search(query: String, language: String, countryCode: String? = null): List<Place> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val cc = countryCode?.uppercase()
        val local = withContext(Dispatchers.Default) { matchBundled(q, language, bundled()) }
        // Below 2 letters the API returns nothing useful.
        if (q.length < 2) return merge(local, emptyList(), cc)
        val (inCountry, everywhere) = coroutineScope {
            val national = cc?.let { code -> async { fetch(q, language, code) } }
            val global = async { fetch(q, language, null) }
            (national?.await() ?: Result.success(emptyList())) to global.await()
        }
        // No network: the own list if it has anything, otherwise an error (the UI shows it).
        if (everywhere.isFailure && inCountry.isFailure && local.isEmpty()) throw everywhere.exceptionOrNull()!!
        val remote = inCountry.getOrDefault(emptyList()) + everywhere.getOrDefault(emptyList())
        return merge(local, remote, cc)
    }

    private suspend fun fetch(q: String, language: String, countryCode: String?): Result<List<Place>> =
        runCatching {
            withContext(Dispatchers.IO) {
                api.search(q, language = language, countryCode = countryCode).use { it.string() }
            }
        }.map(::parseGeocoding)

    companion object {
        const val MAX_RESULTS = 20
        private val json = Json { ignoreUnknownKeys = true }

        /** Cities from the own list whose name (in any language) starts with [query]. */
        fun matchBundled(query: String, language: String, cities: List<BundledCity>): List<Place> {
            val q = fold(query)
            return cities
                .filter { fold(it.en).startsWith(q) || fold(it.ro).startsWith(q) }
                .sortedByDescending { it.population }
                .map {
                    val ro = language == "ro"
                    Place(
                        name = if (ro) it.ro else it.en,
                        region = null,
                        country = if (ro) it.countryRo else it.countryEn,
                        coordinates = Coordinates(it.lat, it.lon),
                        population = it.population,
                        countryCode = it.cc,
                    )
                }
        }

        /** Geocoding response → cities (populated places only, not countries or regions). */
        internal fun parseGeocoding(body: String): List<Place> =
            json.decodeFromString<GeocodingResponse>(body).results
                .filter { it.featureCode?.startsWith("PPL") ?: true }
                .map { r ->
                    // GeoNames often writes ş/ţ with a cedilla; correct Romanian is ș/ț.
                    val fix: (String) -> String =
                        if (r.countryCode == "RO" || r.countryCode == "MD") Format::fixRomanianDiacritics else { s -> s }
                    Place(
                        name = fix(r.name),
                        region = r.admin1?.let(fix),
                        country = r.country?.let(fix),
                        coordinates = Coordinates(r.latitude, r.longitude),
                        population = r.population ?: 0,
                        countryCode = r.countryCode,
                        id = r.id,
                    )
                }

        /**
         * Merges the lists without duplicates (same GeoNames id or same city within 15 km):
         * first the cities in country [countryCode], then the rest; within each group, by population.
         */
        fun merge(local: List<Place>, remote: List<Place>, countryCode: String? = null): List<Place> {
            val result = mutableListOf<Place>()
            // API results have a region; prefer them for duplicates.
            (remote + local).forEach { p ->
                val duplicate = result.any {
                    (p.id != null && it.id == p.id) || it.coordinates.distanceKmTo(p.coordinates) < 15.0
                }
                if (!duplicate) result += p
            }
            val byPopulation = result.sortedByDescending { it.population }
            val (home, abroad) = byPopulation.partition {
                countryCode != null && it.countryCode.equals(countryCode, ignoreCase = true)
            }
            return (home + abroad).take(MAX_RESULTS)
        }

        /** Ignores diacritics and case: "bucurești" ~ "Bucuresti" ~ "BUCU". */
        private fun fold(s: String): String =
            Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

        fun parseBundled(text: String): List<BundledCity> = json.decodeFromString(text)
    }
}
