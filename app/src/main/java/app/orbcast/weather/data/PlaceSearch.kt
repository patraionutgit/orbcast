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

/** Un oraș propus în căutare. */
data class Place(
    val name: String,
    /** Regiunea (județ, stat); null dacă lipsește sau e identică cu numele. */
    val region: String?,
    val country: String?,
    val coordinates: Coordinates,
    val population: Long,
    /** Codul ISO al țării („RO”); null dacă nu e cunoscut. */
    val countryCode: String? = null,
    /** Id-ul GeoNames din geocoding (pentru dubluri); null pentru lista inclusă. */
    val id: Long? = null,
) {
    /** „Ilfov, România” — regiunea și țara, afișate lângă nume („Periș · Ilfov, România”). */
    val subtitle: String get() = listOfNotNull(region?.takeIf { it != name }, country).joinToString(", ")
}

/** Geocoding Open-Meteo: nume de oraș → coordonate, în limba cerută (adresa vine din BuildConfig). */
interface GeocodingApi {
    @GET("v1/search")
    suspend fun search(
        @Query("name") name: String,
        @Query("count") count: Int = 20,
        @Query("language") language: String,
        @Query("format") format: String = "json",
        /** Filtrul pe țară (ISO, ex. „RO”); null = toată lumea. */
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

/** Un oraș din lista inclusă în aplicație (assets/cities.json), cu numele în engleză și română. */
@Serializable
data class BundledCity(
    val en: String,
    val ro: String,
    /** Lipsește la unele teritorii (ex. Hong Kong). */
    val countryEn: String? = null,
    val countryRo: String? = null,
    /** Codul ISO al țării. */
    val cc: String? = null,
    val lat: Double,
    val lon: Double,
    val population: Long,
)

/**
 * Sugestii de orașe pentru textul scris. Open-Meteo caută prefixe abia de la 3
 * litere (pentru „Bu” întoarce doar localitățile numite exact „Bu”), așa că
 * aplicația are și o listă proprie cu ~200 de orașe mari, căutată după prefix
 * de la prima literă: „Bu” → Buenos Aires, București, Budapesta.
 *
 * Rezultatele din țara în care se află utilizatorul vin primele (secțiunea 3):
 * pentru același text se fac două cereri în paralel, una cu `countryCode`, una
 * fără; întâi orașele din țară, apoi restul, fără dubluri. În fiecare grup,
 * ordinea e după populație.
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
        // Sub 2 litere API-ul nu întoarce nimic util.
        if (q.length < 2) return merge(local, emptyList(), cc)
        val (inCountry, everywhere) = coroutineScope {
            val national = cc?.let { code -> async { fetch(q, language, code) } }
            val global = async { fetch(q, language, null) }
            (national?.await() ?: Result.success(emptyList())) to global.await()
        }
        // Fără rețea: lista proprie dacă are ceva, altfel eroare (UI-ul o afișează).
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
                        countryCode = it.cc,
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
                        countryCode = r.countryCode,
                        id = r.id,
                    )
                }

        /**
         * Combină listele fără dubluri (același id GeoNames sau același oraș la sub 15 km):
         * întâi orașele din țara [countryCode], apoi restul; în fiecare grup, după populație.
         */
        fun merge(local: List<Place>, remote: List<Place>, countryCode: String? = null): List<Place> {
            val result = mutableListOf<Place>()
            // Rezultatele API au regiune; le preferăm la dubluri.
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

        /** Fără diacritice și litere mari: „bucurești” ~ „Bucuresti” ~ „BUCU”. */
        private fun fold(s: String): String =
            Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()

        fun parseBundled(text: String): List<BundledCity> = json.decodeFromString(text)
    }
}
