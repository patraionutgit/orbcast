package app.orbcast.weather.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import java.time.Instant

/** Sursa unică a datelor meteo: rețea → cache → UI. */
class WeatherRepository(
    private val api: OpenMeteoApi,
    private val cache: ForecastCache,
    /** Locațiile salvate (sertarul), fiecare cu cache-ul ei; null în testele vechi. */
    private val saved: SavedPlaces? = null,
    private val clock: () -> Instant = Instant::now,
    /** Apelat după fiecare reîmprospătare reușită (ex. actualizarea widget-ului). */
    private val onUpdated: suspend () -> Unit = {},
) {
    /** Ultimele date salvate; se actualizează singur după fiecare reîmprospătare reușită. */
    val cached: Flow<CachedForecast?> = cache.cached

    suspend fun savedLocation(): SavedLocation? = cache.savedLocation()

    // --- Locațiile salvate (secțiunea 20) ---

    /** Locațiile salvate, în ordinea din sertar, cu ultimele date ale fiecăreia. */
    val places: Flow<List<SavedPlaceForecast>> = saved?.places ?: flowOf(emptyList())

    suspend fun addPlace(place: SavedPlace) { saved?.add(place) }
    suspend fun removePlace(id: String) { saved?.remove(id) }
    suspend fun reorderPlaces(ids: List<String>) { saved?.reorder(ids) }

    /** Cere prognoza pentru o locație salvată și o păstrează în cache-ul ei. */
    suspend fun refreshPlace(place: SavedPlace): Result<Unit> = runCatching {
        val body = fetch(place.coordinates)
        saved?.saveForecast(place.id, body, clock())
    }

    /** Prognoza pentru o locație doar vizualizată (nesalvată): nu intră în niciun cache. */
    suspend fun preview(coordinates: Coordinates, name: String): Result<CachedForecast> = runCatching {
        val body = fetch(coordinates)
        CachedForecast(OpenMeteoParser.parse(body), SavedLocation(coordinates, name), clock())
    }

    private suspend fun fetch(c: Coordinates): String {
        val body = withContext(Dispatchers.IO) { api.forecast(c.latitude, c.longitude).use { it.string() } }
        OpenMeteoParser.parse(body) // validează înainte de a suprascrie cache-ul
        return body
    }

    /** Cere prognoza pentru [location] și o salvează; la eșec cache-ul rămâne neatins. */
    suspend fun refresh(location: SavedLocation): Result<Unit> = runCatching {
        val body = withContext(Dispatchers.IO) {
            api.forecast(location.coordinates.latitude, location.coordinates.longitude).use { it.string() }
        }
        OpenMeteoParser.parse(body) // validează înainte de a suprascrie cache-ul
        cache.save(body, location, clock())
        runCatching { onUpdated() }
    }
}
