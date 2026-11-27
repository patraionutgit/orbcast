package app.orbcast.weather.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import java.time.Instant

/** Single source of weather data: network → cache → UI. */
class WeatherRepository(
    private val api: OpenMeteoApi,
    private val cache: ForecastCache,
    /** The saved locations (the drawer), each with its own cache; null in older tests. */
    private val saved: SavedPlaces? = null,
    private val clock: () -> Instant = Instant::now,
    /** Called after each successful refresh (e.g. updating the widget). */
    private val onUpdated: suspend () -> Unit = {},
) {
    /** The latest saved data; updates itself after each successful refresh. */
    val cached: Flow<CachedForecast?> = cache.cached

    suspend fun savedLocation(): SavedLocation? = cache.savedLocation()

    // --- Saved locations (section 20) ---

    /** The saved locations, in drawer order, each with its latest data. */
    val places: Flow<List<SavedPlaceForecast>> = saved?.places ?: flowOf(emptyList())

    suspend fun addPlace(place: SavedPlace) { saved?.add(place) }
    suspend fun removePlace(id: String) { saved?.remove(id) }
    suspend fun reorderPlaces(ids: List<String>) { saved?.reorder(ids) }

    /** Fetches the forecast for a saved location and stores it in its cache. */
    suspend fun refreshPlace(place: SavedPlace): Result<Unit> = runCatching {
        val body = fetch(place.coordinates)
        saved?.saveForecast(place.id, body, clock())
    }

    /** Forecast for a location that is only previewed (not saved): goes into no cache. */
    suspend fun preview(coordinates: Coordinates, name: String): Result<CachedForecast> = runCatching {
        val body = fetch(coordinates)
        CachedForecast(OpenMeteoParser.parse(body), SavedLocation(coordinates, name), clock())
    }

    private suspend fun fetch(c: Coordinates): String {
        val body = withContext(Dispatchers.IO) { api.forecast(c.latitude, c.longitude).use { it.string() } }
        OpenMeteoParser.parse(body) // validate before overwriting the cache
        return body
    }

    /** Fetches the forecast for [location] and saves it; on failure the cache is left untouched. */
    suspend fun refresh(location: SavedLocation): Result<Unit> = runCatching {
        val body = withContext(Dispatchers.IO) {
            api.forecast(location.coordinates.latitude, location.coordinates.longitude).use { it.string() }
        }
        OpenMeteoParser.parse(body) // validate before overwriting the cache
        cache.save(body, location, clock())
        runCatching { onUpdated() }
    }
}
