package ro.sfera.meteo.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Query
import ro.sfera.meteo.domain.Format
import java.text.Normalizer

/** Un oraș propus în căutare. */
data class Place(
    val name: String,
    /** Regiunea (județ, stat); null dacă lipsește sau e identică cu numele. */
    val region: String?,
    val country: String?,
    val coordinates: Coordinates,
    val population: Long,
) {
    /** „Ilfov, România” — rândul al doilea din lista de sugestii. */
    val subtitle: String get() = listOfNotNull(region?.takeIf { it != name }, country).joinToString(", ")
}

/** Geocoding Open-Meteo: nume de oraș → coordonate, în limba cerută. */
interface GeocodingApi {
    @GET("v1/search")
    suspend fun search(
        @Query("name") name: String,
        @Query("count") count: Int = 20,
        @Query("language") language: String,
        @Query("format") format: String = "json",
    ): ResponseBody

    companion object {
        const val BASE_URL = "https://geocoding-api.open-meteo.com/"
    }
}

@Serializable
internal data class GeocodingResponse(val results: List<GeocodingResult> = emptyList())

@Serializable
internal data class GeocodingResult(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    @SerialName("feature_code") val featureCode: String? = null,
    @SerialName("country_code") val countryCode: String? = null,
    val country: String? = null,
    val admin1: String? = null,
    val population: Long? = null,
)

/** Un oraș din lista inclusă în aplicație (assets/cities.json), cu numele în engleză și română. */
@Serializable
data class BundledCity(
    val en: String,
    val ro: String,
    /** Lipsește la unele teritorii (ex. Hong Kong). */
    val countryEn: String? = null,
    val countryRo: String? = null,
    val lat: Double,
    val lon: Double,
    val population: Long,
)

/**
 * Sugestii de orașe pentru textul scris. Open-Meteo caută prefixe abia de la 3
 * litere (pentru „Bu” întoarce doar localitățile numite exact „Bu”), așa că
 * aplicația are și o listă proprie cu ~200 de orașe mari, căutată după prefix
 * de la prima literă: „Bu” → Buenos Aires, București, Budapesta. Rezultatele
 * sunt combinate, fără dubluri, ordonate după populație.
 */
class PlaceSearch(
    private val api: GeocodingApi,
    private val bundled: () -> List<BundledCity>,
) {

    suspend fun search(query: String, language: String): List<Place> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val local = withContext(Dispatchers.Default) { matchBundled(q, language, bundled()) }
        // Sub 2 litere API-ul nu întoarce nimic util.
        if (q.length < 2) return local.take(MAX_RESULTS)
        val remote = runCatching {
            withContext(Dispatchers.IO) { api.search(q, language = language).use { it.string() } }
        }.map(::parseGeocoding)
        // Fără rețea: lista proprie dacă are ceva, altfel eroare (UI-ul o afișează).
        if (remote.isFailure && local.isEmpty()) throw remote.exceptionOrNull()!!
        return merge(local, remote.getOrDefault(emptyList()))
    }

    companion object {
        const val MAX_RESULTS = 10
        private val json = Json { ignoreUnknownKeys = true }

        /** Orașele din lista proprie al căror nume (în orice limbă) începe cu [query]. */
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
                    )
                }
        }

        /** Răspunsul geocoding → orașe (doar localități, nu țări sau regiuni). */
        internal fun parseGeocoding(body: String): List<Place> =
            json.decodeFromString<GeocodingResponse>(body).results
                .filter { it.featureCode?.startsWith("PPL") ?: true }
                .map { r ->
                    // GeoNames scrie adesea ş/ţ cu sedilă; în română corect e ș/ț.
                    val fix: (String) -> String =
                        if (r.countryCode == "RO" || r.countryCode == "MD") Format::fixRomanianDiacritics else { s -> s }
                    Place(
                        name = fix(r.name),
                        region = r.admin1?.let(fix),
                        country = r.country?.let(fix),
                        coordinates = Coordinates(r.latitude, r.longitude),
                        population = r.population ?: 0,
                    )
                }

        /** Combină listele fără dubluri (același oraș = sub 15 km), ordonat după populație. */
        fun merge(local: List<Place>, remote: List<Place>): List<Place> {
            val result = mutableListOf<Place>()
            // Rezultatele API au regiune; le preferăm la dubluri.
            (remote + local).forEach { p ->
                if (result.none { it.coordinates.distanceKmTo(p.coordinates) < 15.0 }) result += p
            }
            return result.sortedByDescending { it.population }.take(MAX_RESULTS)
        }

        /** Fără diacritice și litere mari: „bucurești” ~ „Bucuresti” ~ „BUCU”. */
        private fun fold(s: String): String =
            Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

        fun parseBundled(text: String): List<BundledCity> = json.decodeFromString(text)
    }
}
