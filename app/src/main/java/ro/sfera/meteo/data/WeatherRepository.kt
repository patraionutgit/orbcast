package ro.sfera.meteo.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.Instant

/** Sursa unică a datelor meteo: rețea → cache → UI. */
class WeatherRepository(
    private val api: OpenMeteoApi,
    private val cache: ForecastCache,
    private val clock: () -> Instant = Instant::now,
    /** Apelat după fiecare reîmprospătare reușită (ex. actualizarea widget-ului). */
    private val onUpdated: suspend () -> Unit = {},
) {
    /** Ultimele date salvate; se actualizează singur după fiecare reîmprospătare reușită. */
    val cached: Flow<CachedForecast?> = cache.cached

    suspend fun savedLocation(): SavedLocation? = cache.savedLocation()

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
