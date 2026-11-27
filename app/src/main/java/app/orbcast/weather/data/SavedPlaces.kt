package app.orbcast.weather.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Instant
import java.util.Locale

/** A location saved by the user (the "My locations" drawer, section 20). */
@Serializable
data class SavedPlace(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val subtitle: String = "",
) {
    /** Stable key, by coordinates (4 decimals ≈ 10 m). */
    val id: String get() = idFor(latitude, longitude)

    val coordinates: Coordinates get() = Coordinates(latitude, longitude)

    companion object {
        fun idFor(latitude: Double, longitude: Double): String =
            String.format(Locale.ROOT, "%.4f,%.4f", latitude, longitude)

        fun from(place: Place) = SavedPlace(place.name, place.coordinates.latitude, place.coordinates.longitude, place.subtitle)
    }
}

/** A saved location and its latest data (null until the first successful refresh). */
data class SavedPlaceForecast(val place: SavedPlace, val cached: CachedForecast?)

private val Context.placesStore: DataStore<Preferences> by preferencesDataStore(name = "places")

/**
 * The list of saved locations (in drawer order) and a forecast cache for
 * each, so every page appears instantly and offline. Kept across restarts.
 */
class SavedPlaces(context: Context) {

    private val store = context.applicationContext.placesStore

    val places: Flow<List<SavedPlaceForecast>> = store.data.map { p ->
        decode(p[LIST]).map { place ->
            val cached = p[jsonKey(place.id)]?.let { json ->
                runCatching { OpenMeteoParser.parse(json) }.getOrNull()?.let { forecast ->
                    CachedForecast(
                        forecast = forecast,
                        location = SavedLocation(place.coordinates, place.name),
                        fetchedAt = Instant.ofEpochMilli(p[timeKey(place.id)] ?: 0L),
                    )
                }
            }
            SavedPlaceForecast(place, cached)
        }
    }

    suspend fun list(): List<SavedPlace> = decode(store.data.first()[LIST])

    /** Adds to the end of the list (if not already there). */
    suspend fun add(place: SavedPlace) {
        store.edit { p ->
            val list = decode(p[LIST])
            if (list.none { it.id == place.id }) p[LIST] = encode(list + place)
        }
    }

    suspend fun remove(id: String) {
        store.edit { p ->
            p[LIST] = encode(decode(p[LIST]).filterNot { it.id == id })
            p.remove(jsonKey(id))
            p.remove(timeKey(id))
        }
    }

    /** The new drawer order (after drag & drop). */
    suspend fun reorder(ids: List<String>) {
        store.edit { p ->
            val byId = decode(p[LIST]).associateBy { it.id }
            val ordered = ids.mapNotNull { byId[it] }
            p[LIST] = encode(ordered + byId.values.filterNot { it.id in ids })
        }
    }

    suspend fun saveForecast(id: String, json: String, fetchedAt: Instant) {
        store.edit { p ->
            // The location may have been deleted while the data was downloading.
            if (decode(p[LIST]).any { it.id == id }) {
                p[jsonKey(id)] = json
                p[timeKey(id)] = fetchedAt.toEpochMilli()
            }
        }
    }

    private companion object {
        val LIST = stringPreferencesKey("list")
        val json = Json { ignoreUnknownKeys = true }
        fun jsonKey(id: String) = stringPreferencesKey("json_$id")
        fun timeKey(id: String) = longPreferencesKey("fetched_$id")
        fun decode(text: String?): List<SavedPlace> =
            text?.let { runCatching { json.decodeFromString<List<SavedPlace>>(it) }.getOrNull() }.orEmpty()
        fun encode(list: List<SavedPlace>): String = json.encodeToString(list)
    }
}
