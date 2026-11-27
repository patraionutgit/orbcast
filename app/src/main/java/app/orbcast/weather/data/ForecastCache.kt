package app.orbcast.weather.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import app.orbcast.weather.domain.Forecast
import java.time.Instant

/** A position on the globe. */
data class Coordinates(val latitude: Double, val longitude: Double)

/**
 * The location the latest data was requested for, with its name. [pinned] = city
 * picked from search: stays pinned (also after restart) until "My location".
 */
data class SavedLocation(val coordinates: Coordinates, val name: String, val pinned: Boolean = false)

/** The latest data received, so the app shows something instantly at startup and offline. */
data class CachedForecast(
    val forecast: Forecast,
    val location: SavedLocation,
    val fetchedAt: Instant,
)

private val Context.forecastStore: DataStore<Preferences> by preferencesDataStore(name = "forecast")

/**
 * The cache (section 2): last JSON response + time received + location.
 * The JSON is stored raw and parsed on read, with the same parser as the network.
 */
class ForecastCache(context: Context) {

    private val store = context.applicationContext.forecastStore

    val cached: Flow<CachedForecast?> = store.data.map { p ->
        val json = p[JSON] ?: return@map null
        val forecast = runCatching { OpenMeteoParser.parse(json) }.getOrNull() ?: return@map null
        CachedForecast(
            forecast = forecast,
            location = p.savedLocation() ?: SavedLocation(Coordinates(forecast.latitude, forecast.longitude), ""),
            fetchedAt = Instant.ofEpochMilli(p[FETCHED_AT] ?: 0L),
        )
    }

    suspend fun savedLocation(): SavedLocation? = store.data.first().savedLocation()

    suspend fun save(json: String, location: SavedLocation, fetchedAt: Instant) {
        store.edit { p ->
            p[JSON] = json
            p[FETCHED_AT] = fetchedAt.toEpochMilli()
            p[LAT] = location.coordinates.latitude
            p[LON] = location.coordinates.longitude
            p[NAME] = location.name
            p[PINNED] = location.pinned
        }
    }

    private fun Preferences.savedLocation(): SavedLocation? {
        val lat = this[LAT] ?: return null
        val lon = this[LON] ?: return null
        return SavedLocation(Coordinates(lat, lon), this[NAME].orEmpty(), this[PINNED] ?: false)
    }

    private companion object {
        val JSON = stringPreferencesKey("json")
        val FETCHED_AT = longPreferencesKey("fetched_at")
        val LAT = doublePreferencesKey("lat")
        val LON = doublePreferencesKey("lon")
        val NAME = stringPreferencesKey("name")
        val PINNED = booleanPreferencesKey("pinned")
    }
}
