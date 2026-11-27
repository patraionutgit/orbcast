package app.orbcast.weather.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import app.orbcast.weather.domain.Format
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.cos
import kotlin.math.sqrt

/**
 * Locația telefonului (FusedLocationProviderClient, permisiune COARSE) și
 * numele localității (Android Geocoder, în română).
 */
class LocationProvider(context: Context) {

    private val context = context.applicationContext
    private val client by lazy { LocationServices.getFusedLocationProviderClient(this.context) }

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /** Locația curentă (cel mult 10 s), altfel ultima cunoscută; null fără permisiune sau fără semnal. */
    @SuppressLint("MissingPermission")
    suspend fun currentLocation(): Coordinates? {
        if (!hasPermission()) return null
        return runCatching {
            val fresh = withTimeoutOrNull(10_000) {
                val cancel = CancellationTokenSource()
                try {
                    client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancel.token).await()
                } finally {
                    cancel.cancel()
                }
            }
            fresh ?: client.lastLocation.await()
        }.getOrNull()?.let { Coordinates(it.latitude, it.longitude) }
    }

    /** Ultima locație cunoscută, fără să aștepte un fix nou; null fără permisiune. */
    @SuppressLint("MissingPermission")
    suspend fun lastKnownLocation(): Coordinates? {
        if (!hasPermission()) return null
        return runCatching { withTimeoutOrNull(3_000) { client.lastLocation.await() } }
            .getOrNull()?.let { Coordinates(it.latitude, it.longitude) }
    }

    /** Numele localității, în limba dispozitivului; null dacă nu există geocoder sau rețea. */
    suspend fun placeName(at: Coordinates): String? {
        val address = address(at) ?: return null
        return (address.locality ?: address.subAdminArea ?: address.adminArea)?.let { name ->
            if (address.countryCode == "RO" || address.countryCode == "MD") Format.fixRomanianDiacritics(name) else name
        }
    }

    /** Codul ISO al țării („RO”) pentru coordonate (reverse geocoding); null dacă nu se poate afla. */
    suspend fun countryCode(at: Coordinates): String? = address(at)?.countryCode?.takeIf { it.length == 2 }

    private suspend fun address(at: Coordinates): Address? = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null
        val geocoder = Geocoder(context, Locale.getDefault())
        val address: Address? = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(8_000) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(at.latitude, at.longitude, 1, object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) = cont.resume(addresses.firstOrNull())
                            override fun onError(errorMessage: String?) = cont.resume(null)
                        })
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(at.latitude, at.longitude, 1)?.firstOrNull()
            }
        }.getOrNull()
        address
    }
}

/** Distanța aproximativă în km (suficient de precisă pentru „s-a mutat sau nu”). */
fun Coordinates.distanceKmTo(other: Coordinates): Double {
    val kmPerDegree = 111.32
    val dLat = (latitude - other.latitude) * kmPerDegree
    val dLon = (longitude - other.longitude) * kmPerDegree * cos(Math.toRadians((latitude + other.latitude) / 2))
    return sqrt(dLat * dLat + dLon * dLon)
}
